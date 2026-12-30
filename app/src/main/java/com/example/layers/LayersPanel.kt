package com.example.layers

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.NodeType
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassDivider
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class FlatLayerItem(val node: DesignNode, val depth: Int, val hasChildren: Boolean)

@Composable
fun LayersPanel(
    document: DesignDocument,
    selectedIds: Set<String>,
    onSelectPage: (String) -> Unit,
    onAddPage: () -> Unit,
    onDeletePage: (String) -> Unit,
    onSelectNode: (String, Boolean) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onGroupSelected: () -> Unit,
    onUngroupSelected: () -> Unit,
    onBringForward: (String) -> Unit,
    onSendBackward: (String) -> Unit,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var multiSelectMode by remember { mutableStateOf(false) }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val page = document.activePage

    val flatItems = remember(page, search, expandedMap.toMap()) {
        val out = mutableListOf<FlatLayerItem>()
        fun walk(ids: List<String>, depth: Int) {
            for (i in ids.lastIndex downTo 0) {
                val n = page.nodes[ids[i]] ?: continue
                val matches = search.isBlank() || n.name.contains(search, ignoreCase = true) || n.type.label.contains(search, ignoreCase = true)
                val hasChildren = n.childrenIds.isNotEmpty()
                val expanded = expandedMap[n.id] ?: true
                if (matches) out.add(FlatLayerItem(n, depth, hasChildren))
                if (hasChildren && (expanded || search.isNotBlank())) {
                    walk(n.childrenIds, depth + 1)
                }
            }
        }
        walk(page.rootIds, 0)
        out
    }

    val primaryId = selectedIds.firstOrNull()

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = AccentVioletBright, modifier = Modifier.size(18.dp))
                Text("Layers & Pages", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassChip(
                    label = if (multiSelectMode) "Multi" else "Single",
                    selected = multiSelectMode,
                    onClick = { multiSelectMode = !multiSelectMode }
                )
                if (onClose != null) {
                    GlassIconButton(Icons.Default.Close, "Close layers", onClose)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        SectionHeader(
            title = "Pages (${document.pages.size})",
            trailing = {
                GlassIconButton(Icons.Default.Add, "Add page", onAddPage, testTag = "add_page_btn")
            }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items(document.pages, key = { it.id }) { p ->
                val isSel = p.id == page.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) AccentViolet.copy(alpha = 0.25f) else SurfaceChip.copy(alpha = 0.6f))
                        .border(1.dp, if (isSel) AccentViolet else HairlineBorder, RoundedCornerShape(10.dp))
                        .clickable { onSelectPage(p.id) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(p.name, style = MaterialTheme.typography.labelMedium, color = if (isSel) TextPrimary else TextMuted)
                    if (document.pages.size > 1 && isSel) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Delete page",
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp).clickable { onDeletePage(p.id) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        GlassTextField(value = search, onValueChange = { search = it }, placeholder = "Filter layers...")
        Spacer(Modifier.height(8.dp))

        // Selection Action Bar
        if (selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceChip.copy(alpha = 0.7f))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (primaryId != null) {
                    IconButton(onClick = { onBringForward(primaryId) }) {
                        Icon(Icons.Default.ArrowUpward, "Bring forward", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onSendBackward(primaryId) }) {
                        Icon(Icons.Default.ArrowDownward, "Send backward", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onDuplicateSelected) {
                    Icon(Icons.Default.ContentCopy, "Duplicate", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = if (selectedIds.size > 1) onGroupSelected else onUngroupSelected) {
                    Icon(Icons.Default.FolderZip, if (selectedIds.size > 1) "Group" else "Ungroup", tint = AccentCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDeleteSelected) {
                    Icon(Icons.Default.Delete, "Delete", tint = AccentRose, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        GlassDivider()
        Spacer(Modifier.height(6.dp))

        if (flatItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching layers", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(flatItems, key = { it.node.id }) { item ->
                    val n = item.node
                    val isSelected = selectedIds.contains(n.id)
                    val expanded = expandedMap[n.id] ?: true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) AccentViolet.copy(alpha = 0.24f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) AccentViolet.copy(alpha = 0.6f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectNode(n.id, multiSelectMode) }
                            .padding(start = (8 + item.depth * 14).dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.hasChildren) {
                            IconButton(
                                onClick = { expandedMap[n.id] = !expanded }
                            ) {
                                Icon(
                                    imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = "Toggle expand",
                                    tint = TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Spacer(Modifier.width(12.dp))
                        }

                        Icon(
                            imageVector = nodeIcon(n.type),
                            contentDescription = n.type.label,
                            tint = when {
                                n.type == NodeType.FRAME -> AccentVioletBright
                                n.type == NodeType.COMPONENT_INSTANCE -> AccentCyan
                                isSelected -> TextPrimary
                                else -> TextMuted
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = n.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (n.visible) TextPrimary else TextMuted.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (n.interaction?.targetFrameId != null) {
                                Text("→ Linked", style = MaterialTheme.typography.labelSmall, color = AccentCyan)
                            }
                        }
                        IconButton(onClick = { onToggleLocked(n.id) }) {
                            Icon(
                                imageVector = if (n.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Toggle lock",
                                tint = if (n.locked) AccentVioletBright else TextMuted.copy(alpha = 0.55f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(onClick = { onToggleVisible(n.id) }) {
                            Icon(
                                imageVector = if (n.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle visibility",
                                tint = if (n.visible) TextMuted else AccentRose.copy(alpha = 0.8f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun nodeIcon(type: NodeType): ImageVector = when (type) {
    NodeType.FRAME -> Icons.Default.CropSquare
    NodeType.GROUP -> Icons.Default.FolderZip
    NodeType.TEXT -> Icons.Default.TextFields
    NodeType.BUTTON -> Icons.Default.SmartButton
    NodeType.IMAGE -> Icons.Default.Image
    NodeType.CHECKBOX -> Icons.Default.CheckBox
    NodeType.RADIO -> Icons.Default.RadioButtonChecked
    NodeType.SLIDER, NodeType.SWITCH -> Icons.Default.Tune
    NodeType.COMPONENT_INSTANCE -> Icons.Default.Widgets
    else -> Icons.Default.Layers
}
