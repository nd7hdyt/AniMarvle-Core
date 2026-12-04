package com.animarvle.app.data.source.builtin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimarvleStreamSourceTest {

    @Test
    fun adultAnimeIncludesLanguageUnfilteredFallbackPreservingAdultFlag() {
        val attempts = AnimarvleStreamSource.buildWorkerStreamAttemptUrls(
            baseUrl = "https://worker.example.com",
            title = "Itadaki Seieki",
            romaji = "Itadaki! Seieki",
            synonyms = "Vampire Vixen",
            tmdbId = "99999",
            year = "2014",
            reqLang = "dub",
            tryType = "hentai",
            season = "1",
            episode = "1",
            isAdult = true,
        )

        assertEquals(2, attempts.size)
        assertTrue(attempts[0].contains("adult=1&"))
        assertTrue(attempts[0].contains("&lang=dub"))
        assertFalse(attempts[0].contains("tmdb="))
        assertFalse(attempts[0].contains("&year="))

        // Language-unfiltered retry keeps adult=1 & type=hentai while dropping &lang= so SUB-only streams surface
        assertTrue(attempts[1].contains("adult=1&"))
        assertTrue(attempts[1].contains("&type=hentai"))
        assertFalse(attempts[1].contains("&lang="))
        assertFalse(attempts[1].contains("tmdb="))
        assertFalse(attempts[1].contains("&year="))
    }

    @Test
    fun nonAdultAnimeRetainsBroadAndLanguageUnfilteredFallbacks() {
        val attempts = AnimarvleStreamSource.buildWorkerStreamAttemptUrls(
            baseUrl = "https://worker.example.com",
            title = "Solo Leveling",
            romaji = "Ore dake Level Up na Ken",
            synonyms = "",
            tmdbId = "127532",
            year = "2024",
            reqLang = "dub",
            tryType = "anime",
            season = "1",
            episode = "8",
            isAdult = false,
        )

        assertEquals(3, attempts.size)
        assertTrue(attempts[0].contains("tmdb=127532"))
        assertTrue(attempts[0].contains("&lang=dub"))
        assertFalse(attempts[1].contains("tmdb="))
        assertTrue(attempts[1].contains("&lang=dub"))
        assertTrue(attempts[2].contains("tmdb=127532"))
        assertFalse(attempts[2].contains("&lang="))
        assertFalse(attempts[2].contains("adult=1"))
    }
}
