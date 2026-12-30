package com.example.components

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.model.ColorToken
import com.example.core.model.ComponentDef
import com.example.core.model.DesignDocument
import com.example.core.model.FramePreset
import com.example.core.model.FramePresets
import com.example.core.model.NodeType
import com.example.core.model.SpacingToken
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun ComponentsPanel(
    document: DesignDocument,
    onInsertNodeType: (NodeType) -> Unit,
    onInsertFramePreset: (FramePreset) -> Unit,
    onInsertComponentInstance: (ComponentDef, String) -> Unit,
    onCreateComponentFromSelected: () -> Unit,
    onAddColorToken: (String, String) -> Unit,
    onAddSpacingToken: (String, Float) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    var newTokenName by remember { mutableStateOf("") }
    var newTokenHex by remember { mutableStateOf("#A78BFA") }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Widgets, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                Text("Insert & System", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            if (onClose != null) GlassIconButton(Icons.Default.Close, "Close components", onClose)
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("UI Kit", "Frames", "Library", "Tokens").forEachIndexed { idx, lbl ->
                GlassChip(lbl, tab == idx, { tab = idx }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
        GlassDivider()

        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Spacer(Modifier.height(2.dp)) }

            when (tab) {
                0 -> {
                    val groups = listOf(
                        "Basic Primitives" to listOf(NodeType.TEXT, NodeType.RECTANGLE, NodeType.CIRCLE, NodeType.LINE, NodeType.IMAGE, NodeType.ICON, NodeType.SVG),
                        "Containers" to listOf(NodeType.CARD, NodeType.GROUP, NodeType.LIST),
                        "Actions & Navigation" to listOf(NodeType.BUTTON, NodeType.NAV_BAR, NodeType.BOTTOM_NAV, NodeType.TABS),
                        "Form Controls" to listOf(NodeType.INPUT, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SWITCH, NodeType.SLIDER)
                    )
                    items(groups) { (title, types) ->
                        SectionHeader(title)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            types.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { nt ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(SurfaceChip.copy(alpha = 0.72f))
                                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                                .clickable { onInsertNodeType(nt) }
                                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(nt.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                                Icon(Icons.Default.Add, contentDescription = null, tint = AccentVioletBright, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item { SectionHeader("Device & Custom Frames") }
                    items(FramePresets.all) { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceChip.copy(alpha = 0.65f))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                                .clickable { onInsertFramePreset(preset) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${preset.category} · ${preset.width.roundToInt()} × ${preset.height.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Icon(Icons.Default.Add, contentDescription = "Add frame", tint = AccentCyan)
                        }
                    }
                }

                2 -> {
                    item {
                        GlassChip(
                            label = "+ Create Component from Selection",
                            selected = true,
                            onClick = onCreateComponentFromSelected,
                            accent = AccentCyan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (document.components.isEmpty()) {
                        item {
                            Text(
                                "Select any layer on canvas and tap above to turn it into a reusable component with variants.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    } else {
                        items(document.components, key = { it.id }) { cmp ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceChip.copy(alpha = 0.65f))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(cmp.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("${cmp.category} · ${cmp.variants.size} variants", style = MaterialTheme.typography.labelSmall, color = AccentVioletBright)
                                    }
                                    GlassChip("Insert", false, { onInsertComponentInstance(cmp, cmp.variants.firstOrNull()?.name ?: "Default") })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    cmp.variants.forEach { v ->
                                        GlassChip(v.name, false, { onInsertComponentInstance(cmp, v.name) })
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item { SectionHeader("Color Tokens") }
                    items(document.designSystem.colorTokens, key = { it.id }) { tok: ColorToken ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceChip.copy(alpha = 0.5f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(parseHexColor(tok.hex)).border(1.dp, HairlineBorder, CircleShape))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tok.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(tok.hex, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            GlassTextField(newTokenName, { newTokenName = it }, "Token name", Modifier.weight(1f))
                            GlassTextField(newTokenHex, { newTokenHex = it }, "#HEX", Modifier.weight(0.6f), monospace = true)
                            GlassIconButton(Icons.Default.Add, "Add color token", {
                                if (newTokenName.isNotBlank()) {
                                    onAddColorToken(newTokenName.trim(), newTokenHex.trim())
                                    newTokenName = ""
                                }
                            }, selected = true)
                        }
                    }
                    item { SectionHeader("Typography Styles") }
                    items(document.designSystem.typographyTokens, key = { it.id }) { tok ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceChip.copy(alpha = 0.5f)).padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tok.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("${tok.fontFamily} · ${tok.fontSize.roundToInt()}sp", style = MaterialTheme.typography.labelSmall, color = AccentVioletBright)
                        }
                    }
                    item { SectionHeader("Spacing Tokens") }
                    items(document.designSystem.spacingTokens, key = { it.id }) { sp: SpacingToken ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceChip.copy(alpha = 0.5f)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sp.name, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.height(6.dp).size(sp.value.coerceIn(6f, 64f).dp, 6.dp).clip(CircleShape).background(AccentViolet))
                                Text("${sp.value.roundToInt()}dp", style = MaterialTheme.typography.labelSmall, color = AccentVioletBright)
                            }
                        }
                    }
                    item {
                        GlassChip("+ Add 48dp Spacing Token", false, { onAddSpacingToken("3XL", 48f) }, Modifier.fillMaxWidth())
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
