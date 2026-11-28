package com.ryko.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ChatScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Chat", style = MaterialTheme.typography.headlineMedium)
        Text("The chat interface foundation is ready.", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Real model inference will be enabled in Phase 2. This screen does not pretend the preview runtime is a working AI model.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
