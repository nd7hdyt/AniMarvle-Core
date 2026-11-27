package com.animarvle.app.data

import com.animarvle.app.domain.AiringStatus
import com.animarvle.app.domain.MediaUi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimeClassificationTest {

    private fun buildMedia(
        id: Long = 1L,
        title: String = "Test Title",
        originalLanguage: String? = "en",
        genres: List<String> = emptyList(),
        isTmdb: Boolean = true,
        format: String? = "MOVIE"
    ): MediaUi {
        return MediaUi(
            id = id,
            title = title,
            synopsis = null,
            coverUrl = null,
            bannerUrl = null,
            genres = genres,
            score = null,
            year = 2024,
            startDateIso = null,
            format = format,
            episodes = 1,
            durationMinutes = 90,
            status = AiringStatus.FINISHED,
            nextAiringEpisode = null,
            nextAiringAtEpochSec = null,
            isTmdb = isTmdb,
            originalLanguage = originalLanguage
        )
    }

    @Test
    fun testWesternAnimation_isNotClassifiedAsAnime() {
        val simpsons = buildMedia(
            id = 456L,
            title = "The Simpsons",
            originalLanguage = "en",
            genres = listOf("Animation", "Comedy"),
            format = "TV"
        )
        assertFalse("The Simpsons should not be classified as anime", MetadataRepository.isAnimeMedia(simpsons))

        val spiderMan = buildMedia(
            id = 324857L,
            title = "Spider-Man: Into the Spider-Verse",
            originalLanguage = "en",
            genres = listOf("Action", "Adventure", "Animation", "Science Fiction"),
            format = "MOVIE"
        )
        assertFalse("Spider-Verse should not be classified as anime", MetadataRepository.isAnimeMedia(spiderMan))

        val arcane = buildMedia(
            id = 94605L,
            title = "Arcane",
            originalLanguage = "en",
            genres = listOf("Animation", "Sci-Fi & Fantasy", "Action & Adventure"),
            format = "TV"
        )
        assertFalse("Arcane should not be classified as anime", MetadataRepository.isAnimeMedia(arcane))
    }

    @Test
    fun testJapaneseAnime_isClassifiedAsAnime() {
        val torturePrincess = buildMedia(
            id = 229443L,
            title = "'Tis Time for \"Torture,\" Princess",
            originalLanguage = "ja",
            genres = listOf("Animation", "Comedy", "Fantasy"),
            format = "TV"
        )
        assertTrue("Japanese animation should be classified as anime", MetadataRepository.isAnimeMedia(torturePrincess))

        val demonSlayer = buildMedia(
            id = 85937L,
            title = "Demon Slayer: Kimetsu no Yaiba",
            originalLanguage = "ja",
            genres = listOf("Animation", "Action & Adventure", "Sci-Fi & Fantasy"),
            format = "TV"
        )
        assertTrue("Demon Slayer should be classified as anime", MetadataRepository.isAnimeMedia(demonSlayer))

        val spiritedAway = buildMedia(
            id = 129L,
            title = "Spirited Away",
            originalLanguage = "ja",
            genres = listOf("Animation", "Family", "Fantasy"),
            format = "MOVIE"
        )
        assertTrue("Spirited Away should be classified as anime", MetadataRepository.isAnimeMedia(spiritedAway))
    }

    @Test
    fun testJapaneseLiveAction_isNotClassifiedAsAnime() {
        val godzilla = buildMedia(
            id = 940721L,
            title = "Godzilla Minus One",
            originalLanguage = "ja",
            genres = listOf("Action", "Science Fiction", "Horror"),
            format = "MOVIE"
        )
        assertFalse("Japanese live action should not be classified as anime", MetadataRepository.isAnimeMedia(godzilla))

        val shogun = buildMedia(
            id = 126308L,
            title = "Shōgun",
            originalLanguage = "ja",
            genres = listOf("Drama", "War & Politics"),
            format = "TV"
        )
        assertFalse("Shōgun live action should not be classified as anime", MetadataRepository.isAnimeMedia(shogun))
    }

    @Test
    fun testAsianAdultLiveAction_isNotClassifiedAsAnime() {
        val adultMedia = buildMedia(
            id = 800000001L,
            title = "Pinoy / Asian Adult Film",
            originalLanguage = "tl",
            genres = listOf("Adult (18+)"),
            format = "MOVIE"
        )
        assertFalse("Asian adult media should not be classified as anime", MetadataRepository.isAnimeMedia(adultMedia))
    }

    @Test
    fun testNonTmdbAniList_isClassifiedAsAnime() {
        val aniListMedia = buildMedia(
            id = 101922L,
            title = "Kimetsu no Yaiba",
            originalLanguage = null,
            genres = listOf("Action", "Supernatural"),
            isTmdb = false,
            format = "TV"
        )
        assertTrue("AniList media should always be classified as anime", MetadataRepository.isAnimeMedia(aniListMedia))
    }
}
