package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// PixelForge Studio — Deep Obsidian Glass Palette
val VoidBlack = Color(0xFF0A0A0F)
val CanvasCharcoal = Color(0xFF101018)
val PanelObsidian = Color(0xFF161621)
val PanelGlass = Color(0xCC181825)          // ~80% frosted obsidian
val PanelGlassElevated = Color(0xE0202030)  // ~88% elevated glass sheet
val SurfaceChip = Color(0xFF222233)
val SurfaceInput = Color(0xFF12121B)

val HairlineBorder = Color(0x1FFFFFFF)      // subtle 12% white glass rim
val HairlineBorderStrong = Color(0x33FFFFFF)
val HairlineHighlight = Color(0x14FFFFFF)

val AccentViolet = Color(0xFF8B5CF6)
val AccentVioletBright = Color(0xFFA78BFA)
val AccentVioletDeep = Color(0xFF6D28D9)
val AccentCyan = Color(0xFF38BDF8)
val AccentEmerald = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val AccentRose = Color(0xFFF43F5E)
val GuideMagenta = Color(0xFFEC4899)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFCBD5E1)
val TextMuted = Color(0xFF94A3B8)
val TextDim = Color(0xFF64748B)

// Syntax Highlighting Palette (JetBrains Mono)
val SyntaxKeyword = Color(0xFFC084FC)
val SyntaxString = Color(0xFF34D399)
val SyntaxNumber = Color(0xFFFBBF24)
val SyntaxType = Color(0xFF38BDF8)
val SyntaxComment = Color(0xFF64748B)
val SyntaxProp = Color(0xFF93C5FD)

fun parseHexColor(hex: String, fallback: Color = Color.Transparent): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.isEmpty()) return fallback
    return runCatching {
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

fun Color.toHexString(includeAlpha: Boolean = false): String {
    val a = (alpha * 255).toInt().coerceIn(0, 255)
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return if (includeAlpha && a < 255) {
        String.format("#%02X%02X%02X%02X", a, r, g, b)
    } else {
        String.format("#%02X%02X%02X", r, g, b)
    }
}

fun parseAndroidColor(hex: String, fallback: Int = android.graphics.Color.TRANSPARENT): Int {
    val clean = hex.trim().removePrefix("#")
    if (clean.isEmpty()) return fallback
    return runCatching { android.graphics.Color.parseColor("#$clean") }.getOrDefault(fallback)
}
