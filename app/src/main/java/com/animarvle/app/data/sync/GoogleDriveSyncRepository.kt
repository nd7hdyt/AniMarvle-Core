package com.animarvle.app.data.sync

import android.content.Context
import android.content.SharedPreferences
import com.animarvle.app.data.account.AccountRepository
import com.animarvle.app.ui.mylist.MyListItem
import com.animarvle.app.ui.mylist.MyListRepository
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    data class Success(val itemsSynced: Int, val timestampMs: Long) : SyncState()
    data class Error(val message: String, val isRecoverable: Boolean = false) : SyncState()
}

data class SyncPayload(
    val items: List<MyListItem>,
    val tombstones: Map<String, Long>,
    val isLegacyFormat: Boolean,
)

class GoogleDriveSyncRepository(
    private val context: Context,
    private val myListRepo: MyListRepository,
    private val accountRepo: AccountRepository,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    companion object {
        private const val PREFS_NAME = "google_drive_sync_prefs"
        private const val KEY_LAST_SYNC_TIME = "last_sync_time"
        private const val KEY_LAST_SYNC_COUNT = "last_sync_count"
        private const val KEY_V2_BASELINE = "v2_baseline"

        const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

        private const val SYNC_FILENAME = "my_list_sync.json"
        private const val DRIVE_FILES_API = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3/files"
        private const val SYNC_FORMAT_VERSION = 2

        fun serializeSyncPayload(items: List<MyListItem>, tombstones: Map<String, Long>): String {
            return buildJsonObject {
                put("version", SYNC_FORMAT_VERSION)
                put("items", MyListRepository.serializeItemsToJsonArray(items))
                put("tombstones", MyListRepository.serializeTombstonesToJsonObject(tombstones))
            }.toString()
        }

        fun deserializeSyncPayload(raw: String): SyncPayload {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) {
                return SyncPayload(emptyList(), emptyMap(), isLegacyFormat = true)
            }
            val parsed = Json.parseToJsonElement(trimmed)
            if (parsed is JsonArray) {
                return SyncPayload(
                    items = MyListRepository.parseItemsJsonArray(parsed),
                    tombstones = emptyMap(),
                    isLegacyFormat = true,
                )
            }
            val root = parsed as? JsonObject
                ?: throw IllegalStateException("Unexpected Drive sync payload format")
            val itemsArr = root["items"] as? JsonArray ?: JsonArray(emptyList())
            val tombstonesObj = root["tombstones"] as? JsonObject
            val version = (root["version"] as? JsonPrimitive)?.intOrNull ?: 1
            return SyncPayload(
                items = MyListRepository.parseItemsJsonArray(itemsArr),
                tombstones = MyListRepository.parseTombstonesJsonObject(tombstonesObj),
                isLegacyFormat = version < SYNC_FORMAT_VERSION,
            )
        }

        fun mergeLists(
            local: List<MyListItem>,
            remote: List<MyListItem>,
            tombstones: Map<String, Long> = emptyMap()
        ): List<MyListItem> {
            val map = LinkedHashMap<String, MyListItem>()

            // 1. Put all remote items EXCEPT those with an active tombstone newer than the remote update
            remote.forEach { remoteItem ->
                val key = remoteItem.uniqueKey
                val tombstoneTime = tombstones[key]
                    ?: if (remoteItem.resolvedProvider == null) {
                        tombstones[remoteItem.mediaId.toString()]
                    } else {
                        null
                    }
                if (tombstoneTime == null || remoteItem.updatedAtMs > tombstoneTime) {
                    val existing = map[key]
                    if (existing == null || remoteItem.updatedAtMs >= existing.updatedAtMs) {
                        map[key] = remoteItem
                    }
                }
            }

            // 2. Merge local items: if local item was updated more recently, overwrite remote (last-write-wins)
            local.forEach { localItem ->
                val key = localItem.uniqueKey
                val remoteItem = map[key]
                if (remoteItem == null || localItem.updatedAtMs >= remoteItem.updatedAtMs) {
                    map[key] = localItem
                }
            }

            // Return descending sorted by last updated
            return map.values.sortedByDescending { it.updatedAtMs }
        }
    }

    private fun timeKey(scope: String) = "${KEY_LAST_SYNC_TIME}_$scope"
    private fun countKey(scope: String) = "${KEY_LAST_SYNC_COUNT}_$scope"
    private fun baselineKey(scope: String) = "${KEY_V2_BASELINE}_$scope"

    fun getLastSyncTime(): Long = prefs.getLong(timeKey(accountRepo.currentAccountBucketKey), 0L)
    fun getLastSyncCount(): Int = prefs.getInt(countKey(accountRepo.currentAccountBucketKey), 0)

    fun hasDrivePermission(context: Context): Boolean {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return false
        return GoogleSignIn.hasPermissions(account, Scope(DRIVE_APPDATA_SCOPE))
    }

    suspend fun getAccessToken(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val googleAccount = GoogleSignIn.getLastSignedInAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Please sign in with Google first"))
        val account = googleAccount.account
            ?: return@withContext Result.failure(IllegalStateException("No Google Account associated"))

        try {
            val token = GoogleAuthUtil.getToken(
                context,
                account,
                "oauth2:$DRIVE_APPDATA_SCOPE"
            )
            Result.success(token)
        } catch (e: UserRecoverableAuthException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val syncMutex = Mutex()

    suspend fun sync(): Result<Int> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val startAccount = accountRepo.currentAccount
            if (startAccount == null || !startAccount.isLoggedIn || startAccount.provider != "Google") {
                return@withContext Result.failure(IllegalStateException("Not signed in with Google"))
            }
            val startScope = AccountRepository.accountBucketKey(startAccount)

            _syncState.value = SyncState.Syncing

            val tokenResult = getAccessToken(context)
            if (tokenResult.isFailure) {
                val err = tokenResult.exceptionOrNull()
                val msg = if (err is UserRecoverableAuthException) {
                    "Google Drive permission required. Please allow access."
                } else {
                    err?.localizedMessage ?: "Failed to acquire Google Drive auth token"
                }
                val isRecoverable = err is UserRecoverableAuthException
                _syncState.value = SyncState.Error(msg, isRecoverable)
                return@withContext Result.failure(err ?: Exception(msg))
            }

            if (accountRepo.currentAccountBucketKey != startScope) {
                _syncState.value = SyncState.Idle
                return@withContext Result.failure(IllegalStateException("Account changed during sync"))
            }

            val token = tokenResult.getOrThrow()

            try {
                // 1. Locate existing sync file in appDataFolder
                val existingFileId = findSyncFile(token)

                // 2. Fetch remote items & tombstones if file exists
                val remotePayload: SyncPayload = if (existingFileId != null) {
                    downloadSyncFile(existingFileId, token)
                } else {
                    SyncPayload(emptyList(), emptyMap(), isLegacyFormat = false)
                }

                // Guard against account switch while Drive HTTP calls were in flight
                if (accountRepo.currentAccountBucketKey != startScope) {
                    _syncState.value = SyncState.Idle
                    return@withContext Result.failure(IllegalStateException("Account changed during sync"))
                }

                val hasV2Baseline = prefs.getBoolean(baselineKey(startScope), false)
                val lastV2SyncTimeMs = prefs.getLong(timeKey(startScope), 0L)

                // 3. Atomic merge with fresh local items & tombstones inside MyListRepository lock
                val commit = myListRepo.applyRemoteSyncMerge(
                    expectedScope = startScope,
                    remoteItems = remotePayload.items,
                    remoteTombstones = remotePayload.tombstones,
                    hasV2Baseline = hasV2Baseline,
                    isLegacyRemote = remotePayload.isLegacyFormat,
                    lastV2SyncTimeMs = lastV2SyncTimeMs,
                ) { local, remote, tombstones ->
                    mergeLists(local, remote, tombstones)
                } ?: run {
                    _syncState.value = SyncState.Idle
                    return@withContext Result.failure(IllegalStateException("Account switched before committing sync"))
                }

                // Final check before uploading back to Google Drive AppData
                if (accountRepo.currentAccountBucketKey != startScope) {
                    _syncState.value = SyncState.Idle
                    return@withContext Result.failure(IllegalStateException("Account changed before upload"))
                }

                // 4. Upload v2 merged payload (items + tombstones) to Google Drive AppData
                val serialized = serializeSyncPayload(commit.mergedItems, commit.mergedTombstones)
                if (existingFileId != null) {
                    updateSyncFile(existingFileId, serialized, token)
                } else {
                    createSyncFile(serialized, token)
                }

                // 5. Record per-account success metadata
                val now = System.currentTimeMillis()
                prefs.edit()
                    .putLong(timeKey(startScope), now)
                    .putInt(countKey(startScope), commit.mergedItems.size)
                    .putBoolean(baselineKey(startScope), true)
                    .apply()

                _syncState.value = SyncState.Success(commit.mergedItems.size, now)
                Result.success(commit.mergedItems.size)
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Sync error occurred"
                _syncState.value = SyncState.Error(msg)
                Result.failure(e)
            }
        }
    }

    private fun findSyncFile(token: String): String? {
        val query = "name = '$SYNC_FILENAME' and trashed = false"
        val url = "$DRIVE_FILES_API?spaces=appDataFolder&q=${java.net.URLEncoder.encode(query, "UTF-8")}&fields=files(id,name,modifiedTime)"

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                when {
                    response.code == 403 && rawBody.contains("disabled", ignoreCase = true) ->
                        throw IllegalStateException("Google Drive API is disabled. Please enable it in Google Cloud Console.")
                    response.code == 403 && (rawBody.contains("access_denied", ignoreCase = true) || rawBody.contains("accessNotConfigured", ignoreCase = true)) ->
                        throw IllegalStateException(
                            "DRIVE_ACCESS_DENIED: Animarvle has not completed Google verification. " +
                            "The app is in Testing mode — only approved test accounts can use Drive sync. " +
                            "Contact the developer to be added as a test user, or sign in from the registered developer account."
                        )
                    else -> throw IllegalStateException("Google Drive query failed (${response.code}): $rawBody")
                }
            }

            val root = runCatching {
                Json.parseToJsonElement(rawBody.ifBlank { "{}" }) as? JsonObject
            }.getOrNull()
            val files = root?.get("files") as? JsonArray
            val firstObj = files?.firstOrNull() as? JsonObject
            return (firstObj?.get("id") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }
    }

    private fun downloadSyncFile(fileId: String, token: String): SyncPayload {
        val url = "$DRIVE_FILES_API/$fileId?alt=media"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw java.io.IOException("Google Drive sync file download failed with HTTP ${response.code}")
            }
            val raw = response.body?.string() ?: throw java.io.IOException("Empty response body from Google Drive")
            return deserializeSyncPayload(raw)
        }
    }

    private fun createSyncFile(content: String, token: String) {
        val metadata = buildJsonObject {
            put("name", SYNC_FILENAME)
            put("parents", buildJsonArray { add(JsonPrimitive("appDataFolder")) })
        }.toString()

        val mediaTypeJson = "application/json; charset=UTF-8".toMediaType()
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addPart(metadata.toRequestBody(mediaTypeJson))
            .addPart(content.toRequestBody(mediaTypeJson))
            .build()

        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_API?uploadType=multipart")
            .addHeader("Authorization", "Bearer $token")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw IllegalStateException("Drive file creation failed (${response.code}): $bodyStr")
            }
        }
    }

    private fun updateSyncFile(fileId: String, content: String, token: String) {
        val mediaTypeJson = "application/json; charset=UTF-8".toMediaType()
        val requestBody = content.toRequestBody(mediaTypeJson)

        val request = Request.Builder()
            .url("$DRIVE_UPLOAD_API/$fileId?uploadType=media")
            .addHeader("Authorization", "Bearer $token")
            .patch(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string() ?: ""
            if (!response.isSuccessful) {
                throw IllegalStateException("Drive file update failed (${response.code}): $bodyStr")
            }
        }
    }
}
