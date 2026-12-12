package com.example.engine

import android.content.Context
import android.util.Log
import com.example.data.DocFormat
import com.example.data.DocumentEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max

data class DriveItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val isFolder: Boolean = false,
    val modifiedTime: String = ""
)

data class DriveBreadcrumb(
    val id: String,
    val name: String
)

data class DriveUserProfile(
    val email: String,
    val displayName: String = "",
    val photoUrl: String = ""
)

data class DriveSyncedAnnotation(
    val uid: String,
    val pageIndex: Int,
    val type: String,
    val colorArgb: Long,
    val xNorm: Float,
    val yNorm: Float,
    val widthNorm: Float,
    val heightNorm: Float,
    val strokePointsJson: String = "",
    val textContent: String = "",
    val extraPathOrLabel: String = "",
    val createdAt: Long = 0L
)

data class DriveAnnotationSyncPayload(
    val revision: Long,
    val senderDeviceId: String,
    val bakedPdfModifiedTime: String = "",
    val bakedUids: Set<String> = emptySet(),
    val annotations: List<DriveSyncedAnnotation> = emptyList()
)

/**
 * Direct Google Drive REST API v3 client for browsing folders, opening PDFs,
 * syncing entire Google Drive folders into FolioPDF, and two-way ultra-fast
 * live highlight sync across multiple devices.
 */
object GoogleDriveEngine {
    private const val TAG = "GoogleDriveEngine"
    const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive"
    const val MIME_FOLDER = "application/vnd.google-apps.folder"
    private const val MIME_GOOGLE_DOC = "application/vnd.google-apps.document"
    private const val MIME_GOOGLE_SHEET = "application/vnd.google-apps.spreadsheet"
    private const val MIME_GOOGLE_SLIDE = "application/vnd.google-apps.presentation"
    private const val SYNC_FOLDER_NAME = ".FolioPDF_Sync"
    private const val SYNC_FILE_PREFIX = "folio_sync_"
    const val BACKUP_PARENT_FOLDER = "Backup"
    const val FOLIO_ROOT_FOLDER = "FolioPDF"
    const val FOLIO_ROOT_DISPLAY_PATH = "Backup/FolioPDF"

    // Fast in-memory cache of driveFileId -> sidecarJsonFileId & scoped Backup/FolioPDF folder IDs
    private val sidecarIdCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile
    private var cachedSyncFolderId: String? = null
    @Volatile
    private var cachedBackupFolderId: String? = null
    @Volatile
    private var cachedFolioRootFolderId: String? = null

    fun clearAccountCaches() {
        sidecarIdCache.clear()
        cachedSyncFolderId = null
        cachedBackupFolderId = null
        cachedFolioRootFolderId = null
    }

