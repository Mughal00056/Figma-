package com.example.layers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.BlendModeType
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.FillType
import com.example.core.model.NodeType
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.IconRegistry
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.StudioFileManager
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    canvasBgHex: String = "#101018",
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
    onClearSelection: () -> Unit = {},
    onShowAll: () -> Unit = {},
    onUnlockAll: () -> Unit = {},
    onSetColorTag: (String, String) -> Unit = { _, _ -> },
    onSetOpacity: (Float) -> Unit = {},
    onSetBlendMode: (BlendModeType) -> Unit = {},
    onToggleClipping: () -> Unit = {},
    onFlipX: () -> Unit = {},
    onFlipY: () -> Unit = {},
    onInvertColors: () -> Unit = {},
    onCenterSelected: () -> Unit = {},
    onClearFill: () -> Unit = {},
    onSetCanvasBg: (String) -> Unit = {},
    onAddNodeType: (NodeType) -> Unit = {},
    onInsertPhoto: (filePath: String, name: String) -> Unit = { _, _ -> },
    onOpenEffects: () -> Unit = {},
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LayerFilter.ALL) }
    var showSearchBar by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showBlendMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DesignNode?>(null) }
    var renameBuffer by remember { mutableStateOf("") }
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

    val page = document.activePage
    val primaryId = selectedIds.firstOrNull()
    val primaryNode = primaryId?.let { page.nodes[it] }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = StudioFileManager.importImageFromUri(context, uri)
                if (res != null) {
                    onInsertPhoto(res.filePath, res.name)
                }
            }
        }
    }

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

    val hiddenCount = remember(page) { page.nodes.values.count { !it.visible } }
    val lockedCount = remember(page) { page.nodes.values.count { it.locked } }
    val activeOpacity = primaryNode?.opacity ?: 1f
    val activeBlend = primaryNode?.blendMode ?: BlendModeType.NORMAL
    val activeClip = primaryNode?.let {
        if (it.type.isContainer || it.childrenIds.isNotEmpty()) it.clipContent else it.parentId?.let { pid -> page.nodes[pid]?.clipContent } ?: false
    } ?: false
    val activeLocked = primaryNode?.locked ?: false

    val surfaceBand = if (palette.isDark) Color(0xFF0E0F15) else Color(0xFF1E2028)
    val stackSurface = if (palette.isDark) Color(0xFF171822) else Color(0xFFEAECEF)
    val stackCardBg = if (palette.isDark) Color(0xFF232533) else Color(0xFFFFFFFF)
    val stackSelectedBg = if (palette.isDark) palette.primary.copy(alpha = 0.28f) else Color(0xFFCBD9F0)
    val stackTextPrimary = if (palette.isDark) palette.textPrimary else Color(0xFF0F172A)
    val stackTextMuted = if (palette.isDark) palette.textMuted else Color(0xFF475569)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // ===== TOP HEADER: "Layer" + count + pages + close =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Layer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                StatusPill("${page.nodes.size}", palette.secondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassChip(
                    label = if (multiSelectMode) "Multi" else "Single",
                    selected = multiSelectMode,
                    accent = palette.primary,
                    onClick = { multiSelectMode = !multiSelectMode }
                )
                GlassIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = "Search and filter layers",
                    onClick = { showSearchBar = !showSearchBar },
                    selected = showSearchBar,
                    tint = palette.textSecondary
                )
                if (onClose != null) {
                    GlassIconButton(Icons.Default.Close, "Close layers", onClose, tint = palette.textMuted)
                }
            }
        }

        // Optional collapsible Page & Search Strip
        if (showSearchBar || document.pages.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    items(document.pages, key = { it.id }) { p ->
                        val isSel = p.id == page.id
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) palette.primary.copy(alpha = 0.24f) else palette.chip.copy(alpha = 0.6f))
                                .border(1.dp, if (isSel) palette.primary else palette.border, RoundedCornerShape(8.dp))
                                .clickable { onSelectPage(p.id) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(p.name, style = MaterialTheme.typography.labelSmall, color = if (isSel) palette.textPrimary else palette.textMuted)
                            if (document.pages.size > 1 && isSel) {
                                Icon(
                                    Icons.Default.Close,
                                    "Delete page",
                                    tint = AccentRose,
                                    modifier = Modifier.size(14.dp).clickable { onDeletePage(p.id) }
                                )
                            }
                        }
                    }
                    item {
                        GlassChip("+ Page", false, onAddPage, accent = palette.secondary, testTag = "add_page_btn")
                    }
                }
                if (showSearchBar) {
                    GlassTextField(search, { search = it }, "Search layers by name or type...")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(LayerFilter.entries) { f ->
                            val extra = when (f) {
                                LayerFilter.HIDDEN -> if (hiddenCount > 0) " ($hiddenCount)" else ""
                                LayerFilter.LOCKED -> if (lockedCount > 0) " ($lockedCount)" else ""
                                else -> ""
                            }
                            GlassChip("${f.label}$extra", filter == f, { filter = f }, accent = palette.primary)
                        }
                    }
                }
            }
        }

        // ===== MAIN 3-COLUMN ibisPaint-STYLE BODY =====
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // --- LEFT UTILITY COLUMN (Mini Canvas Preview + 2x2 + Photo) ---
            Column(
                modifier = Modifier
                    .width(78.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(surfaceBand),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Mini Live Artboard Preview Thumbnail
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (palette.isDark) Color(0xFF282A36) else Color(0xFF5F5F63)),
                    contentAlignment = Alignment.Center
                ) {
                    MiniArtboardPreview(page = document.activePage, modifier = Modifier.fillMaxSize().padding(6.dp))
                }

                // 2x2 Quick Tool Buttons + Camera Photo Import
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Box {
                            CompactRailButton(Icons.Default.Add, "Add layer", Color.White) { showAddMenu = true }
                            DropdownMenu(
                                expanded = showAddMenu,
                                onDismissRequest = { showAddMenu = false },
                                containerColor = palette.panel
                            ) {
                                listOf(
                                    NodeType.RECTANGLE to "Rectangle Layer",
                                    NodeType.CARD to "Card / Container",
                                    NodeType.TEXT to "Text Layer",
                                    NodeType.BUTTON to "Button Layer",
                                    NodeType.CIRCLE to "Circle Shape",
                                    NodeType.LINE to "Line / Divider",
                                    NodeType.FRAME to "New Frame"
                                ).forEach { (type, lbl) ->
                                    DropdownMenuItem(
                                        text = { Text(lbl, color = palette.textPrimary) },
                                        onClick = {
                                            showAddMenu = false
                                            onAddNodeType(type)
                                        }
                                    )
                                }
                            }
                        }
                        CompactRailButton(Icons.Default.SwapHoriz, "Flip horizontal", Color.White, onClick = onFlipX)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CompactRailButton(Icons.Default.ContentCopy, "Duplicate layer", Color.White, onClick = onDuplicateSelected)
                        CompactRailButton(Icons.Default.SwapVert, "Flip vertical", Color.White, onClick = onFlipY)
                    }
                    CompactRailButton(
                        icon = Icons.Default.CameraAlt,
                        contentDescription = "Import photo layer",
                        tint = Color.White
                    ) {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }

            // --- CENTER COLUMN: Selection Layer + Stacked Layer Cards + 4 Backdrop Squares ---
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(stackSurface)
                    .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            ) {
                // Selection Layer (top pinned row like ibisPaint X)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (selectedIds.size > 1) AccentRose.copy(alpha = 0.22f) else stackCardBg.copy(alpha = 0.92f))
                        .clickable {
                            if (selectedIds.size == page.nodes.size && page.nodes.isNotEmpty()) onClearSelection()
                            else onSelectAll()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pink/Red checkerboard thumbnail
                    CheckerboardBox(
                        lightColor = Color(0xFFFFFFFF),
                        darkColor = Color(0xFFF3B3B8),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFFE17A85).copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Selection Layer",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = stackTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.CropFree, null, tint = stackTextMuted, modifier = Modifier.size(13.dp))
                            Text(
                                when (selectedIds.size) {
                                    0 -> "No Selection"
                                    page.nodes.size -> "All Selected (${selectedIds.size})"
                                    else -> "${selectedIds.size} Selected"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedIds.isNotEmpty()) palette.secondary else stackTextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))

                // Stacked Layer Cards
                if (flatItems.isEmpty()) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No layers", style = MaterialTheme.typography.bodySmall, color = stackTextMuted)
                        if (search.isNotBlank() || filter != LayerFilter.ALL) {
                            TextButton(onClick = { search = ""; filter = LayerFilter.ALL }) {
                                Text("Clear filter", color = palette.secondary)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        items(flatItems, key = { it.node.id }) { item ->
                            val n = item.node
                            val isSel = selectedIds.contains(n.id)
                            val expanded = expandedMap[n.id] ?: true
                            val tagColor = if (n.colorTagHex.isNotBlank()) parseHexColor(n.colorTagHex, Color.Transparent) else Color.Transparent

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSel) stackSelectedBg else stackCardBg)
                                    .clickable { onSelectNode(n.id, multiSelectMode) }
                                    .padding(
                                        start = (6 + (item.depth.coerceAtMost(3)) * 10).dp,
                                        end = 4.dp,
                                        top = 5.dp,
                                        bottom = 5.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // Color Tag Strip
                                if (n.colorTagHex.isNotBlank()) {
                                    Box(modifier = Modifier.size(3.dp, 38.dp).clip(RoundedCornerShape(2.dp)).background(tagColor))
                                }

                                // Live Layer Thumbnail over Checkerboard
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(
                                            width = if (isSel) 2.dp else 1.dp,
                                            color = if (isSel) AccentCyan else palette.border,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                ) {
                                    CheckerboardBox(
                                        lightColor = Color(0xFFF8FAFC),
                                        darkColor = Color(0xFFD5DAE3),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    LayerThumbnailContent(node = n, modifier = Modifier.fillMaxSize().padding(3.dp))
                                }

                                // Layer Metadata Block (Name, Eye, Opacity %, Blend Mode)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (item.hasChildren) {
                                            Icon(
                                                imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                contentDescription = "Expand",
                                                tint = stackTextMuted,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { expandedMap[n.id] = !expanded }
                                            )
                                        }
                                        Text(
                                            text = n.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (n.visible) stackTextPrimary else stackTextMuted.copy(alpha = 0.5f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (n.locked) {
                                            Icon(Icons.Default.Lock, "Locked", tint = palette.primaryBright, modifier = Modifier.size(11.dp))
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        // Eye visibility button
                                        Icon(
                                            imageVector = if (n.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (n.visible) "Hide layer" else "Show layer",
                                            tint = if (n.visible) stackTextMuted else AccentRose,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { onToggleVisible(n.id) }
                                        )
                                        Text(
                                            "${(n.opacity * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = stackTextPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            n.blendMode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = stackTextMuted,
                                            maxLines = 1
                                        )
                                        if (n.childrenIds.isNotEmpty()) {
                                            Text(
                                                "${n.childrenIds.size} items",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.secondary
                                            )
                                        } else if (n.clipContent && n.type.isContainer) {
                                            Text("Clip", style = MaterialTheme.typography.labelSmall, color = AccentEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom 4-Square Canvas Backdrop Switcher (White / Light Checker / Dark Checker / Dark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(stackCardBg.copy(alpha = 0.9f))
                        .border(width = 1.dp, color = palette.border)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Canvas",
                        style = MaterialTheme.typography.labelSmall,
                        color = stackTextMuted,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    BackdropSquare(
                        selected = canvasBgHex.equals("#FFFFFF", true),
                        onClick = { onSetCanvasBg("#FFFFFF") }
                    ) {
                        Box(Modifier.fillMaxSize().background(Color.White))
                    }
                    Spacer(Modifier.width(5.dp))
                    BackdropSquare(
                        selected = canvasBgHex == "CHECKER_LIGHT",
                        onClick = { onSetCanvasBg("CHECKER_LIGHT") }
                    ) {
                        CheckerboardBox(Color.White, Color(0xFFD1D5DB), Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(5.dp))
                    BackdropSquare(
                        selected = canvasBgHex == "CHECKER_DARK",
                        onClick = { onSetCanvasBg("CHECKER_DARK") }
                    ) {
                        CheckerboardBox(Color(0xFF4B5563), Color(0xFF1F2937), Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(5.dp))
                    BackdropSquare(
                        selected = canvasBgHex.equals("#101018", true) || canvasBgHex.equals("#0A0A0F", true),
                        onClick = { onSetCanvasBg("#101018") }
                    ) {
                        Canvas(Modifier.fillMaxSize().background(Color(0xFF101018))) {
                            drawLine(Color.White.copy(alpha = 0.7f), Offset(0f, size.height), Offset(size.width, 0f), 2f)
                        }
                    }
                }
            }

            // --- RIGHT VERTICAL ACTION RAIL ---
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CompactRailButton(Icons.Default.GridOn, "Clear fill (transparent)", Color.White, onClick = onClearFill)
                CompactRailButton(Icons.Default.Contrast, "Invert colors", Color.White, onClick = onInvertColors)
                CompactRailButton(Icons.Default.OpenWith, "Center layer", Color.White, onClick = onCenterSelected)
                CompactRailButton(Icons.Default.SwapHoriz, "Flip horizontal", Color.White, onClick = onFlipX)
                CompactRailButton(Icons.Default.SwapVert, "Flip vertical", Color.White, onClick = onFlipY)
                CompactRailButton(
                    icon = Icons.Default.VerticalAlignBottom,
                    contentDescription = "Send backward",
                    tint = Color.White,
                    onClick = { if (primaryId != null) onSendBackward(primaryId) }
                )
                CompactRailButton(Icons.Default.Delete, "Delete layer", AccentRose, onClick = onDeleteSelected)
                // FX Quick Button
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenEffects() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "FX",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AccentCyan
                    )
                }
                Box {
                    CompactRailButton(Icons.Default.MoreVert, "More layer options", Color.White) {
                        showMoreMenu = true
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = palette.panel
                    ) {
                        if (primaryNode != null) {
                            DropdownMenuItem(
                                text = { Text("Rename & Color Tag", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.Edit, null, tint = palette.primaryBright) },
                                onClick = {
                                    showMoreMenu = false
                                    renameTarget = primaryNode
                                    renameBuffer = primaryNode.name
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bring to Front", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.VerticalAlignTop, null, tint = palette.secondary) },
                                onClick = { showMoreMenu = false; onBringToFront(primaryNode.id) }
                            )
                            DropdownMenuItem(
                                text = { Text("Bring Forward", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.ArrowUpward, null, tint = palette.textSecondary) },
                                onClick = { showMoreMenu = false; onBringForward(primaryNode.id) }
                            )
                            DropdownMenuItem(
                                text = { Text("Send Backward", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.ArrowDownward, null, tint = palette.textSecondary) },
                                onClick = { showMoreMenu = false; onSendBackward(primaryNode.id) }
                            )
                            DropdownMenuItem(
                                text = { Text("Send to Back", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, null, tint = palette.textMuted) },
                                onClick = { showMoreMenu = false; onSendToBack(primaryNode.id) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (selectedIds.size > 1) "Group Selected" else "Ungroup", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.FolderZip, null, tint = palette.primaryBright) },
                            onClick = {
                                showMoreMenu = false
                                if (selectedIds.size > 1) onGroupSelected() else onUngroupSelected()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Select All", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.SelectAll, null, tint = palette.textSecondary) },
                            onClick = { showMoreMenu = false; onSelectAll() }
                        )
                        if (hiddenCount > 0) {
                            DropdownMenuItem(
                                text = { Text("Show All Hidden ($hiddenCount)", color = AccentEmerald) },
                                leadingIcon = { Icon(Icons.Default.Visibility, null, tint = AccentEmerald) },
                                onClick = { showMoreMenu = false; onShowAll() }
                            )
                        }
                        if (lockedCount > 0) {
                            DropdownMenuItem(
                                text = { Text("Unlock All ($lockedCount)", color = palette.secondary) },
                                leadingIcon = { Icon(Icons.Default.LockOpen, null, tint = palette.secondary) },
                                onClick = { showMoreMenu = false; onUnlockAll() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Add New Page", color = palette.textPrimary) },
                            leadingIcon = { Icon(Icons.Default.Add, null, tint = palette.secondary) },
                            onClick = { showMoreMenu = false; onAddPage() }
                        )
                    }
                }
            }
        }

        // ===== BOTTOM CONTROLS ROW 1: Clipping | Lock α | Blend Mode Dropdown =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Clipping button
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .weight(0.75f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (activeClip) palette.primary.copy(alpha = 0.35f) else Color.Transparent)
                    .border(if (activeClip) 1.dp else 0.dp, if (activeClip) palette.primaryBright else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable(enabled = primaryNode != null) { onToggleClipping() }
                    .testTag("layer_clip_btn"),
                contentAlignment = Alignment.Center
            ) {
                val clipTint = if (activeClip) AccentCyan else Color.White.copy(alpha = 0.9f)
                Canvas(modifier = Modifier.size(20.dp)) {
                    val w = size.width
                    val h = size.height
                    val shaft = Path().apply {
                        moveTo(w * 0.68f, h * 0.16f)
                        lineTo(w * 0.68f, h * 0.42f)
                        quadraticTo(w * 0.68f, h * 0.52f, w * 0.56f, h * 0.52f)
                        lineTo(w * 0.44f, h * 0.52f)
                        quadraticTo(w * 0.34f, h * 0.52f, w * 0.34f, h * 0.62f)
                        lineTo(w * 0.34f, h * 0.68f)
                    }
                    drawPath(
                        path = shaft,
                        color = clipTint,
                        style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    val head = Path().apply {
                        moveTo(w * 0.16f, h * 0.62f)
                        lineTo(w * 0.52f, h * 0.62f)
                        lineTo(w * 0.34f, h * 0.88f)
                        close()
                    }
                    drawPath(path = head, color = clipTint)
                }
            }

            // Lock Alpha / Layer button
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .weight(0.75f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (activeLocked) palette.primary.copy(alpha = 0.35f) else Color.Transparent)
                    .border(if (activeLocked) 1.dp else 0.dp, if (activeLocked) palette.primaryBright else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable(enabled = primaryId != null) { if (primaryId != null) onToggleLocked(primaryId) }
                    .testTag("layer_lock_alpha_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        if (activeLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Lock layer",
                        tint = if (activeLocked) AccentCyan else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text("α", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (activeLocked) AccentCyan else Color.White)
                }
            }

            // Blend Mode Selector Dropdown ("Normal ▲")
            Box(modifier = Modifier.weight(1.6f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .clickable(enabled = primaryNode != null) { showBlendMenu = true }
                        .padding(horizontal = 12.dp)
                        .testTag("layer_blend_dropdown"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        activeBlend.label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        if (showBlendMenu) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = "Choose blend mode",
                        tint = Color(0xFF334155),
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = showBlendMenu,
                    onDismissRequest = { showBlendMenu = false },
                    containerColor = palette.panel
                ) {
                    BlendModeType.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    mode.label,
                                    color = if (mode == activeBlend) palette.secondary else palette.textPrimary,
                                    fontWeight = if (mode == activeBlend) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                showBlendMenu = false
                                onSetBlendMode(mode)
                            }
                        )
                    }
                }
            }
        }

        // ===== BOTTOM CONTROLS ROW 2: "100%" | - | Checkerboard Opacity Slider | + =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (palette.isDark) Color(0xFF232533) else Color(0xFF474A52))
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "${(activeOpacity * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.width(38.dp)
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.8f))
                    .clickable(enabled = primaryNode != null) {
                        onSetOpacity((activeOpacity - 0.05f).coerceIn(0f, 1f))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, "Decrease opacity", tint = Color.White, modifier = Modifier.size(16.dp))
            }

            // Checkerboard ramp behind transparent Slider
            Box(
                modifier = Modifier.weight(1f).height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                CheckerboardOpacityTrack(
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
                Slider(
                    value = activeOpacity,
                    onValueChange = { if (primaryNode != null) onSetOpacity(it) },
                    enabled = primaryNode != null,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        disabledThumbColor = Color.White.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("layer_opacity_slider")
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.8f))
                    .clickable(enabled = primaryNode != null) {
                        onSetOpacity((activeOpacity + 0.05f).coerceIn(0f, 1f))
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, "Increase opacity", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }

    // Rename & Color Tag Dialog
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

@Composable
private fun CompactRailButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun BackdropSquare(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalStudioPalette.current
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(5.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) AccentCyan else palette.border,
                shape = RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun CheckerboardBox(
    lightColor: Color,
    darkColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cell = (size.minDimension / 6f).coerceAtLeast(4f)
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = 0f
            var col = 0
            while (x < size.width) {
                drawRect(
                    color = if ((row + col) % 2 == 0) lightColor else darkColor,
                    topLeft = Offset(x, y),
                    size = Size(cell, cell)
                )
                x += cell
                col++
            }
            y += cell
            row++
        }
    }
}

@Composable
private fun CheckerboardOpacityTrack(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.height / 2f
            var x = 0f
            var col = 0
            while (x < size.width) {
                drawRect(if (col % 2 == 0) Color(0xFFD1D5DB) else Color(0xFF9CA3AF), Offset(x, 0f), Size(cell, cell))
                drawRect(if (col % 2 == 0) Color(0xFF9CA3AF) else Color(0xFFD1D5DB), Offset(x, cell), Size(cell, cell))
                x += cell
                col++
            }
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF0F172A))
                ),
                size = size
            )
        }
    }
}

