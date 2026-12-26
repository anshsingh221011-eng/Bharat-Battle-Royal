package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorAlphaOutline = androidx.compose.ui.graphics.Color(0x33FFFFFF)

private val BharatDarkColorScheme = darkColorScheme(
    primary = SaffronBlaze,
    onPrimary = VoidObsidian,
    primaryContainer = SaffronDeep,
    onPrimaryContainer = IvoryText,
    secondary = PeacockTeal,
    onSecondary = VoidObsidian,
    secondaryContainer = PeacockTealDeep,
    onSecondaryContainer = IvoryText,
    tertiary = MarigoldGold,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = IvoryText,
    surface = DeepIndigo,
    onSurface = IvoryText,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = MistText,
    surfaceContainerLowest = VoidObsidian,
    surfaceContainerLow = DeepIndigo,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = HighlightSlate,
    outline = BorderSteel,
    outlineVariant = ColorAlphaOutline,
    error = SindoorRed,
    onError = VoidObsidian,
)

val BharatShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun BharatBattleRoyaleTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BharatDarkColorScheme,
        typography = BharatTypography,
        shapes = BharatShapes,
        content = content,
    )
}
