package com.wakeme.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WakeMeDarkColorScheme = darkColorScheme(
    primary = SkyPulse,
    onPrimary = DeepNight,
    primaryContainer = SkyPulseContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AmberGlow,
    onSecondary = DeepNight,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldOnline,
    error = CoralAlert,
    background = DeepNight,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle
)

@Composable
fun WakeMeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WakeMeDarkColorScheme,
        typography = WakeMeTypography,
        content = content
    )
}
