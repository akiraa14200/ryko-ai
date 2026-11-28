package com.ryko.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RykoColors = darkColorScheme(
    primary = Color(0xFFB8D4FF),
    onPrimary = Color(0xFF10233B),
    secondary = Color(0xFF9DDCC7),
    background = Color(0xFF0B1018),
    surface = Color(0xFF121B28),
    surfaceVariant = Color(0xFF202D3E),
    onBackground = Color(0xFFF2F6FC),
    onSurface = Color(0xFFF2F6FC),
    onSurfaceVariant = Color(0xFFB8C5D6)
)

@Composable
fun RykoAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RykoColors,
        content = content
    )
}
