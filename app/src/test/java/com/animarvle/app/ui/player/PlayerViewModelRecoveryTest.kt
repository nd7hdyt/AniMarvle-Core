package com.animarvle.app.ui.player

import com.animarvle.app.data.source.builtin.AnimarvleStreamSource
import com.animarvle.app.data.subtitles.CineSrcSubtitlesService
import com.animarvle.domain.DerivedUi
import com.animarvle.domain.MetaQuery
import com.animarvle.domain.SourceMatcher
import com.animarvle.domain.StreamResolver
import com.animarvle.sourceapi.Audio
import com.animarvle.sourceapi.MediaSource
import com.animarvle.sourceapi.MediaType
import com.animarvle.sourceapi.SourceCapabilities
import com.animarvle.sourceapi.SourceEpisode
import com.animarvle.sourceapi.SourceMedia
import com.animarvle.sourceapi.SubFormat
import com.animarvle.sourceapi.SubtitleTrack
import com.animarvle.sourceapi.Titles
import com.animarvle.sourcesample.FakeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerViewModelRecoveryTest {

    @Test
    fun audioUnavailablePreservesStructuredFallbackAndQuarantineUntilUserSelects() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var nonHentaiTouched = false

        val hentaiSubSource = FakeSource(
            id = 9001L,
            name = "HentaiMama",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = true,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "fixture://hentai/overflow",
                    title = "Overflow",
                    year = 2020,
                    episodeCount = 8,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }

        val mainstreamDubDelegate = FakeSource(
            id = 9002L,
            name = "HiAnime",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = true,
                multiServer = true,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "fixture://anime/overflow",
                    title = "Overflow",
                    year = 2020,
                    episodeCount = 8,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB, Audio.DUB)
        }

        val trackingMainstreamSource = object : MediaSource by mainstreamDubDelegate {
            override suspend fun search(query: String, type: MediaType, page: Int): List<SourceMedia> {
                nonHentaiTouched = true
                return mainstreamDubDelegate.search(query, type, page)
            }

            override suspend fun episodes(media: SourceMedia): List<SourceEpisode> {
                nonHentaiTouched = true
                return mainstreamDubDelegate.episodes(media)
            }
        }

        val vm = PlayerViewModel(
            sources = listOf(hentaiSubSource, trackingMainstreamSource),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "anilist:113415",
                type = MediaType.ANIME,
                titles = Titles(english = "Overflow", romaji = "Overflow"),
                year = 2020,
                episodeCount = 8,
            ),
            initialSource = hentaiSubSource,
            mediaTitle = "Overflow",
            initialAudio = Audio.DUB,
            isHentaiParam = true,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            val failed = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.FAILED) {
                    delay(20L)
                }
                vm.state.value
            }

            assertEquals(Audio.DUB, failed.audio)
            assertEquals(Audio.DUB, failed.unavailableRequestedAudio)
            assertEquals(setOf(Audio.SUB), failed.availableFallbackAudios)
            assertFalse("Hentai quarantine must not leak into mainstream anime sources", nonHentaiTouched)

            vm.selectAudio(Audio.SUB, resumeAtMs = 42_000L)

            val ready = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
                vm.state.value
            }
            assertEquals(Audio.SUB, ready.audio)
            assertTrue(ready.availableFallbackAudios.isEmpty())

            val prepare = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.Prepare } as PlayerCommand.Prepare
            }
            assertEquals(42_000L, prepare.startPositionMs)
            assertTrue(prepare.streams.first().url.startsWith(FakeSource.BASE))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun onPlaybackFailedOnSavedPlaceholderReloadsRealEpisodePreservingResumePosition() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val mockHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("#EXTM3U\n#EXT-X-VERSION:3\n".toResponseBody(null))
                    .build()
            }
            .build()

        val source = FakeSource(
            id = 1L,
            name = "FakeSource",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = true,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/death-note",
                    title = "Death Note",
                    year = 2006,
                    episodeCount = 37,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }

        val saved = HistoryItem(
            mediaUrl = "1535",
            title = "Death Note",
            posterUrl = "https://s4.anilist.co/death-note.jpg",
            episodeNumber = 1,
            positionMs = 15_000L,
            durationMs = 1_440_000L,
            audio = "SUB",
            updatedAtMs = 1000L,
            mediaType = "ANIME",
            seasonNumber = 1,
            streamUrl = "https://stale-cdn.example.com/playlist.m3u8",
            serverName = "Fast Mirror",
            metadataProvider = "ANILIST",
            isAnime = true,
        )

        val vm = PlayerViewModel(
            sources = listOf(source),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "anilist:1535",
                type = MediaType.ANIME,
                titles = Titles(english = "Death Note"),
                year = 2006,
                episodeCount = 37,
            ),
            initialSource = source,
            mediaTitle = "Death Note",
            initialAudio = Audio.SUB,
            savedStream = saved,
            httpClient = mockHttp,
            initialPositionMs = 15_000L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            // 1. Saved stream probe succeeds with placeholder SourceEpisode(url = "")
            withTimeout(5_000L) {
                while (vm.state.value.selectedServer != "saved" || vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
            }
            val initialPrepare = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.Prepare } as PlayerCommand.Prepare
            }
            assertEquals("https://stale-cdn.example.com/playlist.m3u8", initialPrepare.streams.first().url)
            assertEquals("", vm.state.value.currentEpisode?.url)

            // 2. When ExoPlayer later fails on "saved", PlayerViewModel must reload real episodes instead of resolving ""
            vm.onPlaybackFailed(positionMs = 21_500L)

            val recoveredState = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY || vm.state.value.selectedServer == "saved") {
                    delay(20L)
                }
                vm.state.value
            }
            assertNotEquals("saved", recoveredState.selectedServer)
            assertTrue(recoveredState.currentEpisode?.url?.isNotBlank() == true)

            val recoveryPrepare = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.Prepare } as PlayerCommand.Prepare
            }
            assertEquals(21_500L, recoveryPrepare.startPositionMs)
            assertTrue(recoveryPrepare.streams.first().url.startsWith(FakeSource.BASE))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun mergeSubtitlesEmitsSetSubtitleWhenPreparedWithoutSubtitles() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val delegate = FakeSource(
            id = 9004L,
            name = "Onyx",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = false,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/apothecary-diaries",
                    title = "The Apothecary Diaries",
                    year = 2025,
                    episodeCount = 24,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }
        val source = object : MediaSource by delegate {
            override suspend fun resolve(
                episode: SourceEpisode,
                choice: com.animarvle.sourceapi.Choice,
            ) = delegate.resolve(episode, choice).copy(subtitles = emptyList())
        }

        val vm = PlayerViewModel(
            sources = listOf(source),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "tmdb:220542",
                type = MediaType.ANIME,
                titles = Titles(english = "The Apothecary Diaries"),
                year = 2025,
                episodeCount = 24,
            ),
            initialSource = source,
            mediaTitle = "The Apothecary Diaries",
            initialAudio = Audio.SUB,
            initialPositionMs = 0L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
            }
            val initialPrepare = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.Prepare } as PlayerCommand.Prepare
            }
            assertTrue(initialPrepare.subtitles.isEmpty())
            assertEquals(PlayerPhase.READY, vm.state.value.phase)

            val lateExternalSubs = listOf(
                SubtitleTrack(
                    url = "https://subs.bright67.online/en.srt?encoding=UTF-8",
                    language = "en",
                    label = "English · The.Apothecary.Diaries.S03E04",
                    format = SubFormat.SRT,
                    display = "English",
                ),
                SubtitleTrack(
                    url = "https://subs.bright67.online/de.ssa?encoding=UTF-8",
                    language = "de",
                    label = "German · The.Apothecary.Diaries.S03E04",
                    format = SubFormat.ASS,
                    display = "German",
                ),
            )
            vm.mergeSubtitles(lateExternalSubs)

            val setSubCmd = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.SetSubtitle } as PlayerCommand.SetSubtitle
            }
            assertEquals("https://subs.bright67.online/en.srt?encoding=UTF-8", setSubCmd.track?.url)
            assertEquals(2, vm.state.value.subtitles.size)
            assertEquals(setSubCmd.track, vm.state.value.selectedSubtitle)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun parseSubFormatMapsSsaAssVttAndUrlExtensions() {
        assertEquals(SubFormat.ASS, CineSrcSubtitlesService.parseSubFormat("ssa", "https://example.com/sub"))
        assertEquals(SubFormat.ASS, CineSrcSubtitlesService.parseSubFormat("ass", "https://example.com/sub"))
        assertEquals(SubFormat.VTT, CineSrcSubtitlesService.parseSubFormat("vtt", "https://example.com/sub"))
        assertEquals(SubFormat.VTT, CineSrcSubtitlesService.parseSubFormat("", "https://cdn.example.com/subs/en.vtt?token=1"))
        assertEquals(SubFormat.ASS, CineSrcSubtitlesService.parseSubFormat(null, "https://cdn.example.com/subs/de.ass"))
        assertEquals(SubFormat.SRT, CineSrcSubtitlesService.parseSubFormat("srt", "https://cdn.example.com/subs/en.srt"))
    }

    @Test
    fun parseWorkerSubtitleTrackFiltersThumbnailsAndNormalizesLanguages() {
        val thumbTrack = AnimarvleStreamSource.buildWorkerSubtitleTrack(
            url = "https://yaf6t.emeralddrift.world/anime/abc/preview/thumbnails.vtt",
            title = "Subtitle",
            language = "en",
        )
        assertNull(thumbTrack)

        val biliTrack = AnimarvleStreamSource.buildWorkerSubtitleTrack(
            url = "https://p4f9j.distantdaydreams.org/subtitles/track_2_BILI_eng.vtt",
            title = "English (BILI)",
            language = "english (bili)",
        )
        assertEquals("en", biliTrack?.language)
        assertEquals("English", biliTrack?.display)
        assertEquals("English (BILI)", biliTrack?.label)
        assertEquals(SubFormat.VTT, biliTrack?.format)
    }

    @Test
    fun pickSubtitleSkipsThumbnailsAndPrefersFullDialogueOverForcedAndSdh() {
        val tracks = listOf(
            SubtitleTrack(
                url = "https://cdn.example.com/preview/thumbnails.vtt",
                language = "en",
                label = "Subtitle",
                format = SubFormat.VTT,
            ),
            SubtitleTrack(
                url = "https://cdn.example.com/subtitles/track_0_Forced_eng.vtt",
                language = "en",
                label = "English (Forced)",
                format = SubFormat.VTT,
            ),
            SubtitleTrack(
                url = "https://cdn.example.com/subtitles/track_3_SDH_eng.vtt",
                language = "en",
                label = "English (SDH)",
                format = SubFormat.VTT,
                isHearingImpaired = true,
            ),
            SubtitleTrack(
                url = "https://cdn.example.com/subtitles/track_2_BILI_eng.vtt",
                language = "en",
                label = "English (BILI)",
                format = SubFormat.VTT,
            ),
        )

        val picked = DerivedUi.pickSubtitle(tracks, "en")
        assertEquals("https://cdn.example.com/subtitles/track_2_BILI_eng.vtt", picked?.url)
    }

    @Test
    fun onSubtitleLoadFailedFallsBackToNextTrackInSameLanguage() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val delegate = FakeSource(
            id = 9005L,
            name = "Onyx",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = false,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/sword-s2",
                    title = "Reincarnated as a Sword Season 2",
                    year = 2026,
                    episodeCount = 12,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }
        val source = object : MediaSource by delegate {
            override suspend fun resolve(
                episode: SourceEpisode,
                choice: com.animarvle.sourceapi.Choice,
            ) = delegate.resolve(episode, choice).copy(
                subtitles = listOf(
                    SubtitleTrack(
                        url = "https://dead-cdn.example.com/track_0_eng.vtt",
                        language = "en",
                        label = "English",
                        format = SubFormat.VTT,
                    ),
                    SubtitleTrack(
                        url = "https://live-cdn.example.com/track_2_BILI_eng.vtt",
                        language = "en",
                        label = "English (BILI)",
                        format = SubFormat.VTT,
                    ),
                ),
            )
        }

        val vm = PlayerViewModel(
            sources = listOf(source),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "tmdb:137447",
                type = MediaType.ANIME,
                titles = Titles(english = "Reincarnated as a Sword Season 2"),
                year = 2026,
                episodeCount = 12,
            ),
            initialSource = source,
            mediaTitle = "Reincarnated as a Sword Season 2",
            initialAudio = Audio.SUB,
            initialPositionMs = 0L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
            }
            assertEquals("https://dead-cdn.example.com/track_0_eng.vtt", vm.state.value.selectedSubtitle?.url)

            vm.onSubtitleLoadFailed("https://dead-cdn.example.com/track_0_eng.vtt")

            val fallbackCmd = withTimeout(5_000L) {
                vm.commands.first { it is PlayerCommand.SetSubtitle } as PlayerCommand.SetSubtitle
            }
            assertEquals("https://live-cdn.example.com/track_2_BILI_eng.vtt", fallbackCmd.track?.url)
            assertEquals(fallbackCmd.track, vm.state.value.selectedSubtitle)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun dubUnavailableStopsBeforeUnrelatedNonDubSourcesWhenSubConfirmed() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        var nonDubSourceTouched = false

        val dubCapableSubOnly = FakeSource(
            id = 9006L,
            name = "Anikoto",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = true,
                multiServer = false,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/sword-ep8",
                    title = "Reincarnated as a Sword Season 2",
                    year = 2026,
                    episodeCount = 12,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }

        val slowNonDubDelegate = FakeSource(
            id = 9007L,
            name = "AnimeTake",
            supportedTypes = setOf(MediaType.ANIME),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = false,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/sword-ep8",
                    title = "Reincarnated as a Sword Season 2",
                    year = 2026,
                    episodeCount = 12,
                    poster = null,
                    type = MediaType.ANIME,
                ),
            ),
        )
        val nonDubTracker = object : MediaSource by slowNonDubDelegate {
            override suspend fun search(query: String, type: MediaType, page: Int): List<SourceMedia> {
                nonDubSourceTouched = true
                return slowNonDubDelegate.search(query, type, page)
            }
        }

        val vm = PlayerViewModel(
            sources = listOf(dubCapableSubOnly, nonDubTracker),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "tmdb:137447",
                type = MediaType.ANIME,
                titles = Titles(english = "Reincarnated as a Sword Season 2"),
                year = 2026,
                episodeCount = 12,
            ),
            initialSource = dubCapableSubOnly,
            mediaTitle = "Reincarnated as a Sword Season 2",
            initialAudio = Audio.DUB,
            initialPositionMs = 0L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            val failedState = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.FAILED) {
                    delay(20L)
                }
                vm.state.value
            }
            assertFalse("Should not crawl non-DUB scrapers once SUB is confirmed", nonDubSourceTouched)
            assertEquals(setOf(Audio.SUB), failedState.availableFallbackAudios)
            assertEquals(Audio.DUB, failedState.unavailableRequestedAudio)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun nonAnimeMovieNeverRequestsOrFailsOnAnimeDubPreference() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val movieSubOnly = FakeSource(
            id = 9008L,
            name = "HexaWatch",
            supportedTypes = setOf(MediaType.MOVIE),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = true,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/ready-player-one",
                    title = "Ready Player One",
                    year = 2018,
                    episodeCount = 1,
                    poster = null,
                    type = MediaType.MOVIE,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
        }

        val vm = PlayerViewModel(
            sources = listOf(movieSubOnly),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "tmdb:333339",
                type = MediaType.MOVIE,
                titles = Titles(english = "Ready Player One"),
                year = 2018,
                episodeCount = 1,
            ),
            initialSource = movieSubOnly,
            mediaTitle = "Ready Player One",
            initialAudio = Audio.DUB,
            isMovieParam = true,
            initialPositionMs = 0L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            val ready = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
                vm.state.value
            }
            assertEquals(Audio.SUB, ready.audio)
            assertTrue(ready.availableFallbackAudios.isEmpty())
            assertTrue(ready.unavailableRequestedAudio == null)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun onPlaybackFailedAdvancesPastSilentlySubstitutedHosterInsteadOfRetryingSameBrokenServer() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val source = FakeSource(
            id = 9009L,
            name = "HexaWatch",
            supportedTypes = setOf(MediaType.MOVIE),
            capabilities = SourceCapabilities(
                sub = true,
                dub = false,
                multiServer = true,
                qualities = false,
                skipTimes = false,
                downloadable = false,
            ),
            catalog = listOf(
                SourceMedia(
                    url = "${FakeSource.BASE}/media/dune-3",
                    title = "Dune: Part Three",
                    year = 2026,
                    episodeCount = 1,
                    poster = null,
                    type = MediaType.MOVIE,
                ),
            ),
        ).apply {
            audioKeys = setOf(Audio.SUB)
            // mirror-a fails resolution so StreamResolver falls back silently to mirror-b;
            // when ExoPlayer reports mid-playback failure on mirror-b, PlayerViewModel must
            // advance to mirror-c instead of retrying mirror-b.
            failingServers["${FakeSource.BASE}/media/dune-3/ep-1"] = setOf("mirror-a")
        }

        val vm = PlayerViewModel(
            sources = listOf(source),
            matcher = SourceMatcher(),
            resolver = StreamResolver(timeoutMs = 2_000L),
            metaQuery = MetaQuery(
                metaId = "tmdb:1170608",
                type = MediaType.MOVIE,
                titles = Titles(english = "Dune: Part Three"),
                year = 2026,
                episodeCount = 1,
            ),
            initialSource = source,
            mediaTitle = "Dune: Part Three",
            initialAudio = Audio.SUB,
            isMovieParam = true,
            initialPositionMs = 0L,
            externalScope = scope,
            mainDispatcher = Dispatchers.Unconfined,
        )

        try {
            val firstReady = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY) {
                    delay(20L)
                }
                vm.state.value
            }
            assertEquals("hoster:9009:mirror-b", firstReady.selectedServer)

            vm.onPlaybackFailed(positionMs = 0L)
            val recovered = withTimeout(5_000L) {
                while (vm.state.value.phase != PlayerPhase.READY || vm.state.value.selectedServer == "hoster:9009:mirror-b") {
                    delay(20L)
                }
                vm.state.value
            }
            assertEquals("hoster:9009:mirror-c", recovered.selectedServer)
        } finally {
            scope.cancel()
        }
    }
}
