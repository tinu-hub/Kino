package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CinemaOledColorScheme = darkColorScheme(
    primary = CinemaAmber,
    onPrimary = AmberOnPrimary,
    primaryContainer = CinemaAmberSoft,
    onPrimaryContainer = GoldTelemetry,
    secondary = GoldTelemetry,
    onSecondary = AmberOnPrimary,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = CinemaWhite,
    tertiary = CinemaAmberDeep,
    onTertiary = AmberOnPrimary,
    background = OledBlack,
    onBackground = CinemaWhite,
    surface = ObsidianSurface,
    onSurface = CinemaWhite,
    surfaceVariant = CharcoalContainer,
    onSurfaceVariant = TungstenMuted,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CharcoalContainer,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalHigh,
    outline = HairlineBorder,
    outlineVariant = CharcoalHigh,
    error = CrimsonError,
    onError = CinemaWhite,
)

private val KinoShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KinoArcTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CinemaOledColorScheme,
        typography = KinoTypography,
        shapes = KinoShapes,
        content = content,
    )
}
