package com.example.core.templates

import com.example.core.layout.AutoLayoutEngine
import com.example.core.model.AutoLayoutConfig
import com.example.core.model.ComponentDef
import com.example.core.model.ConstraintsConfig
import com.example.core.model.CornerRadius
import com.example.core.model.CrossAxisAlign
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.HorizontalConstraint
import com.example.core.model.InteractionActionType
import com.example.core.model.LayoutMode
import com.example.core.model.MainAxisAlign
import com.example.core.model.NodeType
import com.example.core.model.PaddingValuesData
import com.example.core.model.PrototypeInteraction
import com.example.core.model.ShadowStyle
import com.example.core.model.SizingMode
import com.example.core.model.StrokeStyle
import com.example.core.model.TextAlignMode
import com.example.core.model.TextStyleData
import com.example.core.model.TransitionType
import com.example.core.model.newId

data class ProjectTemplateMeta(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val accentHex: String,
    val frameCount: Int
)

object ProjectTemplates {

    val catalog = listOf(
        ProjectTemplateMeta(
            id = "glass_fintech",
            name = "Aether Wallet",
            subtitle = "3-screen glass fintech flow with cards, stats & prototype links",
            category = "Fintech",
            accentHex = "#8B5CF6",
            frameCount = 3
        ),
        ProjectTemplateMeta(
            id = "sonic_commerce",
            name = "Sonic Store",
            subtitle = "Dark product showcase with imagery, auto-layout & checkout sheet",
            category = "E-Commerce",
            accentHex = "#38BDF8",
            frameCount = 2
        ),
        ProjectTemplateMeta(
            id = "design_system",
            name = "Forge UI Kit",
            subtitle = "Reusable buttons, inputs, tabs, toggles, sliders & tokens",
            category = "System",
            accentHex = "#10B981",
            frameCount = 1
        ),
        ProjectTemplateMeta(
            id = "ux_wireframe",
            name = "UX Wireframe Flow",
            subtitle = "Low-fi screens, persona card & onboarding journey flow",
            category = "UX Flow",
            accentHex = "#F43F5E",
            frameCount = 2
        ),
        ProjectTemplateMeta(
            id = "blank_mobile",
            name = "Blank Mobile",
            subtitle = "Clean 390x844 artboard ready for custom layout & components",
            category = "Blank",
            accentHex = "#F59E0B",
            frameCount = 1
        )
    )

    fun create(templateId: String, customName: String? = null): DesignDocument {
        return when (templateId) {
            "glass_fintech" -> createFintechProject(customName ?: "Aether Wallet")
            "sonic_commerce" -> createCommerceProject(customName ?: "Sonic Store")
            "design_system" -> createDesignSystemProject(customName ?: "Forge UI Kit")
            "ux_wireframe" -> createUxWireframeProject(customName ?: "UX Wireframe Flow")
            else -> createBlankProject(customName ?: "Untitled Design")
        }
    }

