package com.example.core.model

import java.util.UUID

fun newId(prefix: String = "n"): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

enum class NodeType(val label: String, val isContainer: Boolean = false) {
    FRAME("Frame", true),
    GROUP("Group", true),
    RECTANGLE("Rectangle", false),
    CIRCLE("Circle", false),
    LINE("Line", false),
    TEXT("Text", false),
    BUTTON("Button", false),
    CARD("Card", true),
    IMAGE("Image", false),
    ICON("Icon", false),
    SVG("SVG Vector", false),
    INPUT("Input Field", false),
    NAV_BAR("Top Nav Bar", false),
    BOTTOM_NAV("Bottom Nav", false),
    TABS("Tabs", false),
    LIST("List", true),
    CHECKBOX("Checkbox", false),
    RADIO("Radio Button", false),
    SWITCH("Switch", false),
    SLIDER("Slider", false),
    COMPONENT_INSTANCE("Instance", true)
}

enum class FillType { NONE, SOLID, LINEAR_GRADIENT, RADIAL_GRADIENT, ANGULAR_GRADIENT }

enum class StrokeAlign { INSIDE, CENTER, OUTSIDE }

enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    HARD_LIGHT("Hard Light"),
    DIFFERENCE("Difference")
}

enum class LayoutMode { NONE, HORIZONTAL, VERTICAL }

enum class MainAxisAlign { START, CENTER, END, SPACE_BETWEEN }

enum class CrossAxisAlign { START, CENTER, END, STRETCH }

enum class SizingMode { FIXED, HUG, FILL }

enum class HorizontalConstraint { LEFT, RIGHT, CENTER, SCALE, LEFT_RIGHT }

enum class VerticalConstraint { TOP, BOTTOM, CENTER, SCALE, TOP_BOTTOM }

enum class TextAlignMode { START, CENTER, END }

enum class TextDecorationMode { NONE, UNDERLINE, LINE_THROUGH }

enum class TransitionType(val label: String) {
    INSTANT("Instant"),
    FADE("Fade"),
    SLIDE_LEFT("Slide Left"),
    SLIDE_RIGHT("Slide Right"),
    SLIDE_UP("Slide Up"),
    SMART_ANIMATE("Smart Animate")
}

enum class InteractionTrigger(val label: String) {
    ON_TAP("On Tap"),
    ON_DOUBLE_TAP("On Double Tap")
}

enum class InteractionActionType(val label: String) {
    NAVIGATE("Navigate to"),
    OVERLAY("Open overlay"),
    BACK("Go back"),
    TOGGLE_STATE("Toggle control")
}

enum class EditorTool(val label: String) {
    SELECT("Select"),
    HAND("Pan"),
    FRAME("Frame"),
    RECT("Shape"),
    CIRCLE("Circle"),
    LINE("Line"),
    TEXT("Text"),
    BUTTON("Button"),
    IMAGE("Image"),
    PEN("Pen"),
    PENCIL("Pencil"),
    PROTOTYPE("Proto"),
    COMMENT("Comment")
}

enum class CodeFormat(val label: String, val extension: String, val shortTag: String) {
    JETPACK_COMPOSE("Jetpack Compose", "kt", "Compose"),
    ANDROID_XML("Android XML", "xml", "XML"),
    FLUTTER_DART("Flutter Dart", "dart", "Flutter"),
    HTML("HTML5", "html", "HTML"),
    CSS("CSS3", "css", "CSS"),
    REACT_JSX("React JSX", "jsx", "React"),
    REACT_NATIVE("React Native", "tsx", "RN"),
    TAILWIND("Tailwind CSS", "html", "TW")
}

enum class ExportImageFormat(val label: String, val extension: String, val mimeType: String) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
    WEBP("WebP", "webp", "image/webp"),
    SVG("SVG", "svg", "image/svg+xml"),
    PDF("PDF", "pdf", "application/pdf"),
    JSON("PixelForge JSON", "pfs.json", "application/json"),
    ZIP("Project ZIP", "zip", "application/zip")
}

data class GradientStop(
    val colorHex: String,
    val position: Float
)

data class FillStyle(
    val type: FillType = FillType.SOLID,
    val colorHex: String = "#1F1F2E",
    val gradientStartHex: String = "#8B5CF6",
    val gradientEndHex: String = "#38BDF8",
    val gradientAngleDeg: Float = 135f,
    val stops: List<GradientStop> = emptyList(),
    val opacity: Float = 1f
)

data class StrokeStyle(
    val enabled: Boolean = false,
    val colorHex: String = "#3A3A52",
    val width: Float = 1f,
    val align: StrokeAlign = StrokeAlign.INSIDE,
    val dashed: Boolean = false
)

