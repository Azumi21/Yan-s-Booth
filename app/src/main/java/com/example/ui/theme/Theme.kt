package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkStudioScheme = darkColorScheme(
    primary = Sage,
    onPrimary = ObsidianBg,
    primaryContainer = HunterGreen,
    onPrimaryContainer = Timberwolf,
    secondary = Timberwolf,
    onSecondary = BrunswickGreen,
    secondaryContainer = BrunswickGreen,
    onSecondaryContainer = Timberwolf,
    tertiary = ResedaGreen,
    onTertiary = Timberwolf,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = ObsidianBg,
    onBackground = AlabasterInk,
    surface = GraphiteSurface,
    onSurface = AlabasterInk,
    surfaceVariant = GraphiteSurfaceHigh,
    onSurfaceVariant = Sage,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = GraphiteSurface,
    surfaceContainer = GraphiteSurfaceHigh,
    surfaceContainerHigh = GraphiteSurfaceHighest,
    surfaceContainerHighest = GraphiteOutlineSubtle,
    outline = ResedaGreen,
    outlineVariant = GraphiteOutlineSubtle,
    error = RoseError,
    onError = ObsidianBg,
    errorContainer = RoseErrorContainer,
    onErrorContainer = OnRoseErrorContainer,
)

private val LightStudioScheme = lightColorScheme(
    primary = HunterGreen,
    onPrimary = Timberwolf,
    primaryContainer = Sage,
    onPrimaryContainer = StudioInk,
    secondary = ResedaGreen,
    onSecondary = StudioPaperSurface,
    secondaryContainer = StudioPaperSurfaceHigh,
    onSecondaryContainer = BrunswickGreen,
    tertiary = BrunswickGreen,
    onTertiary = Timberwolf,
    background = Timberwolf,
    onBackground = StudioInk,
    surface = StudioPaperSurface,
    onSurface = StudioInk,
    surfaceVariant = StudioPaperSurfaceHigh,
    onSurfaceVariant = ResedaGreen,
    outline = Sage,
    outlineVariant = StudioPaperSurfaceHigh,
    error = RoseError,
    onError = StudioPaperSurface,
)

@Composable
fun LensaBoothTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkStudioScheme else LightStudioScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
