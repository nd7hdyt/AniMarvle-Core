package com.animarvle.app.ui.mylist

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.animarvle.app.data.sync.GoogleDriveSyncRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

class MyListRepositoryTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = ConcurrentHashMap<String, Any?>()

        override fun getAll(): MutableMap<String, *> = HashMap(data)
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = key != null && data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private inner class EditorImpl : SharedPreferences.Editor {
            private val updates = LinkedHashMap<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = values?.toSet()
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = value
            }

            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) updates[key] = null
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                synchronized(data) {
                    if (clearAll) data.clear()
                    updates.forEach { (k, v) ->
                        if (v == null) data.remove(k) else data[k] = v
                    }
                }
            }
        }
    }

    private class FakePrefsContext : ContextWrapper(null) {
        private val stores = ConcurrentHashMap<String, InMemorySharedPreferences>()

        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
            return stores.getOrPut(name ?: "default") { InMemorySharedPreferences() }
        }
    }

    private fun item(
        id: Long,
        title: String,
        updatedAtMs: Long = 1000L,
        mediaType: String = "ANIME",
    ) = MyListItem(
        mediaId = id,
        title = title,
        posterUrl = null,
        format = "TV",
        score = 8.0,
        status = MyListStatus.WATCHING,
        progress = 1,
        totalEpisodes = 12,
        updatedAtMs = updatedAtMs,
        year = 2026,
        mediaType = mediaType,
    )

    @Test
    fun accountScopesIsolateWatchlistsAndTombstones() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = MyListRepository(ctx, "google_acctA")

        repo.upsert(item(100L, "Frieren"))
        assertEquals(listOf("Frieren"), repo.itemsFlow.value.map { it.title })

        repo.setAccountScope("google_acctB")
        assertTrue(repo.itemsFlow.value.isEmpty())
        repo.upsert(item(200L, "Bleach"))
        assertEquals(listOf("Bleach"), repo.itemsFlow.value.map { it.title })

        repo.setAccountScope("google_acctA")
        assertEquals(listOf("Frieren"), repo.itemsFlow.value.map { it.title })
    }

    @Test
    fun legacyFlatPrefsMigrateOnceWithoutLeakingToOtherAccounts() = runBlocking {
        val ctx = FakePrefsContext()
        val rawPrefs = ctx.getSharedPreferences("animarvel_my_list", Context.MODE_PRIVATE)
        val legacyJson = """[{"mediaId":42,"title":"Cowboy Bebop","status":"watching","progress":3,"updatedAtMs":4500,"mediaType":"ANIME"}]"""
        rawPrefs.edit()
            .putString("items", legacyJson)
            .putString("tombstones", """{"ANIME:99":4000}""")
            .commit()

        val repo = MyListRepository(ctx, "google_acctA")
        assertEquals(listOf("Cowboy Bebop"), repo.itemsFlow.value.map { it.title })
        assertEquals(4000L, repo.getTombstones()["ANIME:99"])
        assertFalse(rawPrefs.contains("items"))
        assertFalse(rawPrefs.contains("tombstones"))

        repo.setAccountScope("google_acctB")
        assertTrue(repo.itemsFlow.value.isEmpty())
        assertTrue(repo.getTombstones().isEmpty())
    }

    @Test
    fun concurrentUpsertsPreserveAllItemsWithoutLostUpdates() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = MyListRepository(ctx, "guest")

        val jobs = (1L..30L).map { id ->
            async {
                repo.upsert(item(id, "Show $id", updatedAtMs = 1000L + id))
            }
        }
        jobs.awaitAll()

        assertEquals(30, repo.itemsFlow.value.size)
        val persistedIds = MyListRepository(ctx, "guest").itemsFlow.value.map { it.mediaId }.toSet()
        assertEquals((1L..30L).toSet(), persistedIds)
    }

    @Test
    fun applyRemoteSyncMergeHonorsTombstonesLegacyClobberGuardAndAccountSwitchAbort() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = MyListRepository(ctx, "google_acctA")

        repo.upsert(item(1L, "Local Keep", updatedAtMs = 5000L))
        repo.upsert(item(2L, "Deleted Item", updatedAtMs = 3000L))
        repo.remove(2L, "ANIME")

        // Stale legacy client sends back item 2 (older than tombstone) and item 3 (older than lastV2SyncTimeMs=4000L)
        val commit = repo.applyRemoteSyncMerge(
            expectedScope = "google_acctA",
            remoteItems = listOf(
                item(2L, "Deleted Item", updatedAtMs = 3000L),
                item(3L, "Old Deleted On Another Device", updatedAtMs = 3500L),
                item(4L, "New Remote Addition", updatedAtMs = 6000L),
            ),
            remoteTombstones = emptyMap(),
            hasV2Baseline = true,
            isLegacyRemote = true,
            lastV2SyncTimeMs = 4000L,
        ) { local, remote, tombstones ->
            GoogleDriveSyncRepository.mergeLists(local, remote, tombstones)
        }!!

        val mergedIds = commit.mergedItems.map { it.mediaId }.toSet()
        assertEquals(setOf(1L, 4L), mergedIds)
        assertTrue(commit.mergedTombstones.containsKey("ANIME:2"))

        // Switching account before commit returns null and leaves new account untouched
        repo.setAccountScope("google_acctB")
        val aborted = repo.applyRemoteSyncMerge(
            expectedScope = "google_acctA",
            remoteItems = listOf(item(999L, "Should Not Leak", updatedAtMs = 9999L)),
            remoteTombstones = emptyMap(),
            hasV2Baseline = false,
            isLegacyRemote = false,
            lastV2SyncTimeMs = 0L,
        ) { local, remote, tombstones ->
            GoogleDriveSyncRepository.mergeLists(local, remote, tombstones)
        }
        assertNull(aborted)
        assertTrue(repo.itemsFlow.value.isEmpty())
    }

    @Test
    fun sameIdAcrossAniListAndTmdbDoesNotCollideOrTombstoneCrossProvider() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = MyListRepository(ctx, "guest")

        val tmdbHentaiTv = MyListItem(
            mediaId = 105248L,
            title = "TMDB Hentai Series",
            posterUrl = "https://image.tmdb.org/t/p/w500/t.jpg",
            format = "TV",
            score = 7.4,
            status = MyListStatus.WATCHING,
            updatedAtMs = 1000L,
            mediaType = "TV",
            metadataProvider = "TMDB",
            isAnime = true,
        )
        val anilistAnime = MyListItem(
            mediaId = 105248L,
            title = "AniList Anime",
            posterUrl = "https://s4.anilist.co/a.jpg",
            format = "TV",
            score = 8.1,
            status = MyListStatus.PLAN_TO_WATCH,
            updatedAtMs = 2000L,
            mediaType = "ANIME",
            metadataProvider = "ANILIST",
            isAnime = true,
        )

        repo.upsert(tmdbHentaiTv)
        repo.upsert(anilistAnime)

        assertEquals(2, repo.itemsFlow.value.size)
        assertEquals(MyListStatus.WATCHING, repo.getStatus(105248L, "TV", "TMDB"))
        assertEquals(MyListStatus.PLAN_TO_WATCH, repo.getStatus(105248L, "ANIME", "ANILIST"))

        val reloaded = MyListRepository(ctx, "guest")
        assertEquals(2, reloaded.itemsFlow.value.size)
        assertEquals("TMDB:TV:105248", reloaded.findItem(105248L, "TV", "TMDB")?.uniqueKey)
        assertEquals(true, reloaded.findItem(105248L, "TV", "TMDB")?.isAnime)

        // Removing TMDB entry leaves AniList entry intact and creates no bare numeric tombstone
        reloaded.remove(105248L, "TV", "TMDB")
        assertEquals(1, reloaded.itemsFlow.value.size)
        assertEquals("ANILIST:ANIME:105248", reloaded.itemsFlow.value.first().uniqueKey)
        assertTrue(reloaded.getTombstones().containsKey("TMDB:TV:105248"))
        assertFalse(reloaded.getTombstones().containsKey("105248"))
    }

    @Test
    fun legacyPosterInferredEntryReplacesAndTombstonesExplicitEntry() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = MyListRepository(ctx, "acct1")

        val legacyRemoteTmdb = MyListItem(
            mediaId = 241002L,
            title = "Colliding Show",
            posterUrl = "https://image.tmdb.org/t/p/w500/legacy.jpg",
            format = "TV",
            score = 8.0,
            status = MyListStatus.WATCHING,
            updatedAtMs = 1000L,
            mediaType = "ANIME",
            metadataProvider = null,
        )
        repo.upsert(legacyRemoteTmdb)
        val explicitTmdb = legacyRemoteTmdb.copy(
            status = MyListStatus.COMPLETED,
            updatedAtMs = 2000L,
            mediaType = "TV",
            metadataProvider = "TMDB",
        )
        repo.upsert(explicitTmdb)
        assertEquals(1, repo.itemsFlow.value.size)
        assertEquals("TMDB:TV:241002", repo.itemsFlow.value.first().uniqueKey)

        repo.remove(241002L, "TV", "TMDB")
        val commit = repo.applyRemoteSyncMerge(
            expectedScope = "acct1",
            remoteItems = listOf(legacyRemoteTmdb),
            remoteTombstones = emptyMap(),
            hasV2Baseline = false,
            isLegacyRemote = false,
            lastV2SyncTimeMs = 0L,
        ) { local, remote, tombstones ->
            GoogleDriveSyncRepository.mergeLists(local, remote, tombstones)
        }!!
        assertTrue(commit.mergedItems.isEmpty())
    }
}
