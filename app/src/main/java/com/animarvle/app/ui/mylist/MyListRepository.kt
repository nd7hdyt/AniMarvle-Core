package com.animarvle.app.ui.mylist

import android.content.Context
import android.content.SharedPreferences
import com.animarvle.app.data.MetadataIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class SyncMergeCommit(
    val mergedItems: List<MyListItem>,
    val mergedTombstones: Map<String, Long>,
)

class MyListRepository(
    context: Context,
    initialAccountScope: String = DEFAULT_GUEST_SCOPE,
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val repoLock = Any()

    @Volatile
    private var activeScope: String = sanitizeScope(initialAccountScope)

    private val _itemsFlow = MutableStateFlow<List<MyListItem>>(emptyList())
    val itemsFlow: StateFlow<List<MyListItem>> = _itemsFlow.asStateFlow()

    var onListChangedListener: (() -> Unit)? = null

    init {
        synchronized(repoLock) {
            migrateLegacyFlatPrefsOnce(activeScope)
            loadFromPrefsLocked(activeScope)
        }
    }

    val currentScope: String
        get() = activeScope

    fun setAccountScope(newScope: String) {
        val normalized = sanitizeScope(newScope)
        synchronized(repoLock) {
            if (normalized == activeScope) return
            activeScope = normalized
            loadFromPrefsLocked(normalized)
        }
    }

    private fun itemsKey(scope: String) = "${KEY_ITEMS}_$scope"
    private fun tombstonesKey(scope: String) = "${KEY_TOMBSTONES}_$scope"

    private fun migrateLegacyFlatPrefsOnce(targetScope: String) {
        if (prefs.getBoolean(KEY_LEGACY_SCOPE_MIGRATED, false)) return
        val legacyItems = prefs.getString(KEY_ITEMS, null)
        val legacyTombstones = prefs.getString(KEY_TOMBSTONES, null)
        val editor = prefs.edit().putBoolean(KEY_LEGACY_SCOPE_MIGRATED, true)
        if (!legacyItems.isNullOrBlank() && !prefs.contains(itemsKey(targetScope))) {
            editor.putString(itemsKey(targetScope), legacyItems)
        }
        if (!legacyTombstones.isNullOrBlank() && !prefs.contains(tombstonesKey(targetScope))) {
            editor.putString(tombstonesKey(targetScope), legacyTombstones)
        }
        editor.remove(KEY_ITEMS)
        editor.remove(KEY_TOMBSTONES)
        editor.apply()
    }

    private fun loadFromPrefsLocked(scope: String) {
        val raw = prefs.getString(itemsKey(scope), null)
        if (raw.isNullOrBlank()) {
            _itemsFlow.value = emptyList()
            return
        }
        _itemsFlow.value = deserialize(raw)
    }

    fun findItem(
        mediaId: Long,
        mediaType: String? = null,
        metadataProvider: String? = null,
    ): MyListItem? {
        synchronized(repoLock) {
            return _itemsFlow.value.firstOrNull {
                matchesItem(it, mediaId, mediaType, metadataProvider)
            }
        }
    }

    suspend fun getStatus(
        mediaId: Long,
        mediaType: String? = null,
        metadataProvider: String? = null,
    ): MyListStatus? = withContext(Dispatchers.IO) {
        synchronized(repoLock) {
            _itemsFlow.value.firstOrNull {
                matchesItem(it, mediaId, mediaType, metadataProvider)
            }?.status
        }
    }

    suspend fun upsert(item: MyListItem) = withContext(Dispatchers.IO) {
        synchronized(repoLock) {
            val scope = activeScope
            val current = _itemsFlow.value.toMutableList()
            val targetProvider = item.resolvedProvider
            current.removeAll {
                it.uniqueKey == item.uniqueKey || matchesItem(it, item.mediaId, item.mediaType, targetProvider)
            }
            current.add(0, item)
            clearTombstoneLocked(scope, item)
            saveLocked(scope, current)
        }
        onListChangedListener?.invoke()
    }

    suspend fun remove(
        mediaId: Long,
        mediaType: String? = null,
        metadataProvider: String? = null,
    ) = withContext(Dispatchers.IO) {
        var removedAny = false
        synchronized(repoLock) {
            val scope = activeScope
            val current = _itemsFlow.value.toMutableList()
            val toRemove = current.filter {
                matchesItem(it, mediaId, mediaType, metadataProvider)
            }
            if (toRemove.isNotEmpty()) {
                current.removeAll(toRemove)
                val now = System.currentTimeMillis()
                toRemove.forEach { item ->
                    recordTombstoneLocked(scope, item.uniqueKey, now)
                    if (item.resolvedProvider == null) {
                        recordTombstoneLocked(scope, item.mediaId.toString(), now)
                    }
                }
                saveLocked(scope, current)
                removedAny = true
            }
        }
        if (removedAny) {
            onListChangedListener?.invoke()
        }
    }

    suspend fun removeItem(item: MyListItem) = withContext(Dispatchers.IO) {
        var removedAny = false
        synchronized(repoLock) {
            val scope = activeScope
            val current = _itemsFlow.value.toMutableList()
            val toRemove = current.filter { it.uniqueKey == item.uniqueKey }
            if (toRemove.isNotEmpty()) {
                current.removeAll(toRemove)
                val now = System.currentTimeMillis()
                toRemove.forEach { removed ->
                    recordTombstoneLocked(scope, removed.uniqueKey, now)
                    if (removed.resolvedProvider == null) {
                        recordTombstoneLocked(scope, removed.mediaId.toString(), now)
                    }
                }
                saveLocked(scope, current)
                removedAny = true
            }
        }
        if (removedAny) {
            onListChangedListener?.invoke()
        }
    }

    private fun matchesItem(
        existing: MyListItem,
        mediaId: Long,
        mediaType: String?,
        metadataProvider: String?,
    ): Boolean = MetadataIdentity.matchesEntry(
        existingMediaId = existing.mediaId,
        existingProvider = existing.metadataProvider,
        existingPosterUrl = existing.posterUrl,
        existingFormat = existing.format,
        existingMediaType = existing.mediaType,
        targetMediaId = mediaId,
        targetProvider = metadataProvider,
        targetMediaType = mediaType,
    )

    suspend fun saveAll(items: List<MyListItem>, notifyListener: Boolean = true) = withContext(Dispatchers.IO) {
        synchronized(repoLock) {
            saveLocked(activeScope, items)
        }
        if (notifyListener) {
            onListChangedListener?.invoke()
        }
    }

    /**
     * Atomically applies a remote sync result under [repoLock], verifying that the active
     * account scope still equals [expectedScope] and re-reading the freshest local items and
     * tombstones modified concurrently during network I/O.
     */
    suspend fun applyRemoteSyncMerge(
        expectedScope: String,
        remoteItems: List<MyListItem>,
        remoteTombstones: Map<String, Long>,
        hasV2Baseline: Boolean,
        isLegacyRemote: Boolean,
        lastV2SyncTimeMs: Long,
        mergeFn: (
            local: List<MyListItem>,
            remote: List<MyListItem>,
            tombstones: Map<String, Long>,
        ) -> List<MyListItem>,
    ): SyncMergeCommit? = withContext(Dispatchers.IO) {
        synchronized(repoLock) {
            val normExpected = sanitizeScope(expectedScope)
            if (activeScope != normExpected) return@withContext null

            val latestLocal = _itemsFlow.value
            val localTombstones = getTombstonesLocked(normExpected)

            val combinedTombstones = LinkedHashMap<String, Long>()
            localTombstones.forEach { (k, ts) -> combinedTombstones[k] = ts }
            remoteTombstones.forEach { (k, ts) ->
                val prev = combinedTombstones[k]
                if (prev == null || ts > prev) combinedTombstones[k] = ts
            }

            // If an older app version overwrote Drive v2 with a legacy JSONArray after v2 was already
            // established, prevent re-importing items older than our last v2 sync unless also present locally.
            val localKeys = latestLocal.map { it.uniqueKey }.toSet()
            val filteredRemote = if (hasV2Baseline && isLegacyRemote && lastV2SyncTimeMs > 0L) {
                remoteItems.filter { item ->
                    item.uniqueKey in localKeys || item.updatedAtMs > lastV2SyncTimeMs
                }
            } else {
                remoteItems
            }

            val prunedTombstones = pruneTombstones(combinedTombstones)
            val mergedList = mergeFn(latestLocal, filteredRemote, prunedTombstones)

            // Evict any tombstone superseded by a newer live item (re-added on another device)
            val liveMap = mergedList.associateBy { it.uniqueKey }
            val finalTombstones = LinkedHashMap<String, Long>()
            prunedTombstones.forEach { (k, ts) ->
                val live = liveMap[k] ?: mergedList.firstOrNull {
                    it.resolvedProvider == null && it.mediaId.toString() == k
                }
                if (live == null || ts >= live.updatedAtMs) {
                    finalTombstones[k] = ts
                }
            }

            saveTombstonesLocked(normExpected, finalTombstones)
            saveLocked(normExpected, mergedList)
            SyncMergeCommit(mergedList, finalTombstones)
        }
    }

    fun serialize(items: List<MyListItem> = _itemsFlow.value): String =
        serializeItemsToJsonArray(items).toString()

    fun deserialize(raw: String): List<MyListItem> {
        return runCatching {
            val arr = Json.parseToJsonElement(raw) as? JsonArray ?: return emptyList()
            parseItemsJsonArray(arr)
        }.getOrDefault(emptyList())
    }

    private fun saveLocked(scope: String, items: List<MyListItem>) {
        val serialized = serialize(items)
        prefs.edit().putString(itemsKey(scope), serialized).apply()
        if (scope == activeScope) {
            _itemsFlow.value = items
        }
    }

    private fun recordTombstoneLocked(scope: String, key: String, timestampMs: Long) {
        val map = getTombstonesLocked(scope).toMutableMap()
        map[key] = timestampMs
        saveTombstonesLocked(scope, pruneTombstones(map))
    }

    private fun clearTombstoneLocked(scope: String, item: MyListItem) {
        val map = getTombstonesLocked(scope).toMutableMap()
        var modified = false
        if (map.remove(item.uniqueKey) != null) modified = true
        if (map.remove(item.mediaId.toString()) != null) modified = true
        if (modified) {
            saveTombstonesLocked(scope, map)
        }
    }

    private fun pruneTombstones(tombstones: Map<String, Long>): Map<String, Long> {
        val cutoff = System.currentTimeMillis() - 60L * 24 * 60 * 60 * 1000
        return tombstones.filterValues { it >= cutoff }
    }

    private fun getTombstonesLocked(scope: String): Map<String, Long> {
        val raw = prefs.getString(tombstonesKey(scope), null) ?: return emptyMap()
        return runCatching {
            parseTombstonesJsonObject(Json.parseToJsonElement(raw) as? JsonObject)
        }.getOrDefault(emptyMap())
    }

    private fun saveTombstonesLocked(scope: String, map: Map<String, Long>) {
        prefs.edit()
            .putString(tombstonesKey(scope), serializeTombstonesToJsonObject(map).toString())
            .apply()
    }

    fun getTombstones(): Map<String, Long> = synchronized(repoLock) {
        getTombstonesLocked(activeScope)
    }

    companion object {
        private const val PREFS_NAME = "animarvel_my_list"
        private const val KEY_ITEMS = "items"
        private const val KEY_TOMBSTONES = "tombstones"
        private const val KEY_LEGACY_SCOPE_MIGRATED = "legacy_scope_migrated"
        const val DEFAULT_GUEST_SCOPE = "guest"

        private fun sanitizeScope(scope: String): String =
            scope.replace(Regex("""[^A-Za-z0-9._-]"""), "_").ifBlank { DEFAULT_GUEST_SCOPE }

        internal fun serializeItemsToJsonArray(items: List<MyListItem>): JsonArray = buildJsonArray {
            items.forEach { item ->
                add(buildJsonObject {
                    put("mediaId", item.mediaId)
                    put("title", item.title)
                    put("posterUrl", item.posterUrl)
                    put("format", item.format)
                    if (item.score != null) put("score", item.score)
                    put("status", item.status.key)
                    put("progress", item.progress)
                    if (item.totalEpisodes != null) put("totalEpisodes", item.totalEpisodes)
                    put("updatedAtMs", item.updatedAtMs)
                    if (item.year != null && item.year > 0) put("year", item.year)
                    if (!item.mediaType.isNullOrBlank()) put("mediaType", item.mediaType)
                    if (!item.metadataProvider.isNullOrBlank()) put("metadataProvider", item.metadataProvider)
                    if (item.isAnime != null) put("isAnime", item.isAnime)
                })
            }
        }

        internal fun parseItemsJsonArray(arr: JsonArray): List<MyListItem> {
            return arr.mapNotNull { element ->
                val obj = element as? JsonObject ?: return@mapNotNull null
                val mediaId = (obj["mediaId"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                val title = (obj["title"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val statusStr = (obj["status"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val status = MyListStatus.fromKey(statusStr) ?: return@mapNotNull null
                MyListItem(
                    mediaId = mediaId,
                    title = title,
                    posterUrl = (obj["posterUrl"] as? JsonPrimitive)?.contentOrNull?.takeUnless { it == "null" },
                    format = (obj["format"] as? JsonPrimitive)?.contentOrNull?.takeUnless { it == "null" },
                    score = (obj["score"] as? JsonPrimitive)?.doubleOrNull,
                    status = status,
                    progress = (obj["progress"] as? JsonPrimitive)?.intOrNull ?: 0,
                    totalEpisodes = (obj["totalEpisodes"] as? JsonPrimitive)?.intOrNull,
                    updatedAtMs = (obj["updatedAtMs"] as? JsonPrimitive)?.longOrNull ?: System.currentTimeMillis(),
                    year = (obj["year"] as? JsonPrimitive)?.intOrNull,
                    mediaType = (obj["mediaType"] as? JsonPrimitive)?.contentOrNull?.takeUnless { it == "null" },
                    metadataProvider = (obj["metadataProvider"] as? JsonPrimitive)?.contentOrNull?.takeUnless { it == "null" }
                        ?.let(MetadataIdentity::normalizeProvider),
                    isAnime = (obj["isAnime"] as? JsonPrimitive)?.booleanOrNull,
                )
            }
        }

        internal fun serializeTombstonesToJsonObject(tombstones: Map<String, Long>): JsonObject = buildJsonObject {
            tombstones.forEach { (k, v) -> put(k, v) }
        }

        internal fun parseTombstonesJsonObject(obj: JsonObject?): LinkedHashMap<String, Long> {
            val map = LinkedHashMap<String, Long>()
            if (obj == null) return map
            obj.forEach { (k, el) ->
                val v = (el as? JsonPrimitive)?.longOrNull
                if (v != null && v > 0L) map[k] = v
            }
            return map
        }
    }
}
