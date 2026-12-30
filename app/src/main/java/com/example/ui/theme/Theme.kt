package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PixelForgeDarkColorScheme = darkColorScheme(
    primary = AccentViolet,
    onPrimary = TextPrimary,
    primaryContainer = AccentVioletDeep,
    onPrimaryContainer = TextPrimary,
    secondary = AccentCyan,
    onSecondary = VoidBlack,
    secondaryContainer = SurfaceChip,
    onSecondaryContainer = TextSecondary,
    tertiary = AccentEmerald,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = PanelObsidian,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceChip,
    onSurfaceVariant = TextMuted,
    outline = HairlineBorderStrong,
    outlineVariant = HairlineBorder,
    error = AccentRose,
    onError = TextPrimary
)

private val PixelForgeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PixelForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelForgeDarkColorScheme,
        typography = Typography,
        shapes = PixelForgeShapes,
        content = content
    )
}
