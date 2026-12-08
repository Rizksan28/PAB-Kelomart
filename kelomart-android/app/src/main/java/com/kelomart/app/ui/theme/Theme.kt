package com.kelomart.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val KeloGreen = Color(0xFF1B7F4B)
val KeloGreenDark = Color(0xFF0F5A33)
val KeloAmber = Color(0xFFF2A81D)

private val Scheme = lightColorScheme(
    primary = KeloGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F2E2),
    onPrimaryContainer = KeloGreenDark,
    secondary = KeloAmber,
    onSecondary = Color(0xFF3A2800),
    secondaryContainer = Color(0xFFFFEBC2),
    onSecondaryContainer = Color(0xFF3A2800),
    background = Color(0xFFF7FAF8),
    surface = Color.White,
    surfaceVariant = Color(0xFFEAF1ED),
    error = Color(0xFFBA1A1A)
)

@Composable
fun KeloTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
