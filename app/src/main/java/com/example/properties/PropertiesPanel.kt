package com.example.properties

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.filled.AlignHorizontalRight
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AlignVerticalBottom
import androidx.compose.material.icons.filled.AlignVerticalCenter
import androidx.compose.material.icons.filled.AlignVerticalTop
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.model.BlendModeType
import com.example.core.model.ContrastAuditUtil
import com.example.core.model.CornerRadius
import com.example.core.model.CrossAxisAlign
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.FillType
import com.example.core.model.HorizontalConstraint
import com.example.core.model.InteractionActionType
import com.example.core.model.LayoutMode
import com.example.core.model.MainAxisAlign
import com.example.core.model.NodeType
import com.example.core.model.PaddingValuesData
import com.example.core.model.PrototypeInteraction
import com.example.core.model.SizingMode
import com.example.core.model.TextAlignMode
import com.example.core.model.TextDecorationMode
import com.example.core.model.TextStyleData
import com.example.core.model.TransitionType
import com.example.core.model.VectorShapePresets
import com.example.core.model.VerticalConstraint
import com.example.core_ui.ColorPaletteRow
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.LabeledSlider
import com.example.core_ui.NumberInputBox
import com.example.core_ui.SectionHeader
import com.example.filemanager.StudioFileManager
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.StudioBuiltInFonts
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun PropertiesPanel(
    document: DesignDocument,
    selectedNode: DesignNode?,
    selectedCount: Int,
    onUpdateNode: ((DesignNode) -> DesignNode) -> Unit,
    onAlignSelected: (String) -> Unit,
    onDistributeSelected: (Boolean) -> Unit,
    onCreateComponentFromSelected: () -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) }
    val fontVersion by StudioFileManager.fontVersion
    val customFonts = remember(fontVersion) { StudioFileManager.listCustomFontNames() }
    val fontImporter = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importFontFromUri(context, uri)
                if (res != null) {
                    onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(fontFamily = res.name)) }
                } else {
                    android.widget.Toast.makeText(context, "Invalid font file (.ttf / .otf)", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val tabs = listOf("Design", "Text", "Layout", "Proto")
    val page = document.activePage

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = AccentVioletBright, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = selectedNode?.name ?: if (selectedCount > 1) "$selectedCount Layers" else "Inspector",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    selectedNode?.let {
                        Text(it.type.label, style = MaterialTheme.typography.labelSmall, color = AccentVioletBright)
                    }
                }
            }
            if (onClose != null) {
                GlassIconButton(Icons.Default.Close, "Close inspector", onClose)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { idx, label ->
                GlassChip(
                    label = label,
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassDivider()

        if (selectedNode == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Select a layer on canvas", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Text("Edit geometry, fills, typography, auto layout & prototype links.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
            return@Column
        }

        val node = selectedNode
        val tokenHexes = document.designSystem.colorTokens.map { it.hex }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(2.dp)) }

            when (activeTab) {
                // ===== DESIGN TAB =====
                0 -> {
                    item {
                        SectionHeader("Alignment & Distribute")
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(SurfaceChip.copy(alpha = 0.55f)).border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = { onAlignSelected("left") }) { Icon(Icons.AutoMirrored.Filled.AlignHorizontalLeft, "Align left", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onAlignSelected("hcenter") }) { Icon(Icons.Default.AlignHorizontalCenter, "Center H", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onAlignSelected("right") }) { Icon(Icons.AutoMirrored.Filled.AlignHorizontalRight, "Align right", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onAlignSelected("top") }) { Icon(Icons.Default.AlignVerticalTop, "Align top", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onAlignSelected("vcenter") }) { Icon(Icons.Default.AlignVerticalCenter, "Center V", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onAlignSelected("bottom") }) { Icon(Icons.Default.AlignVerticalBottom, "Align bottom", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                        }
                        if (selectedCount >= 3) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassChip("Distribute H", false, { onDistributeSelected(true) }, Modifier.weight(1f))
                                GlassChip("Distribute V", false, { onDistributeSelected(false) }, Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        SectionHeader("Layer Name & Color Tag")
                        GlassTextField(
                            value = node.name,
                            onValueChange = { v -> onUpdateNode { it.copy(name = v) } },
                            placeholder = "Layer name"
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("", "#8B5CF6", "#38BDF8", "#10B981", "#F59E0B", "#F43F5E").forEach { hex ->
                                val isSel = node.colorTagHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (hex.isBlank()) SurfaceChip else parseHexColor(hex))
                                        .border(if (isSel) 2.dp else 1.dp, if (isSel) Color.White else HairlineBorder, CircleShape)
                                        .clickable { onUpdateNode { it.copy(colorTagHex = hex) } }
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader("Position & Size")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputBox("X", node.x, { v -> onUpdateNode { it.copy(x = v) } }, Modifier.weight(1f))
                            NumberInputBox("Y", node.y, { v -> onUpdateNode { it.copy(y = v) } }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumberInputBox("W", node.width, { v -> onUpdateNode { it.copy(width = v.coerceAtLeast(8f)) } }, Modifier.weight(1f))
                            NumberInputBox("H", node.height, { v -> onUpdateNode { it.copy(height = v.coerceAtLeast(4f)) } }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassChip("Flip H", node.flipX, { onUpdateNode { it.copy(flipX = !it.flipX) } }, Modifier.weight(1f))
                            GlassChip("Flip V", node.flipY, { onUpdateNode { it.copy(flipY = !it.flipY) } }, Modifier.weight(1f))
                            GlassChip(if (node.aspectLocked) "Ratio 🔒" else "Ratio Free", node.aspectLocked, { onUpdateNode { it.copy(aspectLocked = !it.aspectLocked) } }, Modifier.weight(1.2f))
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Custom Transform",
                            trailing = {
                                GlassChip("Reset", false, {
                                    onUpdateNode { it.copy(rotation = 0f, scaleX = 1f, scaleY = 1f, skewX = 0f, skewY = 0f, pivotX = 0.5f, pivotY = 0.5f, flipX = false, flipY = false) }
                                })
                            }
                        )
                        LabeledSlider("Rotation", node.rotation, -180f..180f, { v -> onUpdateNode { it.copy(rotation = v) } }, "${node.rotation.roundToInt()}°")
                        LabeledSlider("Scale X", node.scaleX, 0.2f..3f, { v -> onUpdateNode { it.copy(scaleX = v) } }, String.format("%.2fx", node.scaleX))
                        LabeledSlider("Scale Y", node.scaleY, 0.2f..3f, { v -> onUpdateNode { it.copy(scaleY = v) } }, String.format("%.2fx", node.scaleY))
                        LabeledSlider("Skew X", node.skewX, -35f..35f, { v -> onUpdateNode { it.copy(skewX = v) } }, "${node.skewX.roundToInt()}°")
                        LabeledSlider("Skew Y", node.skewY, -35f..35f, { v -> onUpdateNode { it.copy(skewY = v) } }, "${node.skewY.roundToInt()}°")
                        Spacer(Modifier.height(4.dp))
                        Text("Pivot Origin", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val pivots = listOf(
                                Triple("TL", 0f, 0f),
                                Triple("Top", 0.5f, 0f),
                                Triple("TR", 1f, 0f),
                                Triple("Left", 0f, 0.5f),
                                Triple("Center", 0.5f, 0.5f),
                                Triple("Right", 1f, 0.5f),
                                Triple("BL", 0f, 1f),
                                Triple("Bot", 0.5f, 1f),
                                Triple("BR", 1f, 1f)
                            )
                            items(pivots) { (lbl, px, py) ->
                                val isSel = node.pivotX == px && node.pivotY == py
                                GlassChip(lbl, isSel, { onUpdateNode { it.copy(pivotX = px, pivotY = py) } })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LabeledSlider("Opacity", node.opacity * 100f, 0f..100f, { v -> onUpdateNode { it.copy(opacity = v / 100f) } }, "${(node.opacity * 100).roundToInt()}%")
                        LabeledSlider("Blur", node.blurRadius, 0f..24f, { v -> onUpdateNode { it.copy(blurRadius = v) } }, "${node.blurRadius.roundToInt()}dp")
                        Spacer(Modifier.height(6.dp))
                        SectionHeader("Blend Mode")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BlendModeType.entries) { bm ->
                                GlassChip(bm.label, node.blendMode == bm, { onUpdateNode { it.copy(blendMode = bm) } })
                            }
                        }
                    }

                    item {
                        SectionHeader("Corner Radius")
                        LabeledSlider(
                            "Uniform Radius",
                            node.cornerRadius.uniform,
                            0f..80f,
                            { v -> onUpdateNode { it.copy(cornerRadius = CornerRadius.all(v)) } },
                            "${node.cornerRadius.uniform.roundToInt()}dp"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NumberInputBox("TL", node.cornerRadius.topLeft, { v -> onUpdateNode { it.copy(cornerRadius = it.cornerRadius.copy(topLeft = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("TR", node.cornerRadius.topRight, { v -> onUpdateNode { it.copy(cornerRadius = it.cornerRadius.copy(topRight = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("BR", node.cornerRadius.bottomRight, { v -> onUpdateNode { it.copy(cornerRadius = it.cornerRadius.copy(bottomRight = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("BL", node.cornerRadius.bottomLeft, { v -> onUpdateNode { it.copy(cornerRadius = it.cornerRadius.copy(bottomLeft = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                        }
                    }

                    item {
                        SectionHeader("Fill & Gradient")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(FillType.entries) { ft ->
                                GlassChip(
                                    label = when (ft) {
                                        FillType.NONE -> "None"
                                        FillType.SOLID -> "Solid"
                                        FillType.LINEAR_GRADIENT -> "Linear"
                                        FillType.RADIAL_GRADIENT -> "Radial"
                                        FillType.ANGULAR_GRADIENT -> "Angular"
                                    },
                                    selected = node.fill.type == ft,
                                    onClick = { onUpdateNode { it.copy(fill = it.fill.copy(type = ft)) } }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (node.fill.type == FillType.SOLID) {
                            GlassTextField(
                                value = node.fill.colorHex,
                                onValueChange = { hex -> onUpdateNode { it.copy(fill = it.fill.copy(colorHex = hex)) } },
                                placeholder = "#8B5CF6",
                                monospace = true
                            )
                            Spacer(Modifier.height(6.dp))
                            ColorPaletteRow(
                                selectedHex = node.fill.colorHex,
                                extraHexes = tokenHexes,
                                onSelectHex = { hex -> onUpdateNode { it.copy(fill = it.fill.copy(colorHex = hex)) } }
                            )
                        } else if (node.fill.type == FillType.LINEAR_GRADIENT || node.fill.type == FillType.RADIAL_GRADIENT || node.fill.type == FillType.ANGULAR_GRADIENT) {
                            Text("Start Color", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            ColorPaletteRow(node.fill.gradientStartHex, { hex -> onUpdateNode { it.copy(fill = it.fill.copy(gradientStartHex = hex)) } }, tokenHexes)
                            Spacer(Modifier.height(6.dp))
                            Text("End Color", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            ColorPaletteRow(node.fill.gradientEndHex, { hex -> onUpdateNode { it.copy(fill = it.fill.copy(gradientEndHex = hex)) } }, tokenHexes)
                            if (node.fill.type == FillType.LINEAR_GRADIENT) {
                                LabeledSlider("Angle", node.fill.gradientAngleDeg, 0f..360f, { v -> onUpdateNode { it.copy(fill = it.fill.copy(gradientAngleDeg = v)) } }, "${node.fill.gradientAngleDeg.roundToInt()}°")
                            }
                        }
                        if (node.fill.type != FillType.NONE) {
                            LabeledSlider("Fill Opacity", node.fill.opacity * 100f, 0f..100f, { v -> onUpdateNode { it.copy(fill = it.fill.copy(opacity = v / 100f)) } }, "${(node.fill.opacity * 100).roundToInt()}%")
                        }
                    }

                    item {
                        TogglePropertyRow("Stroke / Border", node.stroke.enabled) { en ->
                            onUpdateNode { it.copy(stroke = it.stroke.copy(enabled = en)) }
                        }
                        if (node.stroke.enabled) {
                            ColorPaletteRow(node.stroke.colorHex, { hex -> onUpdateNode { it.copy(stroke = it.stroke.copy(colorHex = hex)) } }, tokenHexes)
                            LabeledSlider("Stroke Width", node.stroke.width, 0.5f..12f, { v -> onUpdateNode { it.copy(stroke = it.stroke.copy(width = v)) } }, String.format("%.1f dp", node.stroke.width))
                            TogglePropertyRow("Dashed Line", node.stroke.dashed) { d ->
                                onUpdateNode { it.copy(stroke = it.stroke.copy(dashed = d)) }
                            }
                        }
                    }

                    item {
                        TogglePropertyRow("Drop Shadow", node.shadow.enabled) { en ->
                            onUpdateNode { it.copy(shadow = it.shadow.copy(enabled = en)) }
                        }
                        if (node.shadow.enabled) {
                            ColorPaletteRow(node.shadow.colorHex, { hex -> onUpdateNode { it.copy(shadow = it.shadow.copy(colorHex = hex)) } }, tokenHexes)
                            LabeledSlider("Shadow Blur", node.shadow.blurRadius, 0f..48f, { v -> onUpdateNode { it.copy(shadow = it.shadow.copy(blurRadius = v)) } }, "${node.shadow.blurRadius.roundToInt()}dp")
                            LabeledSlider("Shadow Spread", node.shadow.spread, 0f..24f, { v -> onUpdateNode { it.copy(shadow = it.shadow.copy(spread = v)) } }, "${node.shadow.spread.roundToInt()}dp")
                            LabeledSlider("Shadow Y", node.shadow.offsetY, -24f..24f, { v -> onUpdateNode { it.copy(shadow = it.shadow.copy(offsetY = v)) } }, "${node.shadow.offsetY.roundToInt()}dp")
                            LabeledSlider("Shadow Alpha", node.shadow.opacity * 100f, 0f..100f, { v -> onUpdateNode { it.copy(shadow = it.shadow.copy(opacity = v / 100f)) } }, "${(node.shadow.opacity * 100).roundToInt()}%")
                        }
                    }

                    if (node.type == NodeType.FRAME) {
                        item {
                            SectionHeader("Frame Settings")
                            TogglePropertyRow("Clip Content", node.clipContent) { c -> onUpdateNode { it.copy(clipContent = c) } }
                            TogglePropertyRow("Scrollable in Prototype", node.scrollable) { s -> onUpdateNode { it.copy(scrollable = s) } }
                            TogglePropertyRow("Render as Overlay Sheet", node.isOverlay) { o -> onUpdateNode { it.copy(isOverlay = o) } }
                        }
                    }

                    if (node.type == NodeType.IMAGE) {
                        item {
                            SectionHeader("Image Crop Mode")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Crop", "Fit", "Fill").forEach { mode ->
                                    GlassChip(mode, node.imageContentScale == mode, { onUpdateNode { it.copy(imageContentScale = mode) } }, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (node.type == NodeType.SVG) {
                        item {
                            SectionHeader("Vector Shape Presets & Path")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(VectorShapePresets.all) { preset ->
                                    GlassChip(preset.name, node.svgPathData == preset.pathData, {
                                        onUpdateNode { it.copy(svgPathData = preset.pathData, name = preset.name) }
                                    })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            GlassTextField(
                                value = node.svgPathData,
                                onValueChange = { p -> onUpdateNode { it.copy(svgPathData = p) } },
                                placeholder = "M12,2 L22,12 ...",
                                monospace = true,
                                singleLine = false
                            )
                        }
                    }

                    if (node.textStyle != null && node.type in listOf(NodeType.TEXT, NodeType.BUTTON)) {
                        item {
                            val bg = if (node.type == NodeType.BUTTON) node.fill.colorHex else (node.parentId?.let { page.nodes[it]?.fill?.colorHex } ?: "#0D0D14")
                            val ratio = ContrastAuditUtil.contrastRatio(node.textStyle.colorHex, bg)
                            val grade = ContrastAuditUtil.wcagGrade(ratio)
                            SectionHeader("WCAG Contrast Check")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${String.format("%.1f", ratio)}:1  ($grade)", style = MaterialTheme.typography.labelSmall, color = if (ratio >= 4.5f) AccentCyan else AccentRose)
                                if (ratio < 4.5f) {
                                    GlassChip("Auto Fix", false, {
                                        val fix = ContrastAuditUtil.suggestedTextColor(bg)
                                        onUpdateNode { it.copy(textStyle = it.textStyle?.copy(colorHex = fix)) }
                                    })
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader("Reusable Component")
                        GlassChip(
                            label = "Save as Component",
                            selected = false,
                            onClick = onCreateComponentFromSelected,
                            accent = AccentCyan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // ===== TEXT TAB =====
                1 -> {
                    val ts = node.textStyle ?: TextStyleData(node.name)
                    item {
                        SectionHeader("Text Content")
                        GlassTextField(
                            value = ts.content,
                            onValueChange = { txt -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(content = txt)) } },
                            placeholder = "Type text here...",
                            singleLine = false
                        )
                    }

                    item {
                        SectionHeader("Typography Tokens")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(document.designSystem.typographyTokens) { tok ->
                                GlassChip(
                                    label = tok.name,
                                    selected = node.typographyTokenId == tok.id,
                                    onClick = {
                                        onUpdateNode {
                                            val cur = it.textStyle ?: TextStyleData(it.name)
                                            it.copy(
                                                typographyTokenId = tok.id,
                                                textStyle = cur.copy(
                                                    fontFamily = tok.fontFamily,
                                                    fontSize = tok.fontSize,
                                                    fontWeight = tok.fontWeight,
                                                    lineHeight = tok.lineHeight,
                                                    letterSpacing = tok.letterSpacing
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Font Family",
                            trailing = {
                                GlassChip("+ Import Font", false, { fontImporter.launch(arrayOf("*/*")) }, accent = AccentCyan)
                            }
                        )
                        val fonts = (StudioBuiltInFonts + customFonts).distinct()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(fonts) { fam ->
                                GlassChip(
                                    label = fam,
                                    selected = ts.fontFamily.equals(fam, ignoreCase = true),
                                    onClick = { onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(fontFamily = fam)) } }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LabeledSlider("Font Size", ts.fontSize, 8f..72f, { v ->
                            onUpdateNode {
                                val cur = it.textStyle ?: TextStyleData(it.name)
                                it.copy(textStyle = cur.copy(fontSize = v, lineHeight = maxOf(cur.lineHeight, v * 1.15f)))
                            }
                        }, "${ts.fontSize.roundToInt()}sp")
                        LabeledSlider("Line Height", ts.lineHeight, 10f..96f, { v ->
                            onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(lineHeight = v)) }
                        }, "${ts.lineHeight.roundToInt()}sp")
                        LabeledSlider("Letter Spacing", ts.letterSpacing, -2f..6f, { v ->
                            onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(letterSpacing = v)) }
                        }, String.format("%.1f sp", ts.letterSpacing))
                    }

                    item {
                        SectionHeader("Weight & Alignment")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(400 to "Reg", 500 to "Med", 600 to "Semi", 700 to "Bold", 800 to "Black").forEach { (w, lbl) ->
                                GlassChip(lbl, ts.fontWeight == w, {
                                    onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(fontWeight = w)) }
                                }, Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextAlignMode.entries.forEach { al ->
                                GlassChip(al.name.lowercase().replaceFirstChar { it.uppercase() }, ts.textAlign == al, {
                                    onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(textAlign = al)) }
                                }, Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextDecorationMode.entries.forEach { dec ->
                                GlassChip(
                                    when (dec) {
                                        TextDecorationMode.NONE -> "None"
                                        TextDecorationMode.UNDERLINE -> "Underline"
                                        TextDecorationMode.LINE_THROUGH -> "Strike"
                                    },
                                    ts.decoration == dec,
                                    { onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(decoration = dec)) } },
                                    Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader("Text Color & Background")
                        ColorPaletteRow(ts.colorHex, { hex -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(colorHex = hex)) } }, tokenHexes)
                        Spacer(Modifier.height(6.dp))
                        Text("Highlight Background (optional)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        ColorPaletteRow(ts.backgroundHex, { hex -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(backgroundHex = hex)) } }, tokenHexes)
                        Spacer(Modifier.height(6.dp))
                        TogglePropertyRow("Soft Wrap", ts.softWrap) { w -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(softWrap = w)) } }
                        TogglePropertyRow("Text Stroke", ts.strokeEnabled) { e -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(strokeEnabled = e)) } }
                        if (ts.strokeEnabled) {
                            LabeledSlider("Stroke Width", ts.strokeWidth, 0.5f..5f, { v -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(strokeWidth = v)) } }, String.format("%.1f", ts.strokeWidth))
                        }
                        TogglePropertyRow("Text Shadow", ts.shadowEnabled) { e -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(shadowEnabled = e)) } }
                        if (ts.shadowEnabled) {
                            LabeledSlider("Shadow Blur", ts.shadowBlur, 1f..20f, { v -> onUpdateNode { it.copy(textStyle = (it.textStyle ?: TextStyleData(it.name)).copy(shadowBlur = v)) } }, "${ts.shadowBlur.roundToInt()}")
                        }
                    }
                }

                // ===== LAYOUT TAB =====
                2 -> {
                    val al = node.autoLayout
                    item {
                        SectionHeader("Auto Layout Mode")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LayoutMode.entries.forEach { lm ->
                                GlassChip(
                                    when (lm) {
                                        LayoutMode.NONE -> "Free"
                                        LayoutMode.HORIZONTAL -> "Row →"
                                        LayoutMode.VERTICAL -> "Col ↓"
                                    },
                                    al.mode == lm,
                                    { onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(mode = lm)) } },
                                    Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader("Spacing Tokens")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(document.designSystem.spacingTokens) { sp ->
                                GlassChip("${sp.name} ${sp.value.roundToInt()}", al.spacing == sp.value, {
                                    onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(spacing = sp.value)) }
                                })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LabeledSlider("Gap Spacing", al.spacing, 0f..64f, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(spacing = v)) } }, "${al.spacing.roundToInt()}dp")
                    }

                    item {
                        SectionHeader("Padding (Inside)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NumberInputBox("T", al.padding.top, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(padding = it.autoLayout.padding.copy(top = v.coerceAtLeast(0f)))) } }, Modifier.weight(1f))
                            NumberInputBox("R", al.padding.right, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(padding = it.autoLayout.padding.copy(right = v.coerceAtLeast(0f)))) } }, Modifier.weight(1f))
                            NumberInputBox("B", al.padding.bottom, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(padding = it.autoLayout.padding.copy(bottom = v.coerceAtLeast(0f)))) } }, Modifier.weight(1f))
                            NumberInputBox("L", al.padding.left, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(padding = it.autoLayout.padding.copy(left = v.coerceAtLeast(0f)))) } }, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        SectionHeader("Margin (Outside)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NumberInputBox("T", node.margin.top, { v -> onUpdateNode { it.copy(margin = it.margin.copy(top = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("R", node.margin.right, { v -> onUpdateNode { it.copy(margin = it.margin.copy(right = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("B", node.margin.bottom, { v -> onUpdateNode { it.copy(margin = it.margin.copy(bottom = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("L", node.margin.left, { v -> onUpdateNode { it.copy(margin = it.margin.copy(left = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                        }
                    }

                    item {
                        SectionHeader("Alignment & Distribution")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MainAxisAlign.entries) { ma ->
                                GlassChip(ma.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }, al.mainAxisAlign == ma, {
                                    onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(mainAxisAlign = ma)) }
                                })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CrossAxisAlign.entries) { ca ->
                                GlassChip(ca.name.lowercase().replaceFirstChar { it.uppercase() }, al.crossAxisAlign == ca, {
                                    onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(crossAxisAlign = ca)) }
                                })
                            }
                        }
                    }

                    item {
                        SectionHeader("Resizing Mode")
                        Text("Width", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SizingMode.entries.forEach { sm ->
                                GlassChip(sm.name.lowercase().replaceFirstChar { it.uppercase() }, al.widthSizing == sm, {
                                    onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(widthSizing = sm)) }
                                }, Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Height", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SizingMode.entries.forEach { sm ->
                                GlassChip(sm.name.lowercase().replaceFirstChar { it.uppercase() }, al.heightSizing == sm, {
                                    onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(heightSizing = sm)) }
                                }, Modifier.weight(1f))
                            }
                        }
                        if (al.mode == LayoutMode.HORIZONTAL) {
                            Spacer(Modifier.height(6.dp))
                            TogglePropertyRow("Wrap Items (Multi-row)", al.wrap) { wrap ->
                                onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(wrap = wrap)) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        SectionHeader("Min / Max Bounds (0 = off)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NumberInputBox("MinW", al.minWidth, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(minWidth = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("MaxW", al.maxWidth, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(maxWidth = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("MinH", al.minHeight, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(minHeight = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                            NumberInputBox("MaxH", al.maxHeight, { v -> onUpdateNode { it.copy(autoLayout = it.autoLayout.copy(maxHeight = v.coerceAtLeast(0f))) } }, Modifier.weight(1f))
                        }
                    }

                    item {
                        SectionHeader("Constraints")
                        Text("Horizontal", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HorizontalConstraint.entries) { hc ->
                                GlassChip(hc.name.replace("_", "+"), node.constraints.horizontal == hc, {
                                    onUpdateNode { it.copy(constraints = it.constraints.copy(horizontal = hc)) }
                                })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Vertical", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VerticalConstraint.entries) { vc ->
                                GlassChip(vc.name.replace("_", "+"), node.constraints.vertical == vc, {
                                    onUpdateNode { it.copy(constraints = it.constraints.copy(vertical = vc)) }
                                })
                            }
                        }
                    }
                }

                // ===== PROTOTYPE TAB =====
                3 -> {
                    val inter = node.interaction
                    val frames = page.rootIds.mapNotNull { page.nodes[it] }.filter { it.id != node.id }
                    item {
                        TogglePropertyRow(
                            label = "Enable Interaction",
                            checked = inter != null
                        ) { enabled ->
                            onUpdateNode {
                                it.copy(
                                    interaction = if (enabled) {
                                        PrototypeInteraction(targetFrameId = frames.firstOrNull()?.id)
                                    } else null
                                )
                            }
                        }
                    }
                    if (inter != null) {
                        item {
                            SectionHeader("Action")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(InteractionActionType.entries) { act ->
                                    GlassChip(act.label, inter.action == act, {
                                        onUpdateNode { it.copy(interaction = (it.interaction ?: inter).copy(action = act)) }
                                    })
                                }
                            }
                        }
                        if (inter.action == InteractionActionType.NAVIGATE || inter.action == InteractionActionType.OVERLAY) {
                            item {
                                SectionHeader("Target Screen / Frame")
                                if (frames.isEmpty()) {
                                    Text("Add a second frame to connect screens.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        frames.forEach { fr ->
                                            val sel = inter.targetFrameId == fr.id
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (sel) AccentCyan.copy(alpha = 0.2f) else SurfaceChip.copy(alpha = 0.6f))
                                                    .border(1.dp, if (sel) AccentCyan else HairlineBorder, RoundedCornerShape(10.dp))
                                                    .clickable { onUpdateNode { it.copy(interaction = (it.interaction ?: inter).copy(targetFrameId = fr.id)) } }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = if (fr.isOverlay) "◈ ${fr.name} (Overlay)" else "▣ ${fr.name}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (sel) TextPrimary else TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SectionHeader("Transition Animation")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(TransitionType.entries) { tr ->
                                    GlassChip(tr.label, inter.transition == tr, {
                                        onUpdateNode { it.copy(interaction = (it.interaction ?: inter).copy(transition = tr)) }
                                    })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LabeledSlider(
                                "Duration",
                                inter.durationMs.toFloat(),
                                80f..900f,
                                { v -> onUpdateNode { it.copy(interaction = (it.interaction ?: inter).copy(durationMs = v.roundToInt())) } },
                                "${inter.durationMs}ms"
                            )
                        }
                        item {
                            GlassChip(
                                label = "Remove Interaction",
                                selected = false,
                                onClick = { onUpdateNode { it.copy(interaction = null) } },
                                accent = AccentRose,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun TogglePropertyRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AccentViolet,
                uncheckedTrackColor = SurfaceChip
            )
        )
    }
}