data class ShadowStyle(
    val enabled: Boolean = false,
    val colorHex: String = "#000000",
    val opacity: Float = 0.45f,
    val offsetX: Float = 0f,
    val offsetY: Float = 8f,
    val blurRadius: Float = 20f,
    val spread: Float = 0f
)

data class CornerRadius(
    val topLeft: Float = 0f,
    val topRight: Float = 0f,
    val bottomRight: Float = 0f,
    val bottomLeft: Float = 0f
) {
    val isUniform: Boolean get() = topLeft == topRight && topRight == bottomRight && bottomRight == bottomLeft
    val uniform: Float get() = topLeft

    companion object {
        fun all(r: Float) = CornerRadius(r, r, r, r)
    }
}

data class PaddingValuesData(
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f
) {
    companion object {
        fun all(v: Float) = PaddingValuesData(v, v, v, v)
        fun symmetric(h: Float = 0f, v: Float = 0f) = PaddingValuesData(v, h, v, h)
    }
}

data class AutoLayoutConfig(
    val mode: LayoutMode = LayoutMode.NONE,
    val spacing: Float = 12f,
    val padding: PaddingValuesData = PaddingValuesData.all(16f),
    val mainAxisAlign: MainAxisAlign = MainAxisAlign.START,
    val crossAxisAlign: CrossAxisAlign = CrossAxisAlign.START,
    val widthSizing: SizingMode = SizingMode.FIXED,
    val heightSizing: SizingMode = SizingMode.FIXED,
    val wrap: Boolean = false,
    val minWidth: Float = 0f,
    val maxWidth: Float = 0f,
    val minHeight: Float = 0f,
    val maxHeight: Float = 0f
)

data class ConstraintsConfig(
    val horizontal: HorizontalConstraint = HorizontalConstraint.LEFT,
    val vertical: VerticalConstraint = VerticalConstraint.TOP
)

data class TextStyleData(
    val content: String = "Text",
    val fontFamily: String = "Inter",
    val fontSize: Float = 16f,
    val fontWeight: Int = 500,
    val letterSpacing: Float = 0f,
    val lineHeight: Float = 22f,
    val textAlign: TextAlignMode = TextAlignMode.START,
    val colorHex: String = "#F8FAFC",
    val backgroundHex: String = "",
    val decoration: TextDecorationMode = TextDecorationMode.NONE,
    val softWrap: Boolean = true,
    val maxLines: Int = 0,
    val strokeEnabled: Boolean = false,
    val strokeColorHex: String = "#000000",
    val strokeWidth: Float = 1f,
    val shadowEnabled: Boolean = false,
    val shadowColorHex: String = "#000000",
    val shadowBlur: Float = 6f,
    val shadowOffsetY: Float = 2f,
    val paragraphSpacing: Float = 0f
)

data class PrototypeInteraction(
    val id: String = newId("int"),
    val trigger: InteractionTrigger = InteractionTrigger.ON_TAP,
    val action: InteractionActionType = InteractionActionType.NAVIGATE,
    val targetFrameId: String? = null,
    val transition: TransitionType = TransitionType.SLIDE_LEFT,
    val durationMs: Int = 280
)

data class DesignNode(
    val id: String = newId("n"),
    val name: String,
    val type: NodeType,
    val parentId: String? = null,
    val x: Float = 40f,
    val y: Float = 40f,
    val width: Float = 120f,
    val height: Float = 48f,
    val rotation: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val skewX: Float = 0f,
    val skewY: Float = 0f,
    val pivotX: Float = 0.5f,
    val pivotY: Float = 0.5f,
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val aspectLocked: Boolean = false,
    val opacity: Float = 1f,
    val blurRadius: Float = 0f,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val colorTagHex: String = "",
    val visible: Boolean = true,
    val locked: Boolean = false,
    val clipContent: Boolean = false,
    val scrollable: Boolean = false,
    val isOverlay: Boolean = false,
    val isSection: Boolean = false,
    val fill: FillStyle = FillStyle(),
    val stroke: StrokeStyle = StrokeStyle(),
    val shadow: ShadowStyle = ShadowStyle(),
    val cornerRadius: CornerRadius = CornerRadius(),
    val margin: PaddingValuesData = PaddingValuesData(),
    val constraints: ConstraintsConfig = ConstraintsConfig(),
    val autoLayout: AutoLayoutConfig = AutoLayoutConfig(),
    val textStyle: TextStyleData? = null,
    // Component-specific properties
    val iconName: String = "Star",
    val imageAssetKey: String = "sample_gradient", // bundled key or local file path
    val imageContentScale: String = "Crop", // Crop, Fit, Fill
    val svgPathData: String = "",
    val placeholderText: String = "Enter text...",
    val items: List<String> = emptyList(), // tabs, nav labels, list rows
    val selectedIndex: Int = 0,
    val checked: Boolean = true,
    val sliderValue: Float = 0.65f,
    val componentId: String? = null,
    val variantName: String = "Default",
    val colorTokenId: String? = null,
    val typographyTokenId: String? = null,
    val interaction: PrototypeInteraction? = null,
    val childrenIds: List<String> = emptyList()
)

