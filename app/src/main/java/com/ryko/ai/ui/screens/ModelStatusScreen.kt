package com.ryko.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ryko.ai.ai.download.DirectDownloadManager
import com.ryko.ai.ai.download.DownloadAsset
import com.ryko.ai.ai.download.DownloadCatalog
import com.ryko.ai.ai.knowledge.IntelligencePackManager
import com.ryko.ai.ai.model.DeviceMemoryProfile
import com.ryko.ai.ai.model.InstalledModel
import com.ryko.ai.ai.model.ModelFileManager
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun ModelStatusScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fileManager = remember(context) { ModelFileManager(context) }
    val downloadManager = remember(context) { DirectDownloadManager(context) }
    val packManager = remember(context) { IntelligencePackManager(context) }
    val memory = remember(context) { DeviceMemoryProfile.read(context) }
    var models by remember { mutableStateOf<List<InstalledModel>>(emptyList()) }
    var installedPacks by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var status by remember { mutableStateOf("Choose a model or intelligence pack to download.") }
    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(0) }

    suspend fun refreshInventory() {
        models = fileManager.findInstalledModels()
        installedPacks = packManager.installedPacks()
    }

    LaunchedEffect(fileManager, packManager) { refreshInventory() }

    fun startDownload(asset: DownloadAsset, isPack: Boolean) {
        if (activeDownloadId != null) return
        scope.launch {
            activeDownloadId = asset.id
            progress = 0
            status = "Starting ${asset.title}…"
            try {
                if (isPack) {
                    val count = packManager.downloadAndInstall(asset) { progress = it }
                    status = "Installed ${asset.title} · $count knowledge entries indexed offline."
                } else {
                    downloadManager.download(asset, File(context.filesDir, "models")) {
                        progress = it.percent
                    }
                    status = "Verified and installed ${asset.title}."
                }
                refreshInventory()
            } catch (error: Exception) {
                status = error.message ?: "Download could not be completed."
            } finally {
                activeDownloadId = null
                progress = 0
            }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                status = "Importing model into private app storage…"
                val result = fileManager.importGguf(uri)
                result.onSuccess {
                    status = "Imported ${it.displayName}. Runtime loading is the next integration step."
                    refreshInventory()
                }.onFailure {
                    status = it.message ?: "Model import failed."
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("AI Control Centre", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Download models and offline knowledge directly to this device.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Device memory", style = MaterialTheme.typography.titleLarge)
                    Text("Total RAM: ${formatBytes(memory.totalRamBytes)}")
                    Text("Available now: ${formatBytes(memory.availableRamBytes)}")
                    Text("App memory class: ${memory.appMemoryClassMb} MB")
                    Text(
                        if (memory.isLowMemoryDevice) "Android reports this as a low-memory device."
                        else "Android does not classify this as a low-memory device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Text("Download AI models", style = MaterialTheme.typography.titleLarge)
            Text(
                "Models run locally after the inference runtime is connected. Downloads are verified before installation.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(DownloadCatalog.models, key = { it.id }) { asset ->
            val installed = models.any { it.displayName == asset.fileName }
            DownloadAssetCard(
                asset = asset,
                installed = installed,
                active = activeDownloadId == asset.id,
                progress = if (activeDownloadId == asset.id) progress else 0,
                enabled = activeDownloadId == null,
                onDownload = { startDownload(asset, false) },
                onDelete = {
                    scope.launch {
                        models.firstOrNull { it.displayName == asset.fileName }?.let {
                            fileManager.deleteModel(it)
                        }
                        refreshInventory()
                        status = "Removed ${asset.title}."
                    }
                },
                onCancel = { downloadManager.cancelActive() }
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Import an existing GGUF", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    enabled = activeDownloadId == null
                ) { Text("Import") }
            }
        }
        item {
            Text("Intelligence Packs", style = MaterialTheme.typography.titleLarge)
            Text(
                "Small, searchable knowledge libraries stored on-device. They provide facts and context; they do not retrain model weights.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(DownloadCatalog.intelligencePacks, key = { it.id }) { asset ->
            val installed = installedPacks.any { it.first == asset.id }
            DownloadAssetCard(
                asset = asset,
                installed = installed,
                active = activeDownloadId == asset.id,
                progress = if (activeDownloadId == asset.id) progress else 0,
                enabled = activeDownloadId == null,
                onDownload = { startDownload(asset, true) },
                onDelete = {
                    packManager.removePack(asset.id)
                    scope.launch { refreshInventory() }
                    status = "Removed ${asset.title} from local knowledge."
                },
                onCancel = { packManager.cancelActiveDownload() }
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Download status", style = MaterialTheme.typography.titleMedium)
                    Text(status)
                    if (activeDownloadId != null) {
                        LinearProgressIndicator(
                            progress = progress / 100f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("$progress%")
                    }
                    Text(
                        "Installed models: ${models.size} · Intelligence packs: ${installedPacks.size}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Text(
                "Note: model files can be downloaded now, but real chat generation still requires the llama.cpp runtime integration. Local pack indexing is ready; connecting retrieval to chat is part of that integration.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DownloadAssetCard(
    asset: DownloadAsset,
    installed: Boolean,
    active: Boolean,
    progress: Int,
    enabled: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    Card {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(asset.title, style = MaterialTheme.typography.titleMedium)
            Text(asset.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(asset.sizeLabel, style = MaterialTheme.typography.labelMedium)
            if (active) {
                LinearProgressIndicator(progress = progress / 100f, modifier = Modifier.fillMaxWidth())
                Text("Downloading… $progress%")
                OutlinedButton(onClick = onCancel) { Text("Cancel download") }
            } else if (installed) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Installed", color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = onDelete) { Text("Remove") }
                }
            } else {
                Button(onClick = onDownload, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text("Download")
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}
