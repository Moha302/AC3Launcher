package com.ac3.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AC3DarkScheme = darkColorScheme(
    primary = Color(0xFFD62828),
    secondary = Color(0xFF3A86FF),
    tertiary = Color(0xFF2EC4B6),
    background = Color(0xFF0D1117),
    surface = Color(0xFF161B22),
    onPrimary = Color.White,
    onBackground = Color(0xFFE6EDF3),
    onSurface = Color(0xFFE6EDF3)
)

@Composable
fun AC3LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AC3DarkScheme,
        content = content
    )
}
