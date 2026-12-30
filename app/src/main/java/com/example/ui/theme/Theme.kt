package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudioThemePalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val backgroundTop: Color,
    val background: Color,
    val backgroundBottom: Color,
    val panel: Color,
    val panelGlass: Color,
    val chip: Color,
    val input: Color,
    val primary: Color,
    val primaryBright: Color,
    val secondary: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

object StudioThemePresets {
    val ObsidianViolet = StudioThemePalette(
        id = "obsidian_violet",
        name = "Obsidian Violet",
        isDark = true,
        backgroundTop = Color(0xFF110F1D),
        background = VoidBlack,
        backgroundBottom = Color(0xFF0A0B12),
        panel = PanelObsidian,
        panelGlass = PanelGlass,
        chip = SurfaceChip,
        input = SurfaceInput,
        primary = AccentViolet,
        primaryBright = AccentVioletBright,
        secondary = AccentCyan,
        border = HairlineBorder,
        textPrimary = TextPrimary,
        textSecondary = TextSecondary,
        textMuted = TextMuted
    )

    val MidnightCyan = StudioThemePalette(
        id = "midnight_cyan",
        name = "Midnight Cyan",
        isDark = true,
        backgroundTop = Color(0xFF07131E),
        background = Color(0xFF060B14),
        backgroundBottom = Color(0xFF040910),
        panel = Color(0xFF0D1724),
        panelGlass = Color(0xCC0F1B2B),
        chip = Color(0xFF16273B),
        input = Color(0xFF09121D),
        primary = Color(0xFF06B6D4),
        primaryBright = Color(0xFF38BDF8),
        secondary = Color(0xFF818CF8),
        border = Color(0x2238BDF8),
        textPrimary = Color(0xFFF0F9FF),
        textSecondary = Color(0xFFBAE6FD),
        textMuted = Color(0xFF7DD3FC).copy(alpha = 0.72f)
    )

    val EmeraldStudio = StudioThemePalette(
        id = "emerald_studio",
        name = "Emerald Studio",
        isDark = true,
        backgroundTop = Color(0xFF071914),
        background = Color(0xFF07110E),
        backgroundBottom = Color(0xFF050C0A),
        panel = Color(0xFF0E1D18),
        panelGlass = Color(0xCC10221C),
        chip = Color(0xFF183129),
        input = Color(0xFF091511),
        primary = Color(0xFF10B981),
        primaryBright = Color(0xFF34D399),
        secondary = Color(0xFF38BDF8),
        border = Color(0x2234D399),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFFA7F3D0),
        textMuted = Color(0xFF6EE7B7).copy(alpha = 0.7f)
    )

    val CrimsonRose = StudioThemePalette(
        id = "crimson_rose",
        name = "Crimson Rose",
        isDark = true,
        backgroundTop = Color(0xFF1D0C14),
        background = Color(0xFF10080C),
        backgroundBottom = Color(0xFF0A0608),
        panel = Color(0xFF1B1016),
        panelGlass = Color(0xCC21121A),
        chip = Color(0xFF2D1924),
        input = Color(0xFF130B10),
        primary = Color(0xFFF43F5E),
        primaryBright = Color(0xFFFB7185),
        secondary = Color(0xFFA78BFA),
        border = Color(0x22FB7185),
        textPrimary = Color(0xFFFFF1F2),
        textSecondary = Color(0xFFFECDD3),
        textMuted = Color(0xFFFDA4AF).copy(alpha = 0.72f)
    )

    val AmberGraphite = StudioThemePalette(
        id = "amber_graphite",
        name = "Amber Graphite",
        isDark = true,
        backgroundTop = Color(0xFF1A140C),
        background = Color(0xFF0F0D0A),
        backgroundBottom = Color(0xFF0A0907),
        panel = Color(0xFF1B1712),
        panelGlass = Color(0xCC201C16),
        chip = Color(0xFF2D261D),
        input = Color(0xFF13100C),
        primary = Color(0xFFF59E0B),
        primaryBright = Color(0xFFFBBF24),
        secondary = Color(0xFF38BDF8),
        border = Color(0x22FBBF24),
        textPrimary = Color(0xFFFFFBEB),
        textSecondary = Color(0xFFFDE68A),
        textMuted = Color(0xFFD6C7A3)
    )

    val PaperLight = StudioThemePalette(
        id = "paper_light",
        name = "Paper Light",
        isDark = false,
        backgroundTop = Color(0xFFEEF2FF),
        background = Color(0xFFF4F6FB),
        backgroundBottom = Color(0xFFE8ECF5),
        panel = Color(0xFFFFFFFF),
        panelGlass = Color(0xEBFFFFFF),
        chip = Color(0xFFE2E8F0),
        input = Color(0xFFF1F5F9),
        primary = Color(0xFF6366F1),
        primaryBright = Color(0xFF4F46E5),
        secondary = Color(0xFF0284C7),
        border = Color(0x1F0F172A),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B)
    )

    val all = listOf(
        ObsidianViolet,
        MidnightCyan,
        EmeraldStudio,
        CrimsonRose,
        AmberGraphite,
        PaperLight
    )

    fun byId(id: String): StudioThemePalette = all.firstOrNull { it.id == id } ?: ObsidianViolet
}

val LocalStudioPalette = staticCompositionLocalOf { StudioThemePresets.ObsidianViolet }

private val PixelForgeShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PixelForgeTheme(
    themeId: String = "obsidian_violet",
    content: @Composable () -> Unit
) {
    val palette = StudioThemePresets.byId(themeId)
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.28f),
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.secondary,
            onSecondary = Color(0xFF06080E),
            secondaryContainer = palette.chip,
            onSecondaryContainer = palette.textSecondary,
            tertiary = AccentEmerald,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.panel,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.chip,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = AccentRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.14f),
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.chip,
            onSecondaryContainer = palette.textSecondary,
            tertiary = AccentEmerald,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.panel,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.chip,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            outlineVariant = palette.border,
            error = AccentRose,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalStudioPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = PixelForgeShapes,
            content = content
        )
    }
}
