package com.animarvle.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataIdentityTest {

    @Test
    fun `inferProvider uses indisputable evidence and leaves generic formats unresolved`() {
        // Explicit provider takes precedence
        assertEquals(
            MetadataIdentity.PROVIDER_TMDB,
            MetadataIdentity.inferProvider("TMDB", "https://s4.anilist.co/cover.jpg", "OVA"),
        )
        assertEquals(
            MetadataIdentity.PROVIDER_ANILIST,
            MetadataIdentity.inferProvider("anilist", "https://image.tmdb.org/t/p/w500/abc.jpg", "MOVIE"),
        )

        // Poster host disambiguates legacy entries without metadataProvider
        assertEquals(
            MetadataIdentity.PROVIDER_ANILIST,
            MetadataIdentity.inferProvider(null, "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx132052.jpg", "TV"),
        )
        assertEquals(
            MetadataIdentity.PROVIDER_TMDB,
            MetadataIdentity.inferProvider(null, "https://image.tmdb.org/t/p/w500/poster.jpg", "TV"),
        )

        // AniList-exclusive formats supply evidence
        assertEquals(MetadataIdentity.PROVIDER_ANILIST, MetadataIdentity.inferProvider(null, null, "TV_SHORT"))
        assertEquals(MetadataIdentity.PROVIDER_ANILIST, MetadataIdentity.inferProvider(null, null, "OVA"))
        assertEquals(MetadataIdentity.PROVIDER_ANILIST, MetadataIdentity.inferProvider(null, null, "ONA"))
        assertEquals(MetadataIdentity.PROVIDER_ANILIST, MetadataIdentity.inferProvider(null, null, "SPECIAL"))

        // Generic formats or missing posters remain unresolved (null)
        assertNull(MetadataIdentity.inferProvider(null, null, "TV"))
        assertNull(MetadataIdentity.inferProvider(null, null, "MOVIE"))
        assertNull(MetadataIdentity.inferProvider(null, null, "SERIES"))
        assertNull(MetadataIdentity.inferProvider(null, null, "ANIME"))
        assertNull(MetadataIdentity.inferProvider(null, "https://example.com/poster.jpg?ref=anilist.co", "TV"))
    }

    @Test
    fun `saveMediaTypeFor preserves TMDB kind independently from anime classification`() {
        assertEquals("TV", MetadataIdentity.saveMediaTypeFor(isTmdb = true, format = "TV"))
        assertEquals("MOVIE", MetadataIdentity.saveMediaTypeFor(isTmdb = true, format = "MOVIE"))
        assertEquals("ANIME", MetadataIdentity.saveMediaTypeFor(isTmdb = false, format = "TV"))
        assertEquals("MOVIE", MetadataIdentity.saveMediaTypeFor(isTmdb = false, format = "MOVIE"))
    }

    @Test
    fun `matchesEntry isolates providers and TMDB movie vs tv kinds while handling legacy TMDB items`() {
        // Different providers with same numeric ID never collide
        assertFalse(
            MetadataIdentity.matchesEntry(
                existingMediaId = 105248L,
                existingProvider = "ANILIST",
                existingPosterUrl = "https://s4.anilist.co/a.jpg",
                existingFormat = "TV",
                existingMediaType = "ANIME",
                targetMediaId = 105248L,
                targetProvider = "TMDB",
                targetMediaType = "TV",
            ),
        )

        // Same TMDB ID, different kinds (MOVIE vs TV) do not collide
        assertFalse(
            MetadataIdentity.matchesEntry(
                existingMediaId = 550L,
                existingProvider = "TMDB",
                existingPosterUrl = "https://image.tmdb.org/t/p/w500/m.jpg",
                existingFormat = "MOVIE",
                existingMediaType = "MOVIE",
                targetMediaId = 550L,
                targetProvider = "TMDB",
                targetMediaType = "TV",
            ),
        )

        // Legacy TMDB item saved by old DetailsFragment as "ANIME" + "TV" format + tmdb poster matches TMDB TV
        assertTrue(
            MetadataIdentity.matchesEntry(
                existingMediaId = 241002L,
                existingProvider = null,
                existingPosterUrl = "https://image.tmdb.org/t/p/w500/legacy.jpg",
                existingFormat = "TV",
                existingMediaType = "ANIME",
                targetMediaId = 241002L,
                targetProvider = "TMDB",
                targetMediaType = "TV",
            ),
        )
    }
}
