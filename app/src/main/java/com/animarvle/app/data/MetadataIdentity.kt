package com.animarvle.app.data

import java.net.URI
import java.util.Locale

/**
 * Canonical metadata provider identity and content kind helpers.
 *
 * Keeps metadata provider ([PROVIDER_ANILIST] vs [PROVIDER_TMDB]) and TMDB kind
 * ([TYPE_MOVIE] vs [TYPE_TV]) independent from content classification ([TYPE_ANIME] / adult).
 */
object MetadataIdentity {
    const val PROVIDER_ANILIST = "ANILIST"
    const val PROVIDER_TMDB = "TMDB"

    const val TYPE_ANIME = "ANIME"
    const val TYPE_MOVIE = "MOVIE"
    const val TYPE_TV = "TV"

    private val ANILIST_ONLY_FORMATS = setOf(
        "TV_SHORT",
        "OVA",
        "ONA",
        "SPECIAL",
        "MUSIC",
        "MANGA",
        "NOVEL",
        "ONE_SHOT",
    )

    fun normalizeProvider(raw: String?): String? {
        return when (raw?.trim()?.uppercase(Locale.ROOT)) {
            PROVIDER_ANILIST -> PROVIDER_ANILIST
            PROVIDER_TMDB -> PROVIDER_TMDB
            else -> null
        }
    }

    fun providerFromIsTmdb(isTmdb: Boolean): String = if (isTmdb) PROVIDER_TMDB else PROVIDER_ANILIST

    fun normalizeKind(raw: String?): String? {
        return when (raw?.trim()?.uppercase(Locale.ROOT)) {
            "MOVIE", "FILM" -> TYPE_MOVIE
            "TV", "SERIES" -> TYPE_TV
            else -> null
        }
    }

    fun inferProviderFromPosterUrl(posterUrl: String?): String? {
        val raw = posterUrl?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val host = runCatching { URI(raw).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        if (host.isEmpty()) return null
        return when {
            host == "anilist.co" || host.endsWith(".anilist.co") -> PROVIDER_ANILIST
            host == "tmdb.org" || host.endsWith(".tmdb.org") ||
                host == "themoviedb.org" || host.endsWith(".themoviedb.org") -> PROVIDER_TMDB
            else -> null
        }
    }

    fun inferProviderFromFormat(format: String?): String? {
        val norm = format?.trim()?.uppercase(Locale.ROOT) ?: return null
        return if (norm in ANILIST_ONLY_FORMATS) PROVIDER_ANILIST else null
    }

    /**
     * Infers the metadata provider only from indisputable evidence:
     * 1. Explicit stored provider
     * 2. Poster CDN host (anilist.co vs image.tmdb.org / themoviedb.org)
     * 3. Provider-specific format enum values (e.g. OVA, ONA, TV_SHORT, SPECIAL, MUSIC)
     *
     * Generic formats ("TV", "MOVIE", "SERIES"), browsing mode, and numeric IDs are
     * intentionally excluded because they collide across providers.
     */
    fun inferProvider(
        explicitProvider: String?,
        posterUrl: String?,
        format: String?,
    ): String? {
        return normalizeProvider(explicitProvider)
            ?: inferProviderFromPosterUrl(posterUrl)
            ?: inferProviderFromFormat(format)
    }

    fun inferKind(mediaType: String?, format: String?): String? {
        return normalizeKind(mediaType) ?: normalizeKind(format)
    }

    fun saveMediaTypeFor(isTmdb: Boolean, format: String?): String {
        val isMovie = format?.contains("MOVIE", ignoreCase = true) == true ||
            format?.contains("FILM", ignoreCase = true) == true
        return if (isTmdb) {
            if (isMovie) TYPE_MOVIE else TYPE_TV
        } else {
            if (isMovie) TYPE_MOVIE else TYPE_ANIME
        }
    }

    fun navigationMediaTypeFor(
        isTmdb: Boolean,
        format: String?,
        fallbackMediaType: String? = null,
    ): String {
        val kind = inferKind(format, fallbackMediaType)
        return if (isTmdb) {
            kind ?: TYPE_TV
        } else {
            if (kind == TYPE_MOVIE) TYPE_MOVIE else TYPE_ANIME
        }
    }

    fun matchesEntry(
        existingMediaId: Long,
        existingProvider: String?,
        existingPosterUrl: String?,
        existingFormat: String?,
        existingMediaType: String?,
        targetMediaId: Long,
        targetProvider: String?,
        targetMediaType: String?,
    ): Boolean {
        if (existingMediaId != targetMediaId) return false
        val resolvedTargetProvider = normalizeProvider(targetProvider)
        val resolvedExistingProvider = inferProvider(existingProvider, existingPosterUrl, existingFormat)

        if (resolvedTargetProvider != null) {
            if (resolvedExistingProvider != resolvedTargetProvider) return false
            if (resolvedTargetProvider == PROVIDER_TMDB) {
                val existingKind = inferKind(existingMediaType, existingFormat)
                val targetKind = inferKind(targetMediaType, null)
                if (existingKind != null && targetKind != null && existingKind != targetKind) {
                    return false
                }
            }
            return true
        }

        // Legacy / provider-unspecified caller (e.g. existing tests or removing an untagged legacy item):
        // never match an item whose explicit provider is already isolated unless caller has no mediaType conflict
        return targetMediaType == null ||
            existingMediaType == null ||
            existingMediaType.equals(targetMediaType, ignoreCase = true)
    }
}