data class CommentPin(
    val id: String = newId("cmt"),
    val x: Float,
    val y: Float,
    val author: String = "Designer",
    val message: String,
    val resolved: Boolean = false,
    val replies: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class VersionSnapshot(
    val id: String = newId("ver"),
    val label: String,
    val note: String = "",
    val pageJson: String,
    val frameCount: Int,
    val nodeCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)

data class DesignPage(
    val id: String = newId("pg"),
    val name: String = "Page 1",
    val nodes: Map<String, DesignNode> = emptyMap(),
    val rootIds: List<String> = emptyList(),
    val guidesHorizontal: List<Float> = emptyList(),
    val guidesVertical: List<Float> = emptyList(),
    val comments: List<CommentPin> = emptyList()
)

data class ColorToken(
    val id: String = newId("col"),
    val name: String,
    val hex: String,
    val description: String = ""
)

data class TypographyToken(
    val id: String = newId("typ"),
    val name: String,
    val fontFamily: String = "Inter",
    val fontSize: Float = 16f,
    val fontWeight: Int = 500,
    val lineHeight: Float = 22f,
    val letterSpacing: Float = 0f
)

data class SpacingToken(
    val id: String = newId("spc"),
    val name: String,
    val value: Float
)

data class ComponentVariant(
    val name: String,
    val fillHex: String,
    val textHex: String,
    val strokeHex: String = ""
)

data class ComponentDef(
    val id: String = newId("cmp"),
    val name: String,
    val category: String = "General",
    val rootNode: DesignNode,
    val childrenNodes: List<DesignNode> = emptyList(),
    val variants: List<ComponentVariant> = listOf(
        ComponentVariant("Default", "#8B5CF6", "#FFFFFF"),
        ComponentVariant("Secondary", "#252536", "#E2E8F0", "#3B3B54"),
        ComponentVariant("Outline", "#00000000", "#A78BFA", "#8B5CF6")
    )
)

enum class VariableType(val label: String) {
    COLOR("Color"),
    NUMBER("Number"),
    STRING("String"),
    BOOLEAN("Boolean")
}

data class DesignVariable(
    val id: String = newId("var"),
    val name: String,
    val type: VariableType,
    val valuesByMode: Map<String, String> = mapOf("Dark" to "#8B5CF6", "Light" to "#6D28D9"),
    val description: String = ""
) {
    fun valueForMode(mode: String): String =
        valuesByMode[mode] ?: valuesByMode.values.firstOrNull().orEmpty()
}

data class VariableCollection(
    val id: String = newId("vcol"),
    val name: String,
    val modes: List<String> = listOf("Dark", "Light"),
    val activeMode: String = "Dark",
    val variables: List<DesignVariable> = emptyList()
)

data class DesignSystem(
    val colorTokens: List<ColorToken> = defaultColorTokens(),
    val typographyTokens: List<TypographyToken> = defaultTypographyTokens(),
    val spacingTokens: List<SpacingToken> = defaultSpacingTokens(),
    val variableCollections: List<VariableCollection> = defaultVariableCollections()
)

data class DesignDocument(
    val id: String = newId("proj"),
    val name: String = "Untitled Design",
    val version: Int = 1,
    val updatedAt: Long = System.currentTimeMillis(),
    val pages: List<DesignPage> = listOf(DesignPage()),
    val activePageId: String = pages.first().id,
    val components: List<ComponentDef> = emptyList(),
    val designSystem: DesignSystem = DesignSystem(),
    val versions: List<VersionSnapshot> = emptyList()
) {
    val activePage: DesignPage
        get() = pages.firstOrNull { it.id == activePageId } ?: pages.first()

    fun updateActivePage(transform: (DesignPage) -> DesignPage): DesignDocument {
        val updated = pages.map { if (it.id == activePage.id) transform(it) else it }
        return copy(pages = updated, updatedAt = System.currentTimeMillis())
    }
}

data class FramePreset(
    val name: String,
    val category: String,
    val width: Float,
    val height: Float,
    val cornerRadius: Float = 36f
)

object FramePresets {
    val all = listOf(
        FramePreset("Android Compact", "Android", 390f, 844f, 34f),
        FramePreset("Pixel 9 Pro", "Android", 412f, 915f, 38f),
        FramePreset("iPhone 16 Pro", "iPhone", 393f, 852f, 44f),
        FramePreset("iPhone 16 Max", "iPhone", 430f, 932f, 46f),
        FramePreset("Tablet Portrait", "Tablet", 768f, 1024f, 24f),
        FramePreset("Tablet Landscape", "Tablet", 1024f, 768f, 24f),
        FramePreset("Card / Modal", "Custom", 340f, 420f, 24f),
        FramePreset("Square Banner", "Custom", 400f, 400f, 20f)
    )
}

fun defaultColorTokens() = listOf(
    ColorToken("col_primary", "Primary / Violet", "#8B5CF6", "Brand accent"),
    ColorToken("col_primary_dim", "Primary / Deep", "#6D28D9", "Pressed state"),
    ColorToken("col_cyan", "Accent / Cyan", "#38BDF8", "Highlight & links"),
    ColorToken("col_bg", "Surface / Void", "#0E0E14", "Canvas base"),
    ColorToken("col_card", "Surface / Glass", "#1A1A26", "Elevated card"),
    ColorToken("col_border", "Border / Subtle", "#2E2E42", "Hairline stroke"),
    ColorToken("col_text", "Text / Primary", "#F8FAFC", "High contrast"),
    ColorToken("col_muted", "Text / Muted", "#94A3B8", "Secondary copy"),
    ColorToken("col_success", "Semantic / Success", "#10B981", "Positive action"),
    ColorToken("col_danger", "Semantic / Danger", "#F43F5E", "Destructive action")
)

fun defaultTypographyTokens() = listOf(
    TypographyToken("typ_display", "Display Large", "Space Grotesk", 30f, 700, 36f, -0.5f),
    TypographyToken("typ_h1", "Heading 1", "Space Grotesk", 24f, 700, 30f, -0.3f),
    TypographyToken("typ_h2", "Heading 2", "Space Grotesk", 18f, 600, 24f, -0.1f),
    TypographyToken("typ_body", "Body", "Inter", 14f, 400, 20f, 0f),
    TypographyToken("typ_label", "Label / Button", "Inter", 14f, 600, 18f, 0.2f),
    TypographyToken("typ_caption", "Caption / Mono", "JetBrains Mono", 11f, 500, 15f, 0.4f)
)

fun defaultSpacingTokens() = listOf(
    SpacingToken("spc_xs", "XS", 4f),
    SpacingToken("spc_sm", "SM", 8f),
    SpacingToken("spc_md", "MD", 12f),
    SpacingToken("spc_lg", "LG", 16f),
    SpacingToken("spc_xl", "XL", 24f),
    SpacingToken("spc_2xl", "2XL", 32f)
)

fun defaultVariableCollections() = listOf(
    VariableCollection(
        id = "vcol_brand",
        name = "Theme Tokens",
        modes = listOf("Dark", "Light"),
        activeMode = "Dark",
        variables = listOf(
            DesignVariable(
                id = "var_surface",
                name = "surface/canvas",
                type = VariableType.COLOR,
                valuesByMode = mapOf("Dark" to "#0E0E14", "Light" to "#F4F6FB"),
                description = "Primary screen background"
            ),
            DesignVariable(
                id = "var_card",
                name = "surface/card",
                type = VariableType.COLOR,
                valuesByMode = mapOf("Dark" to "#1A1A26", "Light" to "#FFFFFF"),
                description = "Elevated container fill"
            ),
            DesignVariable(
                id = "var_accent",
                name = "brand/primary",
                type = VariableType.COLOR,
                valuesByMode = mapOf("Dark" to "#8B5CF6", "Light" to "#6D28D9"),
                description = "Interactive accent"
            ),
            DesignVariable(
                id = "var_ink",
                name = "text/primary",
                type = VariableType.COLOR,
                valuesByMode = mapOf("Dark" to "#F8FAFC", "Light" to "#0F172A"),
                description = "High-contrast body ink"
            ),
            DesignVariable(
                id = "var_radius",
                name = "shape/radius_card",
                type = VariableType.NUMBER,
                valuesByMode = mapOf("Dark" to "20", "Light" to "14"),
                description = "Default card corner radius"
            ),
            DesignVariable(
                id = "var_gap",
                name = "layout/gap_md",
                type = VariableType.NUMBER,
                valuesByMode = mapOf("Dark" to "12", "Light" to "16"),
                description = "Standard Auto Layout gap"
            ),
            DesignVariable(
                id = "var_cta",
                name = "copy/primary_cta",
                type = VariableType.STRING,
                valuesByMode = mapOf("Dark" to "Get Started", "Light" to "Continue"),
                description = "Primary button label"
            ),
            DesignVariable(
                id = "var_show_badge",
                name = "flags/show_badge",
                type = VariableType.BOOLEAN,
                valuesByMode = mapOf("Dark" to "true", "Light" to "false"),
                description = "Toggle layer visibility"
            )
        )
    )
)
