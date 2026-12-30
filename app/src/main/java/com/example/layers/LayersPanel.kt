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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.parseHexColor

private data class FlatLayerItem(val node: DesignNode, val depth: Int, val hasChildren: Boolean)

private enum class LayerFilter(val label: String) {
    ALL("All"),
    FRAMES("Frames"),
    TEXT("Text"),
    SHAPES("Shapes"),
    UI("UI"),
    HIDDEN("Hidden"),
    LOCKED("Locked")
}

private val layerTagPalette = listOf("", "#8B5CF6", "#38BDF8", "#10B981", "#F59E0B", "#F43F5E")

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
    onBringToFront: (String) -> Unit = {},
    onSendToBack: (String) -> Unit = {},
    onRenameNode: (String, String) -> Unit = { _, _ -> },
    onSelectAll: () -> Unit = {},
    onShowAll: () -> Unit = {},
    onUnlockAll: () -> Unit = {},
    onSetColorTag: (String, String) -> Unit = { _, _ -> },
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LayerFilter.ALL) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DesignNode?>(null) }
    var renameBuffer by remember { mutableStateOf("") }
    var openRowMenuId by remember { mutableStateOf<String?>(null) }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }
    val page = document.activePage

    val flatItems = remember(page, search, filter, expandedMap.toMap()) {
        val out = mutableListOf<FlatLayerItem>()
        fun matchesFilter(n: DesignNode): Boolean = when (filter) {
            LayerFilter.ALL -> true
            LayerFilter.FRAMES -> n.type in listOf(NodeType.FRAME, NodeType.GROUP, NodeType.CARD, NodeType.COMPONENT_INSTANCE)
            LayerFilter.TEXT -> n.type == NodeType.TEXT
            LayerFilter.SHAPES -> n.type in listOf(NodeType.RECTANGLE, NodeType.CIRCLE, NodeType.LINE, NodeType.SVG, NodeType.ICON)
            LayerFilter.UI -> n.type in listOf(NodeType.BUTTON, NodeType.INPUT, NodeType.NAV_BAR, NodeType.BOTTOM_NAV, NodeType.TABS, NodeType.LIST, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SWITCH, NodeType.SLIDER, NodeType.IMAGE)
            LayerFilter.HIDDEN -> !n.visible
            LayerFilter.LOCKED -> n.locked
        }
        val filtering = search.isNotBlank() || filter != LayerFilter.ALL
        fun walk(ids: List<String>, depth: Int) {
            for (i in ids.lastIndex downTo 0) {
                val n = page.nodes[ids[i]] ?: continue
                val matchesSearch = search.isBlank() || n.name.contains(search, ignoreCase = true) || n.type.label.contains(search, ignoreCase = true)
                val matches = matchesSearch && matchesFilter(n)
                val hasChildren = n.childrenIds.isNotEmpty()
                val expanded = expandedMap[n.id] ?: true
                if (matches) out.add(FlatLayerItem(n, if (filtering) 0 else depth, hasChildren))
                if (hasChildren && (expanded || filtering)) {
                    walk(n.childrenIds, depth + 1)
                }
            }
        }
        walk(page.rootIds, 0)
        out
    }

    val primaryId = selectedIds.firstOrNull()
    val hiddenCount = remember(page) { page.nodes.values.count { !it.visible } }
    val lockedCount = remember(page) { page.nodes.values.count { it.locked } }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = palette.primaryBright, modifier = Modifier.size(18.dp))
                Text("Layers", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                StatusPill("${page.nodes.size}", palette.secondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassChip(
                    label = if (multiSelectMode) "Multi" else "Single",
                    selected = multiSelectMode,
                    accent = palette.primary,
                    onClick = { multiSelectMode = !multiSelectMode }
                )
                if (onClose != null) {
                    GlassIconButton(Icons.Default.Close, "Close layers", onClose, tint = palette.textMuted)
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        SectionHeader(
            title = "Pages (${document.pages.size})",
            trailing = {
                GlassIconButton(Icons.Default.Add, "Add page", onAddPage, tint = palette.primaryBright, testTag = "add_page_btn")
            }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items(document.pages, key = { it.id }) { p ->
                val isSel = p.id == page.id
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) palette.primary.copy(alpha = 0.24f) else palette.chip.copy(alpha = 0.6f))
                        .border(1.dp, if (isSel) palette.primary else palette.border, RoundedCornerShape(10.dp))
                        .clickable { onSelectPage(p.id) }
                        .padding(start = 12.dp, end = if (document.pages.size > 1 && isSel) 2.dp else 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(p.name, style = MaterialTheme.typography.labelMedium, color = if (isSel) palette.textPrimary else palette.textMuted)
                    if (document.pages.size > 1 && isSel) {
                        GlassIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Delete page ${p.name}",
                            onClick = { onDeletePage(p.id) },
                            tint = AccentRose
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        GlassTextField(value = search, onValueChange = { search = it }, placeholder = "Search layers by name or type...")
        Spacer(Modifier.height(6.dp))

        // Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            items(LayerFilter.entries) { f ->
                val extra = when (f) {
                    LayerFilter.HIDDEN -> if (hiddenCount > 0) " ($hiddenCount)" else ""
                    LayerFilter.LOCKED -> if (lockedCount > 0) " ($lockedCount)" else ""
                    else -> ""
                }
                GlassChip("${f.label}$extra", filter == f, { filter = f }, accent = palette.primary)
            }
        }
        Spacer(Modifier.height(6.dp))

        // Quick Batch Controls
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            item {
                GlassChip("Select All", false, onSelectAll, leadingIcon = Icons.Default.SelectAll, accent = palette.primary)
            }
            if (hiddenCount > 0) {
                item {
                    GlassChip("Show All", false, onShowAll, accent = AccentEmerald)
                }
            }
            if (lockedCount > 0) {
                item {
                    GlassChip("Unlock All", false, onUnlockAll, accent = palette.secondary)
                }
            }
            item {
                GlassChip("Expand All", false, {
                    page.nodes.values.filter { it.childrenIds.isNotEmpty() }.forEach { expandedMap[it.id] = true }
                }, accent = palette.primary)
            }
            item {
                GlassChip("Collapse", false, {
                    page.nodes.values.filter { it.childrenIds.isNotEmpty() }.forEach { expandedMap[it.id] = false }
                }, accent = palette.primary)
            }
        }
        Spacer(Modifier.height(6.dp))

        // Selection Action Bar (z-order, duplicate, group, delete)
        if (selectedIds.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.chip.copy(alpha = 0.72f))
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (primaryId != null) {
                    item {
                        IconButton(onClick = { onBringToFront(primaryId) }) {
                            Icon(Icons.Default.VerticalAlignTop, "Bring to front", tint = palette.secondary, modifier = Modifier.size(16.dp))
                        }
                    }
                    item {
                        IconButton(onClick = { onBringForward(primaryId) }) {
                            Icon(Icons.Default.ArrowUpward, "Bring forward", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                    item {
                        IconButton(onClick = { onSendBackward(primaryId) }) {
                            Icon(Icons.Default.ArrowDownward, "Send backward", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                    item {
                        IconButton(onClick = { onSendToBack(primaryId) }) {
                            Icon(Icons.Default.VerticalAlignBottom, "Send to back", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                item {
                    IconButton(onClick = onDuplicateSelected) {
                        Icon(Icons.Default.ContentCopy, "Duplicate", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
                item {
                    IconButton(onClick = if (selectedIds.size > 1) onGroupSelected else onUngroupSelected) {
                        Icon(Icons.Default.FolderZip, if (selectedIds.size > 1) "Group" else "Ungroup", tint = palette.primaryBright, modifier = Modifier.size(16.dp))
                    }
                }
                item {
                    IconButton(onClick = onDeleteSelected) {
                        Icon(Icons.Default.Delete, "Delete", tint = AccentRose, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        GlassDivider()
        Spacer(Modifier.height(4.dp))

        if (flatItems.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No matching layers", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                if (search.isNotBlank() || filter != LayerFilter.ALL) {
                    Spacer(Modifier.height(8.dp))
                    GlassChip("Clear Filters", false, {
                        search = ""
                        filter = LayerFilter.ALL
                    }, accent = palette.secondary)
                }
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
                    val tagColor = if (n.colorTagHex.isNotBlank()) parseHexColor(n.colorTagHex, Color.Transparent) else Color.Transparent

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) palette.primary.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.dp else 0.dp,
                                color = if (isSelected) palette.primary.copy(alpha = 0.65f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectNode(n.id, multiSelectMode) }
                            .padding(start = (6 + (item.depth.coerceAtMost(4)) * 12).dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (n.colorTagHex.isNotBlank()) {
                            Box(modifier = Modifier.size(4.dp, 24.dp).clip(RoundedCornerShape(2.dp)).background(tagColor))
                            Spacer(Modifier.width(4.dp))
                        }

                        if (item.hasChildren) {
                            IconButton(onClick = { expandedMap[n.id] = !expanded }) {
                                Icon(
                                    imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = if (expanded) "Collapse" else "Expand",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }

                        Icon(
                            imageVector = nodeIcon(n.type),
                            contentDescription = n.type.label,
                            tint = when {
                                n.type == NodeType.FRAME -> palette.primaryBright
                                n.type == NodeType.COMPONENT_INSTANCE -> palette.secondary
                                isSelected -> palette.textPrimary
                                else -> palette.textMuted
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = n.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (n.visible) palette.textPrimary else palette.textMuted.copy(alpha = 0.5f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (n.locked) {
                                    Icon(Icons.Default.Lock, "Locked", tint = palette.primaryBright, modifier = Modifier.size(11.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${n.type.label}${if (n.childrenIds.isNotEmpty()) " (${n.childrenIds.size})" else ""}${if (n.opacity < 0.99f) " · ${(n.opacity * 100).toInt()}%" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (n.interaction?.targetFrameId != null) {
                                    Text("→ Linked", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                }
                            }
                        }

                        // Compact 2-control cluster so layer names always stay spacious & readable on mobile
                        IconButton(onClick = { onToggleVisible(n.id) }) {
                            Icon(
                                imageVector = if (n.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (n.visible) "Hide layer" else "Show layer",
                                tint = if (n.visible) palette.textMuted else AccentRose.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box {
                            IconButton(onClick = { openRowMenuId = n.id }) {
                                Icon(Icons.Default.MoreVert, "Layer options", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(
                                expanded = openRowMenuId == n.id,
                                onDismissRequest = { openRowMenuId = null },
                                containerColor = palette.panel
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename & Color Tag", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.Edit, null, tint = palette.primaryBright) },
                                    onClick = {
                                        openRowMenuId = null
                                        renameTarget = n
                                        renameBuffer = n.name
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (n.locked) "Unlock Layer" else "Lock Layer", color = palette.textPrimary) },
                                    leadingIcon = { Icon(if (n.locked) Icons.Default.LockOpen else Icons.Default.Lock, null, tint = palette.secondary) },
                                    onClick = { openRowMenuId = null; onToggleLocked(n.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bring to Front", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.VerticalAlignTop, null, tint = palette.textSecondary) },
                                    onClick = { openRowMenuId = null; onSelectNode(n.id, false); onBringToFront(n.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Send to Back", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, null, tint = palette.textSecondary) },
                                    onClick = { openRowMenuId = null; onSelectNode(n.id, false); onSendToBack(n.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = palette.textSecondary) },
                                    onClick = { openRowMenuId = null; onSelectNode(n.id, false); onDuplicateSelected() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Layer", color = AccentRose) },
                                    leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentRose) },
                                    onClick = { openRowMenuId = null; onSelectNode(n.id, false); onDeleteSelected() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = palette.panel,
            title = { Text("Rename & Tag Layer", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(renameBuffer, { renameBuffer = it }, "Layer name")
                    SectionHeader("Color Tag")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        layerTagPalette.forEach { hex ->
                            val isSel = target.colorTagHex == hex
                            val c = if (hex.isBlank()) palette.chip else parseHexColor(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (isSel) 2.dp else 1.dp, if (isSel) palette.textPrimary else palette.border, CircleShape)
                                    .clickable {
                                        onSetColorTag(target.id, hex)
                                        renameTarget = target.copy(colorTagHex = hex)
                                    }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameBuffer.isNotBlank()) onRenameNode(target.id, renameBuffer.trim())
                    renameTarget = null
                }) { Text("Save", color = palette.primaryBright) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = palette.textMuted) }
            }
        )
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
