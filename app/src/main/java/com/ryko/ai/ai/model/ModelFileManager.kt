package com.ryko.ai.ai.model

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

data class InstalledModel(
    val file: File,
    val displayName: String,
    val sizeBytes: Long
)

class ModelFileManager(context: Context) {
    private val appContext = context.applicationContext
    private val modelDirectory = File(appContext.filesDir, "models")

    suspend fun importGguf(uri: Uri): Result<InstalledModel> = withContext(Dispatchers.IO) {
        var temporary: File? = null
        runCatching {
            modelDirectory.mkdirs()
            val displayName = queryDisplayName(uri) ?: "imported-model.gguf"
            require(displayName.endsWith(".gguf", ignoreCase = true)) {
                "Please select a GGUF model file."
            }

            val safeName = displayName
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(120)
            temporary = File(modelDirectory, "$safeName.part")
            val destination = File(modelDirectory, safeName)

            appContext.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Unable to open the selected file." }
                FileOutputStream(temporary!!).use { output ->
                    input.copyTo(output, bufferSize = 1024 * 1024)
                    output.fd.sync()
                }
            }

            require(temporary!!.length() > 10L * 1024L * 1024L) {
                "The selected file is too small to be a valid language model."
            }
            RandomAccessFile(temporary!!, "r").use { file ->
                val magic = ByteArray(4)
                file.readFully(magic)
                require(magic.contentEquals(byteArrayOf(0x47, 0x47, 0x55, 0x46))) {
                    "This file does not have a valid GGUF header."
                }
            }

            if (destination.exists()) destination.delete()
            check(temporary!!.renameTo(destination)) { "Could not finalize the model file." }

            InstalledModel(destination, safeName, destination.length())
        }.onFailure {
            temporary?.delete()
        }
    }

    suspend fun findInstalledModels(): List<InstalledModel> = withContext(Dispatchers.IO) {
        modelDirectory.listFiles()
            ?.filter { it.isFile && it.extension.equals("gguf", ignoreCase = true) }
            ?.map { InstalledModel(it, it.name, it.length()) }
            ?.sortedBy { it.displayName.lowercase() }
            .orEmpty()
    }

    suspend fun deleteModel(model: InstalledModel): Boolean = withContext(Dispatchers.IO) {
        val canonicalDirectory = modelDirectory.canonicalFile
        val canonicalFile = model.file.canonicalFile
        canonicalFile.parentFile == canonicalDirectory && canonicalFile.delete()
    }

    private fun queryDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) return cursor.getString(index)
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/')
    }
}
