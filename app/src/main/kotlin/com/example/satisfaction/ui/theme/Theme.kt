package com.example.satisfaction.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SatisfactionDarkScheme = darkColorScheme(
    primary = CrimsonPulse,
    onPrimary = PearlText,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = PearlText,
    secondary = ChampagneGold,
    onSecondary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = PearlText,
    surface = ObsidianSurface,
    onSurface = PearlText,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = SlateMuted,
    outline = ObsidianHairline
)

@Composable
fun SatisfactionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SatisfactionDarkScheme,
        typography = SatisfactionTypography,
        content = content
    )
}
