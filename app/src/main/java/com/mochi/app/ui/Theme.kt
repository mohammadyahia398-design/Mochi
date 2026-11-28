package com.mochi.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MochiColors = darkColorScheme(
    primary = Color(0xFF75E7EF),
    onPrimary = Color(0xFF06242B),
    secondary = Color(0xFF8CB8FF),
    onSecondary = Color(0xFF0A1C35),
    tertiary = Color(0xFFB6E7D7),
    background = Color(0xFF07111B),
    onBackground = Color(0xFFF0F7FC),
    surface = Color(0xFF101E2B),
    onSurface = Color(0xFFEAF3F8),
    surfaceVariant = Color(0xFF182A39),
    onSurfaceVariant = Color(0xFFB4C7D4),
    outline = Color(0xFF385266),
    error = Color(0xFFFF8D91),
)

@Composable
fun MochiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MochiColors,
        content = content,
    )
}
