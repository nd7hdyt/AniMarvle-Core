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

    @Test
    fun isInvalidPlaceholderStreamUrlRejectsPoisonedHtmlLinksAndAllowsRealCdns() {
        assertTrue(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://www.fzmovies.cms/movie-Dune: Part Three_720P-.html/season-0/episode-0-r480P",
            ),
        )
        assertTrue(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://www.fzmovies.net/movie-The%20Dark%20Knight--hmp4.htm?s=720p",
            ),
        )
        assertTrue(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://ailok.pe/info/Avatar-480P-h265",
            ),
        )
        assertFalse(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://bcdnxw.hakunaymatata.com/resource/1941ed42586b28faad32f8f3811ace9d.mp4?sign=e21d1cad&t=1797721498",
            ),
        )
        assertFalse(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://animarvle-edge.grandfootball21.workers.dev/proxy/m3u8?url=https%3A%2F%2Fcdn.example.com%2Fmaster.m3u8",
            ),
        )
        assertFalse(
            AnimarvleStreamSource.isInvalidPlaceholderStreamUrl(
                "https://videm.buzz/_stream?id=5172aaa42c7c1c491f78e9199d27aa69",
            ),
        )
    }

    @Test
    fun parseVidemServerLanguageAndHeadersHandleMultiAudioAndReferer() {
        val (explicitHi, langHi) = AnimarvleStreamSource.parseVidemServerLanguage("Server VRH1-Hindi", "en")
        assertTrue(explicitHi)
        assertEquals("Hindi", langHi)

        val (explicitSwm, langSwm) = AnimarvleStreamSource.parseVidemServerLanguage("Server SWM1-English 2", "ja")
        assertTrue(explicitSwm)
        assertEquals("English", langSwm)

        val (explicitFallback, langFallback) = AnimarvleStreamSource.parseVidemServerLanguage("Server SWC1", "ja")
        assertFalse(explicitFallback)
        assertEquals("Japanese", langFallback)

        val headers = AnimarvleStreamSource.buildHeadersForUrl("https://videm.buzz/_stream?id=abc123")
        assertEquals("https://videm.buzz/", headers["Referer"])
    }
}