    private fun createFintechProject(name: String): DesignDocument {
        val nodes = LinkedHashMap<String, DesignNode>()
        val f1Id = "frame_home"
        val f2Id = "frame_send"
        val f3Id = "frame_card_sheet"

        // Frame 1: Home Overview
        val f1Children = mutableListOf<String>()
        fun addToF1(n: DesignNode) {
            nodes[n.id] = n.copy(parentId = f1Id)
            f1Children += n.id
        }

        addToF1(
            DesignNode(
                id = "home_nav",
                name = "Top Header",
                type = NodeType.NAV_BAR,
                x = 0f, y = 0f, width = 390f, height = 64f,
                fill = FillStyle(FillType.SOLID, "#12121C", opacity = 0.9f),
                stroke = StrokeStyle(false),
                textStyle = TextStyleData("Aether Pay", "Space Grotesk", 20f, 700, -0.3f, 24f, TextAlignMode.START, "#F8FAFC"),
                iconName = "Notifications",
                constraints = ConstraintsConfig(HorizontalConstraint.LEFT_RIGHT)
            )
        )
        addToF1(
            DesignNode(
                id = "home_balance_card",
                name = "Balance Card",
                type = NodeType.CARD,
                x = 20f, y = 80f, width = 350f, height = 188f,
                cornerRadius = CornerRadius.all(24f),
                fill = FillStyle(FillType.LINEAR_GRADIENT, "#6D28D9", "#7C3AED", "#2563EB", 135f),
                stroke = StrokeStyle(true, "#FFFFFF", 1f),
                shadow = ShadowStyle(true, "#8B5CF6", 0.35f, 0f, 14f, 28f),
                autoLayout = AutoLayoutConfig(LayoutMode.NONE),
                childrenIds = listOf("bal_label", "bal_amount", "bal_badge", "bal_card_num")
            )
        )
        nodes["bal_label"] = DesignNode(
            id = "bal_label", name = "Balance Label", type = NodeType.TEXT, parentId = "home_balance_card",
            x = 22f, y = 22f, width = 200f, height = 20f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("TOTAL PORTFOLIO", "JetBrains Mono", 11f, 500, 1.2f, 16f, TextAlignMode.START, "#E0E7FF")
        )
        nodes["bal_amount"] = DesignNode(
            id = "bal_amount", name = "Balance Value", type = NodeType.TEXT, parentId = "home_balance_card",
            x = 22f, y = 50f, width = 290f, height = 46f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("$24,890.50", "Space Grotesk", 36f, 700, -0.8f, 42f, TextAlignMode.START, "#FFFFFF")
        )
        nodes["bal_badge"] = DesignNode(
            id = "bal_badge", name = "Growth Pill", type = NodeType.BUTTON, parentId = "home_balance_card",
            x = 22f, y = 110f, width = 108f, height = 28f,
            cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#10B981", opacity = 0.25f),
            stroke = StrokeStyle(true, "#34D399", 1f),
            textStyle = TextStyleData("+12.4% MoM", "JetBrains Mono", 11f, 600, 0f, 14f, TextAlignMode.CENTER, "#6EE7B7")
        )
        nodes["bal_card_num"] = DesignNode(
            id = "bal_card_num", name = "Card Digits", type = NodeType.TEXT, parentId = "home_balance_card",
            x = 22f, y = 148f, width = 260f, height = 22f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("••••  ••••  ••••  4821", "JetBrains Mono", 13f, 500, 1f, 18f, TextAlignMode.START, "#C7D2FE")
        )

        // Action row (Auto Layout)
        addToF1(
            DesignNode(
                id = "home_actions_row",
                name = "Quick Actions",
                type = NodeType.GROUP,
                x = 20f, y = 288f, width = 350f, height = 50f,
                fill = FillStyle(FillType.NONE),
                autoLayout = AutoLayoutConfig(
                    mode = LayoutMode.HORIZONTAL,
                    spacing = 12f,
                    padding = PaddingValuesData.all(0f),
                    mainAxisAlign = MainAxisAlign.SPACE_BETWEEN,
                    crossAxisAlign = CrossAxisAlign.CENTER
                ),
                childrenIds = listOf("btn_send", "btn_cards")
            )
        )
        nodes["btn_send"] = DesignNode(
            id = "btn_send", name = "Send Button", type = NodeType.BUTTON, parentId = "home_actions_row",
            x = 0f, y = 0f, width = 169f, height = 50f,
            cornerRadius = CornerRadius.all(16f),
            fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#6366F1", 90f),
            shadow = ShadowStyle(true, "#8B5CF6", 0.35f, 0f, 6f, 16f),
            textStyle = TextStyleData("Send Money", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF"),
            autoLayout = AutoLayoutConfig(widthSizing = SizingMode.FILL),
            interaction = PrototypeInteraction(
                action = InteractionActionType.NAVIGATE,
                targetFrameId = f2Id,
                transition = TransitionType.SLIDE_LEFT
            )
        )
        nodes["btn_cards"] = DesignNode(
            id = "btn_cards", name = "Card Vault Button", type = NodeType.BUTTON, parentId = "home_actions_row",
            x = 181f, y = 0f, width = 169f, height = 50f,
            cornerRadius = CornerRadius.all(16f),
            fill = FillStyle(FillType.SOLID, "#1E1E2E"),
            stroke = StrokeStyle(true, "#33334A", 1f),
            textStyle = TextStyleData("Manage Card", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#E2E8F0"),
            autoLayout = AutoLayoutConfig(widthSizing = SizingMode.FILL),
            interaction = PrototypeInteraction(
                action = InteractionActionType.OVERLAY,
                targetFrameId = f3Id,
                transition = TransitionType.SLIDE_UP
            )
        )

        addToF1(
            DesignNode(
                id = "home_section_title",
                name = "Activity Heading",
                type = NodeType.TEXT,
                x = 20f, y = 360f, width = 240f, height = 26f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("Recent Activity", "Space Grotesk", 18f, 600, -0.2f, 24f, TextAlignMode.START, "#F8FAFC")
            )
        )
        addToF1(
            DesignNode(
                id = "home_tabs",
                name = "Activity Filter",
                type = NodeType.TABS,
                x = 20f, y = 396f, width = 350f, height = 42f,
                cornerRadius = CornerRadius.all(12f),
                fill = FillStyle(FillType.SOLID, "#181824"),
                stroke = StrokeStyle(true, "#2C2C40", 1f),
                items = listOf("All", "Sent", "Received"),
                selectedIndex = 0
            )
        )
        addToF1(
            DesignNode(
                id = "home_tx_list",
                name = "Transactions List",
                type = NodeType.LIST,
                x = 20f, y = 454f, width = 350f, height = 264f,
                cornerRadius = CornerRadius.all(20f),
                fill = FillStyle(FillType.SOLID, "#151520"),
                stroke = StrokeStyle(true, "#27273A", 1f),
                items = listOf(
                    "Figma Pro Plan|-$15.00|Today, 10:24 AM",
                    "Studio Payout|+$1,850.00|Yesterday",
                    "Apple Cloud+|-$9.99|Dec 26",
                    "Linear Workspace|-$24.00|Dec 22"
                )
            )
        )
        addToF1(
            DesignNode(
                id = "home_bottom_nav",
                name = "Bottom Navigation",
                type = NodeType.BOTTOM_NAV,
                x = 0f, y = 768f, width = 390f, height = 76f,
                fill = FillStyle(FillType.SOLID, "#13131E", opacity = 0.96f),
                stroke = StrokeStyle(true, "#2A2A3F", 1f),
                items = listOf("Home", "Stats", "Cards", "Profile"),
                selectedIndex = 0,
                constraints = ConstraintsConfig(HorizontalConstraint.LEFT_RIGHT)
            )
        )

        nodes[f1Id] = DesignNode(
            id = f1Id,
            name = "01 · Wallet Home",
            type = NodeType.FRAME,
            x = 60f, y = 80f, width = 390f, height = 844f,
            cornerRadius = CornerRadius.all(34f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"),
            stroke = StrokeStyle(true, "#2C2C42", 1.5f),
            shadow = ShadowStyle(true, "#000000", 0.55f, 0f, 18f, 38f),
            clipContent = true,
            scrollable = true,
            childrenIds = f1Children
        )

        // Frame 2: Send Money Screen
        val f2Children = mutableListOf<String>()
        fun addToF2(n: DesignNode) {
            nodes[n.id] = n.copy(parentId = f2Id)
            f2Children += n.id
        }

        addToF2(
            DesignNode(
                id = "send_nav", name = "Send Header", type = NodeType.NAV_BAR,
                x = 0f, y = 0f, width = 390f, height = 64f,
                fill = FillStyle(FillType.SOLID, "#12121C"),
                textStyle = TextStyleData("Send Transfer", "Space Grotesk", 20f, 700, -0.2f, 24f, TextAlignMode.START, "#F8FAFC"),
                iconName = "ArrowBack",
                interaction = PrototypeInteraction(
                    action = InteractionActionType.BACK,
                    transition = TransitionType.SLIDE_RIGHT
                )
            )
        )
        addToF2(
            DesignNode(
                id = "send_banner", name = "Promo Banner", type = NodeType.IMAGE,
                x = 20f, y = 80f, width = 350f, height = 148f,
                cornerRadius = CornerRadius.all(20f),
                fill = FillStyle(FillType.SOLID, "#1A1A28"),
                imageAssetKey = "sample_gradient",
                stroke = StrokeStyle(true, "#FFFFFF", 1f)
            )
        )
        addToF2(
            DesignNode(
                id = "send_recipient_lbl", name = "Recipient Label", type = NodeType.TEXT,
                x = 20f, y = 250f, width = 200f, height = 20f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("RECIPIENT", "JetBrains Mono", 11f, 600, 1.1f, 16f, TextAlignMode.START, "#94A3B8")
            )
        )
        addToF2(
            DesignNode(
                id = "send_input_to", name = "Recipient Input", type = NodeType.INPUT,
                x = 20f, y = 276f, width = 350f, height = 52f,
                cornerRadius = CornerRadius.all(14f),
                fill = FillStyle(FillType.SOLID, "#181824"),
                stroke = StrokeStyle(true, "#33334B", 1f),
                placeholderText = "@maya.design"
            )
        )
        addToF2(
            DesignNode(
                id = "send_amt_lbl", name = "Amount Label", type = NodeType.TEXT,
                x = 20f, y = 348f, width = 220f, height = 20f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("AMOUNT (USD)", "JetBrains Mono", 11f, 600, 1.1f, 16f, TextAlignMode.START, "#94A3B8")
            )
        )
        addToF2(
            DesignNode(
                id = "send_slider", name = "Amount Slider", type = NodeType.SLIDER,
                x = 20f, y = 378f, width = 350f, height = 44f,
                fill = FillStyle(FillType.SOLID, "#8B5CF6"),
                sliderValue = 0.52f
            )
        )
        addToF2(
            DesignNode(
                id = "send_instant_row", name = "Instant Toggle", type = NodeType.SWITCH,
                x = 20f, y = 442f, width = 350f, height = 52f,
                cornerRadius = CornerRadius.all(14f),
                fill = FillStyle(FillType.SOLID, "#181824"),
                stroke = StrokeStyle(true, "#2D2D42", 1f),
                textStyle = TextStyleData("Instant Priority Transfer", "Inter", 14f, 500, 0f, 20f, TextAlignMode.START, "#F1F5F9"),
                checked = true
            )
        )
        addToF2(
            DesignNode(
                id = "send_terms", name = "Confirm Terms", type = NodeType.CHECKBOX,
                x = 20f, y = 510f, width = 350f, height = 36f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("Verify recipient handle before sending", "Inter", 13f, 400, 0f, 18f, TextAlignMode.START, "#94A3B8"),
                checked = true
            )
        )
        addToF2(
            DesignNode(
                id = "send_cta", name = "Confirm Send", type = NodeType.BUTTON,
                x = 20f, y = 740f, width = 350f, height = 56f,
                cornerRadius = CornerRadius.all(16f),
                fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 135f),
                shadow = ShadowStyle(true, "#8B5CF6", 0.4f, 0f, 10f, 22f),
                textStyle = TextStyleData("Confirm & Send $520.00", "Inter", 15f, 700, 0.2f, 20f, TextAlignMode.CENTER, "#FFFFFF"),
                interaction = PrototypeInteraction(
                    action = InteractionActionType.BACK,
                    transition = TransitionType.FADE
                )
            )
        )

        nodes[f2Id] = DesignNode(
            id = f2Id,
            name = "02 · Send Transfer",
            type = NodeType.FRAME,
            x = 510f, y = 80f, width = 390f, height = 844f,
            cornerRadius = CornerRadius.all(34f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"),
            stroke = StrokeStyle(true, "#2C2C42", 1.5f),
            shadow = ShadowStyle(true, "#000000", 0.55f, 0f, 18f, 38f),
            clipContent = true,
            childrenIds = f2Children
        )

        // Frame 3: Card Vault Overlay
        val f3Children = mutableListOf<String>()
        fun addToF3(n: DesignNode) {
            nodes[n.id] = n.copy(parentId = f3Id)
            f3Children += n.id
        }
        addToF3(
            DesignNode(
                id = "ov_handle", name = "Sheet Handle", type = NodeType.RECTANGLE,
                x = 148f, y = 14f, width = 54f, height = 5f,
                cornerRadius = CornerRadius.all(3f),
                fill = FillStyle(FillType.SOLID, "#475569")
            )
        )
        addToF3(
            DesignNode(
                id = "ov_title", name = "Overlay Title", type = NodeType.TEXT,
                x = 24f, y = 36f, width = 300f, height = 30f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("Card Controls", "Space Grotesk", 22f, 700, -0.3f, 28f, TextAlignMode.START, "#F8FAFC")
            )
        )
        addToF3(
            DesignNode(
                id = "ov_freeze", name = "Freeze Switch", type = NodeType.SWITCH,
                x = 24f, y = 84f, width = 302f, height = 52f,
                cornerRadius = CornerRadius.all(14f),
                fill = FillStyle(FillType.SOLID, "#1E1E2E"),
                stroke = StrokeStyle(true, "#33334B", 1f),
                textStyle = TextStyleData("Freeze Virtual Card", "Inter", 14f, 500, 0f, 18f, TextAlignMode.START, "#F8FAFC"),
                checked = false
            )
        )
        addToF3(
            DesignNode(
                id = "ov_intl", name = "International Radio", type = NodeType.RADIO,
                x = 24f, y = 152f, width = 302f, height = 40f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("Allow international payments", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1"),
                checked = true
            )
        )
        addToF3(
            DesignNode(
                id = "ov_limit_lbl", name = "Limit Label", type = NodeType.TEXT,
                x = 24f, y = 212f, width = 200f, height = 20f,
                fill = FillStyle(FillType.NONE),
                textStyle = TextStyleData("MONTHLY SPEND LIMIT", "JetBrains Mono", 11f, 600, 1f, 16f, TextAlignMode.START, "#94A3B8")
            )
        )
        addToF3(
            DesignNode(
                id = "ov_slider", name = "Limit Slider", type = NodeType.SLIDER,
                x = 24f, y = 238f, width = 302f, height = 40f,
                fill = FillStyle(FillType.SOLID, "#38BDF8"),
                sliderValue = 0.72f
            )
        )
        addToF3(
            DesignNode(
                id = "ov_close", name = "Done Button", type = NodeType.BUTTON,
                x = 24f, y = 310f, width = 302f, height = 50f,
                cornerRadius = CornerRadius.all(14f),
                fill = FillStyle(FillType.SOLID, "#8B5CF6"),
                textStyle = TextStyleData("Save & Close", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF"),
                interaction = PrototypeInteraction(
                    action = InteractionActionType.BACK,
                    transition = TransitionType.SLIDE_UP
                )
            )
        )

        nodes[f3Id] = DesignNode(
            id = f3Id,
            name = "03 · Card Overlay",
            type = NodeType.FRAME,
            x = 960f, y = 260f, width = 350f, height = 390f,
            cornerRadius = CornerRadius.all(28f),
            fill = FillStyle(FillType.SOLID, "#14141F"),
            stroke = StrokeStyle(true, "#434366", 1.5f),
            shadow = ShadowStyle(true, "#000000", 0.65f, 0f, 16f, 40f),
            clipContent = true,
            isOverlay = true,
            childrenIds = f3Children
        )

        val page1 = AutoLayoutEngine.reflowPage(
            DesignPage(
                id = "pg_main",
                name = "Mobile Flow",
                nodes = nodes,
                rootIds = listOf(f1Id, f2Id, f3Id)
            )
        )

        val reusableBtn = DesignNode(
            id = "cmp_primary_btn",
            name = "Glass Primary Button",
            type = NodeType.BUTTON,
            width = 220f, height = 48f,
            cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#6366F1", 120f),
            textStyle = TextStyleData("Continue", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF")
        )
        val reusableCard = DesignNode(
            id = "cmp_metric_card",
            name = "Metric Glass Card",
            type = NodeType.CARD,
            width = 168f, height = 108f,
            cornerRadius = CornerRadius.all(18f),
            fill = FillStyle(FillType.SOLID, "#1A1A29"),
            stroke = StrokeStyle(true, "#33334B", 1f)
        )

        return DesignDocument(
            id = newId("proj"),
            name = name,
            pages = listOf(page1),
            activePageId = page1.id,
            components = listOf(
                ComponentDef(name = "Glass Primary Button", category = "Buttons", rootNode = reusableBtn),
                ComponentDef(name = "Metric Glass Card", category = "Cards", rootNode = reusableCard)
            )
        )
    }

    private fun createCommerceProject(name: String): DesignDocument {
        val nodes = LinkedHashMap<String, DesignNode>()
        val f1Id = "shop_product"
        val f2Id = "shop_cart"

        val c1 = listOf("sh_nav", "sh_hero_img", "sh_title", "sh_price", "sh_desc", "sh_buy")
        nodes["sh_nav"] = DesignNode(
            id = "sh_nav", name = "Shop Bar", type = NodeType.NAV_BAR, parentId = f1Id,
            x = 0f, y = 0f, width = 390f, height = 64f,
            fill = FillStyle(FillType.SOLID, "#0F0F16"),
            textStyle = TextStyleData("Sonic Audio", "Space Grotesk", 20f, 700, -0.3f, 24f, TextAlignMode.START, "#F8FAFC"),
            iconName = "ShoppingBag"
        )
        nodes["sh_hero_img"] = DesignNode(
            id = "sh_hero_img", name = "Headphones Photo", type = NodeType.IMAGE, parentId = f1Id,
            x = 20f, y = 76f, width = 350f, height = 310f,
            cornerRadius = CornerRadius.all(26f),
            imageAssetKey = "sample_product",
            stroke = StrokeStyle(true, "#2D2D42", 1f)
        )
        nodes["sh_title"] = DesignNode(
            id = "sh_title", name = "Product Title", type = NodeType.TEXT, parentId = f1Id,
            x = 20f, y = 412f, width = 260f, height = 34f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Obsidian Studio Pro", "Space Grotesk", 26f, 700, -0.5f, 32f, TextAlignMode.START, "#F8FAFC")
        )
        nodes["sh_price"] = DesignNode(
            id = "sh_price", name = "Price Tag", type = NodeType.TEXT, parentId = f1Id,
            x = 285f, y = 416f, width = 85f, height = 28f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("$349", "JetBrains Mono", 22f, 700, 0f, 26f, TextAlignMode.END, "#A78BFA")
        )
        nodes["sh_desc"] = DesignNode(
            id = "sh_desc", name = "Description", type = NodeType.TEXT, parentId = f1Id,
            x = 20f, y = 458f, width = 350f, height = 66f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Spatial acoustic drivers with adaptive obsidian noise cancellation and 48-hour battery life.", "Inter", 14f, 400, 0f, 21f, TextAlignMode.START, "#94A3B8")
        )
        nodes["sh_buy"] = DesignNode(
            id = "sh_buy", name = "Add to Bag", type = NodeType.BUTTON, parentId = f1Id,
            x = 20f, y = 740f, width = 350f, height = 56f,
            cornerRadius = CornerRadius.all(18f),
            fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 110f),
            textStyle = TextStyleData("Add to Bag  ·  $349", "Inter", 15f, 700, 0.2f, 20f, TextAlignMode.CENTER, "#FFFFFF"),
            interaction = PrototypeInteraction(
                action = InteractionActionType.NAVIGATE,
                targetFrameId = f2Id,
                transition = TransitionType.SLIDE_LEFT
            )
        )
        nodes[f1Id] = DesignNode(
            id = f1Id, name = "Product Detail", type = NodeType.FRAME,
            x = 60f, y = 80f, width = 390f, height = 844f,
            cornerRadius = CornerRadius.all(34f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"),
            stroke = StrokeStyle(true, "#2E2E42", 1.5f),
            clipContent = true,
            childrenIds = c1
        )

        val c2 = listOf("ct_nav", "ct_list", "ct_checkout")
        nodes["ct_nav"] = DesignNode(
            id = "ct_nav", name = "Cart Header", type = NodeType.NAV_BAR, parentId = f2Id,
            x = 0f, y = 0f, width = 390f, height = 64f,
            fill = FillStyle(FillType.SOLID, "#0F0F16"),
            textStyle = TextStyleData("Your Bag", "Space Grotesk", 20f, 700, -0.2f, 24f, TextAlignMode.START, "#F8FAFC"),
            iconName = "ArrowBack",
            interaction = PrototypeInteraction(action = InteractionActionType.BACK, transition = TransitionType.SLIDE_RIGHT)
        )
        nodes["ct_list"] = DesignNode(
            id = "ct_list", name = "Bag Items", type = NodeType.LIST, parentId = f2Id,
            x = 20f, y = 84f, width = 350f, height = 196f,
            cornerRadius = CornerRadius.all(20f),
            fill = FillStyle(FillType.SOLID, "#161622"),
            stroke = StrokeStyle(true, "#2C2C40", 1f),
            items = listOf(
                "Obsidian Studio Pro|$349.00|Matte Black · Qty 1",
                "Express Courier|Free|Arrives Thu"
            )
        )
        nodes["ct_checkout"] = DesignNode(
            id = "ct_checkout", name = "Checkout CTA", type = NodeType.BUTTON, parentId = f2Id,
            x = 20f, y = 740f, width = 350f, height = 56f,
            cornerRadius = CornerRadius.all(18f),
            fill = FillStyle(FillType.SOLID, "#10B981"),
            textStyle = TextStyleData("Pay Now  ·  $349", "Inter", 15f, 700, 0.2f, 20f, TextAlignMode.CENTER, "#052E16"),
            interaction = PrototypeInteraction(action = InteractionActionType.BACK, transition = TransitionType.FADE)
        )
        nodes[f2Id] = DesignNode(
            id = f2Id, name = "Shopping Bag", type = NodeType.FRAME,
            x = 510f, y = 80f, width = 390f, height = 844f,
            cornerRadius = CornerRadius.all(34f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"),
            stroke = StrokeStyle(true, "#2E2E42", 1.5f),
            clipContent = true,
            childrenIds = c2
        )

        val page = DesignPage(id = "pg_shop", name = "Storefront", nodes = nodes, rootIds = listOf(f1Id, f2Id))
        return DesignDocument(id = newId("proj"), name = name, pages = listOf(page), activePageId = page.id)
    }

    private fun createDesignSystemProject(name: String): DesignDocument {
        val nodes = LinkedHashMap<String, DesignNode>()
        val fId = "ds_frame"
        val children = listOf("ds_h", "ds_b1", "ds_in", "ds_tabs", "ds_sw", "ds_cb", "ds_rb", "ds_sl")
        nodes["ds_h"] = DesignNode(
            id = "ds_h", name = "Kit Heading", type = NodeType.TEXT, parentId = fId,
            x = 24f, y = 32f, width = 340f, height = 36f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Forge Design Kit", "Space Grotesk", 28f, 700, -0.4f, 34f, TextAlignMode.START, "#F8FAFC")
        )
        nodes["ds_b1"] = DesignNode(
            id = "ds_b1", name = "Primary Button", type = NodeType.BUTTON, parentId = fId,
            x = 24f, y = 92f, width = 342f, height = 50f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 120f),
            textStyle = TextStyleData("Primary Action", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF")
        )
        nodes["ds_in"] = DesignNode(
            id = "ds_in", name = "Email Input", type = NodeType.INPUT, parentId = fId,
            x = 24f, y = 160f, width = 342f, height = 52f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#181826"), stroke = StrokeStyle(true, "#33334B", 1f),
            placeholderText = "alex@pixelforge.studio"
        )
        nodes["ds_tabs"] = DesignNode(
            id = "ds_tabs", name = "Segmented Tabs", type = NodeType.TABS, parentId = fId,
            x = 24f, y = 230f, width = 342f, height = 42f, cornerRadius = CornerRadius.all(12f),
            fill = FillStyle(FillType.SOLID, "#181826"), stroke = StrokeStyle(true, "#2D2D42", 1f),
            items = listOf("Design", "Tokens", "Code")
        )
        nodes["ds_sw"] = DesignNode(
            id = "ds_sw", name = "Switch Control", type = NodeType.SWITCH, parentId = fId,
            x = 24f, y = 290f, width = 342f, height = 52f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#181826"),
            textStyle = TextStyleData("Enable Glass Effects", "Inter", 14f, 500, 0f, 18f, TextAlignMode.START, "#F1F5F9")
        )
        nodes["ds_cb"] = DesignNode(
            id = "ds_cb", name = "Checkbox Control", type = NodeType.CHECKBOX, parentId = fId,
            x = 24f, y = 360f, width = 342f, height = 36f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Sync design system tokens", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1")
        )
        nodes["ds_rb"] = DesignNode(
            id = "ds_rb", name = "Radio Control", type = NodeType.RADIO, parentId = fId,
            x = 24f, y = 408f, width = 342f, height = 36f,
            fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Default spacing grid (8pt)", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1")
        )
        nodes["ds_sl"] = DesignNode(
            id = "ds_sl", name = "Opacity Slider", type = NodeType.SLIDER, parentId = fId,
            x = 24f, y = 464f, width = 342f, height = 42f,
            fill = FillStyle(FillType.SOLID, "#8B5CF6"),
            sliderValue = 0.7f
        )
        nodes[fId] = DesignNode(
            id = fId, name = "Component Sheet", type = NodeType.FRAME,
            x = 80f, y = 80f, width = 390f, height = 700f, cornerRadius = CornerRadius.all(32f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"), stroke = StrokeStyle(true, "#2D2D42", 1.5f),
            clipContent = true, childrenIds = children
        )
        val page = DesignPage(id = "pg_ds", name = "Design System", nodes = nodes, rootIds = listOf(fId))
        return DesignDocument(id = newId("proj"), name = name, pages = listOf(page), activePageId = page.id)
    }

    private fun createUxWireframeProject(name: String): DesignDocument {
        val nodes = LinkedHashMap<String, DesignNode>()
        val f1Id = "ux_persona"
        val f2Id = "ux_flow"

        val c1 = listOf("ux_badge", "ux_title", "ux_card", "ux_goals", "ux_pain", "ux_next")
        nodes["ux_badge"] = DesignNode(
            id = "ux_badge", name = "UX Step Tag", type = NodeType.BUTTON, parentId = f1Id,
            x = 24f, y = 32f, width = 132f, height = 30f, cornerRadius = CornerRadius.all(15f),
            fill = FillStyle(FillType.SOLID, "#2A1B2E"), stroke = StrokeStyle(true, "#F43F5E", 1f),
            textStyle = TextStyleData("01 · PERSONA", "JetBrains Mono", 11f, 600, 0.8f, 14f, TextAlignMode.CENTER, "#FDA4AF")
        )
        nodes["ux_title"] = DesignNode(
            id = "ux_title", name = "Persona Title", type = NodeType.TEXT, parentId = f1Id,
            x = 24f, y = 78f, width = 342f, height = 38f, fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Maya · Mobile Designer", "Plus Jakarta Sans", 24f, 700, -0.3f, 30f, TextAlignMode.START, "#F8FAFC")
        )
        nodes["ux_card"] = DesignNode(
            id = "ux_card", name = "Empathy Summary", type = NodeType.CARD, parentId = f1Id,
            x = 24f, y = 130f, width = 342f, height = 112f, cornerRadius = CornerRadius.all(18f),
            fill = FillStyle(FillType.SOLID, "#181826"), stroke = StrokeStyle(true, "#33334B", 1f)
        )
        nodes["ux_goals"] = DesignNode(
            id = "ux_goals", name = "User Goals List", type = NodeType.LIST, parentId = f1Id,
            x = 24f, y = 262f, width = 342f, height = 198f, cornerRadius = CornerRadius.all(18f),
            fill = FillStyle(FillType.SOLID, "#151520"), stroke = StrokeStyle(true, "#2D2D42", 1f),
            items = listOf("Fast prototyping|High|On mobile", "Clean handoff|High|8 code exports", "Reusable tokens|Med|Sync styles")
        )
        nodes["ux_pain"] = DesignNode(
            id = "ux_pain", name = "Pain Points Note", type = NodeType.TEXT, parentId = f1Id,
            x = 24f, y = 482f, width = 342f, height = 74f, fill = FillStyle(FillType.NONE),
            textStyle = TextStyleData("Pain points: tiny touch handles, missing custom fonts, and hard-to-find layer groups on phones.", "Inter", 13f, 400, 0f, 20f, TextAlignMode.START, "#CBD5E1")
        )
        nodes["ux_next"] = DesignNode(
            id = "ux_next", name = "Open User Flow", type = NodeType.BUTTON, parentId = f1Id,
            x = 24f, y = 736f, width = 342f, height = 54f, cornerRadius = CornerRadius.all(16f),
            fill = FillStyle(FillType.LINEAR_GRADIENT, "#F43F5E", "#F43F5E", "#8B5CF6", 120f),
            textStyle = TextStyleData("Next: Wireframe Flow →", "Poppins", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF"),
            interaction = PrototypeInteraction(action = InteractionActionType.NAVIGATE, targetFrameId = f2Id, transition = TransitionType.SLIDE_LEFT)
        )
        nodes[f1Id] = DesignNode(
            id = f1Id, name = "UX · Persona Sheet", type = NodeType.FRAME,
            x = 60f, y = 80f, width = 390f, height = 844f, cornerRadius = CornerRadius.all(32f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"), stroke = StrokeStyle(true, "#F43F5E", 1.5f),
            clipContent = true, childrenIds = c1
        )

        val c2 = listOf("uf_nav", "uf_s1", "uf_s2", "uf_s3", "uf_back")
        nodes["uf_nav"] = DesignNode(
            id = "uf_nav", name = "Flow Header", type = NodeType.NAV_BAR, parentId = f2Id,
            x = 0f, y = 0f, width = 390f, height = 64f, fill = FillStyle(FillType.SOLID, "#12121C"),
            textStyle = TextStyleData("User Journey", "Plus Jakarta Sans", 19f, 700), iconName = "ArrowBack",
            interaction = PrototypeInteraction(action = InteractionActionType.BACK, transition = TransitionType.SLIDE_RIGHT)
        )
        nodes["uf_s1"] = DesignNode(
            id = "uf_s1", name = "Wireframe Block 1", type = NodeType.CARD, parentId = f2Id,
            x = 24f, y = 90f, width = 342f, height = 132f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#1A1A28"), stroke = StrokeStyle(true, "#64748B", 1.5f, dashed = true)
        )
        nodes["uf_s2"] = DesignNode(
            id = "uf_s2", name = "Wireframe Block 2", type = NodeType.LIST, parentId = f2Id,
            x = 24f, y = 246f, width = 342f, height = 196f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#161622"), stroke = StrokeStyle(true, "#475569", 1.2f, dashed = true),
            items = listOf("Discover|Step 1|Browse templates", "Customize|Step 2|Transform & fonts", "Export|Step 3|Copy clean code")
        )
        nodes["uf_s3"] = DesignNode(
            id = "uf_s3", name = "UX Tabs", type = NodeType.TABS, parentId = f2Id,
            x = 24f, y = 468f, width = 342f, height = 44f, cornerRadius = CornerRadius.all(12f),
            fill = FillStyle(FillType.SOLID, "#181826"), items = listOf("Lo-Fi", "Hi-Fi", "Proto")
        )
        nodes["uf_back"] = DesignNode(
            id = "uf_back", name = "Back to Persona", type = NodeType.BUTTON, parentId = f2Id,
            x = 24f, y = 736f, width = 342f, height = 52f, cornerRadius = CornerRadius.all(14f),
            fill = FillStyle(FillType.SOLID, "#1F1F30"), stroke = StrokeStyle(true, "#475569", 1f),
            textStyle = TextStyleData("← Back to Persona", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#E2E8F0"),
            interaction = PrototypeInteraction(action = InteractionActionType.BACK, transition = TransitionType.SLIDE_RIGHT)
        )
        nodes[f2Id] = DesignNode(
            id = f2Id, name = "UX · Wireframe Flow", type = NodeType.FRAME,
            x = 510f, y = 80f, width = 390f, height = 844f, cornerRadius = CornerRadius.all(32f),
            fill = FillStyle(FillType.SOLID, "#0D0D14"), stroke = StrokeStyle(true, "#38BDF8", 1.5f),
            clipContent = true, childrenIds = c2
        )

        val page = DesignPage(id = "pg_ux", name = "UX Research", nodes = nodes, rootIds = listOf(f1Id, f2Id))
        return DesignDocument(id = newId("proj"), name = name, pages = listOf(page), activePageId = page.id)
    }

    fun createCustomCanvas(
        name: String,
        width: Float,
        height: Float,
        cornerRadius: Float = 28f,
        bgHex: String = "#12121A"
    ): DesignDocument {
        val fId = newId("frame")
        val cleanBg = bgHex.ifBlank { "#12121A" }
        val isLightBg = cleanBg.equals("#FFFFFF", true) || cleanBg.equals("#F8FAFC", true) || cleanBg.equals("#F1F5F9", true)
        val strokeHex = if (isLightBg) "#CBD5E1" else "#2D2D42"
        val frame = DesignNode(
            id = fId,
            name = name.ifBlank { "Canvas" },
            type = NodeType.FRAME,
            x = 60f,
            y = 80f,
            width = width.coerceIn(100f, 4096f),
            height = height.coerceIn(100f, 4096f),
            cornerRadius = CornerRadius.all(cornerRadius.coerceIn(0f, minOf(width, height) / 2f)),
            fill = FillStyle(FillType.SOLID, cleanBg),
            stroke = StrokeStyle(true, strokeHex, 1.5f),
            clipContent = true
        )
        val page = DesignPage(
            id = newId("pg"),
            name = "Page 1",
            nodes = mapOf(fId to frame),
            rootIds = listOf(fId)
        )
        return DesignDocument(
            id = newId("proj"),
            name = name.ifBlank { "Untitled Design" },
            pages = listOf(page),
            activePageId = page.id
        )
    }

    private fun createBlankProject(name: String): DesignDocument =
        createCustomCanvas(name = name, width = 390f, height = 844f, cornerRadius = 34f, bgHex = "#12121A")
}
