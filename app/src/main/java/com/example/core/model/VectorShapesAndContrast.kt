package com.example.core.model

import android.graphics.Color
import com.example.ui.theme.parseAndroidColor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class VectorShapePreset(
    val id: String,
    val name: String,
    val pathData: String
)

object VectorShapePresets {
    val all = listOf(
        VectorShapePreset("star", "Star", "M12,2 L15,9 L22,9.5 L16.5,14 L18.2,21 L12,17.3 L5.8,21 L7.5,14 L2,9.5 L9,9 Z"),
        VectorShapePreset("diamond", "Prism", "M12,2 L22,12 L12,22 L2,12 Z"),
        VectorShapePreset("hex", "Hexagon", "M12,2 L21,7 L21,17 L12,22 L3,17 L3,7 Z"),
        VectorShapePreset("heart", "Heart", "M12,21 C12,21 3,15.5 3,8.5 C3,5.5 5.4,3.5 8,3.5 C9.8,3.5 11.2,4.5 12,6 C12.8,4.5 14.2,3.5 16,3.5 C18.6,3.5 21,5.5 21,8.5 C21,15.5 12,21 12,21 Z"),
        VectorShapePreset("shield", "Shield", "M12,2 L20,5 V11.5 C20,16.5 16.5,20.5 12,22 C7.5,20.5 4,16.5 4,11.5 V5 Z"),
        VectorShapePreset("wave", "Wave", "M1,14 C5,6 9,6 12,12 C15,18 19,18 23,10 L23,22 L1,22 Z"),
        VectorShapePreset("bolt", "Bolt", "M13,2 L4,14 H11 L10,22 L20,10 H13 Z"),
        VectorShapePreset("pill_blob", "Blob", "M12,2 C18,2 22,6 21,12 C20,18 16,22 10,21 C4,20 2,15 3,9 C4,4 7,2 12,2 Z")
    )
}

/**
 * Genuine WCAG 2.1 contrast ratio calculator for Design Accessibility Audits.
 */
object ContrastAuditUtil {
    fun contrastRatio(foregroundHex: String, backgroundHex: String): Float {
        val l1 = relativeLuminance(foregroundHex)
        val l2 = relativeLuminance(backgroundHex)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    fun wcagGrade(ratio: Float): String = when {
        ratio >= 7.0f -> "AAA"
        ratio >= 4.5f -> "AA"
        ratio >= 3.0f -> "AA Large"
        else -> "Fail"
    }

    fun suggestedTextColor(bgHex: String): String {
        return if (relativeLuminance(bgHex) > 0.35) "#0B0B12" else "#F8FAFC"
    }

    private fun relativeLuminance(hex: String): Double {
        val color = parseAndroidColor(hex, Color.BLACK)
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(Color.red(color)) +
            0.7152 * channel(Color.green(color)) +
            0.0722 * channel(Color.blue(color))
    }
}
