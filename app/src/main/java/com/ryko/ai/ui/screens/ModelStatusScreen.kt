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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ryko.ai.ai.model.DeviceMemoryProfile
import com.ryko.ai.ai.model.InstalledModel
import com.ryko.ai.ai.model.ModelFileManager
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ModelStatusScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fileManager = remember(context) { ModelFileManager(context) }
    val memory = remember(context) { DeviceMemoryProfile.read(context) }
    var models by remember { mutableStateOf<List<InstalledModel>>(emptyList()) }
    var status by remember { mutableStateOf("No model imported yet.") }
    var importing by remember { mutableStateOf(false) }

    suspend fun refreshModels() {
        models = fileManager.findInstalledModels()
    }

    LaunchedEffect(fileManager) { refreshModels() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                status = "Importing model into private app storage…"
                val result = fileManager.importGguf(uri)
                result.onSuccess {
                    status = "Imported ${it.displayName}. Runtime integration is the next step."
                    refreshModels()
                }.onFailure {
                    status = it.message ?: "Model import failed."
                }
                importing = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("AI Control Centre", style = MaterialTheme.typography.headlineMedium)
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
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local model files", style = MaterialTheme.typography.titleLarge)
                    Text("Import a GGUF file. It is copied into Ryko AI's private storage and is not uploaded.")
                    Button(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !importing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (importing) "Importing…" else "Import GGUF model")
                    }
                    Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Text("Installed models (${models.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (models.isEmpty()) {
            item {
                Text("No GGUF model files found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(models, key = { it.file.name }) { model ->
                Card {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(model.displayName, style = MaterialTheme.typography.bodyLarge)
                            Text(formatBytes(model.sizeBytes), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                fileManager.deleteModel(model)
                                refreshModels()
                                status = "Model file deleted."
                            }
                        }) { Text("Delete") }
                    }
                }
            }
        }
        item {
            Text(
                "Model import is ready; actual text generation is not enabled yet. Ryko AI will validate and benchmark compatible models before loading them.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
