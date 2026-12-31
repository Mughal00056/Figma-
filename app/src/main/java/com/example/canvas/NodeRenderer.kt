package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.BlendModeType
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.NodeType
import com.example.core.model.TextAlignMode
import com.example.core.model.TextDecorationMode
import com.example.core.model.TextStyleData
import com.example.core_ui.IconRegistry
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.StudioFileManager
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveFontFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

fun buildFillBrush(fill: FillStyle, width: Float, height: Float): Brush? {
    val alpha = fill.opacity.coerceIn(0f, 1f)
    return when (fill.type) {
        FillType.NONE -> null
        FillType.SOLID -> {
            val c = parseHexColor(fill.colorHex, Color.Transparent).copy(alpha = alpha)
            Brush.linearGradient(listOf(c, c))
        }
        FillType.LINEAR_GRADIENT -> {
            val rad = Math.toRadians(fill.gradientAngleDeg.toDouble())
            val dx = (cos(rad) * width * 0.5f).toFloat()
            val dy = (sin(rad) * height * 0.5f).toFloat()
            val cx = width * 0.5f
            val cy = height * 0.5f
            val c1 = parseHexColor(fill.gradientStartHex, AccentViolet).copy(alpha = alpha)
            val c2 = parseHexColor(fill.gradientEndHex, Color(0xFF38BDF8)).copy(alpha = alpha)
            Brush.linearGradient(
                colors = listOf(c1, c2),
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy)
            )
        }
        FillType.RADIAL_GRADIENT -> {
            val c1 = parseHexColor(fill.gradientStartHex, AccentViolet).copy(alpha = alpha)
            val c2 = parseHexColor(fill.gradientEndHex, Color(0xFF0D0D14)).copy(alpha = alpha)
            Brush.radialGradient(
                colors = listOf(c1, c2),
                center = Offset(width * 0.5f, height * 0.5f),
                radius = maxOf(width, height) * 0.65f
            )
        }
        FillType.ANGULAR_GRADIENT -> {
            val c1 = parseHexColor(fill.gradientStartHex, AccentViolet).copy(alpha = alpha)
            val c2 = parseHexColor(fill.gradientEndHex, Color(0xFF38BDF8)).copy(alpha = alpha)
            Brush.sweepGradient(
                colors = listOf(c1, c2, c1),
                center = Offset(width * 0.5f, height * 0.5f)
            )
        }
    }
}

fun weightFromInt(w: Int): FontWeight = when {
    w >= 800 -> FontWeight.ExtraBold
    w >= 700 -> FontWeight.Bold
    w >= 600 -> FontWeight.SemiBold
    w >= 500 -> FontWeight.Medium
    else -> FontWeight.Normal
}

fun textAlignFromMode(mode: TextAlignMode): TextAlign = when (mode) {
    TextAlignMode.START -> TextAlign.Start
    TextAlignMode.CENTER -> TextAlign.Center
    TextAlignMode.END -> TextAlign.End
}

fun textDecorationFromMode(mode: TextDecorationMode): TextDecoration = when (mode) {
    TextDecorationMode.NONE -> TextDecoration.None
    TextDecorationMode.UNDERLINE -> TextDecoration.Underline
    TextDecorationMode.LINE_THROUGH -> TextDecoration.LineThrough
}

fun nodeShape(node: DesignNode) = if (node.type == NodeType.CIRCLE) {
    CircleShape
} else {
    RoundedCornerShape(
        topStart = node.cornerRadius.topLeft.dp,
        topEnd = node.cornerRadius.topRight.dp,
        bottomEnd = node.cornerRadius.bottomRight.dp,
        bottomStart = node.cornerRadius.bottomLeft.dp
    )
}

/**
 * Renders a single DesignNode (and its recursive children) in world-unit dp coordinates.
 */
