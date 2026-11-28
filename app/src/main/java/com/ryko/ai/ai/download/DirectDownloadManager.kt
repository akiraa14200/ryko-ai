package com.ryko.ai.ai.download

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int
)

class DirectDownloadManager(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    @Volatile private var activeDownloadId: Long? = null

    fun cancelActive() {
        activeDownloadId?.let { manager.remove(it) }
        activeDownloadId = null
    }

    suspend fun download(
        asset: DownloadAsset,
        destinationDirectory: File,
        onProgress: (DownloadProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        require(Uri.parse(asset.url).scheme == "https") { "Only secure HTTPS downloads are allowed." }
        require(asset.fileName.matches(Regex("[A-Za-z0-9._-]{1,120}"))) { "Unsafe download filename." }
        val host = Uri.parse(asset.url).host.orEmpty()
        val allowed = when {
            asset.id.startsWith("qwen") -> host == "huggingface.co"
            else -> host == "raw.githubusercontent.com"
        }
        require(allowed) { "This download source is not in Ryko AI's trusted catalogue." }

        destinationDirectory.mkdirs()
        val finalFile = File(destinationDirectory, asset.fileName)
        val downloadDirectory = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(appContext.filesDir, "downloads")
        downloadDirectory.mkdirs()
        val temporaryFile = File(downloadDirectory, "${asset.id}.download")
        if (temporaryFile.exists()) temporaryFile.delete()

        val available = StatFs(downloadDirectory.absolutePath).availableBytes
        val required = (asset.expectedSizeBytes ?: (5L * 1024L * 1024L)) + 150L * 1024L * 1024L
        require(available >= required) { "Not enough free storage. Keep extra space for verification and installation." }

        val request = DownloadManager.Request(Uri.parse(asset.url))
            .setTitle(asset.title)
            .setDescription("Downloading for offline use")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setAllowedOverRoaming(false)
            .setDestinationUri(Uri.fromFile(temporaryFile))
        val downloadId = manager.enqueue(request)
        activeDownloadId = downloadId

        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
                val status = cursor.use { readStatus(it) }
                onProgress(status.progress)
                when (status.status) {
                    DownloadManager.STATUS_SUCCESSFUL -> break
                    DownloadManager.STATUS_FAILED -> error("Download failed (code ${status.reason}).")
                    DownloadManager.STATUS_PAUSED -> delay(900)
                    DownloadManager.STATUS_PENDING,
                    DownloadManager.STATUS_RUNNING -> delay(500)
                    else -> error("Download stopped unexpectedly.")
                }
            }

            require(temporaryFile.isFile && temporaryFile.length() > 4) {
                "The downloaded file is missing or empty."
            }
            if (asset.sha256 != null) {
                val actual = sha256(temporaryFile)
                require(actual.equals(asset.sha256, ignoreCase = true)) {
                    "SHA-256 verification failed. The file was not installed."
                }
            }
            if (asset.fileName.endsWith(".gguf", ignoreCase = true)) {
                FileInputStream(temporaryFile).use { input ->
                    val magic = ByteArray(4)
                    require(input.read(magic) == 4 && magic.contentEquals(byteArrayOf(0x47, 0x47, 0x55, 0x46))) {
                        "Downloaded file is not a valid GGUF model."
                    }
                }
            }
            val staging = File(destinationDirectory, "${asset.fileName}.part")
            temporaryFile.copyTo(staging, overwrite = true)
            FileOutputStream(staging, true).use { it.fd.sync() }
            if (finalFile.exists()) finalFile.delete()
            check(staging.renameTo(finalFile)) { "Could not move the verified download into app storage." }
            finalFile
        } catch (error: Throwable) {
            manager.remove(downloadId)
            throw error
        } finally {
            if (activeDownloadId == downloadId) activeDownloadId = null
            if (temporaryFile.exists()) temporaryFile.delete()
        }
    }

    private data class Status(val status: Int, val reason: Int, val progress: DownloadProgress)

    private fun readStatus(cursor: Cursor): Status {
        if (!cursor.moveToFirst()) error("Download task was not found.")
        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
        val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
        val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
        val percent = if (total > 0) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
        return Status(status, reason, DownloadProgress(downloaded, total, percent))
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count <= 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
