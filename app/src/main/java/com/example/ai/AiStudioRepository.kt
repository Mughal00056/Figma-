package com.example.ai

import com.example.core.model.ColorToken
import com.example.core.model.ContrastAuditUtil
import com.example.core.model.CornerRadius
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.NodeType
import com.example.core.model.ShadowStyle
import com.example.core.model.StrokeStyle
import com.example.core.model.TextAlignMode
import com.example.core.model.TextStyleData
import com.example.core.model.newId
import kotlinx.coroutines.delay

data class AiPaletteSuggestion(
    val name: String,
    val description: String,
    val colors: List<ColorToken>
)

data class AiCritiqueItem(
    val title: String,
    val detail: String,
    val severity: String, // "PASS", "WARN", "TIP"
    val nodeId: String? = null,
    val suggestedTextHex: String? = null
)

data class AiChatMessage(
    val id: String = newId("msg"),
    val isUser: Boolean,
    val text: String,
    val isSampleNotice: Boolean = false
)

/**
 * Single clean AI interface so live Gemini via Firebase AI Logic can be plugged in later
 * with zero UI changes. Currently backed by PlaceholderAiStudioRepository because Firebase
 * setup was declined.
 */
interface AiStudioRepository {
    val isLiveCloudAi: Boolean
    val activeBadgeLabel: String get() = if (isLiveCloudAi) "LIVE AI" else "PREVIEW"

    suspend fun generateScreenLayout(prompt: String, xOffset: Float): Pair<DesignNode, List<DesignNode>>
    suspend fun rewriteUxCopy(currentText: String, tone: String): String
    suspend fun generatePalette(themePrompt: String): AiPaletteSuggestion
    suspend fun auditDesign(doc: DesignDocument): List<AiCritiqueItem>
    suspend fun chat(message: String, doc: DesignDocument): String
}

class PlaceholderAiStudioRepository : AiStudioRepository {
    override val isLiveCloudAi: Boolean = false