@Composable
fun RenderDesignNode(
    node: DesignNode,
    page: DesignPage,
    modifier: Modifier = Modifier,
    overrideChecked: Map<String, Boolean> = emptyMap(),
    overrideSliders: Map<String, Float> = emptyMap(),
    overrideTabs: Map<String, Int> = emptyMap()
) {
    if (!node.visible) return

    val context = LocalContext.current
    val shape = nodeShape(node)
    val fillBrush = remember(node.fill, node.width, node.height) {
        buildFillBrush(node.fill, node.width, node.height)
    }
    val strokeColor = parseHexColor(node.stroke.colorHex, Color(0xFF3A3A52))
    val hasShadow = node.shadow.enabled && node.shadow.blurRadius > 0f

    val baseModifier = modifier
        .width(node.width.dp)
        .height(node.height.dp)
        .graphicsLayer {
            alpha = node.opacity.coerceIn(0f, 1f)
            rotationZ = node.rotation
            transformOrigin = TransformOrigin(node.pivotX.coerceIn(0f, 1f), node.pivotY.coerceIn(0f, 1f))
            scaleX = node.scaleX.coerceIn(0.1f, 5f) * if (node.flipX) -1f else 1f
            scaleY = node.scaleY.coerceIn(0.1f, 5f) * if (node.flipY) -1f else 1f
            if (node.blendMode != BlendModeType.NORMAL) {
                compositingStrategy = CompositingStrategy.Offscreen
                blendMode = when (node.blendMode) {
                    BlendModeType.MULTIPLY -> BlendMode.Multiply
                    BlendModeType.SCREEN -> BlendMode.Screen
                    BlendModeType.OVERLAY -> BlendMode.Overlay
                    BlendModeType.DARKEN -> BlendMode.Darken
                    BlendModeType.LIGHTEN -> BlendMode.Lighten
                    BlendModeType.HARD_LIGHT -> BlendMode.Hardlight
                    BlendModeType.DIFFERENCE -> BlendMode.Difference
                    BlendModeType.NORMAL -> BlendMode.SrcOver
                }
            }
        }
        .let { m ->
            if (node.skewX != 0f || node.skewY != 0f) {
                m.drawWithContent {
                    val sx = tan(Math.toRadians(node.skewX.coerceIn(-45f, 45f).toDouble())).toFloat()
                    val sy = tan(Math.toRadians(node.skewY.coerceIn(-45f, 45f).toDouble())).toFloat()
                    val px = size.width * node.pivotX.coerceIn(0f, 1f)
                    val py = size.height * node.pivotY.coerceIn(0f, 1f)
                    drawContext.canvas.nativeCanvas.save()
                    drawContext.canvas.nativeCanvas.translate(px, py)
                    drawContext.canvas.nativeCanvas.skew(sx, sy)
                    drawContext.canvas.nativeCanvas.translate(-px, -py)
                    drawContent()
                    drawContext.canvas.nativeCanvas.restore()
                }
            } else m
        }
        .let { m ->
            if (hasShadow) {
                m.shadow(
                    elevation = ((node.shadow.blurRadius + node.shadow.spread) * 0.45f).coerceIn(1f, 28f).dp,
                    shape = shape,
                    ambientColor = parseHexColor(node.shadow.colorHex, Color.Black).copy(alpha = node.shadow.opacity),
                    spotColor = parseHexColor(node.shadow.colorHex, Color.Black).copy(alpha = node.shadow.opacity)
                )
            } else m
        }
        .let { m ->
            if (node.blurRadius > 0f) m.blur(node.blurRadius.dp) else m
        }
        .let { m ->
            if (node.type != NodeType.LINE && node.type != NodeType.TEXT && node.type != NodeType.CHECKBOX && node.type != NodeType.RADIO && node.type != NodeType.SLIDER && node.type != NodeType.ICON && node.type != NodeType.SVG) {
                val withBg = if (fillBrush != null) m.clip(shape).background(fillBrush, shape) else m.clip(shape)
                if (node.stroke.enabled && node.stroke.width > 0f) {
                    val rimAlpha = if (node.stroke.colorHex.equals("#FFFFFF", ignoreCase = true)) 0.16f else 1f
                    withBg.border(node.stroke.width.dp, strokeColor.copy(alpha = rimAlpha), shape)
                } else withBg
            } else m
        }

    Box(modifier = baseModifier) {
        when (node.type) {
            NodeType.FRAME, NodeType.GROUP, NodeType.CARD, NodeType.COMPONENT_INSTANCE -> {
                val contentClip = if (node.clipContent) Modifier.fillMaxSize().clip(shape) else Modifier.fillMaxSize()
                Box(modifier = contentClip) {
                    node.childrenIds.forEach { cid ->
                        page.nodes[cid]?.let { child ->
                            RenderDesignNode(
                                node = child,
                                page = page,
                                modifier = Modifier.offset(child.x.dp, child.y.dp),
                                overrideChecked = overrideChecked,
                                overrideSliders = overrideSliders,
                                overrideTabs = overrideTabs
                            )
                        }
                    }
                }
            }

            NodeType.RECTANGLE, NodeType.CIRCLE -> Unit

            NodeType.LINE -> {
                val lineColor = if (node.stroke.enabled) strokeColor else parseHexColor(node.fill.colorHex, AccentViolet)
                val thickness = node.stroke.width.coerceAtLeast(1.5f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        color = lineColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = thickness * density,
                        cap = StrokeCap.Round,
                        pathEffect = if (node.stroke.dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null
                    )
                }
            }

            NodeType.TEXT -> {
                val ts = node.textStyle ?: TextStyleData(node.name)
                RenderStyledText(ts, Modifier.fillMaxSize())
            }

            NodeType.BUTTON -> {
                val ts = node.textStyle ?: TextStyleData("Button", textAlign = TextAlignMode.CENTER)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    RenderStyledText(
                        ts.copy(textAlign = ts.textAlign),
                        Modifier.padding(horizontal = 12.dp),
                        centered = true
                    )
                }
            }

            NodeType.IMAGE -> {
                val bmp = remember(node.imageAssetKey) {
                    BitmapMemoryCache.loadOptimized(context, node.imageAssetKey, maxDim = 900)
                }
                val contentScale = when (node.imageContentScale) {
                    "Fit" -> ContentScale.Fit
                    "Fill" -> ContentScale.FillBounds
                    else -> ContentScale.Crop
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = node.name,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize().clip(shape)
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0xFF1E1E2C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            NodeType.ICON -> {
                val tint = if (node.fill.type == FillType.NONE) TextPrimary else parseHexColor(node.fill.colorHex, TextPrimary)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IconRegistry.get(node.iconName),
                        contentDescription = node.name,
                        tint = tint,
                        modifier = Modifier.size((minOf(node.width, node.height) * 0.8f).dp)
                    )
                }
            }

            NodeType.SVG -> {
                val pathStr = node.svgPathData.ifBlank { "M12,2 L22,12 L12,22 L2,12 Z" }
                val fillColor = parseHexColor(node.fill.colorHex, AccentViolet)
                val parsed = remember(pathStr) {
                    runCatching { PathParser().parsePathString(pathStr).toPath() }.getOrElse { Path() }
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sx = size.width / 24f
                    val sy = size.height / 24f
                    scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) {
                        drawPath(parsed, color = fillColor.copy(alpha = 0.25f))
                        drawPath(parsed, color = fillColor, style = Stroke(width = 1.6f))
                    }
                }
            }

            NodeType.INPUT -> {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val inputFontVer = StudioFileManager.fontVersion.intValue
                    val inputFontFamily = remember(node.textStyle?.fontFamily, inputFontVer) {
                        resolveFontFamily(node.textStyle?.fontFamily ?: "Inter") {
                            StudioFileManager.getCustomFontFamily(it)
                        }
                    }
                    Text(
                        text = node.textStyle?.content?.takeIf { it.isNotBlank() && it != "Text" } ?: node.placeholderText,
                        color = if (node.textStyle?.content?.isNotBlank() == true && node.textStyle.content != "Text") {
                            parseHexColor(node.textStyle.colorHex, TextPrimary)
                        } else TextMuted.copy(alpha = 0.7f),
                        fontSize = (node.textStyle?.fontSize ?: 14f).sp,
                        fontFamily = inputFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            NodeType.NAV_BAR -> {
                val ts = node.textStyle ?: TextStyleData("Header", "Space Grotesk", 20f, 700)
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (node.iconName == "ArrowBack") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(IconRegistry.get("ArrowBack"), contentDescription = null, tint = TextPrimary, modifier = Modifier.size(22.dp))
                            RenderStyledText(ts, Modifier, centered = false)
                        }
                    } else {
                        RenderStyledText(ts, Modifier, centered = false)
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(IconRegistry.get(node.iconName), contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            NodeType.BOTTOM_NAV -> {
                val tabs = node.items.ifEmpty { listOf("Home", "Explore", "Saved", "Profile") }
                val active = overrideTabs[node.id] ?: node.selectedIndex
                val icons = listOf("Home", "Bolt", "CreditCard", "Person", "Settings")
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    tabs.take(5).forEachIndexed { i, label ->
                        val isSel = i == active
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) AccentViolet.copy(alpha = 0.24f) else Color.Transparent)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IconRegistry.get(icons.getOrElse(i) { "Star" }),
                                    contentDescription = label,
                                    tint = if (isSel) Color(0xFFA78BFA) else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                color = if (isSel) TextPrimary else TextMuted,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            NodeType.TABS -> {
                val tabs = node.items.ifEmpty { listOf("All", "Active", "Saved") }
                val active = overrideTabs[node.id] ?: node.selectedIndex
                Row(
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val sel = idx == active
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) AccentViolet.copy(alpha = 0.85f) else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (sel) Color.White else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            NodeType.LIST -> {
                val rows = node.items.ifEmpty { listOf("Item One|Value|Detail", "Item Two|Value|Detail") }
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                    rows.forEachIndexed { idx, raw ->
                        val parts = raw.split("|")
                        val title = parts.getOrElse(0) { raw }
                        val right = parts.getOrNull(1)
                        val subtitle = parts.getOrNull(2)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                                    .background(AccentViolet.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(title.take(1).uppercase(), color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (subtitle != null) {
                                    Text(subtitle, color = TextMuted, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                            if (right != null) {
                                val positive = right.startsWith("+") || right.equals("Free", ignoreCase = true)
                                Text(
                                    right,
                                    color = if (positive) Color(0xFF34D399) else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (idx < rows.lastIndex) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
                        }
                    }
                }
            }

            NodeType.CHECKBOX -> {
                val isOn = overrideChecked[node.id] ?: node.checked
                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isOn) AccentViolet else Color(0xFF1E1E2E))
                            .border(1.5.dp, if (isOn) AccentViolet else Color(0xFF475569), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isOn) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    node.textStyle?.let { RenderStyledText(it, Modifier.weight(1f)) }
                }
            }

            NodeType.RADIO -> {
                val isOn = overrideChecked[node.id] ?: node.checked
                Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(2.dp, if (isOn) AccentViolet else Color(0xFF475569), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isOn) Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(AccentViolet))
                    }
                    node.textStyle?.let { RenderStyledText(it, Modifier.weight(1f)) }
                }
            }

            NodeType.SWITCH -> {
                val isOn = overrideChecked[node.id] ?: node.checked
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    node.textStyle?.let { RenderStyledText(it, Modifier.weight(1f)) }
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(if (isOn) AccentViolet else Color(0xFF334155))
                            .padding(3.dp),
                        contentAlignment = if (isOn) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }

            NodeType.SLIDER -> {
                val v = (overrideSliders[node.id] ?: node.sliderValue).coerceIn(0f, 1f)
                val trackAccent = parseHexColor(node.fill.colorHex, AccentViolet)
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    val cy = size.height / 2f
                    val activeX = size.width * v
                    drawLine(Color(0xFF2D2D44), Offset(0f, cy), Offset(size.width, cy), strokeWidth = 6f * density, cap = StrokeCap.Round)
                    drawLine(trackAccent, Offset(0f, cy), Offset(activeX, cy), strokeWidth = 6f * density, cap = StrokeCap.Round)
                    drawCircle(Color.White, radius = 9f * density, center = Offset(activeX, cy))
                    drawCircle(trackAccent, radius = 4f * density, center = Offset(activeX, cy))
                }
            }
        }
    }
}

