package com.example.codegenerator

import com.example.core.model.CodeFormat
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.FillType
import com.example.core.model.LayoutMode
import com.example.core.model.NodeType
import com.example.core.model.TextAlignMode
import kotlin.math.roundToInt

data class GeneratedFile(
    val path: String,
    val content: String,
    val language: String
)

/**
 * Real AST-driven UI-to-Code Generator.
 * Converts the live DesignDocument (pages, frames, nested hierarchies, auto layouts,
 * gradients, borders, shadows, typography, images, and design tokens) into clean source files.
 */
object CodeGeneratorEngine {

    fun generateProject(doc: DesignDocument, format: CodeFormat): List<GeneratedFile> {
        val page = doc.activePage
        val frames = page.rootIds.mapNotNull { page.nodes[it] }
        return when (format) {
            CodeFormat.JETPACK_COMPOSE -> buildComposeFiles(doc, page, frames)
            CodeFormat.ANDROID_XML -> buildAndroidXmlFiles(doc, page, frames)
            CodeFormat.FLUTTER_DART -> buildFlutterFiles(doc, page, frames)
            CodeFormat.HTML -> buildHtmlFiles(doc, page, frames, withTailwind = false)
            CodeFormat.CSS -> buildCssFiles(doc, page, frames)
            CodeFormat.REACT_JSX -> buildReactFiles(doc, page, frames)
            CodeFormat.REACT_NATIVE -> buildReactNativeFiles(doc, page, frames)
            CodeFormat.TAILWIND -> buildHtmlFiles(doc, page, frames, withTailwind = true)
        }
    }

    // ------------------------------------------------------------
    // 1. JETPACK COMPOSE (Kotlin)
    // ------------------------------------------------------------
    private fun buildComposeFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        // Theme tokens file
        val tokensCode = buildString {
            appendLine("package com.generated.pixelforge.theme")
            appendLine()
            appendLine("import androidx.compose.ui.graphics.Color")
            appendLine("import androidx.compose.ui.unit.dp")
            appendLine("import androidx.compose.ui.unit.sp")
            appendLine()
            appendLine("// Generated from PixelForge Studio project: ${doc.name}")
            appendLine("object DesignTokens {")
            doc.designSystem.colorTokens.forEach { c ->
                appendLine("    val ${toPascal(c.name)} = Color(${toComposeColorHex(c.hex)}) // ${c.description}")
            }
            appendLine()
            doc.designSystem.spacingTokens.forEach { s ->
                appendLine("    val Space${toPascal(s.name)} = ${s.value.roundToInt()}.dp")
            }
            appendLine("}")
        }
        files += GeneratedFile("theme/DesignTokens.kt", tokensCode, "kotlin")

