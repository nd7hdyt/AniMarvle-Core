package com.animarvle.app.data.source.builtin

import android.content.Context
import android.util.Log
import com.animarvle.sourceapi.Audio
import com.animarvle.sourceapi.Choice
import com.animarvle.sourceapi.EpisodeOptions
import com.animarvle.sourceapi.MediaSource
import com.animarvle.sourceapi.MediaType
import com.animarvle.sourceapi.ResolvedMedia
import com.animarvle.sourceapi.ServerOption
import com.animarvle.sourceapi.SourceCapabilities
import com.animarvle.sourceapi.SourceEpisode
import com.animarvle.sourceapi.SourceErrorKind
import com.animarvle.sourceapi.SourceException
import com.animarvle.sourceapi.SourceMedia
import com.animarvle.sourceapi.Stream
import com.animarvle.sourceapi.StreamKind
import com.animarvle.sourceapi.SubFormat
import com.animarvle.sourceapi.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

/**
 * Built-in Cloudflare Worker Edge Relay Source (AniVortex-style HLS Architecture).
 *
 * Routes requests to a high-speed Cloudflare Worker that resolves, rewrites, and edge-caches
 * adaptive HLS (.m3u8) and direct streams for Movies, Series, and Anime.
 */
class AnimarvleStreamSource(
    private val http: OkHttpClient = OkHttpClient.Builder().build(),
    private val appContext: Context? = null,
) : MediaSource {

    override val id: Long = 40004L
    override val name: String = "Animarvle Turbo (HLS)"
    override val language: String = "all"
    override val supportedTypes: Set<MediaType> = setOf(MediaType.MOVIE, MediaType.ANIME, MediaType.TV)

    override val capabilities: SourceCapabilities = SourceCapabilities(
        sub = true,
        dub = true,
        multiServer = true,
        qualities = true,
        skipTimes = true,
        downloadable = true,
    )

    private fun getWorkerBaseUrl(): String = DEFAULT_WORKER_URL

    // --- Search ---------------------------------------------------------------------------------

    override suspend fun search(query: String, type: MediaType, page: Int): List<SourceMedia> = withContext(Dispatchers.IO) {
        val cleanQuery = query
            .replace(Regex("\\s*\\((?:dub|sub|raw)\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(?:dub|sub|raw)\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+(?:dub|sub)\\s*$", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        val isAdultAnime = com.animarvle.app.data.MetadataRepository.isAdultTitle(cleanQuery)
        val baseUrl = getWorkerBaseUrl()

        if (isAdultAnime) {
            val encodedTitle = URLEncoder.encode(cleanQuery, "UTF-8")
            val romajiMatch = if (cleanQuery.contains("vampire vixen", ignoreCase = true)) "Itadaki Seieki" else ""
            val romajiParam = if (romajiMatch.isNotBlank()) "&romaji=" + URLEncoder.encode(romajiMatch, "UTF-8") else ""
            return@withContext listOf(
                SourceMedia(
                    url = "$baseUrl/resolve?title=$encodedTitle$romajiParam&type=anime&adult=1",
                    title = cleanQuery,
                    year = null,
                    episodeCount = null,
                    poster = null,
                    type = MediaType.ANIME,
                    extra = mapOf(
                        "title" to cleanQuery,
                        "romaji" to romajiMatch,
                        "mediaType" to "anime",
                        "isAdult" to "1",
                    ),
                )
            )
        }

        val searchUrl = "$baseUrl/api/search?q=" + URLEncoder.encode(cleanQuery, "UTF-8")

        val results = mutableListOf<SourceMedia>()
        runCatching {
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            http.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                Log.i(TAG, "Worker search for '$cleanQuery' code=${res.code} bodyLength=${body.length}")
                if (res.isSuccessful) {
                    val json = JSONObject(body)
                    val items = json.optJSONArray("results")
                    if (items != null) {
                        for (i in 0 until items.length()) {
                            val item = items.optJSONObject(i) ?: continue
                            val id = item.optString("id", "")
                            val title = item.optString("title", cleanQuery)
                            val itemBackendType = item.optString("type", if (type == MediaType.MOVIE) "movie" else if (type == MediaType.TV) "tv" else "anime")
                            val year = item.optString("year").toIntOrNull()
                            val poster = item.optString("poster").takeIf { !it.isNullOrBlank() }
                            val epCount = item.optInt("episodeCount", 0).takeIf { it > 0 }
                                ?: if (itemBackendType == "movie") 1 else null

                            results.add(
                                SourceMedia(
                                    url = "$baseUrl/resolve?tmdb=$id&type=$itemBackendType",
                                    title = title,
                                    year = year,
                                    episodeCount = epCount,
                                    poster = poster,
                                    type = type,
                                    extra = mapOf(
                                        "tmdbId" to id,
                                        "title" to title,
                                        "year" to (year?.toString() ?: ""),
                                        "mediaType" to itemBackendType,
                                    ),
                                ),
                            )
                        }
                    }
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Search via worker failed: ${e.message}")
        }

        // Direct candidate if worker search returned nothing
        if (results.isEmpty()) {
            results.add(
                SourceMedia(
                    url = "$baseUrl/resolve?title=" + URLEncoder.encode(cleanQuery, "UTF-8"),
                    title = cleanQuery,
                    year = null,
                    episodeCount = if (type == MediaType.MOVIE) 1 else null,
                    poster = null,
                    type = type,
                    extra = mapOf(
                        "title" to cleanQuery,
                        "mediaType" to (if (type == MediaType.ANIME) "anime" else if (type == MediaType.TV) "tv" else "movie"),
                    ),
                ),
            )
        }

        results
    }

    // --- Episodes -------------------------------------------------------------------------------

    override suspend fun episodes(media: SourceMedia): List<SourceEpisode> = withContext(Dispatchers.IO) {
        var tmdbId = media.extra["tmdbId"].orEmpty()
        if (tmdbId.isBlank()) {
            tmdbId = Regex("[?&]tmdb=([0-9]+)").find(media.url)?.groupValues?.get(1)
                ?: Regex("[?&]id=([0-9]+)").find(media.url)?.groupValues?.get(1).orEmpty()
        }
        val title = media.extra["title"] ?: media.title
        val romaji = media.extra["romaji"].orEmpty()
        val synonyms = media.extra["synonyms"].orEmpty()
        val year = media.extra["year"]?.takeIf { it.isNotBlank() } ?: media.year?.toString().orEmpty()
        var mediaType = media.extra["mediaType"].orEmpty()
        if (mediaType.isBlank()) {
            mediaType = Regex("[?&]type=([a-zA-Z0-9]+)").find(media.url)?.groupValues?.get(1).orEmpty()
        }
        if (mediaType.isBlank()) {
            mediaType = if (media.type == MediaType.MOVIE) "movie" else if (media.type == MediaType.TV) "tv" else if (media.type == MediaType.ANIME) "anime" else "tv"
        }
        val season = media.extra["season"]
            ?: Regex("[?&]season=([0-9]+)").find(media.url)?.groupValues?.get(1)
            ?: "1"
        val count = media.extra["episodeCount"]?.toIntOrNull()
            ?: media.extra["requestedEpisode"]?.toIntOrNull()
            ?: media.episodeCount?.takeIf { it > 0 }
            ?: (if (mediaType == "tv" || mediaType == "anime") 100 else 1)

        val isAdultOrAnime = mediaType.equals("anime", ignoreCase = true) ||
            media.extra["isAdult"] == "1" ||
            com.animarvle.app.ui.player.HistoryRepository.isAnimeTitle(title)

        val adultMetadataMap = if (isAdultOrAnime) {
            val workerRes = runCatching {
                val baseUrl = getWorkerBaseUrl()
                val qTitle = URLEncoder.encode(title, "UTF-8")
                val qRomaji = if (romaji.isNotBlank()) "&romaji=" + URLEncoder.encode(romaji, "UTF-8") else ""
                val qSynonyms = if (synonyms.isNotBlank()) "&synonyms=" + URLEncoder.encode(synonyms, "UTF-8") else ""
                val epReq = Request.Builder()
                    .url("$baseUrl/api/episodes?title=$qTitle$qRomaji$qSynonyms")
                    .header("User-Agent", "AnimarvleApp/1.0")
                    .build()
                http.newCall(epReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val json = JSONObject(body)
                        if (json.optBoolean("success", false)) {
                            val arr = json.optJSONArray("episodes") ?: org.json.JSONArray()
                            val m = mutableMapOf<Int, Pair<String, String?>>()
                            for (i in 0 until arr.length()) {
                                val item = arr.getJSONObject(i)
                                val num = item.optInt("episode", i + 1)
                                val epTitle = item.optString("title", "Episode $num")
                                val thumb = if (item.has("thumbnail") && !item.isNull("thumbnail")) item.getString("thumbnail") else null
                                m[num] = epTitle to thumb
                            }
                            m
                        } else null
                    } else null
                }
            }.getOrNull()

            if (!workerRes.isNullOrEmpty()) {
                workerRes
            } else {
                fetchHentaiMamaEpisodes(title, romaji, synonyms)
            }
        } else null

        val reqEp = media.extra["requestedEpisode"]?.toIntOrNull() ?: 1
        val finalCount = if (!adultMetadataMap.isNullOrEmpty()) {
            maxOf(count, adultMetadataMap.keys.maxOrNull() ?: count, reqEp)
        } else {
            maxOf(count, reqEp)
        }

        (1..finalCount).map { epNum ->
            val meta = adultMetadataMap?.get(epNum)
            val epTitle = meta?.first?.takeIf { it.isNotBlank() } ?: (if (finalCount == 1 && mediaType == "movie") title else "Episode $epNum")
            val epThumb = meta?.second?.takeIf { it.isNotBlank() } ?: media.poster
            SourceEpisode(
                url = "${media.url}&season=$season&episode=$epNum",
                number = epNum.toFloat(),
                title = epTitle,
                thumbnail = epThumb,
                extra = buildMap {
                    if (tmdbId.isNotBlank()) put("tmdbId", tmdbId)
                    put("title", title)
                    if (romaji.isNotBlank()) put("romaji", romaji)
                    if (synonyms.isNotBlank()) put("synonyms", synonyms)
                    if (year.isNotBlank()) put("year", year)
                    put("mediaType", mediaType)
                    put("season", season)
                    put("episode", epNum.toString())
                    media.extra["isAdult"]?.let { put("isAdult", it) }
                    media.extra["lang"]?.let { put("lang", it) }
                },
            )
        }
    }

    // --- Options --------------------------------------------------------------------------------

    override suspend fun options(episode: SourceEpisode): EpisodeOptions = withContext(Dispatchers.IO) {
        val baseUrl = getWorkerBaseUrl()
        val rawTitle = episode.extra["title"] ?: episode.title.orEmpty()
        val title = rawTitle
            .replace(Regex("\\s*\\((?:dub|sub|raw)\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[(?:dub|sub|raw)\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+(?:dub|sub)\\s*$", RegexOption.IGNORE_CASE), "")
            .trim()
        val romaji = episode.extra["romaji"].orEmpty()
        val synonyms = episode.extra["synonyms"].orEmpty()
        val reqLang = episode.extra["lang"].orEmpty()
        var tmdbId = episode.extra["tmdbId"].orEmpty()
        if (tmdbId.isBlank()) {
            tmdbId = Regex("[?&]tmdb=([0-9]+)").find(episode.url)?.groupValues?.get(1)
                ?: Regex("[?&]id=([0-9]+)").find(episode.url)?.groupValues?.get(1).orEmpty()
        }
        val year = episode.extra["year"].orEmpty()
        var mediaType = episode.extra["mediaType"].orEmpty()
        if (mediaType.isBlank()) {
            mediaType = Regex("[?&]type=([a-zA-Z0-9]+)").find(episode.url)?.groupValues?.get(1).orEmpty()
        }
        if (mediaType.isBlank()) {
            mediaType = if (tmdbId.isNotBlank()) "movie" else "anime"
        }
        val season = episode.extra["season"]?.takeIf { it.isNotBlank() }
            ?: Regex("[?&]season=([0-9]+)").find(episode.url)?.groupValues?.get(1)
            ?: "1"
        val epNum = episode.extra["episode"]?.takeIf { it.isNotBlank() }
            ?: (if (episode.number > 0f) episode.number.toInt().toString() else null)
            ?: Regex("[?&]episode=([0-9]+)").find(episode.url)?.groupValues?.get(1)
            ?: "1"

        val serverList = mutableListOf<ServerOption>()

        val isAdult = episode.extra["isAdult"] == "1" ||
            episode.extra["isHentai"] == "1" ||
            episode.extra["mediaType"]?.equals("hentai", ignoreCase = true) == true ||
            com.animarvle.app.data.MetadataRepository.isAdultTitle(title) ||
            com.animarvle.app.data.MetadataRepository.isAdultTitle(romaji)

        val effectiveRomaji = if (romaji.isBlank() && title.contains("vampire vixen", ignoreCase = true)) {
            "Itadaki Seieki"
        } else {
            romaji
        }

        val isMovie = mediaType.equals("movie", ignoreCase = true)
        val seasonNum = season.toIntOrNull()
        val episodeNum = epNum.toIntOrNull()
        val hasExplicitEpisode = (seasonNum != null && seasonNum > 0) || (episodeNum != null && episodeNum > 1)
        val isSeries = !isMovie && (hasExplicitEpisode || mediaType.equals("tv", ignoreCase = true))

        val typesToTry = when {
            isAdult -> listOf("hentai")
            mediaType.equals("anime", ignoreCase = true) -> listOf("anime")
            mediaType.equals("tv", ignoreCase = true) || isSeries -> listOf("tv")
            else -> listOf("movie")
        }

        var resolvedType = if (isAdult) "hentai" else mediaType

        // For adult hentai, query direct HentaiMama and HentaiNi first to avoid slow/blocked worker paths
        if (isAdult) {
            val directHM = resolveHentaiMamaDirect(title, effectiveRomaji, synonyms, episodeNum ?: 1)
            if (directHM.isNotEmpty()) {
                serverList.addAll(directHM)
                resolvedType = "hentai"
            } else {
                val directHN = resolveHentaiNiDirect(title, effectiveRomaji, synonyms, episodeNum ?: 1)
                if (directHN.isNotEmpty()) {
                    serverList.addAll(directHN)
                    resolvedType = "hentai"
                }
            }
        }

        // Try videm direct resolution before falling back to the worker
        if (serverList.isEmpty() && tmdbId.isNotBlank()) {
            val videmOpts = resolveVidemDirect(
                tmdbId = tmdbId,
                mediaType = mediaType,
                season = season,
                epNum = epNum,
                reqLang = reqLang,
            )
            if (videmOpts.isNotEmpty()) {
                serverList.addAll(videmOpts)
                resolvedType = mediaType.ifBlank { "movie" }
            }
        }

        if (serverList.isEmpty()) {
            for (tryType in typesToTry) {
            val queryAttempts = buildWorkerStreamAttemptUrls(
                baseUrl = baseUrl,
                title = title,
                romaji = effectiveRomaji,
                synonyms = synonyms,
                tmdbId = tmdbId,
                year = year,
                reqLang = reqLang,
                tryType = tryType,
                season = season,
                episode = epNum,
                isAdult = isAdult,
            )

            var streamsFound = false
            for (resolveUrl in queryAttempts) {
                runCatching {
                    val req = Request.Builder()
                        .url(resolveUrl)
                        .header("User-Agent", USER_AGENT)
                        .build()

                    http.newCall(req).execute().use { res ->
                        val body = res.body?.string().orEmpty()
                        Log.i(TAG, "Worker stream response for '$title' (type=$tryType, url=$resolveUrl) code=${res.code} bodyLength=${body.length}")
                        if (res.isSuccessful) {
                            val json = JSONObject(body)
                            val streams = json.optJSONArray("streams")
                            if (streams != null && streams.length() > 0) {
                                resolvedType = tryType
                                streamsFound = true
                                for (i in 0 until streams.length()) {
                                    val s = streams.optJSONObject(i) ?: continue
                                    val isAnime = tryType.equals("anime", ignoreCase = true)
                                    val rawAudio = s.optString("audioLanguage", s.optString("audio", "")).trim()
                                    val audioCategory = s.optString("audio", "").uppercase()
                                    val rawLangCode = s.optString("languageCode", "").trim()
                                    val detectedLang = com.animarvle.app.ui.player.SpokenLanguage.fromRawTag(rawAudio)
                                        ?: com.animarvle.app.ui.player.SpokenLanguage.fromRawTag(rawLangCode)
                                    val audioLang = when {
                                        detectedLang != null -> detectedLang.displayName
                                        rawAudio.isNotBlank() && !rawAudio.equals("SUB", ignoreCase = true) && !rawAudio.equals("DUB", ignoreCase = true) -> rawAudio
                                        isAnime -> if (audioCategory == "DUB" || rawAudio.contains("dub", ignoreCase = true)) "English" else "Japanese"
                                        else -> "English"
                                    }

                                    val rawServer = s.optString("server", "").trim()
                                    val rawServerKey = s.optString("serverKey", "").trim().lowercase()
                                    val branded = if (rawServerKey.isNotBlank()) {
                                        com.animarvle.app.ui.player.BrandedServer.entries.firstOrNull { it.serverKey == rawServerKey }
                                            ?: com.animarvle.app.ui.player.BrandedServer.fromRawServerName(rawServer)
                                    } else {
                                        com.animarvle.app.ui.player.BrandedServer.fromRawServerName(rawServer)
                                    }
                                    val serverName = if (rawServer.isNotBlank()) rawServer else branded.displayName
                                    val streamUrl = normalizeCdnUrl(s.optString("url", ""))
                                    if (streamUrl.isBlank()) continue

                                    // Strictly reject rogue adult video domains on mainstream content
                                    if (!isAdult) {
                                        val checkUrl = streamUrl.lowercase()
                                        if (checkUrl.contains("povblowjob") || checkUrl.contains("animesex") ||
                                            checkUrl.contains("hentaimama") || checkUrl.contains("hentaini") ||
                                            checkUrl.contains("clean-tube-player")
                                        ) {
                                            Log.w(TAG, "Rejected rogue adult stream on mainstream content ($title): $streamUrl")
                                            continue
                                        }
                                    }

                                    // De-duplicate redundant clone servers per audio language (preserve SUB vs DUB on the same server)
                                    val isDuplicateServer = serverList.any { existing ->
                                        val sameLang = existing.audioLanguage.equals(audioLang, ignoreCase = true)
                                        (sameLang && existing.label.equals(serverName, ignoreCase = true)) ||
                                        existing.key.substringAfterLast("|") == streamUrl ||
                                        (sameLang && existing.label.equals("Halo", ignoreCase = true) && serverName.equals("Nebula", ignoreCase = true)) ||
                                        (sameLang && existing.label.equals("Nebula", ignoreCase = true) && serverName.equals("Halo", ignoreCase = true))
                                    }
                                    if (isDuplicateServer) {
                                        Log.d(TAG, "Skipping redundant duplicate server option: $serverName ($streamUrl)")
                                        continue
                                    }

                                    val quality = s.optString("quality", "1080p")
                                    val kindStr = s.optString("kind", if (streamUrl.contains(".m3u8")) "hls" else "mp4")

                                    // Parse and cache worker-provided headers if present
                                    val hObj = s.optJSONObject("headers")
                                    val hMap = mutableMapOf<String, String>()
                                    if (hObj != null) {
                                        val hKeys = hObj.keys()
                                        while (hKeys.hasNext()) {
                                            val k = hKeys.next()
                                            val v = hObj.optString(k)
                                            if (v.isNotBlank()) hMap[k] = v
                                        }
                                        if (hMap.isNotEmpty() && streamUrl.isNotBlank()) {
                                            headersCache[streamUrl] = hMap
                                        }
                                    }

                                    // Parse and cache subtitles if returned
                                    val subsArray = s.optJSONArray("subtitles")
                                    if (subsArray != null && subsArray.length() > 0 && streamUrl.isNotBlank()) {
                                        val tracks = mutableListOf<SubtitleTrack>()
                                        for (j in 0 until subsArray.length()) {
                                            val sub = subsArray.optJSONObject(j) ?: continue
                                            parseWorkerSubtitleTrack(sub)?.let(tracks::add)
                                        }
                                        if (tracks.isNotEmpty()) {
                                            subtitlesCache[streamUrl] = tracks
                                        }
                                    }

                                    // Parse and cache multiple qualities (1080p, 720p, 480p, 360p)
                                    val qObj = s.optJSONObject("qualities")
                                    if (qObj != null && streamUrl.isNotBlank()) {
                                        val qMap = mutableMapOf<String, String>()
                                        val keys = qObj.keys()
                                        while (keys.hasNext()) {
                                            val k = keys.next()
                                            val u = normalizeCdnUrl(qObj.optString(k))
                                            if (u.isNotBlank()) {
                                                qMap[k] = u
                                                if (hMap.isNotEmpty()) {
                                                    headersCache[u] = hMap
                                                }
                                            }
                                        }
                                        if (qMap.isNotEmpty()) {
                                            qualitiesCache[streamUrl] = qMap
                                        }
                                    }

                                    // Place streamUrl LAST so any '|' inside the URL is preserved with split(limit = 4)
                                    if (streamUrl.isNotBlank()) {
                                        serverList.add(
                                            ServerOption(
                                                key = "turbo:$i|$quality|$kindStr|$streamUrl",
                                                label = serverName,
                                                hint = "$audioLang · $quality",
                                                audioLanguage = audioLang,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }.onFailure { e ->
                    Log.w(TAG, "Fetching options from worker (type=$tryType) failed: ${e.message}")
                }

                if (streamsFound && serverList.isNotEmpty()) {
                    break
                }
            }

            if (streamsFound && serverList.isNotEmpty()) {
                break
            }
        }
        }

        if (serverList.isEmpty() && isAdult) {
            val directHM = resolveHentaiMamaDirect(title, effectiveRomaji, synonyms, episodeNum ?: 1)
            if (directHM.isNotEmpty()) {
                serverList.addAll(directHM)
                resolvedType = "hentai"
            } else {
                val directHN = resolveHentaiNiDirect(title, effectiveRomaji, synonyms, episodeNum ?: 1)
                if (directHN.isNotEmpty()) {
                    serverList.addAll(directHN)
                    resolvedType = "hentai"
                }
            }
        }

        // Final videm fallback before throwing
        if (serverList.isEmpty() && tmdbId.isNotBlank()) {
            val videmOpts = resolveVidemDirect(
                tmdbId = tmdbId,
                mediaType = mediaType,
                season = season,
                epNum = epNum,
                reqLang = reqLang,
            )
            if (videmOpts.isNotEmpty()) {
                serverList.addAll(videmOpts)
                resolvedType = mediaType.ifBlank { "movie" }
            }
        }

        if (serverList.isEmpty()) {
            throw SourceException(
                kind = SourceErrorKind.NOT_FOUND,
                message = "No streams available from Animarvle Edge Worker",
            )
        }

        val byAudio = mutableMapOf<Audio, List<ServerOption>>()
        val isAnime = resolvedType.equals("anime", ignoreCase = true) || resolvedType.equals("hentai", ignoreCase = true)

        if (isAnime) {
            val isDonghua = com.animarvle.app.AnimarvleApp.isDonghua(title)
            val origLang = if (isDonghua) "chinese" else "japanese"

            val animeEligibleServers = serverList.filter { s ->
                val branded = com.animarvle.app.ui.player.BrandedServer.fromRawServerName(s.label)
                branded.supportsAnime
            }.ifEmpty { serverList }

            val explicitDub = animeEligibleServers.filter { s ->
                val al = s.audioLanguage?.lowercase().orEmpty()
                val h = s.hint?.lowercase().orEmpty()
                val l = s.label.lowercase()
                al.contains("dub") ||
                    (al.isNotBlank() && !al.contains(origLang) && !al.contains("sub") && !al.contains("raw")) ||
                    h.contains("dub") ||
                    l.contains("dub")
            }
            val explicitSub = animeEligibleServers.filter { it !in explicitDub }

            val prioritizeOnyx: (List<ServerOption>) -> List<ServerOption> = { list ->
                list.sortedWith(
                    compareByDescending {
                        it.label.equals("Onyx", ignoreCase = true) ||
                            it.key.contains("onyx", ignoreCase = true)
                    }
                )
            }

            val sortedSub = prioritizeOnyx(explicitSub)
            val sortedDub = prioritizeOnyx(explicitDub)

            if (sortedSub.isNotEmpty()) {
                byAudio[Audio.SUB] = sortedSub
                byAudio[Audio.RAW] = sortedSub
            }
            // CRITICAL: Only populate Audio.DUB if real Dub streams exist so StreamResolver can fallback properly!
            if (sortedDub.isNotEmpty()) {
                byAudio[Audio.DUB] = sortedDub
            }
            if (byAudio.isEmpty()) {
                byAudio[Audio.SUB] = prioritizeOnyx(animeEligibleServers)
            }
        } else {
            byAudio[Audio.RAW] = serverList
            byAudio[Audio.SUB] = serverList
            byAudio[Audio.DUB] = serverList
        }

        EpisodeOptions(byAudio = byAudio)
    }

    // --- Resolve --------------------------------------------------------------------------------

    override suspend fun resolve(episode: SourceEpisode, choice: Choice): ResolvedMedia = withContext(Dispatchers.IO) {
        val parts = choice.serverKey.split("|", limit = 4)
        val quality = parts.getOrNull(1) ?: "1080p"

        // Support both new format (turbo:i|quality|kindStr|streamUrl) and legacy format (turbo:i|quality|streamUrl|kindStr)
        val part2 = parts.getOrNull(2).orEmpty()
        val part3 = parts.getOrNull(3).orEmpty()
        val (kindStr, rawUrl) = if (part3.startsWith("http://", ignoreCase = true) || part3.startsWith("https://", ignoreCase = true)) {
            part2 to part3
        } else {
            part3 to part2
        }
        val streamUrl = normalizeCdnUrl(rawUrl)

        if (streamUrl.isBlank()) {
            throw SourceException(SourceErrorKind.NOT_FOUND, "Invalid stream key: ${choice.serverKey}")
        }

        val isHls = kindStr.equals("hls", ignoreCase = true) || streamUrl.contains(".m3u8") || streamUrl.contains("/proxy/m3u8")
        val streamKind = if (isHls) StreamKind.HLS else StreamKind.PROGRESSIVE

        val cachedSubs = subtitlesCache[streamUrl] ?: emptyList()
        val qMap = qualitiesCache[streamUrl]

        val streams = if (!qMap.isNullOrEmpty()) {
            val list = mutableListOf<Stream>()
            val sortedKeys = qMap.keys.sortedByDescending { it.replace("p", "").toIntOrNull() ?: 0 }
            for (qKey in sortedKeys) {
                val qUrl = qMap[qKey] ?: continue
                val qIsHls = qUrl.contains(".m3u8") || qUrl.contains("/proxy/m3u8")
                val qKind = if (qIsHls) StreamKind.HLS else StreamKind.PROGRESSIVE
                val h = qKey.replace("p", "").toIntOrNull()
                list.add(
                    Stream(
                        url = qUrl,
                        kind = qKind,
                        qualityLabel = qKey,
                        height = h,
                        headers = buildHeadersForUrl(qUrl, streamUrl),
                    ),
                )
            }
            list
        } else {
            val h = quality.replace("p", "").toIntOrNull()
            listOf(
                Stream(
                    url = streamUrl,
                    kind = streamKind,
                    qualityLabel = quality,
                    height = h,
                    headers = buildHeadersForUrl(streamUrl, streamUrl),
                ),
            )
        }

        Log.i(TAG, "Playing Cloudflare stream with ${streams.size} qualities: $streamUrl ($quality, kind=$streamKind, subs=${cachedSubs.size})")

        ResolvedMedia(
            streams = streams,
            subtitles = cachedSubs,
            headers = buildHeadersForUrl(streamUrl, streamUrl),
        )
    }

    private suspend fun resolveHentaiMamaDirect(
        title: String,
        romaji: String?,
        synonyms: String?,
        epNum: Int
    ): List<ServerOption> = withContext(Dispatchers.IO) {
        val queryCandidates = mutableListOf<String>()
        if (title.isNotBlank()) {
            val clean = title.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
            queryCandidates.add(clean)
            val noSpace = clean.replace(" ", "")
            if (noSpace.length > 3) queryCandidates.add(noSpace)
            val parts = title.split(Regex("""[:\-\–\—\~]"""))
            if (parts.isNotEmpty() && parts[0].trim().length > 3) {
                queryCandidates.add(parts[0].trim())
            }
        }
        if (!romaji.isNullOrBlank()) {
            val cleanR = romaji.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
            queryCandidates.add(cleanR)
            val noSpaceR = cleanR.replace(" ", "")
            if (noSpaceR.length > 3) queryCandidates.add(noSpaceR)
            val partsR = romaji.split(Regex("""[:\-\–\—\~]"""))
            if (partsR.isNotEmpty() && partsR[0].trim().length > 3) {
                queryCandidates.add(partsR[0].trim())
            }
        }
        if (!synonyms.isNullOrBlank()) {
            synonyms.split("|").forEach { syn ->
                val cleanS = syn.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
                if (cleanS.length > 3) queryCandidates.add(cleanS)
            }
        }

        val seen = mutableSetOf<String>()
        val foundOptions = mutableListOf<ServerOption>()

        for (cand in queryCandidates.distinct()) {
            if (cand.length < 3) continue
            val searchUrl = "https://hentaimama.io/?s=" + URLEncoder.encode(cand, "UTF-8")
            val req = Request.Builder().url(searchUrl).header("User-Agent", USER_AGENT).build()
            val html = runCatching { http.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull() ?: continue

            val tvLinks = Regex("""https://hentaimama\.io/tvshows/[^"'\s]+""").findAll(html).map { it.value }.distinct().toList()
            var epUrl: String? = null

            if (tvLinks.isNotEmpty()) {
                val showUrl = tvLinks.firstOrNull { l ->
                    val cleanLink = l.replace('-', ' ')
                    queryCandidates.any { c -> com.animarvle.app.data.MetadataRepository.isTitleMatch(c, cleanLink) }
                } ?: (if (tvLinks.size == 1) tvLinks[0] else null)

                if (showUrl != null) {
                    val showReq = Request.Builder().url(showUrl).header("User-Agent", USER_AGENT).build()
                    val showHtml = runCatching { http.newCall(showReq).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull()
                    if (showHtml != null) {
                        val epLinks = Regex("""https://hentaimama\.io/episodes/[^"'\s]+""").findAll(showHtml).map { it.value }.distinct().toList()
                        epUrl = epLinks.firstOrNull { it.endsWith("-episode-$epNum/") || it.contains("episode-$epNum") || it.contains("-$epNum/") }
                    }
                }
            }

            if (epUrl == null) {
                val directEps = Regex("""https://hentaimama\.io/episodes/[^"'\s]+""").findAll(html).map { it.value }.distinct().toList()
                epUrl = directEps.firstOrNull { it.contains("episode-$epNum") || it.contains("-$epNum/") }
            }

            if (epUrl != null && seen.add(epUrl)) {
                val epReq = Request.Builder().url(epUrl).header("User-Agent", USER_AGENT).build()
                val epHtml = runCatching { http.newCall(epReq).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull() ?: continue
                val postId = Regex("""data-post="(\d+)"""").find(epHtml)?.groupValues?.get(1)
                    ?: Regex("""a:\s*['"](\d+)['"]""").find(epHtml)?.groupValues?.get(1)
                    ?: continue

                val formBody = FormBody.Builder()
                    .add("action", "get_player_contents")
                    .add("a", postId)
                    .add("i", "1")
                    .build()

                val ajaxReq = Request.Builder()
                    .url("https://hentaimama.io/wp-admin/admin-ajax.php")
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", epUrl)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .post(formBody)
                    .build()

                val ajaxData = runCatching { http.newCall(ajaxReq).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull() ?: continue
                val iframeHtml = runCatching {
                    val arr = JSONArray(ajaxData)
                    (0 until arr.length()).map { arr.getString(it) }.firstOrNull { it.contains("src=") }
                }.getOrNull()

                val embedUrl = iframeHtml?.let {
                    Regex("""src="([^"]+)"""").find(it)?.groupValues?.get(1)?.replace("&#038;", "&")?.replace("&amp;", "&")
                } ?: continue

                val embedReq = Request.Builder().url(embedUrl).header("User-Agent", USER_AGENT).header("Referer", epUrl).build()
                val embedHtml = runCatching { http.newCall(embedReq).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull() ?: continue
                val streamUrl = Regex(""""file":\s*"([^"]+)"""").find(embedHtml)?.groupValues?.get(1)?.replace("\\/", "/")
                    ?: Regex("""file:\s*["']([^"']+\.(?:mp4|m3u8)[^"']*)["']""").find(embedHtml)?.groupValues?.get(1)?.replace("\\/", "/")

                if (!streamUrl.isNullOrBlank()) {
                    foundOptions.add(
                        ServerOption(
                            key = "turbo:${foundOptions.size}|720p|mp4|$streamUrl",
                            label = "Spiral",
                            hint = "Japanese · 720p",
                            audioLanguage = "Japanese",
                        )
                    )
                    break
                }
            }
        }
        foundOptions
    }

    private suspend fun resolveHentaiNiDirect(
        title: String,
        romaji: String?,
        synonyms: String?,
        epNum: Int,
    ): List<ServerOption> = withContext(Dispatchers.IO) {
        val candidates = buildList {
            if (title.isNotBlank()) add(title.trim())
            if (!romaji.isNullOrBlank()) add(romaji.trim())
            if (!synonyms.isNullOrBlank()) {
                synonyms.split("|").map { it.trim() }.filter { it.length > 3 }.forEach { add(it) }
            }
        }.distinct()

        for (cand in candidates) {
            if (cand.length < 3) continue
            val apiUrl = "https://admin.hentaini.com/api/series?_q=${URLEncoder.encode(cand, "UTF-8")}&populate=*"
            val req = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            val body = runCatching {
                http.newCall(req).execute().use { if (it.isSuccessful) it.body.string() else null }
            }.getOrNull() ?: continue

            val seriesList = runCatching { JSONObject(body).optJSONArray("data") }.getOrNull() ?: continue
            for (i in 0 until seriesList.length()) {
                val s = seriesList.optJSONObject(i) ?: continue
                val seriesTitles = listOf("title", "title_english", "title_romaji", "title_japanese")
                    .mapNotNull { key -> s.optString(key, "").takeIf { it.isNotBlank() && it != "null" } }
                val matched = seriesTitles.any { st ->
                    candidates.any { c -> com.animarvle.app.data.MetadataRepository.isTitleMatch(c, st) }
                }
                if (!matched) continue

                val episodes = s.optJSONArray("episodes") ?: continue
                for (j in 0 until episodes.length()) {
                    val ep = episodes.optJSONObject(j) ?: continue
                    if (ep.optInt("episode_number", -1) != epNum) continue
                    val playersArr = runCatching {
                        val rawPlayers = ep.opt("players")
                        when (rawPlayers) {
                            is JSONArray -> rawPlayers
                            is String -> JSONArray(rawPlayers)
                            else -> null
                        }
                    }.getOrNull() ?: continue

                    for (k in 0 until playersArr.length()) {
                        val p = playersArr.optJSONObject(k) ?: continue
                        val pName = p.optString("name", "")
                        val pUrl = p.optString("url", "")
                        if (pName.equals("HLS", ignoreCase = true) && pUrl.startsWith("http")) {
                            headersCache[pUrl] = mapOf(
                                "Referer" to "https://hentaini.com/",
                                "Origin" to "https://hentaini.com",
                                "User-Agent" to USER_AGENT,
                                "Accept" to "*/*",
                            )
                            Log.i(TAG, "Resolved episode $epNum directly from HentaiNi for '$title'")
                            return@withContext listOf(
                                ServerOption(
                                    key = "turbo:0|1080p|hls|$pUrl",
                                    label = "Spiral",
                                    hint = "Japanese · 1080p",
                                    audioLanguage = "Japanese",
                                )
                            )
                        }
                    }
                }
            }
        }
        emptyList()
    }

    private fun fetchHentaiMamaEpisodes(
        title: String?,
        romaji: String?,
        synonyms: String?
    ): Map<Int, Pair<String, String?>>? {
        val queryCandidates = mutableListOf<String>()
        if (!title.isNullOrBlank()) {
            val cleanT = title.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
            queryCandidates.add(cleanT)
            val noSpaceT = cleanT.replace(" ", "")
            if (noSpaceT.length > 3) queryCandidates.add(noSpaceT)
            val words = cleanT.split(Regex("""\s+"""))
            if (words.size > 2) queryCandidates.add(words.take(3).joinToString(" "))
        }
        if (!romaji.isNullOrBlank()) {
            val cleanR = romaji.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
            queryCandidates.add(cleanR)
            val noSpaceR = cleanR.replace(" ", "")
            if (noSpaceR.length > 3) queryCandidates.add(noSpaceR)
            val partsR = romaji.split(Regex("""[:\-\–\—\~]"""))
            if (partsR.isNotEmpty() && partsR[0].trim().length > 3) {
                queryCandidates.add(partsR[0].trim())
            }
        }
        if (!synonyms.isNullOrBlank()) {
            synonyms.split("|").forEach { syn ->
                val cleanS = syn.replace(Regex("""[^\w\s]"""), " ").replace(Regex("""\s+"""), " ").trim()
                if (cleanS.length > 3) queryCandidates.add(cleanS)
            }
        }

        for (cand in queryCandidates.distinct()) {
            if (cand.length < 3) continue
            val searchUrl = "https://hentaimama.io/?s=" + URLEncoder.encode(cand, "UTF-8")
            val req = Request.Builder().url(searchUrl).header("User-Agent", USER_AGENT).build()
            val html = runCatching { http.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull() ?: continue

            val tvLinks = Regex("""https://hentaimama\.io/tvshows/[^"'\s]+""").findAll(html).map { it.value }.distinct().toList()
            if (tvLinks.isNotEmpty()) {
                val showUrl = tvLinks.firstOrNull { l ->
                    val cleanLink = l.replace('-', ' ')
                    queryCandidates.any { c -> com.animarvle.app.data.MetadataRepository.isTitleMatch(c, cleanLink) }
                } ?: (if (tvLinks.size == 1) tvLinks[0] else null)

                if (showUrl != null) {
                    val showReq = Request.Builder().url(showUrl).header("User-Agent", USER_AGENT).build()
                    val showHtml = runCatching { http.newCall(showReq).execute().use { if (it.isSuccessful) it.body?.string() else null } }.getOrNull()
                    if (showHtml != null) {
                        val m = mutableMapOf<Int, Pair<String, String?>>()
                        val itemRegex = Regex("""<a class="dt-se-item"[^>]*href="([^"]+)"[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
                        for (match in itemRegex.findAll(showHtml)) {
                            val epUrl = match.groupValues[1]
                            val inner = match.groupValues[2]
                            val numMatch = Regex("""episode-(\d+)""", RegexOption.IGNORE_CASE).find(epUrl)
                                ?: Regex("""dt-se-num">[^<]*?(\d+)""", RegexOption.IGNORE_CASE).find(inner)
                            val titleMatch = Regex("""dt-se-title">([^<]+)""", RegexOption.IGNORE_CASE).find(inner)
                            val imgMatch = Regex("""<img[^>]+(?:src|data-src)="([^"]+)"""", RegexOption.IGNORE_CASE).find(inner)

                            val epNum = numMatch?.groupValues?.get(1)?.toIntOrNull() ?: continue
                            val epTitle = titleMatch?.groupValues?.get(1)?.trim() ?: "Episode $epNum"
                            val imgUrl = imgMatch?.groupValues?.get(1)
                            m[epNum] = epTitle to imgUrl
                        }
                        if (m.isNotEmpty()) {
                            Log.i(TAG, "Resolved ${m.size} episodes with thumbnails directly from HentaiMama for '$title'")
                            return m
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * Resolves a videm.buzz stream by:
     * 1. Fetching the embed page (browser headers required) to extract the signed Q token
     * 2. Calling api.php?a=sources with the Q parameters to get the server list
     * 3. Calling api.php?a=play with the Kx signature to get an encrypted stream URL
     * 4. Decrypting the response with lkDec/lkOpen to get the real stream URL
     *
     * All requests must come from the same IP (tokens are IP-bound).
     */
    private suspend fun resolveVidemDirect(
        tmdbId: String,
        mediaType: String,
        season: String,
        epNum: String,
        reqLang: String,
    ): List<ServerOption> = withContext(Dispatchers.IO) {
        if (tmdbId.isBlank()) return@withContext emptyList()

        val type = if (mediaType.equals("tv", ignoreCase = true)) "tv" else "movie"
        val embedPath = if (type == "tv") {
            "/embed/tv/$tmdbId/$season/$epNum"
        } else {
            "/embed/movie/$tmdbId"
        }

        // Try both domains; videm.cc 302-redirects to videm.buzz
        val embedUrls = listOf("https://videm.cc$embedPath", "https://videm.buzz$embedPath")

        for (embedUrl in embedUrls) {
            val page = fetchVidemPage(embedUrl) ?: continue
            val q = parseVidemQ(page) ?: continue

            // Build qs for the sources endpoint
            val qs = "type=${q.type}&id=${URLEncoder.encode(q.id, "UTF-8")}" +
                "&s=${q.s}&e=${q.e}&t=${URLEncoder.encode(q.t, "UTF-8")}"

            val sourcesUrl = "https://videm.buzz/api.php?a=sources&$qs"
            val sourcesReq = Request.Builder()
                .url(sourcesUrl)
                .header("User-Agent", USER_AGENT)
                .header("Referer", embedUrl)
                .header("Origin", "https://videm.buzz")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            val sourcesBody = runCatching {
                http.newCall(sourcesReq).execute().use { if (it.isSuccessful) it.body?.string() else null }
            }.getOrNull() ?: continue

            val servers = runCatching { JSONObject(sourcesBody).optJSONArray("servers") }.getOrNull() ?: continue
            if (servers.length() == 0) continue

            val playCounter = AtomicInteger(0)

            // Mint play URLs in small batches to avoid tripping the API's rate limit
            val results = mutableListOf<ServerOption>()
            for (batch in (0 until servers.length()).chunked(4)) {
                val batchResults = batch.map { idx ->
                    async {
                        val srv = servers.optJSONObject(idx) ?: return@async null
                        val ref = srv.optString("ref", "")
                        if (ref.isBlank()) return@async null

                        val srvName = srv.optString("name", srv.optString("server", "Server"))
                        val srvLang = srv.optString("lang", "").ifBlank { srv.optString("dl", "") }
                        // Quality is embedded in the name, e.g. "Server XPT1 · 1080p" or "Server VNZ-English · MP4"
                        val srvQuality = Regex("""(\d{3,4}p)""", RegexOption.IGNORE_CASE)
                            .find(srvName)?.groupValues?.get(1)?.uppercase()
                            ?: if (srvName.contains("MP4", ignoreCase = true)) "MP4" else "HD"

                        val stream = mintVidemPlay(ref, q, embedUrl, playCounter) ?: return@async null
                        val (streamUrl, streamKind) = stream

                        val (explicitLang, langCode) = parseVidemServerLanguage(srvName, srvLang)
                        val audioLanguage = when {
                            explicitLang -> langCode
                            langCode.isNotBlank() -> langCode
                            else -> "English"
                        }

                        ServerOption(
                            key = "videm:$idx|$srvQuality|$streamKind|$streamUrl",
                            label = srvName,
                            hint = listOf(srvQuality, audioLanguage).filter { it.isNotBlank() }.joinToString(" · "),
                            audioLanguage = audioLanguage,
                        )
                    }
                }.awaitAll()
                results.addAll(batchResults.filterNotNull())
            }

            if (results.isNotEmpty()) {
                // Filter out placeholder/dead URLs
                val valid = results.filter { !isInvalidPlaceholderStreamUrl(it.key.substringAfterLast("|")) }
                if (valid.isNotEmpty()) return@withContext valid
            }
        }
        emptyList()
    }

    /** Fetches the videm embed page with full browser headers (required for 200). */
    private fun fetchVidemPage(url: String): String? {
        // videm returns 403 on /embed/ without a Referer; the embed URL itself is accepted
        // and survives the videm.cc -> videm.buzz redirect.
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", url)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Sec-Fetch-Site", "none")
            .header("Sec-Fetch-Mode", "navigate")
            .header("Sec-Fetch-Dest", "document")
            .header("Sec-Fetch-User", "?1")
            .header("Upgrade-Insecure-Requests", "1")
            .build()
        return runCatching {
            http.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null }
        }.getOrNull()
    }

    /** Parsed Q object from the videm embed page. */
    private data class VidemQ(
        val type: String,
        val id: String,
        val s: String,
        val e: String,
        val t: String,
        val kz: String,
        val kn: String,
    )

    /** Extracts the Q object (type/id/s/e/t) and standalone Kn/Kz from the embed page HTML. */
    private fun parseVidemQ(html: String): VidemQ? {
        // Q = {"type":"movie","id":"tt1375666","s":0,"e":0,"t":"...","ap":false,"ssr":{...}}
        val qRegex = Regex(
            """var\s+Q\s*=\s*\{"type"\s*:\s*"([^"]+)","id"\s*:\s*"([^"]+)","s"\s*:\s*(\d+),"e"\s*:\s*(\d+),"t"\s*:\s*"([^"]+)"""",
        )
        val qMatch = qRegex.find(html) ?: return null

        // Kn="...",Kz="...",Ki=0; — standalone vars after the Kx function
        val knKzRegex = Regex("""Kn\s*=\s*"([^"]+)"\s*,\s*Kz\s*=\s*"([^"]+)"""")
        val knKzMatch = knKzRegex.find(html) ?: return null

        return VidemQ(
            type = qMatch.groupValues[1],
            id = qMatch.groupValues[2],
            s = qMatch.groupValues[3],
            e = qMatch.groupValues[4],
            t = qMatch.groupValues[5],
            kz = knKzMatch.groupValues[2],
            kn = knKzMatch.groupValues[1],
        )
    }

    /**
     * Calls api.php?a=play with the Kx signature and decrypts the response.
     * Returns the decrypted stream URL and kind (mp4/hls), or null on failure.
     */
    private fun mintVidemPlay(
        ref: String,
        q: VidemQ,
        embedUrl: String,
        counter: AtomicInteger,
    ): Pair<String, String>? {
        val i = counter.incrementAndGet().toString(36)
        val tail16 = ref.takeLast(16)
        val sigInput = "${q.kn}|$i|$tail16"
        val sig = videmKx(sigInput)
        val qParam = "$i.${videmBase36(sig)}"
        val zParam = q.kz

        val playUrl = "https://videm.buzz/api.php?a=play" +
            "&v=${URLEncoder.encode(ref, "UTF-8")}" +
            "&t=${URLEncoder.encode(q.t, "UTF-8")}" +
            "&z=${URLEncoder.encode(zParam, "UTF-8")}" +
            "&q=${URLEncoder.encode(qParam, "UTF-8")}"

        // The endpoint occasionally drops the first connection — retry once.
        repeat(2) { attempt ->
            if (attempt > 0) Thread.sleep(500)
            val req = Request.Builder()
                .url(playUrl)
                .header("User-Agent", USER_AGENT)
                .header("Referer", embedUrl)
                .header("Origin", "https://videm.buzz")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json, text/plain, */*")
                .build()

            val body = runCatching {
                http.newCall(req).execute().use { if (it.isSuccessful) it.body?.string() else null }
            }.getOrNull() ?: return@repeat

            // Response is {"d":"<encrypted>"} — decrypt with lkDec + lkOpen
            val d = runCatching { JSONObject(body).optString("d", "") }.getOrNull()
            if (d.isNullOrBlank()) return@repeat

            val decrypted = videmLkOpen(d, q.kn, i) ?: return@repeat
            // decrypted is JSON: {"url":"...","type":"mp4"|"hls"}
            val json = runCatching { JSONObject(decrypted) }.getOrNull() ?: return@repeat
            val rawUrl = json.optString("url", "")
            if (rawUrl.isBlank()) return@repeat
            val kind = if (json.optString("type", "").equals("hls", ignoreCase = true) ||
                rawUrl.contains(".m3u8")
            ) "hls" else "mp4"
            // Relative URLs like /_stream?id=... resolve against the API origin
            val absUrl = when {
                rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
                rawUrl.startsWith("/") -> "https://videm.buzz$rawUrl"
                else -> return@repeat
            }
            return absUrl to kind
        }
        return null
    }

    /**
     * Kx hash function ported from the videm embed page JS.
     * Returns a UInt32 hash of the input string.
     */
    private fun videmKx(s: String): Long {
        var h = 3612363024L
        for (ch in s) {
            h = h xor ch.code.toLong()
            val u = h and 0xFFFFFFFFL
            h = h xor (u ushr 13)
            val u2 = h and 0xFFFFFFFFL
            h = ((u2 shl 25) or (u2 ushr 7)) and 0xFFFFFFFFL
            val u3 = h and 0xFFFFFFFFL
            h = h xor (u3 ushr 20)
            h = (h * 1297990259L) and 0xFFFFFFFFL
            h = (h + 3210043250L) and 0xFFFFFFFFL
            h = (h + 3570306551L) and 0xFFFFFFFFL
            val k = 3692033725L
            h = (h * k) and 0xFFFFFFFFL
        }
        return h and 0xFFFFFFFFL
    }

    /** Converts a UInt32 to base36 string (lowercase). */
    private fun videmBase36(n: Long): String {
        val digits = "0123456789abcdefghijklmnopqrstuvwxyz"
        var v = n
        if (v == 0L) return "0"
        val sb = StringBuilder()
        while (v > 0) {
            sb.insert(0, digits[(v % 36).toInt()])
            v /= 36
        }
        return sb.toString()
    }

    /**
     * lkDec: custom base64 decode (standard alphabet, no padding).
     * Returns raw bytes.
     */
    private fun videmLkDec(s: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val out = java.io.ByteArrayOutputStream()
        var w = 0
        var n = 0
        for (ch in s) {
            val c = alphabet.indexOf(ch)
            if (c < 0) continue
            w = ((w shl 6) or c) and 0xFFFF
            n += 6
            if (n > 7) {
                n -= 8
                out.write((w ushr n) and 0xFF)
            }
        }
        return out.toByteArray()
    }

    /**
     * lkOpen: XOR-decrypts the lkDec output using a PRNG seeded from Kx(kn|i|x).
     * Returns the decrypted string, or null on failure.
     */
    private fun videmLkOpen(encrypted: String, kn: String, i: String): String? {
        val bytes = videmLkDec(encrypted)
        if (bytes.isEmpty()) return null
        var s = videmKx("$kn|$i|x")
        if (s == 0L) s = 1L
        val sb = StringBuilder(bytes.size)
        for (b in bytes) {
            // xorshift32 step
            var si = s
            si = si xor ((si shl 13) and 0xFFFFFFFFL)
            si = si xor (si ushr 17)
            si = si xor ((si shl 5) and 0xFFFFFFFFL)
            s = si and 0xFFFFFFFFL
            sb.append((b.toInt() xor (si and 0xFF).toInt()).toChar())
        }
        return sb.toString()
    }

    /**
     * Parses the language from a videm server name like "Server VRH1-Hindi" or "Server VNZ-English".
     * Returns (explicitLangFound, languageCode).
     */
    companion object {
        private const val TAG = "AnimarvleStreamSource"
        const val DEFAULT_WORKER_URL = "https://animarvle-edge.grandfootball21.workers.dev"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        private const val MAX_CACHE_ENTRIES = 100

        /**
         * Parses the language from a videm server name like "Server VRH1-Hindi" or "Server VNZ-English".
         * Returns (explicitLangFound, languageCode).
         */
        fun parseVidemServerLanguage(serverName: String, fallbackLang: String): Pair<Boolean, String> {
            // Language after a dash: "Server VRH1-Hindi" -> "Hindi", "Server SWM1-English 2" -> "English"
            val dashMatch = Regex("""[-–—]\s*([A-Za-z]{3,})""").find(serverName)
            if (dashMatch != null) {
                val lang = dashMatch.groupValues[1].trim()
                if (lang.isNotBlank() && !lang.equals("Server", ignoreCase = true)) {
                    return true to lang
                }
            }
            // Language in parentheses: "Server XPT1 (English)" -> "English"
            val parenMatch = Regex("""\(([A-Za-z]{3,})\)""").find(serverName)
            if (parenMatch != null) {
                return true to parenMatch.groupValues[1].trim()
            }
            // Fallback: map common language codes to display names
            val normalized = fallbackLang.trim()
            if (normalized.isBlank()) return false to "English"
            val mapped = when (normalized.lowercase()) {
                "ja", "jp" -> "Japanese"
                "en" -> "English"
                "hi" -> "Hindi"
                "es" -> "Spanish"
                "fr" -> "French"
                "ru" -> "Russian"
                "uk" -> "Ukrainian"
                "ta" -> "Tamil"
                "te" -> "Telugu"
                "ml" -> "Malayalam"
                "kn" -> "Kannada"
                "bn" -> "Bengali"
                "mr" -> "Marathi"
                "ar" -> "Arabic"
                "ko" -> "Korean"
                "zh" -> "Chinese"
                "pt" -> "Portuguese"
                "de" -> "German"
                "it" -> "Italian"
                "tr" -> "Turkish"
                "pl" -> "Polish"
                "nl" -> "Dutch"
                "fil", "tl" -> "Filipino"
                "id" -> "Indonesian"
                "vi" -> "Vietnamese"
                "th" -> "Thai"
                else -> normalized
            }
            return false to mapped
        }

        /**
         * Detects placeholder / dead stream URLs that some resolvers emit.
         * These are HTML error pages or dead-site links, not real streams.
         * Real CDNs (hakunaymatata, worker /proxy/m3u8, videm /_stream) must pass through.
         */
        fun isInvalidPlaceholderStreamUrl(url: String): Boolean {
            if (url.isBlank()) return true
            val lower = url.lowercase()
            // Anything that isn't http(s) is invalid
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return true
            // fzmovies is dead; its links are HTML pages, not video
            if (lower.contains("fzmovies")) return true
            // ailok.pe/info/ is a dead shortener that returns HTML
            if (lower.contains("ailok.pe/info/")) return true
            return false
        }

        /**
         * Normalizes any bcdn4 or numbered subdomains of hakunaymatata to the operational bcdn.hakunaymatata.com
         * which avoids HTTP 403 Forbidden on expired/stale CDN nodes.
         */
        fun normalizeCdnUrl(url: String): String {
            if (url.isBlank()) return url
            return url.replace(Regex("""bcdn\d*\.hakunaymatata\.com""", RegexOption.IGNORE_CASE), "bcdn.hakunaymatata.com")
        }

        private fun <K, V> createBoundedCache(): MutableMap<K, V> =
            Collections.synchronizedMap(
                object : LinkedHashMap<K, V>(MAX_CACHE_ENTRIES, 0.75f, true) {
                    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
                        size > MAX_CACHE_ENTRIES
                }
            )

        val subtitlesCache: MutableMap<String, List<SubtitleTrack>> = createBoundedCache()
        val qualitiesCache: MutableMap<String, Map<String, String>> = createBoundedCache()
        val headersCache: MutableMap<String, Map<String, String>> = createBoundedCache()
        val sizesCache: MutableMap<String, Long> = createBoundedCache()

        /**
         * Builds the exact required CDN headers for both ExoPlayer playback,
         * ChooseQualityBottomSheet size probing, and Media3 background downloading.
         */
        fun buildHeadersForUrl(url: String, primaryStreamUrl: String? = null): Map<String, String> {
            val workerHeaders = headersCache[url] ?: primaryStreamUrl?.let { headersCache[it] }
            val isFilmboomCdn = url.contains("filmboom", ignoreCase = true) || url.contains("bcdnxw.", ignoreCase = true)
            val isBcdnCluster = url.contains("bcdn.", ignoreCase = true) ||
                    url.contains("acdn.", ignoreCase = true) ||
                    url.contains("vcdn.", ignoreCase = true) ||
                    url.contains("fcdn.", ignoreCase = true) ||
                    url.contains("watch32.", ignoreCase = true) ||
                    (url.contains("hakunaymatata.com", ignoreCase = true) && !isFilmboomCdn)

            val baseHeaders = when {
                isFilmboomCdn -> mapOf(
                    "Referer" to "https://filmboom.top/",
                    "Origin" to "https://filmboom.top",
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                isBcdnCluster -> mapOf(
                    "User-Agent" to "okhttp/4.12.0",
                    "Accept" to "*/*",
                )
                url.contains("googleusercontent.com") || url.contains("video-downloads") -> mapOf(
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                url.contains("pelisplushd") || url.contains("embed69") -> mapOf(
                    "Referer" to "https://pelisplushd.bz/",
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                url.contains("/proxy/") -> mapOf(
                    "Accept" to "*/*",
                )
                url.contains("yesterdaymail") || url.contains("hentaini") -> mapOf(
                    "Referer" to "https://hentaini.com/",
                    "Origin" to "https://hentaini.com",
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                url.contains("gdvid.info") || url.contains("hentaimama") -> mapOf(
                    "Referer" to "https://hentaimama.io/",
                    "Origin" to "https://hentaimama.io",
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                url.contains("vidlink") -> mapOf(
                    "Origin" to "https://vidlink.pro",
                    "Referer" to "https://vidlink.pro/",
                    "Accept" to "*/*",
                )
                url.contains("videm.") -> mapOf(
                    "Referer" to "https://videm.buzz/",
                    "Origin" to "https://videm.buzz",
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
                else -> mapOf(
                    "User-Agent" to USER_AGENT,
                    "Accept" to "*/*",
                )
            }

            return if (workerHeaders.isNullOrEmpty()) {
                baseHeaders
            } else {
                buildMap {
                    putAll(baseHeaders)
                    putAll(workerHeaders)
                    if (isBcdnCluster) {
                        // Crucial: bcdn.hakunaymatata.com strictly returns HTTP 429 when given
                        // any Referer or non-okhttp User-Agent! Must purge them completely.
                        remove("Referer")
                        remove("referer")
                        remove("Origin")
                        remove("origin")
                        put("User-Agent", "okhttp/4.12.0")
                    } else if (isFilmboomCdn && !containsKey("Referer") && !containsKey("referer")) {
                        put("Referer", "https://filmboom.top/")
                        put("Origin", "https://filmboom.top")
                    }
                }
            }
        }

        internal fun buildWorkerStreamAttemptUrls(
            baseUrl: String,
            title: String,
            romaji: String,
            synonyms: String,
            tmdbId: String,
            year: String,
            reqLang: String,
            tryType: String,
            season: String,
            episode: String,
            isAdult: Boolean,
        ): List<String> = buildList {
            fun buildUrl(includeIdAndYear: Boolean, includeLang: Boolean): String = buildString {
                append("$baseUrl/api/stream?")
                if (isAdult) append("adult=1&")
                if (includeIdAndYear && !isAdult && tmdbId.isNotBlank()) {
                    append("tmdb=").append(URLEncoder.encode(tmdbId, "UTF-8")).append("&")
                }
                append("title=").append(URLEncoder.encode(title, "UTF-8"))
                if (romaji.isNotBlank()) append("&romaji=").append(URLEncoder.encode(romaji, "UTF-8"))
                if (synonyms.isNotBlank()) append("&synonyms=").append(URLEncoder.encode(synonyms, "UTF-8"))
                if (includeIdAndYear && !isAdult && year.isNotBlank()) {
                    append("&year=").append(URLEncoder.encode(year, "UTF-8"))
                }
                if (includeLang && reqLang.isNotBlank()) {
                    append("&lang=").append(URLEncoder.encode(reqLang, "UTF-8"))
                }
                append("&type=").append(tryType)
                append("&season=").append(season)
                append("&episode=").append(episode)
                append("&v=2")
            }

            // 1. Specific query (with tmdbId, year, romaji, synonyms, and optional lang)
            add(buildUrl(includeIdAndYear = true, includeLang = true))
            // 2. Broad fallback query if specific query had tmdbId or year (retains romaji and synonyms!)
            if (!isAdult && (tmdbId.isNotBlank() || year.isNotBlank())) {
                add(buildUrl(includeIdAndYear = false, includeLang = true))
            }
            // 3. Language-unfiltered query when requested audio (e.g. DUB) returned 0 streams so
            // EpisodeOptions can surface available SUB streams instead of hiding the episode.
            if (reqLang.isNotBlank()) {
                add(buildUrl(includeIdAndYear = !isAdult, includeLang = false))
            }
        }.distinct()

        internal fun parseWorkerSubtitleTrack(sub: JSONObject): SubtitleTrack? = buildWorkerSubtitleTrack(
            url = sub.optString("url").orEmpty(),
            label = sub.optString("label").orEmpty(),
            title = sub.optString("title").orEmpty(),
            language = sub.optString("language", "en").orEmpty(),
            kind = sub.optString("kind").orEmpty(),
            type = sub.optString("type").orEmpty(),
            format = sub.optString("format").orEmpty(),
        )

        internal fun buildWorkerSubtitleTrack(
            url: String,
            label: String = "",
            title: String = "",
            language: String = "en",
            kind: String = "",
            type: String = "",
            format: String = "",
        ): SubtitleTrack? {
            val subUrl = url.trim()
            if (subUrl.isBlank()) return null

            val rawTitle = label.trim().ifBlank { title.trim() }
            val rawKind = kind.trim().lowercase()
            val urlLower = subUrl.lowercase()

            // Filter seekbar thumbnail preview VTT tracks so ExoPlayer never selects them as dialogue subtitles.
            if (rawKind == "thumbnails" ||
                rawTitle.equals("thumbnails", ignoreCase = true) ||
                rawTitle.equals("thumbnail", ignoreCase = true) ||
                urlLower.contains("thumbnails.vtt") ||
                urlLower.contains("/preview/")
            ) {
                return null
            }

            val rawLang = language.trim()
            val detectedLang = com.animarvle.app.ui.player.SpokenLanguage.fromRawTag(rawLang)
                ?: com.animarvle.app.ui.player.SpokenLanguage.fromRawTag(rawTitle)
            val langCode = detectedLang?.code ?: rawLang.ifBlank { "en" }.lowercase()
            val display = detectedLang?.displayName
            val resolvedLabel = rawTitle.ifBlank { display ?: "English" }
            val formatHint = type.trim().ifBlank { format.trim() }
            val resolvedFormat = com.animarvle.app.data.subtitles.CineSrcSubtitlesService.parseSubFormat(formatHint, subUrl)
            val isHi = resolvedLabel.contains("SDH", ignoreCase = true) ||
                resolvedLabel.contains("HIDI", ignoreCase = true) ||
                resolvedLabel.contains("[CC]", ignoreCase = true)

            return SubtitleTrack(
                url = subUrl,
                language = langCode,
                label = resolvedLabel,
                format = resolvedFormat,
                display = display,
                isHearingImpaired = isHi,
            )
        }
    }
}
