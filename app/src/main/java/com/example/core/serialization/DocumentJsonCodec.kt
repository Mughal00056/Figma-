package com.example.core.serialization

import com.example.core.model.AutoLayoutConfig
import com.example.core.model.BlendModeType
import com.example.core.model.ColorToken
import com.example.core.model.CommentPin
import com.example.core.model.VersionSnapshot
import com.example.core.model.ComponentDef
import com.example.core.model.ComponentVariant
import com.example.core.model.ConstraintsConfig
import com.example.core.model.CornerRadius
import com.example.core.model.CrossAxisAlign
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.DesignSystem
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.GradientStop
import com.example.core.model.HorizontalConstraint
import com.example.core.model.InteractionActionType
import com.example.core.model.InteractionTrigger
import com.example.core.model.LayoutMode
import com.example.core.model.MainAxisAlign
import com.example.core.model.NodeType
import com.example.core.model.PaddingValuesData
import com.example.core.model.PrototypeInteraction
import com.example.core.model.ShadowStyle
import com.example.core.model.SizingMode
import com.example.core.model.SpacingToken
import com.example.core.model.StrokeAlign
import com.example.core.model.StrokeStyle
import com.example.core.model.TextAlignMode
import com.example.core.model.TextDecorationMode
import com.example.core.model.TextStyleData
import com.example.core.model.TransitionType
import com.example.core.model.TypographyToken
import com.example.core.model.DesignVariable
import com.example.core.model.VariableCollection
import com.example.core.model.VariableType
import com.example.core.model.VerticalConstraint
import com.example.core.model.defaultVariableCollections
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-reflection, fast, memory-safe JSON codec for PixelForge Studio (.pfs.json).
 */
object DocumentJsonCodec {

    fun encode(doc: DesignDocument, pretty: Boolean = false): String {
        val root = JSONObject()
        root.put("format", "pixelforge-studio")
        root.put("id", doc.id)
        root.put("name", doc.name)
        root.put("version", doc.version)
        root.put("updatedAt", doc.updatedAt)
        root.put("activePageId", doc.activePageId)

        val pagesArr = JSONArray()
        doc.pages.forEach { pagesArr.put(encodePage(it)) }
        root.put("pages", pagesArr)

        val compArr = JSONArray()
        doc.components.forEach { compArr.put(encodeComponent(it)) }
        root.put("components", compArr)

        root.put("designSystem", encodeDesignSystem(doc.designSystem))

        val verArr = JSONArray()
        doc.versions.forEach { v ->
            verArr.put(JSONObject().apply {
                put("id", v.id)
                put("label", v.label)
                put("note", v.note)
                put("pageJson", v.pageJson)
                put("frameCount", v.frameCount)
                put("nodeCount", v.nodeCount)
                put("createdAt", v.createdAt)
            })
        }
        root.put("versions", verArr)
        return if (pretty) root.toString(2) else root.toString()
    }