@Composable
private fun LayerThumbnailContent(node: DesignNode, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val fillCol = when (node.fill.type) {
        FillType.NONE -> Color.Transparent
        FillType.SOLID -> parseHexColor(node.fill.colorHex, Color.Transparent).copy(alpha = node.fill.opacity.coerceIn(0f, 1f))
        else -> parseHexColor(node.fill.gradientStartHex, Color(0xFF8B5CF6))
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (node.type) {
            NodeType.IMAGE -> {
                val bmp = remember(node.imageAssetKey) {
                    BitmapMemoryCache.loadOptimized(context, node.imageAssetKey, maxDim = 120)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    Icon(Icons.Default.CameraAlt, null, tint = Color(0xFF475569), modifier = Modifier.size(18.dp))
                }
            }
            NodeType.TEXT -> {
                Text(
                    text = "T",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = parseHexColor(node.textStyle?.colorHex ?: "#0F172A", Color(0xFF0F172A))
                )
            }
            NodeType.ICON -> {
                Icon(
                    IconRegistry.get(node.iconName),
                    contentDescription = null,
                    tint = if (fillCol.alpha > 0.05f) fillCol else Color(0xFF6366F1),
                    modifier = Modifier.size(20.dp)
                )
            }
            NodeType.CIRCLE -> {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (fillCol.alpha > 0.05f) fillCol else Color(0xFF8B5CF6))
                )
            }
            NodeType.LINE -> {
                Canvas(Modifier.fillMaxSize()) {
                    drawLine(
                        color = parseHexColor(node.stroke.colorHex, Color(0xFF334155)),
                        start = Offset(4f, size.height * 0.5f),
                        end = Offset(size.width - 4f, size.height * 0.5f),
                        strokeWidth = 4f
                    )
                }
            }
            NodeType.FRAME, NodeType.CARD, NodeType.GROUP -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (fillCol.alpha > 0.05f) fillCol else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = parseHexColor(node.stroke.colorHex, Color(0xFF64748B)).copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
            else -> {
                Box(
                    Modifier
                        .size(width = 28.dp, height = 18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (fillCol.alpha > 0.05f) fillCol else Color(0xFF8B5CF6).copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
private fun MiniArtboardPreview(page: com.example.core.model.DesignPage, modifier: Modifier = Modifier) {
    val root = page.rootIds.firstOrNull()?.let { page.nodes[it] }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (root != null) parseHexColor(root.fill.colorHex, Color.White) else Color.White)
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
    ) {
        if (root != null && root.width > 0f && root.height > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sx = size.width / root.width
                val sy = size.height / root.height
                root.childrenIds.forEach { cid ->
                    val child = page.nodes[cid] ?: return@forEach
                    if (!child.visible) return@forEach
                    val col = when (child.fill.type) {
                        FillType.NONE -> child.textStyle?.colorHex?.let { parseHexColor(it, Color.Gray) } ?: Color.Transparent
                        FillType.SOLID -> parseHexColor(child.fill.colorHex, Color.Gray)
                        else -> parseHexColor(child.fill.gradientStartHex, Color(0xFF8B5CF6))
                    }
                    if (col.alpha > 0.05f) {
                        drawRect(
                            color = col.copy(alpha = (col.alpha * child.opacity).coerceIn(0f, 1f)),
                            topLeft = Offset(child.x * sx, child.y * sy),
                            size = Size((child.width * sx).coerceAtLeast(2f), (child.height * sy).coerceAtLeast(2f))
                        )
                    }
                }
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = Color.LightGray,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                )
            }
        }
    }
}
