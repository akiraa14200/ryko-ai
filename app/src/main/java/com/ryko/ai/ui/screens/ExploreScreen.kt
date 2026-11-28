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
fun ExploreScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Explore", style = MaterialTheme.typography.headlineMedium)
        Text("Anime · Manga · Manhwa · Manhua", color = MaterialTheme.colorScheme.secondary)
        Text("Catalogue search will be connected in Phase 3.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