    fun decode(json: String): DesignDocument {
        val root = JSONObject(json)
        val pagesArr = root.optJSONArray("pages") ?: JSONArray()
        val pages = buildList {
            for (i in 0 until pagesArr.length()) {
                add(decodePage(pagesArr.getJSONObject(i)))
            }
        }.ifEmpty { listOf(DesignPage()) }

        val compArr = root.optJSONArray("components") ?: JSONArray()
        val components = buildList {
            for (i in 0 until compArr.length()) {
                add(decodeComponent(compArr.getJSONObject(i)))
            }
        }

        val dsObj = root.optJSONObject("designSystem")
        val ds = if (dsObj != null) decodeDesignSystem(dsObj) else DesignSystem()

        val verArr = root.optJSONArray("versions") ?: JSONArray()
        val versions = buildList {
            for (i in 0 until verArr.length()) {
                val vo = verArr.getJSONObject(i)
                add(
                    VersionSnapshot(
                        id = vo.optString("id"),
                        label = vo.optString("label", "Snapshot"),
                        note = vo.optString("note", ""),
                        pageJson = vo.optString("pageJson", "{}"),
                        frameCount = vo.optInt("frameCount", 1),
                        nodeCount = vo.optInt("nodeCount", 0),
                        createdAt = vo.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val activeId = root.optString("activePageId", pages.first().id)
        return DesignDocument(
            id = root.optString("id", "proj_imported"),
            name = root.optString("name", "Imported Design"),
            version = root.optInt("version", 1),
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis()),
            pages = pages,
            activePageId = if (pages.any { it.id == activeId }) activeId else pages.first().id,
            components = components,
            designSystem = ds,
            versions = versions
        )
    }

    private fun encodePage(page: DesignPage): JSONObject = JSONObject().apply {
        put("id", page.id)
        put("name", page.name)
        put("rootIds", JSONArray(page.rootIds))
        put("guidesH", JSONArray(page.guidesHorizontal.map { it.toDouble() }))
        put("guidesV", JSONArray(page.guidesVertical.map { it.toDouble() }))
        val nodesArr = JSONArray()
        page.nodes.values.forEach { nodesArr.put(encodeNode(it)) }
        put("nodes", nodesArr)
        val cmtArr = JSONArray()
        page.comments.forEach { c ->
            cmtArr.put(JSONObject().apply {
                put("id", c.id)
                put("x", c.x.toDouble())
                put("y", c.y.toDouble())
                put("author", c.author)
                put("message", c.message)
                put("resolved", c.resolved)
                put("replies", JSONArray(c.replies))
                put("createdAt", c.createdAt)
            })
        }
        put("comments", cmtArr)
    }

    private fun decodePage(obj: JSONObject): DesignPage {
        val rootIds = obj.optJSONArray("rootIds").toStringList()
        val guidesH = obj.optJSONArray("guidesH").toFloatList()
        val guidesV = obj.optJSONArray("guidesV").toFloatList()
        val nodesArr = obj.optJSONArray("nodes") ?: JSONArray()
        val nodes = LinkedHashMap<String, DesignNode>()
        for (i in 0 until nodesArr.length()) {
            val n = decodeNode(nodesArr.getJSONObject(i))
            nodes[n.id] = n
        }
        val cmtArr = obj.optJSONArray("comments") ?: JSONArray()
        val comments = buildList {
            for (i in 0 until cmtArr.length()) {
                val co = cmtArr.getJSONObject(i)
                add(
                    CommentPin(
                        id = co.optString("id"),
                        x = co.optDouble("x", 0.0).toFloat(),
                        y = co.optDouble("y", 0.0).toFloat(),
                        author = co.optString("author", "Designer"),
                        message = co.optString("message", ""),
                        resolved = co.optBoolean("resolved", false),
                        replies = co.optJSONArray("replies").toStringList(),
                        createdAt = co.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        return DesignPage(
            id = obj.optString("id", "pg_1"),
            name = obj.optString("name", "Page 1"),
            nodes = nodes,
            rootIds = rootIds.filter { nodes.containsKey(it) },
            guidesHorizontal = guidesH,
            guidesVertical = guidesV,
            comments = comments
        )
    }

    private fun encodeNode(n: DesignNode): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("name", n.name)
        put("type", n.type.name)
        put("parentId", n.parentId ?: JSONObject.NULL)
        put("x", n.x.toDouble())
        put("y", n.y.toDouble())
        put("width", n.width.toDouble())
        put("height", n.height.toDouble())
        put("rotation", n.rotation.toDouble())
        put("scaleX", n.scaleX.toDouble())
        put("scaleY", n.scaleY.toDouble())
        put("skewX", n.skewX.toDouble())
        put("skewY", n.skewY.toDouble())
        put("pivotX", n.pivotX.toDouble())
        put("pivotY", n.pivotY.toDouble())
        put("flipX", n.flipX)
        put("flipY", n.flipY)
        put("aspectLocked", n.aspectLocked)
        put("opacity", n.opacity.toDouble())
        put("blurRadius", n.blurRadius.toDouble())
        put("blendMode", n.blendMode.name)
        put("colorTagHex", n.colorTagHex)
        put("visible", n.visible)
        put("locked", n.locked)
        put("clipContent", n.clipContent)
        put("scrollable", n.scrollable)
        put("isOverlay", n.isOverlay)
        put("fill", encodeFill(n.fill))
        put("stroke", encodeStroke(n.stroke))
        put("shadow", encodeShadow(n.shadow))
        put("cornerRadius", encodeCornerRadius(n.cornerRadius))
        put("margin", encodePadding(n.margin))
        put("constraints", JSONObject().apply {
            put("h", n.constraints.horizontal.name)
            put("v", n.constraints.vertical.name)
        })
        put("autoLayout", encodeAutoLayout(n.autoLayout))
        n.textStyle?.let { put("textStyle", encodeTextStyle(it)) }
        put("iconName", n.iconName)
        put("imageAssetKey", n.imageAssetKey)
        put("imageContentScale", n.imageContentScale)
        put("svgPathData", n.svgPathData)
        put("placeholderText", n.placeholderText)
        put("items", JSONArray(n.items))
        put("selectedIndex", n.selectedIndex)
        put("checked", n.checked)
        put("sliderValue", n.sliderValue.toDouble())
        put("componentId", n.componentId ?: JSONObject.NULL)
        put("variantName", n.variantName)
        put("colorTokenId", n.colorTokenId ?: JSONObject.NULL)
        put("typographyTokenId", n.typographyTokenId ?: JSONObject.NULL)
        n.interaction?.let { put("interaction", encodeInteraction(it)) }
        put("childrenIds", JSONArray(n.childrenIds))
    }

    private fun decodeNode(o: JSONObject): DesignNode {
        val typeName = o.optString("type", NodeType.RECTANGLE.name)
        val type = runCatching { NodeType.valueOf(typeName) }.getOrDefault(NodeType.RECTANGLE)
        val cObj = o.optJSONObject("constraints")
        return DesignNode(
            id = o.optString("id"),
            name = o.optString("name", type.label),
            type = type,
            parentId = o.optNullableString("parentId"),
            x = o.optDouble("x", 0.0).toFloat(),
            y = o.optDouble("y", 0.0).toFloat(),
            width = o.optDouble("width", 120.0).toFloat().coerceAtLeast(1f),
            height = o.optDouble("height", 48.0).toFloat().coerceAtLeast(1f),
            rotation = o.optDouble("rotation", 0.0).toFloat(),
            scaleX = o.optDouble("scaleX", 1.0).toFloat().coerceIn(0.1f, 5f),
            scaleY = o.optDouble("scaleY", 1.0).toFloat().coerceIn(0.1f, 5f),
            skewX = o.optDouble("skewX", 0.0).toFloat().coerceIn(-45f, 45f),
            skewY = o.optDouble("skewY", 0.0).toFloat().coerceIn(-45f, 45f),
            pivotX = o.optDouble("pivotX", 0.5).toFloat().coerceIn(0f, 1f),
            pivotY = o.optDouble("pivotY", 0.5).toFloat().coerceIn(0f, 1f),
            flipX = o.optBoolean("flipX", false),
            flipY = o.optBoolean("flipY", false),
            aspectLocked = o.optBoolean("aspectLocked", false),
            opacity = o.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
            blurRadius = o.optDouble("blurRadius", 0.0).toFloat().coerceAtLeast(0f),
            blendMode = o.optEnum("blendMode", BlendModeType.NORMAL),
            colorTagHex = o.optString("colorTagHex", ""),
            visible = o.optBoolean("visible", true),
            locked = o.optBoolean("locked", false),
            clipContent = o.optBoolean("clipContent", false),
            scrollable = o.optBoolean("scrollable", false),
            isOverlay = o.optBoolean("isOverlay", false),
            isSection = o.optBoolean("isSection", false),
            fill = o.optJSONObject("fill")?.let(::decodeFill) ?: FillStyle(),
            stroke = o.optJSONObject("stroke")?.let(::decodeStroke) ?: StrokeStyle(),
            shadow = o.optJSONObject("shadow")?.let(::decodeShadow) ?: ShadowStyle(),
            cornerRadius = o.optJSONObject("cornerRadius")?.let(::decodeCornerRadius) ?: CornerRadius(),
            margin = o.optJSONObject("margin")?.let(::decodePadding) ?: PaddingValuesData(),
            constraints = ConstraintsConfig(
                horizontal = cObj?.optEnum("h", HorizontalConstraint.LEFT) ?: HorizontalConstraint.LEFT,
                vertical = cObj?.optEnum("v", VerticalConstraint.TOP) ?: VerticalConstraint.TOP
            ),
            autoLayout = o.optJSONObject("autoLayout")?.let(::decodeAutoLayout) ?: AutoLayoutConfig(),
            textStyle = o.optJSONObject("textStyle")?.let(::decodeTextStyle),
            iconName = o.optString("iconName", "Star"),
            imageAssetKey = o.optString("imageAssetKey", "sample_gradient"),
            imageContentScale = o.optString("imageContentScale", "Crop"),
            svgPathData = o.optString("svgPathData", ""),
            placeholderText = o.optString("placeholderText", "Enter text..."),
            items = o.optJSONArray("items").toStringList(),
            selectedIndex = o.optInt("selectedIndex", 0),
            checked = o.optBoolean("checked", true),
            sliderValue = o.optDouble("sliderValue", 0.65).toFloat(),
            componentId = o.optNullableString("componentId"),
            variantName = o.optString("variantName", "Default"),
            colorTokenId = o.optNullableString("colorTokenId"),
            typographyTokenId = o.optNullableString("typographyTokenId"),
            interaction = o.optJSONObject("interaction")?.let(::decodeInteraction),
            childrenIds = o.optJSONArray("childrenIds").toStringList()
        )
    }

    private fun encodeFill(f: FillStyle) = JSONObject().apply {
        put("type", f.type.name)
        put("colorHex", f.colorHex)
        put("gradientStartHex", f.gradientStartHex)
        put("gradientEndHex", f.gradientEndHex)
        put("gradientAngleDeg", f.gradientAngleDeg.toDouble())
        put("opacity", f.opacity.toDouble())
        val stopsArr = JSONArray()
        f.stops.forEach {
            stopsArr.put(JSONObject().apply {
                put("colorHex", it.colorHex)
                put("position", it.position.toDouble())
            })
        }
        put("stops", stopsArr)
    }

    private fun decodeFill(o: JSONObject): FillStyle {
        val stopsArr = o.optJSONArray("stops") ?: JSONArray()
        val stops = buildList {
            for (i in 0 until stopsArr.length()) {
                val s = stopsArr.getJSONObject(i)
                add(GradientStop(s.optString("colorHex", "#8B5CF6"), s.optDouble("position", 0.0).toFloat()))
            }
        }
        return FillStyle(
            type = o.optEnum("type", FillType.SOLID),
            colorHex = o.optString("colorHex", "#1F1F2E"),
            gradientStartHex = o.optString("gradientStartHex", "#8B5CF6"),
            gradientEndHex = o.optString("gradientEndHex", "#38BDF8"),
            gradientAngleDeg = o.optDouble("gradientAngleDeg", 135.0).toFloat(),
            stops = stops,
            opacity = o.optDouble("opacity", 1.0).toFloat()
        )
    }

    private fun encodeStroke(s: StrokeStyle) = JSONObject().apply {
        put("enabled", s.enabled)
        put("colorHex", s.colorHex)
        put("width", s.width.toDouble())
        put("align", s.align.name)
        put("dashed", s.dashed)
    }

    private fun decodeStroke(o: JSONObject) = StrokeStyle(
        enabled = o.optBoolean("enabled", false),
        colorHex = o.optString("colorHex", "#3A3A52"),
        width = o.optDouble("width", 1.0).toFloat(),
        align = o.optEnum("align", StrokeAlign.INSIDE),
        dashed = o.optBoolean("dashed", false)
    )

    private fun encodeShadow(s: ShadowStyle) = JSONObject().apply {
        put("enabled", s.enabled)
        put("colorHex", s.colorHex)
        put("opacity", s.opacity.toDouble())
        put("offsetX", s.offsetX.toDouble())
        put("offsetY", s.offsetY.toDouble())
        put("blurRadius", s.blurRadius.toDouble())
        put("spread", s.spread.toDouble())
    }

    private fun decodeShadow(o: JSONObject) = ShadowStyle(
        enabled = o.optBoolean("enabled", false),
        colorHex = o.optString("colorHex", "#000000"),
        opacity = o.optDouble("opacity", 0.45).toFloat(),
        offsetX = o.optDouble("offsetX", 0.0).toFloat(),
        offsetY = o.optDouble("offsetY", 8.0).toFloat(),
        blurRadius = o.optDouble("blurRadius", 20.0).toFloat(),
        spread = o.optDouble("spread", 0.0).toFloat()
    )

    private fun encodeCornerRadius(c: CornerRadius) = JSONObject().apply {
        put("tl", c.topLeft.toDouble())
        put("tr", c.topRight.toDouble())
        put("br", c.bottomRight.toDouble())
        put("bl", c.bottomLeft.toDouble())
    }

    private fun decodeCornerRadius(o: JSONObject) = CornerRadius(
        topLeft = o.optDouble("tl", 0.0).toFloat(),
        topRight = o.optDouble("tr", 0.0).toFloat(),
        bottomRight = o.optDouble("br", 0.0).toFloat(),
        bottomLeft = o.optDouble("bl", 0.0).toFloat()
    )

    private fun encodePadding(p: PaddingValuesData) = JSONObject().apply {
        put("t", p.top.toDouble())
        put("r", p.right.toDouble())
        put("b", p.bottom.toDouble())
        put("l", p.left.toDouble())
    }

    private fun decodePadding(o: JSONObject) = PaddingValuesData(
        top = o.optDouble("t", 0.0).toFloat(),
        right = o.optDouble("r", 0.0).toFloat(),
        bottom = o.optDouble("b", 0.0).toFloat(),
        left = o.optDouble("l", 0.0).toFloat()
    )

    private fun encodeAutoLayout(a: AutoLayoutConfig) = JSONObject().apply {
        put("mode", a.mode.name)
        put("spacing", a.spacing.toDouble())
        put("padding", encodePadding(a.padding))
        put("mainAxisAlign", a.mainAxisAlign.name)
        put("crossAxisAlign", a.crossAxisAlign.name)
        put("widthSizing", a.widthSizing.name)
        put("heightSizing", a.heightSizing.name)
        put("wrap", a.wrap)
        put("minWidth", a.minWidth.toDouble())
        put("maxWidth", a.maxWidth.toDouble())
        put("minHeight", a.minHeight.toDouble())
        put("maxHeight", a.maxHeight.toDouble())
    }

    private fun decodeAutoLayout(o: JSONObject) = AutoLayoutConfig(
        mode = o.optEnum("mode", LayoutMode.NONE),
        spacing = o.optDouble("spacing", 12.0).toFloat(),
        padding = o.optJSONObject("padding")?.let(::decodePadding) ?: PaddingValuesData.all(16f),
        mainAxisAlign = o.optEnum("mainAxisAlign", MainAxisAlign.START),
        crossAxisAlign = o.optEnum("crossAxisAlign", CrossAxisAlign.START),
        widthSizing = o.optEnum("widthSizing", SizingMode.FIXED),
        heightSizing = o.optEnum("heightSizing", SizingMode.FIXED),
        wrap = o.optBoolean("wrap", false),
        minWidth = o.optDouble("minWidth", 0.0).toFloat(),
        maxWidth = o.optDouble("maxWidth", 0.0).toFloat(),
        minHeight = o.optDouble("minHeight", 0.0).toFloat(),
        maxHeight = o.optDouble("maxHeight", 0.0).toFloat()
    )

    private fun encodeTextStyle(t: TextStyleData) = JSONObject().apply {
        put("content", t.content)
        put("fontFamily", t.fontFamily)
        put("fontSize", t.fontSize.toDouble())
        put("fontWeight", t.fontWeight)
        put("letterSpacing", t.letterSpacing.toDouble())
        put("lineHeight", t.lineHeight.toDouble())
        put("textAlign", t.textAlign.name)
        put("colorHex", t.colorHex)
        put("backgroundHex", t.backgroundHex)
        put("decoration", t.decoration.name)
        put("softWrap", t.softWrap)
        put("maxLines", t.maxLines)
        put("strokeEnabled", t.strokeEnabled)
        put("strokeColorHex", t.strokeColorHex)
        put("strokeWidth", t.strokeWidth.toDouble())
        put("shadowEnabled", t.shadowEnabled)
        put("shadowColorHex", t.shadowColorHex)
        put("shadowBlur", t.shadowBlur.toDouble())
        put("shadowOffsetY", t.shadowOffsetY.toDouble())
        put("paragraphSpacing", t.paragraphSpacing.toDouble())
    }

    private fun decodeTextStyle(o: JSONObject) = TextStyleData(
        content = o.optString("content", "Text"),
        fontFamily = o.optString("fontFamily", "Inter"),
        fontSize = o.optDouble("fontSize", 16.0).toFloat(),
        fontWeight = o.optInt("fontWeight", 500),
        letterSpacing = o.optDouble("letterSpacing", 0.0).toFloat(),
        lineHeight = o.optDouble("lineHeight", 22.0).toFloat(),
        textAlign = o.optEnum("textAlign", TextAlignMode.START),
        colorHex = o.optString("colorHex", "#F8FAFC"),
        backgroundHex = o.optString("backgroundHex", ""),
        decoration = o.optEnum("decoration", TextDecorationMode.NONE),
        softWrap = o.optBoolean("softWrap", true),
        maxLines = o.optInt("maxLines", 0),
        strokeEnabled = o.optBoolean("strokeEnabled", false),
        strokeColorHex = o.optString("strokeColorHex", "#000000"),
        strokeWidth = o.optDouble("strokeWidth", 1.0).toFloat(),
        shadowEnabled = o.optBoolean("shadowEnabled", false),
        shadowColorHex = o.optString("shadowColorHex", "#000000"),
        shadowBlur = o.optDouble("shadowBlur", 6.0).toFloat(),
        shadowOffsetY = o.optDouble("shadowOffsetY", 2.0).toFloat(),
        paragraphSpacing = o.optDouble("paragraphSpacing", 0.0).toFloat()
    )

    private fun encodeInteraction(i: PrototypeInteraction) = JSONObject().apply {
        put("id", i.id)
        put("trigger", i.trigger.name)
        put("action", i.action.name)
        put("targetFrameId", i.targetFrameId ?: JSONObject.NULL)
        put("transition", i.transition.name)
        put("durationMs", i.durationMs)
    }

    private fun decodeInteraction(o: JSONObject) = PrototypeInteraction(
        id = o.optString("id", "int_1"),
        trigger = o.optEnum("trigger", InteractionTrigger.ON_TAP),
        action = o.optEnum("action", InteractionActionType.NAVIGATE),
        targetFrameId = o.optNullableString("targetFrameId"),
        transition = o.optEnum("transition", TransitionType.SLIDE_LEFT),
        durationMs = o.optInt("durationMs", 280)
    )

    private fun encodeComponent(c: ComponentDef) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("category", c.category)
        put("rootNode", encodeNode(c.rootNode))
        val ch = JSONArray()
        c.childrenNodes.forEach { ch.put(encodeNode(it)) }
        put("childrenNodes", ch)
        val vars = JSONArray()
        c.variants.forEach {
            vars.put(JSONObject().apply {
                put("name", it.name)
                put("fillHex", it.fillHex)
                put("textHex", it.textHex)
                put("strokeHex", it.strokeHex)
            })
        }
        put("variants", vars)
    }

    private fun decodeComponent(o: JSONObject): ComponentDef {
        val chArr = o.optJSONArray("childrenNodes") ?: JSONArray()
        val children = buildList {
            for (i in 0 until chArr.length()) add(decodeNode(chArr.getJSONObject(i)))
        }
        val vArr = o.optJSONArray("variants") ?: JSONArray()
        val variants = buildList {
            for (i in 0 until vArr.length()) {
                val vo = vArr.getJSONObject(i)
                add(
                    ComponentVariant(
                        name = vo.optString("name", "Default"),
                        fillHex = vo.optString("fillHex", "#8B5CF6"),
                        textHex = vo.optString("textHex", "#FFFFFF"),
                        strokeHex = vo.optString("strokeHex", "")
                    )
                )
            }
        }
        return ComponentDef(
            id = o.optString("id"),
            name = o.optString("name", "Component"),
            category = o.optString("category", "General"),
            rootNode = decodeNode(o.getJSONObject("rootNode")),
            childrenNodes = children,
            variants = variants
        )
    }

    private fun encodeDesignSystem(ds: DesignSystem) = JSONObject().apply {
        put("colors", JSONArray().apply {
            ds.colorTokens.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("hex", it.hex); put("desc", it.description)
                })
            }
        })
        put("typography", JSONArray().apply {
            ds.typographyTokens.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("fontFamily", it.fontFamily)
                    put("fontSize", it.fontSize.toDouble()); put("fontWeight", it.fontWeight)
                    put("lineHeight", it.lineHeight.toDouble()); put("letterSpacing", it.letterSpacing.toDouble())
                })
            }
        })
        put("spacing", JSONArray().apply {
            ds.spacingTokens.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("value", it.value.toDouble())
                })
            }
        })
        put("variableCollections", JSONArray().apply {
            ds.variableCollections.forEach { col ->
                put(JSONObject().apply {
                    put("id", col.id)
                    put("name", col.name)
                    put("modes", JSONArray(col.modes))
                    put("activeMode", col.activeMode)
                    put("variables", JSONArray().apply {
                        col.variables.forEach { v ->
                            put(JSONObject().apply {
                                put("id", v.id)
                                put("name", v.name)
                                put("type", v.type.name)
                                put("description", v.description)
                                val vals = JSONObject()
                                v.valuesByMode.forEach { (k, valStr) -> vals.put(k, valStr) }
                                put("valuesByMode", vals)
                            })
                        }
                    })
                })
            }
        })
    }

    private fun decodeDesignSystem(o: JSONObject): DesignSystem {
        val cArr = o.optJSONArray("colors") ?: JSONArray()
        val colors = buildList {
            for (i in 0 until cArr.length()) {
                val co = cArr.getJSONObject(i)
                add(ColorToken(co.optString("id"), co.optString("name"), co.optString("hex"), co.optString("desc")))
            }
        }
        val tArr = o.optJSONArray("typography") ?: JSONArray()
        val typos = buildList {
            for (i in 0 until tArr.length()) {
                val to = tArr.getJSONObject(i)
                add(
                    TypographyToken(
                        to.optString("id"),
                        to.optString("name"),
                        to.optString("fontFamily", "Inter"),
                        to.optDouble("fontSize", 16.0).toFloat(),
                        to.optInt("fontWeight", 500),
                        to.optDouble("lineHeight", 22.0).toFloat(),
                        to.optDouble("letterSpacing", 0.0).toFloat()
                    )
                )
            }
        }
        val sArr = o.optJSONArray("spacing") ?: JSONArray()
        val spaces = buildList {
            for (i in 0 until sArr.length()) {
                val so = sArr.getJSONObject(i)
                add(SpacingToken(so.optString("id"), so.optString("name"), so.optDouble("value", 8.0).toFloat()))
            }
        }
        val vColArr = o.optJSONArray("variableCollections") ?: JSONArray()
        val varCols = buildList {
            for (i in 0 until vColArr.length()) {
                val co = vColArr.getJSONObject(i)
                val modes = co.optJSONArray("modes").toStringList().ifEmpty { listOf("Dark", "Light") }
                val activeMode = co.optString("activeMode", modes.first())
                val varsArr = co.optJSONArray("variables") ?: JSONArray()
                val vars = buildList {
                    for (j in 0 until varsArr.length()) {
                        val vo = varsArr.getJSONObject(j)
                        val vmObj = vo.optJSONObject("valuesByMode")
                        val map = buildMap<String, String> {
                            if (vmObj != null) {
                                val keys = vmObj.keys()
                                while (keys.hasNext()) {
                                    val k = keys.next()
                                    put(k, vmObj.optString(k, ""))
                                }
                            }
                        }
                        add(
                            DesignVariable(
                                id = vo.optString("id"),
                                name = vo.optString("name", "variable"),
                                type = vo.optEnum("type", VariableType.COLOR),
                                valuesByMode = map.ifEmpty { mapOf(modes.first() to "#8B5CF6") },
                                description = vo.optString("description", "")
                            )
                        )
                    }
                }
                add(
                    VariableCollection(
                        id = co.optString("id"),
                        name = co.optString("name", "Collection"),
                        modes = modes,
                        activeMode = if (activeMode in modes) activeMode else modes.first(),
                        variables = vars
                    )
                )
            }
        }
        return DesignSystem(
            colorTokens = colors.ifEmpty { DesignSystem().colorTokens },
            typographyTokens = typos.ifEmpty { DesignSystem().typographyTokens },
            spacingTokens = spaces.ifEmpty { DesignSystem().spacingTokens },
            variableCollections = varCols.ifEmpty { defaultVariableCollections() }
        )
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) add(optString(i)) }
    }

    private fun JSONArray?.toFloatList(): List<Float> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) add(optDouble(i, 0.0).toFloat()) }
    }

    private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, default: E): E {
        val v = optString(key, default.name)
        return runCatching { enumValueOf<E>(v) }.getOrDefault(default)
    }
}
