package com.ryko.ai.ai.knowledge

import android.content.Context
import com.ryko.ai.ai.download.DirectDownloadManager
import com.ryko.ai.ai.download.DownloadAsset
import java.io.File

class IntelligencePackManager(context: Context) {
    private val appContext = context.applicationContext
    private val downloader = DirectDownloadManager(appContext)
    private val database = IntelligencePackDatabase(appContext)
    private val packDirectory = File(appContext.filesDir, "intelligence-packs")

    suspend fun downloadAndInstall(
        asset: DownloadAsset,
        onProgress: (Int) -> Unit
    ): Int {
        require(asset.id in setOf("anime-foundations", "manga-webtoon-guide", "storytelling-genres")) {
            "Unknown intelligence pack."
        }
        val file = downloader.download(asset, packDirectory) { onProgress(it.percent) }
        return try {
            database.installPack(file.readText(Charsets.UTF_8), asset.id)
        } catch (error: Throwable) {
            file.delete()
            throw error
        }
    }

    fun cancelActiveDownload() = downloader.cancelActive()

    fun installedPacks(): List<Pair<String, String>> = database.installedPacks()

    fun removePack(packId: String) {
        database.removePack(packId)
        File(packDirectory, "$packId.json").delete()
    }

    fun search(query: String): List<PackSearchResult> = database.search(query)

    fun buildKnowledgeContext(query: String, maxCharacters: Int = 5000): String {
        val results = search(query)
        if (results.isEmpty()) return ""
        return results.joinToString("\n\n") { result ->
            "Title: ${result.title}\nKnowledge: ${result.content}\nSource: ${result.sourceName}"
        }.take(maxCharacters)
    }
}
