package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VortexColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidObsidian,
    primaryContainer = CyanMuted,
    onPrimaryContainer = ElectricCyan,
    secondary = PlasmaLime,
    onSecondary = VoidObsidian,
    secondaryContainer = LimeMuted,
    onSecondaryContainer = PlasmaLime,
    tertiary = CyberCoral,
    onTertiary = TextPrimary,
    tertiaryContainer = CoralMuted,
    onTertiaryContainer = CyberCoral,
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SlateBorder,
    outline = SlateBorder,
    outlineVariant = TextMuted.copy(alpha = 0.4f),
    error = CyberCoral,
    onError = TextPrimary,
)

val VortexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VortexBoostTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VortexColorScheme,
        typography = AppTypography,
        shapes = VortexShapes,
        content = content,
    )
}