@Composable
private fun RenderStyledText(
    ts: TextStyleData,
    modifier: Modifier = Modifier,
    centered: Boolean = false
) {
    val fontVersion = StudioFileManager.fontVersion.intValue
    val fontFamily = remember(ts.fontFamily, fontVersion) {
        resolveFontFamily(ts.fontFamily) { StudioFileManager.getCustomFontFamily(it) }
    }
    val textColor = parseHexColor(ts.colorHex, TextPrimary)
    val bgColor = if (ts.backgroundHex.isNotBlank()) parseHexColor(ts.backgroundHex, Color.Transparent) else Color.Transparent
    val shadow = if (ts.shadowEnabled) {
        androidx.compose.ui.graphics.Shadow(
            color = parseHexColor(ts.shadowColorHex, Color.Black),
            offset = Offset(0f, ts.shadowOffsetY * 2f),
            blurRadius = ts.shadowBlur * 2f
        )
    } else null

    val style = TextStyle(
        fontFamily = fontFamily,
        fontSize = ts.fontSize.sp,
        fontWeight = weightFromInt(ts.fontWeight),
        letterSpacing = ts.letterSpacing.sp,
        lineHeight = ts.lineHeight.coerceAtLeast(ts.fontSize * 1.1f).sp,
        textAlign = if (centered) TextAlign.Center else textAlignFromMode(ts.textAlign),
        textDecoration = textDecorationFromMode(ts.decoration),
        color = textColor,
        background = bgColor,
        shadow = shadow
    )

    Box(modifier = modifier) {
        if (ts.strokeEnabled && ts.strokeWidth > 0f) {
            Text(
                text = ts.content,
                style = style.copy(
                    color = parseHexColor(ts.strokeColorHex, Color.Black),
                    drawStyle = Stroke(width = ts.strokeWidth * 2f)
                ),
                softWrap = ts.softWrap,
                maxLines = if (ts.maxLines > 0) ts.maxLines else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = ts.content,
            style = style,
            softWrap = ts.softWrap,
            maxLines = if (ts.maxLines > 0) ts.maxLines else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis
        )
    }
}