    /**
     * Finds or creates a single subfolder directly inside [parentId].
     */
    private fun findOrCreateChildFolder(
        accessToken: String,
        parentId: String,
        folderName: String
    ): Result<String> {
        return try {
            val safeName = folderName.replace("'", "\\'")
            val safeParent = parentId.replace("'", "\\'")
            val q = URLEncoder.encode(
                "name = '$safeName' and '$safeParent' in parents and mimeType = '$MIME_FOLDER' and trashed = false",
                "UTF-8"
            )
            val listUrl = "https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)&pageSize=1&orderBy=createdTime"
            val conn = (URL(listUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            val existingId = try {
                val code = conn.responseCode
                if (code == 401) {
                    return Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(body).optJSONArray("files")?.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
                } else {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "Folder lookup '$folderName' failed ($code): $err")
                    return Result.failure(IllegalStateException("Google Drive error ($code)"))
                }
            } finally {
                conn.disconnect()
            }
            if (!existingId.isNullOrBlank()) {
                return Result.success(existingId)
            }

            // Create folder strictly inside parentId
            val createConn = (URL("https://www.googleapis.com/drive/v3/files?fields=id").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val meta = JSONObject().apply {
                    put("name", folderName)
                    put("mimeType", MIME_FOLDER)
                    put("parents", JSONArray().put(parentId))
                }.toString().toByteArray(Charsets.UTF_8)
                createConn.outputStream.use { it.write(meta) }
                val code = createConn.responseCode
                if (code == 401) {
                    return Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code !in 200..299) {
                    val err = createConn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "Folder create '$folderName' failed ($code): $err")
                    return Result.failure(IllegalStateException("Could not create $folderName folder ($code)"))
                }
                val body = createConn.inputStream.bufferedReader().use { it.readText() }
                val newId = JSONObject(body).optString("id")
                if (newId.isBlank()) Result.failure(IllegalStateException("Google Drive did not return folder ID."))
                else Result.success(newId)
            } finally {
                createConn.disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resolve folder '$folderName'", e)
            Result.failure(e)
        }
    }

    /**
     * Strictly resolves (or creates) `Backup/FolioPDF` in Google Drive.
     * FolioPDF ONLY accesses files and subfolders inside `Backup/FolioPDF`.
     */
    suspend fun ensureFolioBackupRootFolder(accessToken: String): Result<String> = withContext(Dispatchers.IO) {
        cachedFolioRootFolderId?.let { return@withContext Result.success(it) }
        val backupId = cachedBackupFolderId ?: findOrCreateChildFolder(accessToken, "root", BACKUP_PARENT_FOLDER)
            .getOrElse { return@withContext Result.failure(it) }
            .also { cachedBackupFolderId = it }
        val folioId = findOrCreateChildFolder(accessToken, backupId, FOLIO_ROOT_FOLDER)
            .getOrElse { return@withContext Result.failure(it) }
            .also { cachedFolioRootFolderId = it }
        Result.success(folioId)
    }

    suspend fun fetchAccountProfile(accessToken: String): Result<DriveUserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://www.googleapis.com/drive/v3/about?fields=user(emailAddress,displayName,photoLink)")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            if (code !in 200..299) {
                error("Profile lookup failed ($code)")
            }
            val user = JSONObject(body).optJSONObject("user") ?: error("Missing user profile")
            val email = user.optString("emailAddress", "").trim()
            if (email.isBlank()) error("Missing email address")
            DriveUserProfile(
                email = email,
                displayName = user.optString("displayName", "").trim(),
                photoUrl = user.optString("photoLink", "").trim()
            )
        }
    }

    private val SUPPORTED_MIME_TYPES = setOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/epub+zip",
        "text/plain",
        MIME_GOOGLE_DOC,
        MIME_GOOGLE_SHEET,
        MIME_GOOGLE_SLIDE
    )

    private val SUPPORTED_EXTENSIONS = setOf("pdf", "docx", "xlsx", "pptx", "epub", "txt")

    fun isSupportedDocument(item: DriveItem): Boolean {
        if (item.isFolder) return false
        if (item.name.startsWith(SYNC_FILE_PREFIX) && item.name.endsWith(".json")) return false
        if (item.mimeType in SUPPORTED_MIME_TYPES) return true
        val ext = item.name.substringAfterLast('.', "").lowercase()
        return ext in SUPPORTED_EXTENSIONS
    }

    fun isEditableDrivePdf(item: DriveItem): Boolean {
        if (item.isFolder) return false
        if (item.mimeType in setOf(MIME_GOOGLE_DOC, MIME_GOOGLE_SHEET, MIME_GOOGLE_SLIDE)) return false
        return item.mimeType == "application/pdf" || item.name.substringAfterLast('.', "").lowercase() == "pdf"
    }

    /**
     * Lists folders and supported documents directly inside the given Google Drive folder,
     * strictly restricted to `Backup/FolioPDF` and its subfolders (never lists My Drive root).
     */
    suspend fun listFolderChildren(
        accessToken: String,
        folderId: String = ""
    ): Result<List<DriveItem>> = withContext(Dispatchers.IO) {
        try {
            val resolvedFolderId = if (folderId.isBlank() || folderId == "root") {
                ensureFolioBackupRootFolder(accessToken).getOrElse { return@withContext Result.failure(it) }
            } else {
                folderId
            }
            val safeFolderId = resolvedFolderId.replace("'", "\\'")
            val query = "'$safeFolderId' in parents and trashed = false"
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            val fields = URLEncoder.encode("files(id,name,mimeType,size,modifiedTime)", "UTF-8")
            val orderBy = URLEncoder.encode("folder,name", "UTF-8")
            val endpoint = "https://www.googleapis.com/drive/v3/files" +
                "?q=$encodedQ&fields=$fields&orderBy=$orderBy&pageSize=100&supportsAllDrives=true&includeItemsFromAllDrives=true"

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code == 401) {
                    return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code !in 200..299) {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "Drive list error $code: $errText")
                    return@withContext Result.failure(IllegalStateException("Google Drive error ($code)"))
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val arr = root.optJSONArray("files") ?: JSONArray()
                val items = mutableListOf<DriveItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val mime = obj.optString("mimeType")
                    val size = obj.optString("size", "0").toLongOrNull() ?: 0L
                    val modTime = obj.optString("modifiedTime", "")
                    val isFolder = mime == MIME_FOLDER
                    if (isFolder && name == SYNC_FOLDER_NAME) continue
                    val item = DriveItem(
                        id = id,
                        name = name,
                        mimeType = mime,
                        sizeBytes = size,
                        isFolder = isFolder,
                        modifiedTime = modTime
                    )
                    if (isFolder || isSupportedDocument(item)) {
                        items.add(item)
                    }
                }
                Result.success(items)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to list Google Drive folder $folderId", e)
            Result.failure(e)
        }
    }

    // --- Ultra-Fast Live Highlight Sidecar Sync (~2KB JSON, ~150-300ms round-trip) ---

    private fun sidecarFileName(driveFileId: String): String = "$SYNC_FILE_PREFIX$driveFileId.json"

    private fun findOrCreateSyncFolder(accessToken: String): String? {
        cachedSyncFolderId?.let { return it }
        return try {
            // Keep .FolioPDF_Sync strictly inside Backup/FolioPDF so FolioPDF never writes outside it
            val backupId = cachedBackupFolderId ?: findOrCreateChildFolder(accessToken, "root", BACKUP_PARENT_FOLDER)
                .getOrNull()?.also { cachedBackupFolderId = it } ?: return null
            val folioRootId = cachedFolioRootFolderId ?: findOrCreateChildFolder(accessToken, backupId, FOLIO_ROOT_FOLDER)
                .getOrNull()?.also { cachedFolioRootFolderId = it } ?: return null
            val syncId = findOrCreateChildFolder(accessToken, folioRootId, SYNC_FOLDER_NAME).getOrNull()
            if (!syncId.isNullOrBlank()) cachedSyncFolderId = syncId
            syncId
        } catch (e: Exception) {
            Log.w(TAG, "Sync folder lookup/create failed", e)
            null
        }
    }

    /**
     * Checks the remote sidecar file ID and modifiedTime in a single tiny (~100 byte) request.
     * Returns Pair(sidecarFileId, modifiedTime) or null if no sidecar exists yet.
     */
    suspend fun checkSyncSidecarMeta(
        accessToken: String,
        driveFileId: String
    ): Result<Pair<String, String>?> = withContext(Dispatchers.IO) {
        try {
            val cachedId = sidecarIdCache[driveFileId]
            if (cachedId != null) {
                val url = "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(cachedId, "UTF-8")}?fields=id,modifiedTime,trashed"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                try {
                    val code = conn.responseCode
                    if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                    if (code == 404) {
                        sidecarIdCache.remove(driveFileId)
                    } else if (code in 200..299) {
                        val obj = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                        if (obj.optBoolean("trashed", false)) {
                            sidecarIdCache.remove(driveFileId)
                        } else {
                            return@withContext Result.success(cachedId to obj.optString("modifiedTime", ""))
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }

            val fileName = sidecarFileName(driveFileId).replace("'", "\\'")
            val q = URLEncoder.encode("name = '$fileName' and trashed = false", "UTF-8")
            val url = "https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,modifiedTime)&pageSize=1"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                if (code !in 200..299) return@withContext Result.success(null)
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val first = JSONObject(body).optJSONArray("files")?.optJSONObject(0)
                    ?: return@withContext Result.success(null)
                val id = first.optString("id")
                val modTime = first.optString("modifiedTime", "")
                if (id.isNotBlank()) {
                    sidecarIdCache[driveFileId] = id
                    Result.success(id to modTime)
                } else {
                    Result.success(null)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Pushes lightweight annotation JSON (~2 KB) to Google Drive for instant multi-device highlight sync.
     * Returns the new sidecar modifiedTime on success.
     */
    suspend fun pushAnnotationSyncJson(
        accessToken: String,
        driveFileId: String,
        payload: DriveAnnotationSyncPayload
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val jsonBytes = serializeSyncPayload(payload).toByteArray(Charsets.UTF_8)
            var sidecarId = sidecarIdCache[driveFileId]
            if (sidecarId == null) {
                sidecarId = checkSyncSidecarMeta(accessToken, driveFileId).getOrNull()?.first
            }

            if (sidecarId != null) {
                val endpoint = "https://www.googleapis.com/upload/drive/v3/files/${URLEncoder.encode(sidecarId, "UTF-8")}?uploadType=media&fields=id,modifiedTime"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    try {
                        requestMethod = "PATCH"
                    } catch (_: Exception) {
                        requestMethod = "POST"
                        setRequestProperty("X-HTTP-Method-Override", "PATCH")
                    }
                    doOutput = true
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setFixedLengthStreamingMode(jsonBytes.size)
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                try {
                    conn.outputStream.use { it.write(jsonBytes) }
                    val code = conn.responseCode
                    if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                    if (code == 403) return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to grant edit & sync permission."))
                    if (code in 200..299) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        return@withContext Result.success(JSONObject(body).optString("modifiedTime", ""))
                    }
                    if (code == 404) {
                        sidecarIdCache.remove(driveFileId)
                    } else {
                        return@withContext Result.failure(IllegalStateException("Fast sync failed ($code)"))
                    }
                } finally {
                    conn.disconnect()
                }
            }

            // Create new sidecar JSON file via multipart upload
            val syncFolderId = findOrCreateSyncFolder(accessToken)
            val boundary = "folio_sync_boundary_${System.currentTimeMillis()}"
            val metaJson = JSONObject().apply {
                put("name", sidecarFileName(driveFileId))
                put("mimeType", "application/json")
                if (!syncFolderId.isNullOrBlank()) {
                    put("parents", JSONArray().put(syncFolderId))
                }
            }.toString()

            val multipartBody = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metaJson).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(String(jsonBytes, Charsets.UTF_8)).append("\r\n")
                append("--").append(boundary).append("--\r\n")
            }.toByteArray(Charsets.UTF_8)

            val createConn = (URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,modifiedTime").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 12_000
                setFixedLengthStreamingMode(multipartBody.size)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            try {
                createConn.outputStream.use { it.write(multipartBody) }
                val code = createConn.responseCode
                if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                if (code == 403) return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to grant edit & sync permission."))
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Fast sync create failed ($code)"))
                }
                val obj = JSONObject(createConn.inputStream.bufferedReader().use { it.readText() })
                val newId = obj.optString("id")
                if (newId.isNotBlank()) sidecarIdCache[driveFileId] = newId
                Result.success(obj.optString("modifiedTime", ""))
            } finally {
                createConn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fast sidecar push failed for $driveFileId", e)
            Result.failure(e)
        }
    }

    /**
     * Downloads and parses the lightweight sidecar JSON (~2 KB) for instant live highlights on Device 2.
     */
    suspend fun fetchAnnotationSyncJson(
        accessToken: String,
        sidecarFileId: String
    ): Result<DriveAnnotationSyncPayload> = withContext(Dispatchers.IO) {
        try {
            val endpoint = "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(sidecarFileId, "UTF-8")}?alt=media"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 8_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                if (code !in 200..299) return@withContext Result.failure(IllegalStateException("Sync fetch failed ($code)"))
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                Result.success(deserializeSyncPayload(body))
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads a local PDF strictly inside `Backup/FolioPDF` (or a subfolder inside it)
     * and returns Pair(driveFileId, modifiedTime).
     */
    suspend fun uploadNewPdfToGoogleDrive(
        accessToken: String,
        localPdfFile: File,
        title: String,
        targetFolderId: String? = null
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        if (!localPdfFile.exists() || localPdfFile.length() == 0L) {
            return@withContext Result.failure(IllegalStateException("PDF file not found."))
        }
        try {
            val parentFolderId = targetFolderId?.takeIf { it.isNotBlank() && it != "root" }
                ?: ensureFolioBackupRootFolder(accessToken).getOrElse { return@withContext Result.failure(it) }
            val fileName = if (title.endsWith(".pdf", ignoreCase = true)) title else "$title.pdf"
            val boundary = "folio_pdf_upload_${System.currentTimeMillis()}"
            val metaPart = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(JSONObject().apply {
                    put("name", fileName)
                    put("mimeType", "application/pdf")
                    put("parents", JSONArray().put(parentFolderId))
                }.toString())
                append("\r\n--").append(boundary).append("\r\n")
                append("Content-Type: application/pdf\r\n\r\n")
            }.toByteArray(Charsets.UTF_8)
            val tailPart = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
            val totalBytes = metaPart.size.toLong() + localPdfFile.length() + tailPart.size.toLong()

            val conn = (URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,modifiedTime").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setFixedLengthStreamingMode(totalBytes)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                setRequestProperty("Accept", "application/json")
            }
            try {
                conn.outputStream.use { out ->
                    out.write(metaPart)
                    localPdfFile.inputStream().use { it.copyTo(out) }
                    out.write(tailPart)
                }
                val code = conn.responseCode
                if (code == 401) return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                if (code == 403) return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to grant upload permission."))
                if (code !in 200..299) {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "New PDF Drive upload failed $code: $errText")
                    return@withContext Result.failure(IllegalStateException("Upload to Google Drive failed ($code)"))
                }
                val obj = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val newId = obj.optString("id")
                val modTime = obj.optString("modifiedTime", "")
                if (newId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Google Drive did not return a file ID."))
                }
                Result.success(newId to modTime)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload new PDF to Drive", e)
            Result.failure(e)
        }
    }

    private fun serializeSyncPayload(payload: DriveAnnotationSyncPayload): String {
        val root = JSONObject().apply {
            put("rev", payload.revision)
            put("dev", payload.senderDeviceId)
            put("bakedAt", payload.bakedPdfModifiedTime)
            put("bakedUids", JSONArray().apply { payload.bakedUids.forEach { put(it) } })
            put("anns", JSONArray().apply {
                payload.annotations.forEach { a ->
                    put(JSONObject().apply {
                        put("u", a.uid)
                        put("p", a.pageIndex)
                        put("t", a.type)
                        put("c", a.colorArgb)
                        put("x", a.xNorm.toDouble())
                        put("y", a.yNorm.toDouble())
                        put("w", a.widthNorm.toDouble())
                        put("h", a.heightNorm.toDouble())
                        if (a.strokePointsJson.isNotEmpty()) put("s", a.strokePointsJson)
                        if (a.textContent.isNotEmpty()) put("txt", a.textContent)
                        if (a.extraPathOrLabel.isNotEmpty()) put("ex", a.extraPathOrLabel)
                        put("ca", a.createdAt)
                    })
                }
            })
        }
        return root.toString()
    }

    private fun deserializeSyncPayload(json: String): DriveAnnotationSyncPayload {
        val root = JSONObject(json)
        val bakedArr = root.optJSONArray("bakedUids") ?: JSONArray()
        val bakedSet = buildSet {
            for (i in 0 until bakedArr.length()) {
                val u = bakedArr.optString(i)
                if (u.isNotBlank()) add(u)
            }
        }
        val annsArr = root.optJSONArray("anns") ?: JSONArray()
        val anns = buildList {
            for (i in 0 until annsArr.length()) {
                val o = annsArr.optJSONObject(i) ?: continue
                add(
                    DriveSyncedAnnotation(
                        uid = o.optString("u"),
                        pageIndex = o.optInt("p", 0),
                        type = o.optString("t"),
                        colorArgb = o.optLong("c", 0xCCFFCA00L),
                        xNorm = o.optDouble("x", 0.1).toFloat(),
                        yNorm = o.optDouble("y", 0.1).toFloat(),
                        widthNorm = o.optDouble("w", 0.2).toFloat(),
                        heightNorm = o.optDouble("h", 0.04).toFloat(),
                        strokePointsJson = o.optString("s", ""),
                        textContent = o.optString("txt", ""),
                        extraPathOrLabel = o.optString("ex", ""),
                        createdAt = o.optLong("ca", 0L)
                    )
                )
            }
        }
        return DriveAnnotationSyncPayload(
            revision = root.optLong("rev", 0L),
            senderDeviceId = root.optString("dev", ""),
            bakedPdfModifiedTime = root.optString("bakedAt", ""),
            bakedUids = bakedSet,
            annotations = anns
        )
    }

    /**
     * Fetches the current remote modifiedTime for a Google Drive file so FolioPDF can
     * detect highlights/edits uploaded from another device.
     */
    suspend fun fetchDriveFileModifiedTime(
        accessToken: String,
        driveFileId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val encodedId = URLEncoder.encode(driveFileId, "UTF-8")
            val endpoint = "https://www.googleapis.com/drive/v3/files/$encodedId?fields=id,modifiedTime&supportsAllDrives=true"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                if (code == 401) {
                    return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Drive metadata check failed ($code)"))
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val modTime = JSONObject(body).optString("modifiedTime", "")
                Result.success(modTime)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to check remote modifiedTime for $driveFileId", e)
            Result.failure(e)
        }
    }

    /**
     * Downloads the latest bytes of a Google Drive PDF directly into [targetFile] atomically
     * via a temporary file so interrupted transfers never corrupt local files.
     */
    suspend fun downloadDriveFileOverwrite(
        accessToken: String,
        driveFileId: String,
        targetFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val tmpFile = File(targetFile.parentFile ?: targetFile.absoluteFile.parentFile, "${targetFile.name}.sync.tmp")
        try {
            val encodedId = URLEncoder.encode(driveFileId, "UTF-8")
            val endpoint = "https://www.googleapis.com/drive/v3/files/$encodedId?alt=media&supportsAllDrives=true"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code == 401) {
                    return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Drive download failed ($code)"))
                }
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                }
            } finally {
                conn.disconnect()
            }

            if (!tmpFile.exists() || tmpFile.length() == 0L) {
                runCatching { tmpFile.delete() }
                return@withContext Result.failure(IllegalStateException("Downloaded Drive PDF was empty."))
            }
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            runCatching { tmpFile.delete() }
            Log.e(TAG, "Failed to pull latest Drive PDF $driveFileId", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads an auto-saved local PDF back to the existing Google Drive file ID so
     * highlights, underlines, strikethroughs, and edits sync immediately across all devices.
     * Returns the new Drive `modifiedTime` on success.
     */
    suspend fun uploadPdfUpdateToDrive(
        accessToken: String,
        driveFileId: String,
        localPdfFile: File
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!localPdfFile.exists() || localPdfFile.length() == 0L) {
            return@withContext Result.failure(IllegalStateException("Local PDF file not found for Drive upload."))
        }
        try {
            val encodedId = URLEncoder.encode(driveFileId, "UTF-8")
            val endpoint = "https://www.googleapis.com/upload/drive/v3/files/$encodedId" +
                "?uploadType=media&supportsAllDrives=true&fields=id,modifiedTime"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                try {
                    requestMethod = "PATCH"
                } catch (_: Exception) {
                    requestMethod = "POST"
                    setRequestProperty("X-HTTP-Method-Override", "PATCH")
                }
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setFixedLengthStreamingMode(localPdfFile.length())
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/pdf")
                setRequestProperty("Accept", "application/json")
            }
            try {
                localPdfFile.inputStream().use { input ->
                    conn.outputStream.use { output -> input.copyTo(output) }
                }
                val code = conn.responseCode
                if (code == 401) {
                    return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code == 403) {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "Drive upload 403: $errText")
                    return@withContext Result.failure(IllegalStateException("Reconnect Google Drive to grant edit & sync permission."))
                }
                if (code !in 200..299) {
                    val errText = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    Log.e(TAG, "Drive upload error $code: $errText")
                    return@withContext Result.failure(IllegalStateException("Drive sync failed ($code)"))
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val newModTime = JSONObject(body).optString("modifiedTime", "")
                Result.success(newModTime)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload PDF update to Google Drive ($driveFileId)", e)
            Result.failure(e)
        }
    }

    /**
     * Downloads a Google Drive document (or exports a Google Doc/Sheet/Slide as PDF)
     * directly into FolioPDF's library storage and returns a ready DocumentEntity.
     */
    suspend fun downloadDriveItemToDocument(
        context: Context,
        accessToken: String,
        item: DriveItem,
        folderName: String
    ): Result<DocumentEntity> = withContext(Dispatchers.IO) {
        try {
            val isGoogleWorkspaceDoc = item.mimeType in setOf(MIME_GOOGLE_DOC, MIME_GOOGLE_SHEET, MIME_GOOGLE_SLIDE)
            val endpoint = if (isGoogleWorkspaceDoc) {
                "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(item.id, "UTF-8")}/export?mimeType=application/pdf"
            } else {
                "https://www.googleapis.com/drive/v3/files/${URLEncoder.encode(item.id, "UTF-8")}?alt=media&supportsAllDrives=true"
            }

            val format = if (isGoogleWorkspaceDoc) {
                DocFormat.PDF
            } else {
                when (item.name.substringAfterLast('.', "").lowercase()) {
                    "pdf" -> DocFormat.PDF
                    "docx" -> DocFormat.DOCX
                    "xlsx" -> DocFormat.XLSX
                    "pptx" -> DocFormat.PPTX
                    "epub" -> DocFormat.EPUB
                    "txt" -> DocFormat.TXT
                    else -> if (item.mimeType == "application/pdf") DocFormat.PDF else DocFormat.PDF
                }
            }

            val cleanTitle = item.name.substringBeforeLast('.').ifBlank { item.name }
            val safeFilePrefix = cleanTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetFile = File(
                PdfCoreEngine.getLibraryDir(context),
                "gdrive_${item.id.take(12)}_${safeFilePrefix}.${format.extension}"
            )

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            try {
                val code = conn.responseCode
                if (code == 401) {
                    return@withContext Result.failure(IllegalStateException("Google Drive session expired. Please reconnect."))
                }
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Download failed ($code) for ${item.name}"))
                }
                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                }
            } finally {
                conn.disconnect()
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Downloaded file was empty."))
            }

            // Only real PDF files on Drive support direct in-place PDF media PATCH write-back
            val syncableDriveFileId = if (isEditableDrivePdf(item)) item.id else ""

            val doc = when (format) {
                DocFormat.PDF -> {
                    val pages = max(1, PdfCoreEngine.getPdfPageCount(targetFile))
                    val initialOcr = PdfCoreEngine.extractFullPdfTextViaOcr(targetFile, maxPages = 3)
                    DocumentEntity(
                        title = cleanTitle,
                        filePath = targetFile.absolutePath,
                        format = format.name,
                        folderName = folderName,
                        fileSizeBytes = targetFile.length(),
                        pageCount = pages,
                        extractedTextCache = initialOcr,
                        driveFileId = syncableDriveFileId,
                        driveModifiedTime = item.modifiedTime
                    )
                }
                else -> {
                    val parsed = AllDocumentParser.parseNonPdfDocument(targetFile, format)
                    val tocArr = JSONArray().apply {
                        parsed.tocEntries.forEach { (t, p) ->
                            put(JSONObject().apply { put("title", t); put("page", p) })
                        }
                    }
                    val combined = parsed.pages.mapIndexed { idx, txt ->
                        "--- Page ${idx + 1} ---\n$txt"
                    }.joinToString("\n\n")
                    DocumentEntity(
                        title = cleanTitle,
                        filePath = targetFile.absolutePath,
                        format = format.name,
                        folderName = folderName,
                        fileSizeBytes = targetFile.length(),
                        pageCount = max(1, parsed.pages.size),
                        extractedTextCache = combined,
                        tocJson = tocArr.toString(),
                        driveFileId = syncableDriveFileId,
                        driveModifiedTime = item.modifiedTime
                    )
                }
            }
            Result.success(doc)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download Drive file ${item.name}", e)
            Result.failure(e)
        }
    }
}
