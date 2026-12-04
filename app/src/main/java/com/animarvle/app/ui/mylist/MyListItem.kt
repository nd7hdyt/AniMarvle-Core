package com.animarvle.app.ui.mylist

import com.animarvle.app.data.MetadataIdentity

enum class MyListStatus(val key: String, val label: String) {
    WATCHING("watching", "Watching"),
    PLAN_TO_WATCH("plan_to_watch", "Pending"),
    COMPLETED("completed", "Completed"),
    ON_HOLD("on_hold", "On Hold"),
    DROPPED("dropped", "Dropped");

    companion object {
        fun fromKey(key: String): MyListStatus? = entries.firstOrNull { it.key == key || (key.equals("pending", ignoreCase = true) && it == PLAN_TO_WATCH) }
    }
}

data class MyListItem(
    val mediaId: Long,
    val title: String,
    val posterUrl: String?,
    val format: String?,
    val score: Double?,
    val status: MyListStatus,
    val progress: Int = 0,
    val totalEpisodes: Int? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val year: Int? = null,
    val mediaType: String? = null,
    val metadataProvider: String? = null,
    val isAnime: Boolean? = null,
) {
    val resolvedProvider: String?
        get() = MetadataIdentity.inferProvider(metadataProvider, posterUrl, format)

    val resolvedKind: String?
        get() = MetadataIdentity.inferKind(mediaType, format)

    val uniqueKey: String
        get() {
            val normProvider = resolvedProvider
            val keyType = if (normProvider == MetadataIdentity.PROVIDER_TMDB) {
                (resolvedKind ?: mediaType)?.uppercase() ?: "UNKNOWN"
            } else {
                mediaType?.uppercase() ?: "UNKNOWN"
            }
            return if (normProvider != null) "$normProvider:$keyType:$mediaId" else "$keyType:$mediaId"
        }
}
