package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CyberColorScheme = darkColorScheme(
    primary = NeonViolet,
    secondary = CyberCyan,
    tertiary = NeonPink,
    background = CosmicBackground,
    surface = CosmicSurface,
    onPrimary = TextPrimary,
    onSecondary = CosmicBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    primaryContainer = CosmicCard,
    onPrimaryContainer = TextPrimary
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberColorScheme,
        typography = Typography,
        content = content
    )
}