        frames.forEach { frame ->
            val screenName = "${toPascal(frame.name)}Screen"
            val code = buildString {
                appendLine("package com.generated.pixelforge.ui")
                appendLine()
                appendLine("import androidx.compose.foundation.*")
                appendLine("import androidx.compose.foundation.layout.*")
                appendLine("import androidx.compose.foundation.shape.*")
                appendLine("import androidx.compose.material3.*")
                appendLine("import androidx.compose.runtime.*")
                appendLine("import androidx.compose.ui.*")
                appendLine("import androidx.compose.ui.draw.*")
                appendLine("import androidx.compose.ui.graphics.*")
                appendLine("import androidx.compose.ui.text.font.FontWeight")
                appendLine("import androidx.compose.ui.text.style.TextAlign")
                appendLine("import androidx.compose.ui.unit.*")
                appendLine()
                appendLine("@Composable")
                appendLine("fun $screenName(")
                appendLine("    onNavigate: (String) -> Unit = {}")
                appendLine(") {")
                emitComposeNode(this, frame, page, indent = 1, isRoot = true)
                appendLine("}")
            }
            files += GeneratedFile("ui/${screenName}.kt", code, "kotlin")
        }
        return files
    }

    private fun emitComposeNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int, isRoot: Boolean = false) {
        val pad = "    ".repeat(indent)
        val shapeExpr = if (node.type == NodeType.CIRCLE) "CircleShape"
        else "RoundedCornerShape(${node.cornerRadius.uniform.roundToInt()}.dp)"

        val modChain = mutableListOf<String>()
        if (!isRoot && node.parentId != null) {
            val parent = page.nodes[node.parentId]
            if (parent == null || parent.autoLayout.mode == LayoutMode.NONE) {
                modChain += ".offset(x = ${node.x.roundToInt()}.dp, y = ${node.y.roundToInt()}.dp)"
            }
        }
        modChain += ".size(width = ${node.width.roundToInt()}.dp, height = ${node.height.roundToInt()}.dp)"
        if (node.rotation != 0f) modChain += ".rotate(${node.rotation.roundToInt()}f)"
        if (node.opacity < 0.99f) modChain += ".alpha(${String.format("%.2f", node.opacity)}f)"
        if (node.blurRadius > 0f) modChain += ".blur(${node.blurRadius.roundToInt()}.dp)"
        if (node.shadow.enabled) modChain += ".shadow(${(node.shadow.blurRadius * 0.5f).roundToInt().coerceAtLeast(1)}.dp, $shapeExpr)"
        if (node.fill.type == FillType.SOLID) {
            modChain += ".background(Color(${toComposeColorHex(node.fill.colorHex)}), $shapeExpr)"
        } else if (node.fill.type == FillType.LINEAR_GRADIENT) {
            modChain += ".background(Brush.linearGradient(listOf(Color(${toComposeColorHex(node.fill.gradientStartHex)}), Color(${toComposeColorHex(node.fill.gradientEndHex)}))), $shapeExpr)"
        } else if (node.fill.type == FillType.RADIAL_GRADIENT) {
            modChain += ".background(Brush.radialGradient(listOf(Color(${toComposeColorHex(node.fill.gradientStartHex)}), Color(${toComposeColorHex(node.fill.gradientEndHex)}))), $shapeExpr)"
        }
        if (node.stroke.enabled) {
            modChain += ".border(${node.stroke.width.roundToInt().coerceAtLeast(1)}.dp, Color(${toComposeColorHex(node.stroke.colorHex)}), $shapeExpr)"
        }
        if (node.clipContent) modChain += ".clip($shapeExpr)"
        node.interaction?.targetFrameId?.let { target ->
            modChain += ".clickable { onNavigate(\"$target\") }"
        }
        val modifierStr = "Modifier" + modChain.joinToString("")

        when (node.type) {
            NodeType.TEXT -> {
                val ts = node.textStyle
                sb.appendLine("${pad}Text(")
                sb.appendLine("${pad}    text = \"${escapeKotlin(ts?.content ?: node.name)}\",")
                sb.appendLine("${pad}    color = Color(${toComposeColorHex(ts?.colorHex ?: "#F8FAFC")}),")
                sb.appendLine("${pad}    fontSize = ${(ts?.fontSize ?: 16f).roundToInt()}.sp,")
                sb.appendLine("${pad}    fontWeight = FontWeight.${weightNameCompose(ts?.fontWeight ?: 400)},")
                sb.appendLine("${pad}    lineHeight = ${(ts?.lineHeight ?: 22f).roundToInt()}.sp,")
                if ((ts?.letterSpacing ?: 0f) != 0f) sb.appendLine("${pad}    letterSpacing = ${ts?.letterSpacing}.sp,")
                sb.appendLine("${pad}    textAlign = TextAlign.${when (ts?.textAlign) { TextAlignMode.CENTER -> "Center"; TextAlignMode.END -> "End"; else -> "Start" }},")
                sb.appendLine("${pad}    modifier = $modifierStr")
                sb.appendLine("${pad})")
            }
            NodeType.BUTTON -> {
                val ts = node.textStyle
                sb.appendLine("${pad}Box(modifier = $modifierStr, contentAlignment = Alignment.Center) {")
                sb.appendLine("${pad}    Text(\"${escapeKotlin(ts?.content ?: "Button")}\", color = Color(${toComposeColorHex(ts?.colorHex ?: "#FFFFFF")}), fontSize = ${(ts?.fontSize ?: 14f).roundToInt()}.sp, fontWeight = FontWeight.SemiBold)")
                sb.appendLine("${pad}}")
            }
            NodeType.IMAGE -> {
                sb.appendLine("${pad}// Asset ref: ${node.imageAssetKey}")
                sb.appendLine("${pad}Box(modifier = $modifierStr) { /* AsyncImage(model = \"${node.imageAssetKey}\", contentDescription = \"${node.name}\") */ }")
            }
            NodeType.INPUT -> {
                sb.appendLine("${pad}var ${toCamel(node.name)}Value by remember { mutableStateOf(\"\") }")
                sb.appendLine("${pad}OutlinedTextField(value = ${toCamel(node.name)}Value, onValueChange = { ${toCamel(node.name)}Value = it }, placeholder = { Text(\"${escapeKotlin(node.placeholderText)}\") }, modifier = $modifierStr)")
            }
            NodeType.SWITCH -> {
                sb.appendLine("${pad}Row(modifier = $modifierStr.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {")
                sb.appendLine("${pad}    Text(\"${escapeKotlin(node.textStyle?.content ?: node.name)}\", color = Color(${toComposeColorHex(node.textStyle?.colorHex ?: "#F8FAFC")}))")
                sb.appendLine("${pad}    Switch(checked = ${node.checked}, onCheckedChange = {})")
                sb.appendLine("${pad}}")
            }
            NodeType.CHECKBOX -> {
                sb.appendLine("${pad}Row(modifier = $modifierStr, verticalAlignment = Alignment.CenterVertically) {")
                sb.appendLine("${pad}    Checkbox(checked = ${node.checked}, onCheckedChange = {})")
                sb.appendLine("${pad}    Text(\"${escapeKotlin(node.textStyle?.content ?: node.name)}\", color = Color(${toComposeColorHex(node.textStyle?.colorHex ?: "#CBD5E1")}))")
                sb.appendLine("${pad}}")
            }
            NodeType.SLIDER -> {
                sb.appendLine("${pad}Slider(value = ${String.format("%.2f", node.sliderValue)}f, onValueChange = {}, modifier = $modifierStr)")
            }
            else -> {
                val container = when (node.autoLayout.mode) {
                    LayoutMode.VERTICAL -> "Column"
                    LayoutMode.HORIZONTAL -> "Row"
                    LayoutMode.NONE -> "Box"
                }
                val args = when (node.autoLayout.mode) {
                    LayoutMode.VERTICAL -> "modifier = $modifierStr.padding(${node.autoLayout.padding.left.roundToInt()}.dp), verticalArrangement = Arrangement.spacedBy(${node.autoLayout.spacing.roundToInt()}.dp)"
                    LayoutMode.HORIZONTAL -> "modifier = $modifierStr.padding(${node.autoLayout.padding.left.roundToInt()}.dp), horizontalArrangement = Arrangement.spacedBy(${node.autoLayout.spacing.roundToInt()}.dp), verticalAlignment = Alignment.CenterVertically"
                    LayoutMode.NONE -> "modifier = $modifierStr"
                }
                sb.appendLine("${pad}$container($args) {")
                node.childrenIds.forEach { cid ->
                    page.nodes[cid]?.let { emitComposeNode(sb, it, page, indent + 1) }
                }
                sb.appendLine("${pad}}")
            }
        }
    }

    // ------------------------------------------------------------
    // 2. ANDROID XML LAYOUTS
    // ------------------------------------------------------------
    private fun buildAndroidXmlFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        val colorsXml = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            appendLine("<resources>")
            doc.designSystem.colorTokens.forEach { c ->
                appendLine("    <color name=\"${toSnake(c.name)}\">${c.hex}</color>")
            }
            appendLine("</resources>")
        }
        files += GeneratedFile("res/values/colors.xml", colorsXml, "xml")

        frames.forEach { frame ->
            val fileName = "layout_${toSnake(frame.name)}.xml"
            val xml = buildString {
                appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
                appendLine("<!-- Generated from PixelForge Studio: ${frame.name} -->")
                emitXmlNode(this, frame, page, 0, true)
            }
            files += GeneratedFile("res/layout/$fileName", xml, "xml")
        }
        return files
    }

    private fun emitXmlNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int, isRoot: Boolean = false) {
        val pad = "    ".repeat(indent)
        val tag = when (node.type) {
            NodeType.TEXT -> "TextView"
            NodeType.BUTTON -> "Button"
            NodeType.IMAGE -> "ImageView"
            NodeType.INPUT -> "EditText"
            NodeType.CHECKBOX -> "CheckBox"
            NodeType.RADIO -> "RadioButton"
            NodeType.SWITCH -> "Switch"
            NodeType.SLIDER -> "SeekBar"
            else -> if (node.autoLayout.mode != LayoutMode.NONE) "LinearLayout" else "FrameLayout"
        }
        sb.appendLine("${pad}<$tag")
        if (isRoot) sb.appendLine("${pad}    xmlns:android=\"http://schemas.android.com/apk/res/android\"")
        sb.appendLine("${pad}    android:id=\"@+id/${toSnake(node.id)}\"")
        sb.appendLine("${pad}    android:layout_width=\"${node.width.roundToInt()}dp\"")
        sb.appendLine("${pad}    android:layout_height=\"${node.height.roundToInt()}dp\"")
        if (!isRoot && node.parentId?.let { page.nodes[it]?.autoLayout?.mode == LayoutMode.NONE } != false) {
            sb.appendLine("${pad}    android:layout_marginStart=\"${node.x.roundToInt()}dp\"")
            sb.appendLine("${pad}    android:layout_marginTop=\"${node.y.roundToInt()}dp\"")
        }
        if (node.fill.type == FillType.SOLID) {
            sb.appendLine("${pad}    android:background=\"${node.fill.colorHex}\"")
        }
        if (node.opacity < 0.99f) sb.appendLine("${pad}    android:alpha=\"${String.format("%.2f", node.opacity)}\"")
        if (node.rotation != 0f) sb.appendLine("${pad}    android:rotation=\"${node.rotation.roundToInt()}\"")
        if (node.autoLayout.mode != LayoutMode.NONE) {
            sb.appendLine("${pad}    android:orientation=\"${if (node.autoLayout.mode == LayoutMode.HORIZONTAL) "horizontal" else "vertical"}\"")
        }
        if (node.textStyle != null && node.type in listOf(NodeType.TEXT, NodeType.BUTTON, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SWITCH)) {
            sb.appendLine("${pad}    android:text=\"${escapeXml(node.textStyle.content)}\"")
            sb.appendLine("${pad}    android:textSize=\"${node.textStyle.fontSize.roundToInt()}sp\"")
            sb.appendLine("${pad}    android:textColor=\"${node.textStyle.colorHex}\"")
        }
        if (node.type == NodeType.INPUT) {
            sb.appendLine("${pad}    android:hint=\"${escapeXml(node.placeholderText)}\"")
        }
        if (node.childrenIds.isEmpty()) {
            sb.appendLine("${pad}    />")
        } else {
            sb.appendLine("${pad}    >")
            node.childrenIds.forEach { cid ->
                page.nodes[cid]?.let { emitXmlNode(sb, it, page, indent + 1) }
            }
            sb.appendLine("${pad}</$tag>")
        }
    }

    // ------------------------------------------------------------
    // 3. FLUTTER (Dart)
    // ------------------------------------------------------------
    private fun buildFlutterFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        return frames.map { frame ->
            val cls = "${toPascal(frame.name)}Screen"
            val code = buildString {
                appendLine("import 'package:flutter/material.dart';")
                appendLine()
                appendLine("// Generated from PixelForge Studio: ${doc.name}")
                appendLine("class $cls extends StatelessWidget {")
                appendLine("  const $cls({super.key});")
                appendLine()
                appendLine("  @override")
                appendLine("  Widget build(BuildContext context) {")
                appendLine("    return Scaffold(")
                appendLine("      backgroundColor: const Color(${toDartColorHex(frame.fill.colorHex)}),")
                appendLine("      body: Center(")
                emitFlutterNode(this, frame, page, 4)
                appendLine("      ),")
                appendLine("    );")
                appendLine("  }")
                appendLine("}")
            }
            GeneratedFile("lib/screens/${toSnake(frame.name)}_screen.dart", code, "dart")
        }
    }

    private fun emitFlutterNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int) {
        val pad = "  ".repeat(indent)
        when (node.type) {
            NodeType.TEXT -> {
                val ts = node.textStyle
                sb.appendLine("${pad}Text(")
                sb.appendLine("${pad}  '${(ts?.content ?: node.name).replace("'", "\\'")}',")
                sb.appendLine("${pad}  style: const TextStyle(")
                sb.appendLine("${pad}    fontSize: ${(ts?.fontSize ?: 16f).roundToInt()},")
                sb.appendLine("${pad}    color: Color(${toDartColorHex(ts?.colorHex ?: "#F8FAFC")}),")
                sb.appendLine("${pad}    fontWeight: FontWeight.w${(ts?.fontWeight ?: 500).coerceIn(100, 900)},")
                sb.appendLine("${pad}  ),")
                sb.appendLine("${pad})")
            }
            NodeType.BUTTON -> {
                sb.appendLine("${pad}Container(")
                sb.appendLine("${pad}  width: ${node.width.roundToInt()}, height: ${node.height.roundToInt()},")
                sb.appendLine("${pad}  alignment: Alignment.center,")
                sb.appendLine("${pad}  decoration: BoxDecoration(")
                sb.appendLine("${pad}    borderRadius: BorderRadius.circular(${node.cornerRadius.uniform.roundToInt()}),")
                if (node.fill.type == FillType.LINEAR_GRADIENT) {
                    sb.appendLine("${pad}    gradient: const LinearGradient(colors: [Color(${toDartColorHex(node.fill.gradientStartHex)}), Color(${toDartColorHex(node.fill.gradientEndHex)})]),")
                } else {
                    sb.appendLine("${pad}    color: const Color(${toDartColorHex(node.fill.colorHex)}),")
                }
                sb.appendLine("${pad}  ),")
                sb.appendLine("${pad}  child: Text('${(node.textStyle?.content ?: "Button").replace("'", "\\'")}', style: const TextStyle(color: Color(${toDartColorHex(node.textStyle?.colorHex ?: "#FFFFFF")}), fontWeight: FontWeight.w600)),")
                sb.appendLine("${pad})")
            }
            else -> {
                sb.appendLine("${pad}Container(")
                sb.appendLine("${pad}  width: ${node.width.roundToInt()}, height: ${node.height.roundToInt()},")
                sb.appendLine("${pad}  decoration: BoxDecoration(")
                if (node.fill.type == FillType.SOLID) sb.appendLine("${pad}    color: const Color(${toDartColorHex(node.fill.colorHex)}),")
                else if (node.fill.type == FillType.LINEAR_GRADIENT) sb.appendLine("${pad}    gradient: const LinearGradient(colors: [Color(${toDartColorHex(node.fill.gradientStartHex)}), Color(${toDartColorHex(node.fill.gradientEndHex)})]),")
                sb.appendLine("${pad}    borderRadius: BorderRadius.circular(${node.cornerRadius.uniform.roundToInt()}),")
                if (node.stroke.enabled) sb.appendLine("${pad}    border: Border.all(color: const Color(${toDartColorHex(node.stroke.colorHex)}), width: ${node.stroke.width.roundToInt()}),")
                sb.appendLine("${pad}  ),")
                if (node.childrenIds.isNotEmpty()) {
                    val useRow = node.autoLayout.mode == LayoutMode.HORIZONTAL
                    val useCol = node.autoLayout.mode == LayoutMode.VERTICAL
                    if (useRow || useCol) {
                        sb.appendLine("${pad}  child: ${if (useRow) "Row" else "Column"}(children: [")
                        node.childrenIds.forEach { cid ->
                            page.nodes[cid]?.let {
                                emitFlutterNode(sb, it, page, indent + 2)
                                sb.appendLine("${pad}    ,")
                            }
                        }
                        sb.appendLine("${pad}  ]),")
                    } else {
                        sb.appendLine("${pad}  child: Stack(children: [")
                        node.childrenIds.forEach { cid ->
                            page.nodes[cid]?.let { ch ->
                                sb.appendLine("${pad}    Positioned(left: ${ch.x.roundToInt()}, top: ${ch.y.roundToInt()}, child:")
                                emitFlutterNode(sb, ch, page, indent + 3)
                                sb.appendLine("${pad}    ),")
                            }
                        }
                        sb.appendLine("${pad}  ]),")
                    }
                }
                sb.appendLine("${pad})")
            }
        }
    }

    // ------------------------------------------------------------
    // 4 & 8. HTML5 / TAILWIND CSS
    // ------------------------------------------------------------
    private fun buildHtmlFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>, withTailwind: Boolean): List<GeneratedFile> {
        val files = mutableListOf<GeneratedFile>()
        frames.forEach { frame ->
            val html = buildString {
                appendLine("<!DOCTYPE html>")
                appendLine("<html lang=\"en\">")
                appendLine("<head>")
                appendLine("  <meta charset=\"UTF-8\" />")
                appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />")
                appendLine("  <title>${doc.name} — ${frame.name}</title>")
                if (withTailwind) {
                    appendLine("  <script src=\"https://cdn.tailwindcss.com\"></script>")
                } else {
                    appendLine("  <link rel=\"stylesheet\" href=\"styles.css\" />")
                }
                appendLine("</head>")
                appendLine(if (withTailwind) "<body class=\"bg-[#0A0A0F] min-h-screen flex items-center justify-center p-6 text-slate-50\">" else "<body>")
                emitHtmlNode(this, frame, page, 1, withTailwind, isRoot = true)
                appendLine("</body>")
                appendLine("</html>")
            }
            files += GeneratedFile("${toSnake(frame.name)}.html", html, "html")
        }
        if (!withTailwind) {
            files += buildCssFiles(doc, page, frames).first()
        }
        return files
    }

    private fun emitHtmlNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int, tailwind: Boolean, isRoot: Boolean = false) {
        val pad = "  ".repeat(indent)
        val styleParts = mutableListOf<String>()
        if (!isRoot && node.parentId?.let { page.nodes[it]?.autoLayout?.mode == LayoutMode.NONE } != false) {
            styleParts += "position:absolute;left:${node.x.roundToInt()}px;top:${node.y.roundToInt()}px"
        } else if (isRoot) {
            styleParts += "position:relative;overflow:hidden"
        }
        styleParts += "width:${node.width.roundToInt()}px;height:${node.height.roundToInt()}px"
        if (node.fill.type == FillType.SOLID) styleParts += "background:${node.fill.colorHex}"
        else if (node.fill.type == FillType.LINEAR_GRADIENT) styleParts += "background:linear-gradient(${node.fill.gradientAngleDeg.roundToInt()}deg, ${node.fill.gradientStartHex}, ${node.fill.gradientEndHex})"
        if (node.cornerRadius.uniform > 0f) styleParts += "border-radius:${node.cornerRadius.uniform.roundToInt()}px"
        if (node.stroke.enabled) styleParts += "border:${node.stroke.width.roundToInt()}px solid ${node.stroke.colorHex}"
        if (node.autoLayout.mode != LayoutMode.NONE) {
            styleParts += "display:flex;flex-direction:${if (node.autoLayout.mode == LayoutMode.HORIZONTAL) "row" else "column"};gap:${node.autoLayout.spacing.roundToInt()}px;padding:${node.autoLayout.padding.top.roundToInt()}px"
        }
        val twClass = if (tailwind) {
            buildString {
                append("rounded-[${node.cornerRadius.uniform.roundToInt()}px]")
                if (node.autoLayout.mode == LayoutMode.HORIZONTAL) append(" flex flex-row")
                if (node.autoLayout.mode == LayoutMode.VERTICAL) append(" flex flex-col")
                if (node.type == NodeType.BUTTON) append(" flex items-center justify-center font-semibold cursor-pointer")
            }
        } else toSnake(node.name)

        when (node.type) {
            NodeType.TEXT -> {
                val ts = node.textStyle
                styleParts += "color:${ts?.colorHex ?: "#F8FAFC"};font-size:${(ts?.fontSize ?: 16f).roundToInt()}px;font-weight:${ts?.fontWeight ?: 400}"
                sb.appendLine("${pad}<p class=\"$twClass\" style=\"${styleParts.joinToString(";")}\">${escapeXml(ts?.content ?: node.name)}</p>")
            }
            NodeType.BUTTON -> {
                val ts = node.textStyle
                styleParts += "color:${ts?.colorHex ?: "#FFFFFF"};font-size:${(ts?.fontSize ?: 14f).roundToInt()}px;font-weight:600;border:none"
                sb.appendLine("${pad}<button class=\"$twClass\" style=\"${styleParts.joinToString(";")}\">${escapeXml(ts?.content ?: "Button")}</button>")
            }
            NodeType.INPUT -> {
                sb.appendLine("${pad}<input class=\"$twClass\" placeholder=\"${escapeXml(node.placeholderText)}\" style=\"${styleParts.joinToString(";")};padding:0 12px\" />")
            }
            NodeType.IMAGE -> {
                sb.appendLine("${pad}<img class=\"$twClass\" src=\"assets/${node.imageAssetKey}.jpg\" alt=\"${escapeXml(node.name)}\" style=\"${styleParts.joinToString(";")};object-fit:cover\" />")
            }
            else -> {
                sb.appendLine("${pad}<div class=\"$twClass\" style=\"${styleParts.joinToString(";")}\">")
                node.childrenIds.forEach { cid ->
                    page.nodes[cid]?.let { emitHtmlNode(sb, it, page, indent + 1, tailwind) }
                }
                sb.appendLine("${pad}</div>")
            }
        }
    }

    // ------------------------------------------------------------
    // 5. CSS3
    // ------------------------------------------------------------
    private fun buildCssFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        val css = buildString {
            appendLine("/* Generated from PixelForge Studio: ${doc.name} */")
            appendLine(":root {")
            doc.designSystem.colorTokens.forEach { c ->
                appendLine("  --color-${toSnake(c.name).replace('_', '-')}: ${c.hex};")
            }
            doc.designSystem.spacingTokens.forEach { s ->
                appendLine("  --space-${toSnake(s.name)}: ${s.value.roundToInt()}px;")
            }
            appendLine("}")
            appendLine()
            appendLine("body { margin: 0; background: #0A0A0F; display: flex; justify-content: center; padding: 32px; font-family: 'Inter', sans-serif; color: #F8FAFC; }")
            appendLine()
            page.nodes.values.forEach { n ->
                appendLine(".${toSnake(n.name)} {")
                appendLine("  width: ${n.width.roundToInt()}px;")
                appendLine("  height: ${n.height.roundToInt()}px;")
                if (n.fill.type == FillType.SOLID) appendLine("  background-color: ${n.fill.colorHex};")
                else if (n.fill.type == FillType.LINEAR_GRADIENT) appendLine("  background: linear-gradient(${n.fill.gradientAngleDeg.roundToInt()}deg, ${n.fill.gradientStartHex}, ${n.fill.gradientEndHex});")
                if (n.cornerRadius.uniform > 0f) appendLine("  border-radius: ${n.cornerRadius.uniform.roundToInt()}px;")
                if (n.stroke.enabled) appendLine("  border: ${n.stroke.width.roundToInt()}px solid ${n.stroke.colorHex};")
                if (n.opacity < 0.99f) appendLine("  opacity: ${String.format("%.2f", n.opacity)};")
                if (n.shadow.enabled) appendLine("  box-shadow: ${n.shadow.offsetX.roundToInt()}px ${n.shadow.offsetY.roundToInt()}px ${n.shadow.blurRadius.roundToInt()}px ${n.shadow.colorHex};")
                n.textStyle?.let { ts ->
                    appendLine("  color: ${ts.colorHex};")
                    appendLine("  font-size: ${ts.fontSize.roundToInt()}px;")
                    appendLine("  font-weight: ${ts.fontWeight};")
                }
                appendLine("}")
                appendLine()
            }
        }
        return listOf(GeneratedFile("styles.css", css, "css"))
    }

    // ------------------------------------------------------------
    // 6. REACT JSX
    // ------------------------------------------------------------
    private fun buildReactFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        return frames.map { frame ->
            val cmpName = toPascal(frame.name)
            val jsx = buildString {
                appendLine("import React from 'react';")
                appendLine()
                appendLine("// Generated from PixelForge Studio: ${doc.name}")
                appendLine("export function $cmpName({ onNavigate }) {")
                appendLine("  return (")
                emitJsxNode(this, frame, page, 2, isRoot = true)
                appendLine("  );")
                appendLine("}")
            }
            GeneratedFile("src/screens/${cmpName}.jsx", jsx, "jsx")
        }
    }

    private fun emitJsxNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int, isRoot: Boolean = false) {
        val pad = "  ".repeat(indent)
        val styles = mutableListOf<String>()
        if (!isRoot && node.parentId?.let { page.nodes[it]?.autoLayout?.mode == LayoutMode.NONE } != false) {
            styles += "position: 'absolute', left: ${node.x.roundToInt()}, top: ${node.y.roundToInt()}"
        } else if (isRoot) styles += "position: 'relative', overflow: 'hidden'"
        styles += "width: ${node.width.roundToInt()}, height: ${node.height.roundToInt()}"
        if (node.fill.type == FillType.SOLID) styles += "backgroundColor: '${node.fill.colorHex}'"
        else if (node.fill.type == FillType.LINEAR_GRADIENT) styles += "background: 'linear-gradient(${node.fill.gradientAngleDeg.roundToInt()}deg, ${node.fill.gradientStartHex}, ${node.fill.gradientEndHex})'"
        if (node.cornerRadius.uniform > 0f) styles += "borderRadius: ${node.cornerRadius.uniform.roundToInt()}"
        if (node.stroke.enabled) styles += "border: '${node.stroke.width.roundToInt()}px solid ${node.stroke.colorHex}'"

        when (node.type) {
            NodeType.TEXT -> {
                styles += "color: '${node.textStyle?.colorHex ?: "#F8FAFC"}', fontSize: ${(node.textStyle?.fontSize ?: 16f).roundToInt()}, fontWeight: ${node.textStyle?.fontWeight ?: 400}"
                sb.appendLine("${pad}<p style={{ ${styles.joinToString(", ")} }}>${escapeXml(node.textStyle?.content ?: node.name)}</p>")
            }
            NodeType.BUTTON -> {
                val click = node.interaction?.targetFrameId?.let { " onClick={() => onNavigate?.('$it')}" } ?: ""
                styles += "color: '${node.textStyle?.colorHex ?: "#FFFFFF"}', fontWeight: 600, border: 'none'"
                sb.appendLine("${pad}<button$click style={{ ${styles.joinToString(", ")} }}>${escapeXml(node.textStyle?.content ?: "Button")}</button>")
            }
            else -> {
                sb.appendLine("${pad}<div style={{ ${styles.joinToString(", ")} }}>")
                node.childrenIds.forEach { cid ->
                    page.nodes[cid]?.let { emitJsxNode(sb, it, page, indent + 1) }
                }
                sb.appendLine("${pad}</div>")
            }
        }
    }

    // ------------------------------------------------------------
    // 7. REACT NATIVE
    // ------------------------------------------------------------
    private fun buildReactNativeFiles(doc: DesignDocument, page: DesignPage, frames: List<DesignNode>): List<GeneratedFile> {
        return frames.map { frame ->
            val cmp = toPascal(frame.name)
            val code = buildString {
                appendLine("import React from 'react';")
                appendLine("import { View, Text, TouchableOpacity, StyleSheet } from 'react-native';")
                appendLine()
                appendLine("// Generated from PixelForge Studio: ${doc.name}")
                appendLine("export function ${cmp}Screen() {")
                appendLine("  return (")
                emitRnNode(this, frame, page, 2, true)
                appendLine("  );")
                appendLine("}")
                appendLine()
                appendLine("const styles = StyleSheet.create({")
                appendLine("  root: { width: ${frame.width.roundToInt()}, height: ${frame.height.roundToInt()}, backgroundColor: '${frame.fill.colorHex}', borderRadius: ${frame.cornerRadius.uniform.roundToInt()}, overflow: 'hidden' },")
                appendLine("});")
            }
            GeneratedFile("screens/${cmp}Screen.tsx", code, "tsx")
        }
    }

    private fun emitRnNode(sb: StringBuilder, node: DesignNode, page: DesignPage, indent: Int, isRoot: Boolean = false) {
        val pad = "  ".repeat(indent)
        val styleExpr = if (isRoot) "styles.root" else "{ position: 'absolute', left: ${node.x.roundToInt()}, top: ${node.y.roundToInt()}, width: ${node.width.roundToInt()}, height: ${node.height.roundToInt()}, borderRadius: ${node.cornerRadius.uniform.roundToInt()}${if (node.fill.type == FillType.SOLID) ", backgroundColor: '${node.fill.colorHex}'" else ""} }"
        when (node.type) {
            NodeType.TEXT -> sb.appendLine("${pad}<Text style={{ position: 'absolute', left: ${node.x.roundToInt()}, top: ${node.y.roundToInt()}, color: '${node.textStyle?.colorHex ?: "#F8FAFC"}', fontSize: ${(node.textStyle?.fontSize ?: 16f).roundToInt()} }}>${escapeXml(node.textStyle?.content ?: node.name)}</Text>")
            NodeType.BUTTON -> {
                sb.appendLine("${pad}<TouchableOpacity style={$styleExpr}>")
                sb.appendLine("${pad}  <Text style={{ color: '${node.textStyle?.colorHex ?: "#FFFFFF"}', textAlign: 'center', fontWeight: '600' }}>${escapeXml(node.textStyle?.content ?: "Button")}</Text>")
                sb.appendLine("${pad}</TouchableOpacity>")
            }
            else -> {
                sb.appendLine("${pad}<View style={$styleExpr}>")
                node.childrenIds.forEach { cid ->
                    page.nodes[cid]?.let { emitRnNode(sb, it, page, indent + 1) }
                }
                sb.appendLine("${pad}</View>")
            }
        }
    }

    // ------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------
    private fun toPascal(s: String): String =
        s.replace(Regex("[^A-Za-z0-9]+"), " ").trim().split(" ")
            .filter { it.isNotBlank() }
            .joinToString("") { it.replaceFirstChar { ch -> ch.uppercase() } }
            .ifBlank { "Screen" }
            .let { if (it.first().isDigit()) "Screen$it" else it }

    private fun toCamel(s: String): String = toPascal(s).replaceFirstChar { it.lowercase() }

    private fun toSnake(s: String): String =
        s.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').lowercase().ifBlank { "item" }
            .let { if (it.first().isDigit()) "n_$it" else it }

    private fun toComposeColorHex(hex: String): String {
        val clean = hex.trim().removePrefix("#").uppercase()
        return when (clean.length) {
            6 -> "0xFF$clean"
            8 -> "0x$clean"
            else -> "0xFF1F1F2E"
        }
    }

    private fun toDartColorHex(hex: String) = toComposeColorHex(hex)

    private fun weightNameCompose(w: Int) = when {
        w >= 700 -> "Bold"
        w >= 600 -> "SemiBold"
        w >= 500 -> "Medium"
        else -> "Normal"
    }

    private fun escapeKotlin(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
    private fun escapeXml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
