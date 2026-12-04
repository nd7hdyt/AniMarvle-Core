package com.animarvle.app.ui.player

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.animarvle.app.data.MetadataIdentity
import com.animarvle.app.ui.home.toMedia
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap

class HistoryRepositoryTest {

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = ConcurrentHashMap<String, Any?>()
        override fun getAll(): MutableMap<String, *> = HashMap(data)
        override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = key != null && data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val updates = LinkedHashMap<String, Any?>()
            private var clearAll = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) updates[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) updates[key] = values?.toSet() }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) updates[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) updates[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) updates[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) updates[key] = value }
            override fun remove(key: String?) = apply { if (key != null) updates[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                synchronized(data) {
                    if (clearAll) data.clear()
                    updates.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
                }
            }
        }
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    }

    private class FakePrefsContext : ContextWrapper(null) {
        private val stores = ConcurrentHashMap<String, InMemorySharedPreferences>()
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
            stores.getOrPut(name ?: "default") { InMemorySharedPreferences() }
    }

    @Test
    fun saveProgressPreservesTmdbProviderAndKindIndependentlyFromAnimeClassification() = runBlocking {
        val ctx = FakePrefsContext()
        val repo = HistoryRepository(ctx)

        repo.saveProgress(
            mediaUrl = "105248",
            title = "Overflow",
            posterUrl = "https://image.tmdb.org/t/p/w500/overflow.jpg",
            episodeNumber = 1,
            positionMs = 30_000L,
            durationMs = 480_000L,
            audio = "SUB",
            mediaType = "TV",
            seasonNumber = 1,
            metadataProvider = MetadataIdentity.PROVIDER_TMDB,
            isAnime = true,
        )

        val reloaded = HistoryRepository(ctx)
        val saved = reloaded.historyFlow.value.single()
        assertEquals(MetadataIdentity.PROVIDER_TMDB, saved.metadataProvider)
        assertEquals("TV", saved.mediaType)
        assertEquals(true, saved.isAnime)

        val homeMedia = saved.toMedia()
        assertEquals(true, homeMedia.isTmdb)
        assertEquals(true, homeMedia.isAnime)
        assertEquals("TV", homeMedia.mediaType)
    }

    @Test
    fun legacyNumericHistoryWithoutPosterRemainsUnbiased() {
        val legacyUnknown = HistoryItem(
            mediaUrl = "105248",
            title = "Ambiguous Show",
            posterUrl = null,
            episodeNumber = 1,
            positionMs = 10_000L,
            durationMs = 100_000L,
            audio = "SUB",
            updatedAtMs = 1000L,
            mediaType = "ANIME",
            metadataProvider = null,
            isAnime = null,
        )
        val media = legacyUnknown.toMedia()
        assertNull(media.isTmdb)
        assertEquals(true, media.isAnime)
        assertFalse(MetadataIdentity.inferProvider(null, null, "TV") != null)
    }
}
