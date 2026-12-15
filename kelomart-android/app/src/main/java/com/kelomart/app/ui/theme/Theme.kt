package com.kelomart.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val KeloLightScheme = lightColorScheme(
    primary = KeloColors.Red500,
    onPrimary = KeloColors.Paper,
    primaryContainer = KeloColors.Red50,
    onPrimaryContainer = KeloColors.Red600,
    secondary = KeloColors.Ink,
    onSecondary = KeloColors.Paper,
    secondaryContainer = KeloColors.Lavender,
    onSecondaryContainer = KeloColors.Ink,
    tertiary = KeloColors.Lavender50,
    onTertiary = KeloColors.Ink70,
    background = KeloColors.Paper,
    onBackground = KeloColors.Ink,
    surface = KeloColors.Paper,
    onSurface = KeloColors.Ink,
    surfaceVariant = KeloColors.Lavender50,
    onSurfaceVariant = KeloColors.Ink50,
    outline = KeloColors.Ink50,
    outlineVariant = KeloColors.Lavender,
    error = KeloColors.Danger,
    onError = KeloColors.Paper,
    errorContainer = KeloColors.DangerSoft,
    onErrorContainer = KeloColors.Danger
)

@Composable
fun KeloTheme(content: @Composable () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = KeloLightScheme,
            typography = KeloTypography,
            shapes = KeloShapes,
            content = content
        )
    }
}