    override suspend fun generateScreenLayout(prompt: String, xOffset: Float): Pair<DesignNode, List<DesignNode>> {
        delay(380)
        val p = prompt.lowercase()
        val fId = newId("ai_frame")
        val children = mutableListOf<DesignNode>()

        when {
            "login" in p || "auth" in p || "sign" in p -> {
                children += DesignNode(id = newId("ai_n"), name = "Glow Badge", type = NodeType.CIRCLE, parentId = fId, x = 155f, y = 76f, width = 80f, height = 80f, fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 135f))
                children += DesignNode(id = newId("ai_n"), name = "Welcome Title", type = NodeType.TEXT, parentId = fId, x = 28f, y = 186f, width = 334f, height = 38f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Welcome back", "Space Grotesk", 28f, 700, -0.4f, 34f, TextAlignMode.CENTER, "#F8FAFC"))
                children += DesignNode(id = newId("ai_n"), name = "Subtitle", type = NodeType.TEXT, parentId = fId, x = 28f, y = 228f, width = 334f, height = 24f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Sign in to continue designing", "Inter", 14f, 400, 0f, 20f, TextAlignMode.CENTER, "#94A3B8"))
                children += DesignNode(id = newId("ai_n"), name = "Email Input", type = NodeType.INPUT, parentId = fId, x = 24f, y = 290f, width = 342f, height = 52f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.SOLID, "#181826"), stroke = StrokeStyle(true, "#33334B", 1f), placeholderText = "you@studio.design")
                children += DesignNode(id = newId("ai_n"), name = "Password Input", type = NodeType.INPUT, parentId = fId, x = 24f, y = 358f, width = 342f, height = 52f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.SOLID, "#181826"), stroke = StrokeStyle(true, "#33334B", 1f), placeholderText = "••••••••••••")
                children += DesignNode(id = newId("ai_n"), name = "Remember Me", type = NodeType.CHECKBOX, parentId = fId, x = 24f, y = 424f, width = 260f, height = 32f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Keep me signed in", "Inter", 13f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1"), checked = true)
                children += DesignNode(id = newId("ai_n"), name = "Sign In CTA", type = NodeType.BUTTON, parentId = fId, x = 24f, y = 480f, width = 342f, height = 54f, cornerRadius = CornerRadius.all(16f), fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#6366F1", 120f), shadow = ShadowStyle(true, "#8B5CF6", 0.35f, 0f, 8f, 20f), textStyle = TextStyleData("Sign In", "Inter", 15f, 700, 0.2f, 20f, TextAlignMode.CENTER, "#FFFFFF"))
                children += DesignNode(id = newId("ai_n"), name = "Create Account", type = NodeType.BUTTON, parentId = fId, x = 24f, y = 550f, width = 342f, height = 48f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.SOLID, "#1A1A29"), stroke = StrokeStyle(true, "#33334D", 1f), textStyle = TextStyleData("Continue with SSO", "Inter", 14f, 600, 0.1f, 18f, TextAlignMode.CENTER, "#E2E8F0"))
            }
            "music" in p || "player" in p || "audio" in p -> {
                children += DesignNode(id = newId("ai_n"), name = "Player Nav", type = NodeType.NAV_BAR, parentId = fId, x = 0f, y = 0f, width = 390f, height = 64f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Now Playing", "Space Grotesk", 18f, 600), iconName = "More")
                children += DesignNode(id = newId("ai_n"), name = "Album Cover", type = NodeType.IMAGE, parentId = fId, x = 35f, y = 86f, width = 320f, height = 320f, cornerRadius = CornerRadius.all(28f), imageAssetKey = "sample_gradient", stroke = StrokeStyle(true, "#FFFFFF", 1f))
                children += DesignNode(id = newId("ai_n"), name = "Track Title", type = NodeType.TEXT, parentId = fId, x = 35f, y = 434f, width = 260f, height = 34f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Midnight Synthwave", "Space Grotesk", 24f, 700, -0.3f, 30f, TextAlignMode.START, "#F8FAFC"))
                children += DesignNode(id = newId("ai_n"), name = "Artist", type = NodeType.TEXT, parentId = fId, x = 35f, y = 470f, width = 260f, height = 22f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Aether Collective · 2026", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#94A3B8"))
                children += DesignNode(id = newId("ai_n"), name = "Progress Slider", type = NodeType.SLIDER, parentId = fId, x = 28f, y = 528f, width = 334f, height = 40f, fill = FillStyle(FillType.SOLID, "#8B5CF6"), sliderValue = 0.42f)
                children += DesignNode(id = newId("ai_n"), name = "Play Button", type = NodeType.BUTTON, parentId = fId, x = 155f, y = 594f, width = 80f, height = 80f, cornerRadius = CornerRadius.all(40f), fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 135f), textStyle = TextStyleData("▶", "Inter", 24f, 700, 0f, 26f, TextAlignMode.CENTER, "#FFFFFF"))
            }
            "price" in p || "plan" in p || "subscri" in p -> {
                children += DesignNode(id = newId("ai_n"), name = "Pricing Title", type = NodeType.TEXT, parentId = fId, x = 24f, y = 46f, width = 342f, height = 38f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Upgrade to Pro", "Space Grotesk", 28f, 700, -0.4f, 34f, TextAlignMode.START, "#F8FAFC"))
                children += DesignNode(id = newId("ai_n"), name = "Billing Tabs", type = NodeType.TABS, parentId = fId, x = 24f, y = 102f, width = 342f, height = 42f, cornerRadius = CornerRadius.all(12f), fill = FillStyle(FillType.SOLID, "#181826"), items = listOf("Monthly", "Annual -20%"), selectedIndex = 1)
                children += DesignNode(id = newId("ai_n"), name = "Pro Card", type = NodeType.CARD, parentId = fId, x = 24f, y = 170f, width = 342f, height = 230f, cornerRadius = CornerRadius.all(24f), fill = FillStyle(FillType.LINEAR_GRADIENT, "#6D28D9", "#7C3AED", "#1D4ED8", 135f), stroke = StrokeStyle(true, "#FFFFFF", 1f))
                children += DesignNode(id = newId("ai_n"), name = "Plan List", type = NodeType.LIST, parentId = fId, x = 24f, y = 424f, width = 342f, height = 220f, cornerRadius = CornerRadius.all(20f), fill = FillStyle(FillType.SOLID, "#161622"), stroke = StrokeStyle(true, "#2B2B40", 1f), items = listOf("Unlimited Frames|Included|Cloud ready", "8 Code Exports|Included|Compose + Flutter", "Design Tokens|Included|Custom libraries"))
                children += DesignNode(id = newId("ai_n"), name = "Start Trial", type = NodeType.BUTTON, parentId = fId, x = 24f, y = 736f, width = 342f, height = 56f, cornerRadius = CornerRadius.all(16f), fill = FillStyle(FillType.SOLID, "#8B5CF6"), textStyle = TextStyleData("Start 14-Day Free Trial", "Inter", 15f, 700, 0.2f, 20f, TextAlignMode.CENTER, "#FFFFFF"))
            }
            else -> {
                // Modern Dashboard / Analytics / Profile layout
                children += DesignNode(id = newId("ai_n"), name = "AI Header", type = NodeType.NAV_BAR, parentId = fId, x = 0f, y = 0f, width = 390f, height = 64f, fill = FillStyle(FillType.SOLID, "#12121C"), textStyle = TextStyleData(prompt.take(18).replaceFirstChar { it.uppercase() }.ifBlank { "AI Dashboard" }, "Space Grotesk", 20f, 700), iconName = "AutoAwesome")
                children += DesignNode(id = newId("ai_n"), name = "Hero Metric Card", type = NodeType.CARD, parentId = fId, x = 20f, y = 84f, width = 350f, height = 160f, cornerRadius = CornerRadius.all(24f), fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#06B6D4", 135f), shadow = ShadowStyle(true, "#8B5CF6", 0.35f, 0f, 12f, 24f))
                children += DesignNode(id = newId("ai_n"), name = "KPI Value", type = NodeType.TEXT, parentId = fId, x = 42f, y = 132f, width = 260f, height = 44f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("98.4% Score", "Space Grotesk", 32f, 700, -0.5f, 38f, TextAlignMode.START, "#FFFFFF"))
                children += DesignNode(id = newId("ai_n"), name = "Filter Tabs", type = NodeType.TABS, parentId = fId, x = 20f, y = 268f, width = 350f, height = 42f, cornerRadius = CornerRadius.all(12f), fill = FillStyle(FillType.SOLID, "#181826"), items = listOf("Overview", "Growth", "Alerts"))
                children += DesignNode(id = newId("ai_n"), name = "Insights List", type = NodeType.LIST, parentId = fId, x = 20f, y = 330f, width = 350f, height = 240f, cornerRadius = CornerRadius.all(20f), fill = FillStyle(FillType.SOLID, "#151520"), stroke = StrokeStyle(true, "#2B2B40", 1f), items = listOf("Active Users|14.2K|+18% this week", "Conversion|4.8%|+0.6% vs last", "Retention|82%|Healthy trend"))
                children += DesignNode(id = newId("ai_n"), name = "Primary CTA", type = NodeType.BUTTON, parentId = fId, x = 20f, y = 740f, width = 350f, height = 54f, cornerRadius = CornerRadius.all(16f), fill = FillStyle(FillType.SOLID, "#8B5CF6"), textStyle = TextStyleData("Open Details", "Inter", 15f, 600, 0.2f, 20f, TextAlignMode.CENTER, "#FFFFFF"))
            }
        }

        val frameName = "AI · ${prompt.take(20).replaceFirstChar { it.uppercase() }.ifBlank { "Concept" }}"
        val frame = DesignNode(
            id = fId,
            name = frameName,
            type = NodeType.FRAME,
            x = xOffset, y = 80f, width = 390f, height = 844f,
            cornerRadius = CornerRadius.all(34f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"),
            stroke = StrokeStyle(true, "#8B5CF6", 1.5f),
            clipContent = true,
            childrenIds = children.map { it.id }
        )
        return frame to children
    }

    override suspend fun rewriteUxCopy(currentText: String, tone: String): String {
        delay(220)
        val base = currentText.trim().ifBlank { "Get Started" }
        return when (tone) {
            "Punchy" -> base.uppercase().take(18).let { if (it.length < 4) "LAUNCH NOW" else "$it →" }
            "Friendly" -> "Let's ${base.lowercase().removeSuffix(".")} together ✨"
            "Minimal" -> base.split(" ").take(2).joinToString(" ")
            "Pro" -> "Proceed to $base"
            else -> base
        }
    }

    override suspend fun generatePalette(themePrompt: String): AiPaletteSuggestion {
        delay(260)
        val t = themePrompt.lowercase()
        return when {
            "ocean" in t || "blue" in t || "cyan" in t -> AiPaletteSuggestion(
                name = "Abyssal Cyan Glass",
                description = "Sample palette for deep marine clarity",
                colors = listOf(
                    ColorToken(name = "Primary / Cyan", hex = "#06B6D4"),
                    ColorToken(name = "Primary / Deep", hex = "#0284C7"),
                    ColorToken(name = "Accent / Mint", hex = "#2DD4BF"),
                    ColorToken(name = "Surface / Void", hex = "#071018"),
                    ColorToken(name = "Surface / Glass", hex = "#0F1E2B"),
                    ColorToken(name = "Text / Primary", hex = "#F0F9FF")
                )
            )
            "sunset" in t || "warm" in t || "orange" in t -> AiPaletteSuggestion(
                name = "Solar Ember Dark",
                description = "Sample palette with warm coral accents",
                colors = listOf(
                    ColorToken(name = "Primary / Amber", hex = "#F97316"),
                    ColorToken(name = "Primary / Rose", hex = "#FB7185"),
                    ColorToken(name = "Accent / Gold", hex = "#FBBF24"),
                    ColorToken(name = "Surface / Void", hex = "#120B0A"),
                    ColorToken(name = "Surface / Glass", hex = "#1F1412"),
                    ColorToken(name = "Text / Primary", hex = "#FFF7ED")
                )
            )
            "emerald" in t || "forest" in t || "green" in t -> AiPaletteSuggestion(
                name = "Obsidian Jade",
                description = "Sample fintech & sustainability palette",
                colors = listOf(
                    ColorToken(name = "Primary / Emerald", hex = "#10B981"),
                    ColorToken(name = "Primary / Deep", hex = "#059669"),
                    ColorToken(name = "Accent / Lime", hex = "#A3E635"),
                    ColorToken(name = "Surface / Void", hex = "#08120F"),
                    ColorToken(name = "Surface / Glass", hex = "#10211B"),
                    ColorToken(name = "Text / Primary", hex = "#ECFDF5")
                )
            )
            else -> AiPaletteSuggestion(
                name = "Hyper Violet Glass",
                description = "Signature dark glassmorphic studio palette",
                colors = listOf(
                    ColorToken(name = "Primary / Violet", hex = "#8B5CF6"),
                    ColorToken(name = "Primary / Indigo", hex = "#6366F1"),
                    ColorToken(name = "Accent / Cyan", hex = "#38BDF8"),
                    ColorToken(name = "Surface / Void", hex = "#0A0A12"),
                    ColorToken(name = "Surface / Glass", hex = "#161626"),
                    ColorToken(name = "Text / Primary", hex = "#F8FAFC")
                )
            )
        }
    }

    /**
     * Performs a REAL local WCAG 2.1 contrast & touch-target audit directly on the live DesignDocument!
     */
    override suspend fun auditDesign(doc: DesignDocument): List<AiCritiqueItem> {
        val page = doc.activePage
        val items = mutableListOf<AiCritiqueItem>()
        var lowContrastCount = 0
        var smallTouchCount = 0

        page.nodes.values.forEach { node ->
            val parentBg = node.parentId?.let { page.nodes[it]?.fill?.colorHex } ?: "#0D0D14"
            if (node.type == NodeType.BUTTON && node.height < 44f) {
                smallTouchCount++
                items += AiCritiqueItem(
                    title = "Small touch target: ${node.name}",
                    detail = "Height is ${node.height.toInt()}dp. Android accessibility recommends at least 48dp.",
                    severity = "WARN",
                    nodeId = node.id
                )
            }
            val ts = node.textStyle
            if (ts != null && node.type in listOf(NodeType.TEXT, NodeType.BUTTON)) {
                val bg = if (node.type == NodeType.BUTTON && node.fill.type == FillType.SOLID) node.fill.colorHex else parentBg
                val ratio = ContrastAuditUtil.contrastRatio(ts.colorHex, bg)
                if (ratio < 4.5f) {
                    lowContrastCount++
                    items += AiCritiqueItem(
                        title = "Low contrast (${String.format("%.1f", ratio)}:1): ${node.name}",
                        detail = "Text ${ts.colorHex} on $bg grades ${ContrastAuditUtil.wcagGrade(ratio)}. Recommended WCAG AA is 4.5:1+.",
                        severity = "WARN",
                        nodeId = node.id,
                        suggestedTextHex = ContrastAuditUtil.suggestedTextColor(bg)
                    )
                }
            }
        }

        if (lowContrastCount == 0 && smallTouchCount == 0) {
            items += AiCritiqueItem(
                title = "Accessibility checks passed",
                detail = "All ${page.nodes.size} layers meet WCAG AA contrast & recommended touch target sizing.",
                severity = "PASS"
            )
        }
        items += AiCritiqueItem(
            title = "Auto Layout suggestion",
            detail = "Wrap stacked buttons or cards in Vertical Auto Layout (8dp–16dp gap) for responsive resizing across devices.",
            severity = "TIP"
        )
        return items
    }

    override suspend fun chat(message: String, doc: DesignDocument): String {
        delay(240)
        val page = doc.activePage
        val frameCount = page.rootIds.size
        val nodeCount = page.nodes.size
        return "[Preview Sample — enable Firebase for live Gemini AI]\n" +
            "I reviewed \"${doc.name}\" ($frameCount frames, $nodeCount layers).\n" +
            "Regarding \"$message\": try using our 8dp spacing grid, pairing Space Grotesk headings with Inter body text, turning repeated cards into Components, and checking Dev Mode redlines before exporting to Compose or Flutter."
    }
}
