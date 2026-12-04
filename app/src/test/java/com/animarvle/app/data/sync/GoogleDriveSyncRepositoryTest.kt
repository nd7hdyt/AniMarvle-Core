package com.animarvle.app.data.sync

import com.animarvle.app.ui.mylist.MyListItem
import com.animarvle.app.ui.mylist.MyListStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveSyncRepositoryTest {

    private fun createItem(
        mediaId: Long,
        title: String,
        status: MyListStatus,
        updatedAtMs: Long,
        mediaType: String? = null,
    ): MyListItem {
        return MyListItem(
            mediaId = mediaId,
            title = title,
            posterUrl = "https://example.com/poster/$mediaId.jpg",
            format = "TV",
            score = 8.5,
            status = status,
            progress = 1,
            totalEpisodes = 12,
            updatedAtMs = updatedAtMs,
            year = 2026,
            mediaType = mediaType,
        )
    }

    @Test
    fun testDisjointListsMerge() {
        val local = listOf(
            createItem(1L, "One Piece", MyListStatus.WATCHING, 1000L)
        )
        val remote = listOf(
            createItem(2L, "Bleach", MyListStatus.COMPLETED, 2000L)
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(2, merged.size)
        assertEquals(2L, merged[0].mediaId) // Bleach (t=2000)
        assertEquals(1L, merged[1].mediaId) // One Piece (t=1000)
    }

    @Test
    fun testConflictResolutionLocalNewerWins() {
        val local = listOf(
            createItem(1L, "Solo Leveling", MyListStatus.WATCHING, 5000L)
        )
        val remote = listOf(
            createItem(1L, "Solo Leveling", MyListStatus.PLAN_TO_WATCH, 3000L)
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(1, merged.size)
        assertEquals(MyListStatus.WATCHING, merged[0].status)
        assertEquals(5000L, merged[0].updatedAtMs)
    }

    @Test
    fun testConflictResolutionRemoteNewerWins() {
        val local = listOf(
            createItem(1L, "Frieren", MyListStatus.PLAN_TO_WATCH, 1000L)
        )
        val remote = listOf(
            createItem(1L, "Frieren", MyListStatus.COMPLETED, 9000L)
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(1, merged.size)
        assertEquals(MyListStatus.COMPLETED, merged[0].status)
        assertEquals(9000L, merged[0].updatedAtMs)
    }

    @Test
    fun testEqualTimestampsResolvesDeterministically() {
        val local = listOf(
            createItem(1L, "Overgeared", MyListStatus.WATCHING, 4000L)
        )
        val remote = listOf(
            createItem(1L, "Overgeared", MyListStatus.PLAN_TO_WATCH, 4000L)
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(1, merged.size)
        assertEquals(MyListStatus.WATCHING, merged[0].status)
    }

    @Test
    fun testEmptyListsHandling() {
        assertTrue(GoogleDriveSyncRepository.mergeLists(emptyList(), emptyList()).isEmpty())

        val local = listOf(createItem(1L, "Naruto", MyListStatus.COMPLETED, 2000L))
        assertEquals(1, GoogleDriveSyncRepository.mergeLists(local, emptyList()).size)
        assertEquals(1, GoogleDriveSyncRepository.mergeLists(emptyList(), local).size)
    }

    @Test
    fun testMergedListSortedDescendingByUpdatedAt() {
        val local = listOf(
            createItem(1L, "Anime 1", MyListStatus.WATCHING, 100L),
            createItem(2L, "Anime 2", MyListStatus.WATCHING, 400L)
        )
        val remote = listOf(
            createItem(3L, "Anime 3", MyListStatus.WATCHING, 300L),
            createItem(4L, "Anime 4", MyListStatus.WATCHING, 200L)
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(listOf(2L, 3L, 4L, 1L), merged.map { it.mediaId })
    }

    @Test
    fun testTombstonePreventsRemoteResurrection() {
        val local = emptyList<MyListItem>()
        val remote = listOf(
            createItem(1L, "Deleted Anime", MyListStatus.WATCHING, 2000L, mediaType = "ANIME"),
            createItem(2L, "Kept Anime", MyListStatus.COMPLETED, 2500L, mediaType = "ANIME")
        )
        // Item 1 was deleted locally at t=3000 (after remote update at t=2000)
        val tombstones = mapOf("ANIME:1" to 3000L)

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote, tombstones)

        assertEquals(1, merged.size)
        assertEquals(2L, merged[0].mediaId)
    }

    @Test
    fun testRemoteUpdatedAfterTombstoneWins() {
        val local = emptyList<MyListItem>()
        val remote = listOf(
            createItem(1L, "Re-added Anime On Another Device", MyListStatus.WATCHING, 4000L, mediaType = "ANIME")
        )
        // Item 1 was deleted locally earlier at t=2000, but updated remotely later at t=4000
        val tombstones = mapOf("ANIME:1" to 2000L)

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote, tombstones)

        assertEquals(1, merged.size)
        assertEquals(1L, merged[0].mediaId)
    }

    @Test
    fun testSameNumericIdDifferentMediaTypesDoNotCollide() {
        val local = listOf(
            createItem(550L, "Fight Club", MyListStatus.COMPLETED, 2000L, mediaType = "MOVIE")
        )
        val remote = listOf(
            createItem(550L, "Anime Show 550", MyListStatus.WATCHING, 3000L, mediaType = "ANIME")
        )

        val merged = GoogleDriveSyncRepository.mergeLists(local, remote)

        assertEquals(2, merged.size)
        assertTrue(merged.any { it.uniqueKey == "MOVIE:550" && it.title == "Fight Club" })
        assertTrue(merged.any { it.uniqueKey == "ANIME:550" && it.title == "Anime Show 550" })
    }

    @Test
    fun testV2SyncPayloadRoundTripPreservesItemsAndTombstones() {
        val items = listOf(
            createItem(100L, "Frieren", MyListStatus.WATCHING, 5000L, mediaType = "ANIME"),
            createItem(550L, "Fight Club", MyListStatus.COMPLETED, 6000L, mediaType = "MOVIE"),
        )
        val tombstones = mapOf("ANIME:200" to 7000L, "MOVIE:999" to 8000L)

        val json = GoogleDriveSyncRepository.serializeSyncPayload(items, tombstones)
        val parsed = GoogleDriveSyncRepository.deserializeSyncPayload(json)

        assertTrue(!parsed.isLegacyFormat)
        assertEquals(2, parsed.items.size)
        assertEquals(2, parsed.tombstones.size)
        assertEquals(7000L, parsed.tombstones["ANIME:200"])
        assertEquals(8000L, parsed.tombstones["MOVIE:999"])
    }

    @Test
    fun testLegacyArrayPayloadDeserializesForMixedVersionBackwardsCompat() {
        val legacyJson = """[{"mediaId":42,"title":"Cowboy Bebop","status":"watching","progress":3,"updatedAtMs":4500,"mediaType":"ANIME"}]"""
        val parsed = GoogleDriveSyncRepository.deserializeSyncPayload(legacyJson)

        assertTrue(parsed.isLegacyFormat)
        assertEquals(1, parsed.items.size)
        assertEquals("Cowboy Bebop", parsed.items[0].title)
        assertTrue(parsed.tombstones.isEmpty())
    }

    @Test
    fun testTmdbAndAniListEntriesWithSameIdCoexistAcrossSyncMerge() {
        val tmdbHentai = MyListItem(
            mediaId = 105248L,
            title = "TMDB Hentai",
            posterUrl = "https://image.tmdb.org/t/p/w500/t.jpg",
            format = "TV",
            score = 7.0,
            status = MyListStatus.WATCHING,
            updatedAtMs = 4000L,
            mediaType = "TV",
            metadataProvider = "TMDB",
            isAnime = true,
        )
        val anilistShow = MyListItem(
            mediaId = 105248L,
            title = "AniList Show",
            posterUrl = "https://s4.anilist.co/a.jpg",
            format = "TV",
            score = 8.0,
            status = MyListStatus.COMPLETED,
            updatedAtMs = 5000L,
            mediaType = "ANIME",
            metadataProvider = "ANILIST",
            isAnime = true,
        )

        val merged = GoogleDriveSyncRepository.mergeLists(
            local = listOf(tmdbHentai),
            remote = listOf(anilistShow),
            tombstones = mapOf("TMDB:MOVIE:105248" to 9000L),
        )
        assertEquals(2, merged.size)
        assertTrue(merged.any { it.uniqueKey == "TMDB:TV:105248" })
        assertTrue(merged.any { it.uniqueKey == "ANILIST:ANIME:105248" })

        val payload = GoogleDriveSyncRepository.serializeSyncPayload(merged, emptyMap())
        val roundTripped = GoogleDriveSyncRepository.deserializeSyncPayload(payload)
        assertEquals(2, roundTripped.items.size)
        assertEquals("TMDB", roundTripped.items.first { it.title == "TMDB Hentai" }.metadataProvider)
        assertEquals(true, roundTripped.items.first { it.title == "TMDB Hentai" }.isAnime)
    }

    @Test
    fun testLegacyPosterInferredItemSharesKeyAndHonorsNewTombstoneAcrossSyncMerge() {
        val legacyTmdbRemote = MyListItem(
            mediaId = 241002L,
            title = "Legacy TMDB TV",
            posterUrl = "https://image.tmdb.org/t/p/w500/legacy.jpg",
            format = "TV",
            score = 7.9,
            status = MyListStatus.WATCHING,
            updatedAtMs = 1000L,
            mediaType = "ANIME",
            metadataProvider = null,
        )
        val explicitTmdbLocal = MyListItem(
            mediaId = 241002L,
            title = "Legacy TMDB TV",
            posterUrl = "https://image.tmdb.org/t/p/w500/legacy.jpg",
            format = "TV",
            score = 7.9,
            status = MyListStatus.COMPLETED,
            updatedAtMs = 5000L,
            mediaType = "TV",
            metadataProvider = "TMDB",
        )
        assertEquals(explicitTmdbLocal.uniqueKey, legacyTmdbRemote.uniqueKey)
        assertEquals("TMDB:TV:241002", legacyTmdbRemote.uniqueKey)

        // Old + new forms merge into one item instead of duplicating
        val deduplicated = GoogleDriveSyncRepository.mergeLists(
            local = listOf(explicitTmdbLocal),
            remote = listOf(legacyTmdbRemote),
        )
        assertEquals(1, deduplicated.size)
        assertEquals(MyListStatus.COMPLETED, deduplicated[0].status)

        // Tombstone for the new explicit key suppresses the legacy untagged remote form
        val afterDelete = GoogleDriveSyncRepository.mergeLists(
            local = emptyList(),
            remote = listOf(legacyTmdbRemote),
            tombstones = mapOf(explicitTmdbLocal.uniqueKey to 6000L),
        )
        assertTrue(afterDelete.isEmpty())

        // Same invariant holds for AniList poster-inferred legacy items
        val legacyAnilistRemote = MyListItem(
            mediaId = 132052L,
            title = "Legacy AniList",
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx132052.jpg",
            format = "TV",
            score = 8.4,
            status = MyListStatus.PLAN_TO_WATCH,
            updatedAtMs = 1000L,
            mediaType = "ANIME",
            metadataProvider = null,
        )
        assertEquals("ANILIST:ANIME:132052", legacyAnilistRemote.uniqueKey)
        val anilistAfterDelete = GoogleDriveSyncRepository.mergeLists(
            local = emptyList(),
            remote = listOf(legacyAnilistRemote),
            tombstones = mapOf("ANILIST:ANIME:132052" to 2000L),
        )
        assertTrue(anilistAfterDelete.isEmpty())
    }
}
