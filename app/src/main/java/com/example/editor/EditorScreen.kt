package com.example.editor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiStudioPanel
import com.example.assets.AssetsPanel
import com.example.canvas.DesignCanvasViewport
import com.example.components.ComponentsPanel
import com.example.core.model.EditorTool
import com.example.core.model.ExportImageFormat
import com.example.core.model.NodeType
import com.example.core_ui.GlassChip
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassIconButton
import com.example.core_ui.GlassTextField
import com.example.core_ui.SectionHeader
import com.example.core_ui.StatusPill
import com.example.database.AssetEntity
import com.example.filemanager.EditorPreferences
import com.example.layers.LayersPanel
import com.example.properties.PropertiesPanel
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalStudioPalette
import com.example.ui.theme.PanelObsidian
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.variables.VariablesPanel
import com.example.vector_engine.BooleanOpType
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    uiState: EditorUiState,
    preferences: EditorPreferences,
    assets: List<AssetEntity>,
    vm: EditorViewModel
) {
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameBuffer by remember { mutableStateOf(uiState.document.name) }
    var showContextMenu by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var pendingCommentPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var pendingCommentText by remember { mutableStateOf("") }
    var inlineTextBuffer by remember(uiState.inlineTextTargetId) {
        val node = uiState.inlineTextTargetId?.let { uiState.document.activePage.nodes[it] }
        mutableStateOf(node?.textStyle?.content ?: node?.name ?: "")
    }
    var landscapeLeftTab by remember { mutableIntStateOf(0) } // 0=Layers, 1=Insert, 2=Assets, 3=AI, 4=Review

    BackHandler {
        if (uiState.activeDrawer != StudioDrawer.NONE) vm.setDrawer(StudioDrawer.NONE)
        else {
            vm.saveNow()
            vm.navigate(AppScreen.PROJECTS)
        }
    }

    val selectedNode = uiState.selectedIds.firstOrNull()?.let { uiState.document.activePage.nodes[it] }

    // Keyboard shortcuts handler for connected USB/Bluetooth keyboards
    val keyboardModifier = Modifier
        .focusable()
        .onPreviewKeyEvent { ev ->
            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val mod = ev.isCtrlPressed || ev.isMetaPressed
            val shift = ev.isShiftPressed
            val step = if (shift) 10f else 1f
            when {
                mod && ev.key == Key.Z && shift -> { vm.redo(); true }
                mod && ev.key == Key.Z -> { vm.undo(); true }
                mod && ev.key == Key.Y -> { vm.redo(); true }
                mod && ev.key == Key.C -> { vm.copySelected(); true }
                mod && ev.key == Key.V -> { vm.pasteClipboard(); true }
                mod && ev.key == Key.D -> { vm.duplicateSelected(); true }
                mod && ev.key == Key.G -> { vm.groupSelected(); true }
                mod && ev.key == Key.S -> { vm.saveNow(); true }
                ev.key == Key.Delete || ev.key == Key.Backspace -> {
                    if (uiState.inlineTextTargetId == null && uiState.activeDrawer == StudioDrawer.NONE) {
                        vm.deleteSelected(); true
                    } else false
                }
                ev.key == Key.DirectionLeft -> { vm.moveSelected(-step, 0f) {}; true }
                ev.key == Key.DirectionRight -> { vm.moveSelected(step, 0f) {}; true }
                ev.key == Key.DirectionUp -> { vm.moveSelected(0f, -step) {}; true }
                ev.key == Key.DirectionDown -> { vm.moveSelected(0f, step) {}; true }
                mod && ev.key == Key.Zero -> { vm.fitToScreen(); true }
                else -> false
            }
        }

    val palette = LocalStudioPalette.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .then(keyboardModifier)
    ) {
        val isExpanded = maxWidth >= 760.dp

        if (isExpanded) {
            // ===== LANDSCAPE / TABLET DOCKED GLASS STUDIO =====
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                EditorTopBar(
                    uiState = uiState,
                    onBack = { vm.saveNow(); vm.navigate(AppScreen.PROJECTS) },
                    onRenameClick = { renameBuffer = uiState.document.name; showRenameDialog = true },
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onPlay = { vm.navigate(AppScreen.PROTOTYPE) },
                    onCode = { vm.navigate(AppScreen.CODE_PREVIEW) },
                    onExport = { vm.setDrawer(StudioDrawer.EXPORT) },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left docked glass panel
                    GlassContainer(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .width(if (landscapeLeftTab == 0) 312.dp else 268.dp)
                            .fillMaxHeight()
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item { GlassChip("Layers", landscapeLeftTab == 0, { landscapeLeftTab = 0 }) }
                                item { GlassChip("Insert", landscapeLeftTab == 1, { landscapeLeftTab = 1 }) }
                                item { GlassChip("Vars", landscapeLeftTab == 5, { landscapeLeftTab = 5 }) }
                                item { GlassChip("Assets", landscapeLeftTab == 2, { landscapeLeftTab = 2 }) }
                                item { GlassChip("AI", landscapeLeftTab == 3, { landscapeLeftTab = 3 }) }
                                item { GlassChip("Review", landscapeLeftTab == 4, { landscapeLeftTab = 4 }) }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                when (landscapeLeftTab) {
                                    0 -> LayersPanel(
                                        document = uiState.document,
                                        selectedIds = uiState.selectedIds,
                                        canvasBgHex = preferences.canvasBgHex,
                                        onSelectPage = vm::selectPage,
                                        onAddPage = vm::addPage,
                                        onDeletePage = vm::deletePage,
                                        onSelectNode = vm::selectNode,
                                        onToggleVisible = vm::toggleVisible,
                                        onToggleLocked = vm::toggleLocked,
                                        onDuplicateSelected = vm::duplicateSelected,
                                        onDeleteSelected = vm::deleteSelected,
                                        onGroupSelected = vm::groupSelected,
                                        onUngroupSelected = vm::ungroupSelected,
                                        onBringForward = vm::bringForward,
                                        onSendBackward = vm::sendBackward,
                                        onBringToFront = vm::bringToFront,
                                        onSendToBack = vm::sendToBack,
                                        onRenameNode = vm::renameNode,
                                        onSelectAll = vm::selectAllLayers,
                                        onClearSelection = { vm.selectNode(null) },
                                        onShowAll = vm::showAllLayers,
                                        onUnlockAll = vm::unlockAllLayers,
                                        onSetColorTag = vm::setNodeColorTag,
                                        onSetOpacity = vm::setSelectedOpacity,
                                        onSetBlendMode = vm::setSelectedBlendMode,
                                        onToggleClipping = vm::toggleSelectedClipping,
                                        onFlipX = vm::toggleSelectedFlipX,
                                        onFlipY = vm::toggleSelectedFlipY,
                                        onInvertColors = vm::invertSelectedColors,
                                        onCenterSelected = vm::centerSelectedInParent,
                                        onClearFill = vm::clearSelectedFill,
                                        onSetCanvasBg = vm::setCanvasBgHex,
                                        onAddNodeType = { vm.insertNode(it) },
                                        onInsertPhoto = vm::insertPhotoLayer,
                                        onOpenEffects = { vm.emitToast("Adjust Shadow & Blur in Inspector →") }
                                    )
                                    1 -> ComponentsPanel(
                                        document = uiState.document,
                                        onInsertNodeType = { vm.insertNode(it) },
                                        onInsertFramePreset = vm::insertFramePreset,
                                        onInsertComponentInstance = vm::insertComponentInstance,
                                        onCreateComponentFromSelected = vm::createComponentFromSelected,
                                        onAddColorToken = vm::addColorToken,
                                        onAddSpacingToken = vm::addSpacingToken
                                    )
                                    2 -> AssetsPanel(
                                        assets = assets,
                                        hasSelectedImageNode = selectedNode?.type == NodeType.IMAGE,
                                        onAddAssetRecord = vm::addAssetRecord,
                                        onDeleteAssetRecord = vm::deleteAssetRecord,
                                        onInsertImageAsset = { vm.insertNode(NodeType.IMAGE, imageKey = it.filePath) },
                                        onReplaceSelectedImage = vm::replaceSelectedImage,
                                        onInsertSvgAsset = { vm.insertNode(NodeType.SVG, svgPath = it.filePath) },
                                        onInsertIcon = { vm.insertNode(NodeType.ICON, iconName = it) },
                                        onToast = vm::emitToast
                                    )
                                    3 -> AiStudioPanel(
                                        document = uiState.document,
                                        selectedNode = selectedNode,
                                        aiRepo = vm.aiRepository,
                                        onInsertGeneratedFrame = vm::insertGeneratedFrame,
                                        onApplyCopyToSelected = vm::applyCopyToSelected,
                                        onApplyPaletteTokens = vm::applyPaletteTokens,
                                        onFixContrast = vm::fixNodeContrast
                                    )
                                    5 -> VariablesPanel(
                                        document = uiState.document,
                                        hasSelection = uiState.selectedIds.isNotEmpty(),
                                        onUpdateCollections = vm::updateVariableCollections,
                                        onApplyVariableToSelected = vm::applyVariableToSelected
                                    )
                                    else -> StudioCollaborationPanel(
                                        document = uiState.document,
                                        selectedNode = selectedNode,
                                        devModeEnabled = uiState.devModeEnabled,
                                        onToggleDevMode = vm::toggleDevMode,
                                        onAddComment = { msg -> vm.addComment(msg) },
                                        onReplyComment = vm::replyComment,
                                        onToggleResolveComment = vm::toggleResolveComment,
                                        onDeleteComment = vm::deleteComment,
                                        onSaveSnapshot = vm::saveVersionSnapshot,
                                        onRestoreSnapshot = vm::restoreVersionSnapshot,
                                        onDeleteSnapshot = vm::deleteVersionSnapshot,
                                        onToast = vm::emitToast
                                    )
                                }
                            }
                        }
                    }

                    // Center infinite canvas
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        DesignCanvasViewport(
                            document = uiState.document,
                            activeTool = uiState.activeTool,
                            selectedIds = uiState.selectedIds,
                            zoom = uiState.zoom,
                            pan = uiState.pan,
                            showGrid = preferences.showGrid,
                            showRulers = preferences.showRulers,
                            snapToGrid = preferences.snapToGrid,
                            showSmartGuides = preferences.showSmartGuides,
                            gridSize = preferences.gridSize,
                            gridStyle = preferences.gridStyle,
                            canvasBgHex = preferences.canvasBgHex,
                            showFrameLabels = preferences.showFrameLabels,
                            devMode = uiState.devModeEnabled,
                            showComments = uiState.showComments,
                            onZoomPanChange = vm::setZoomPan,
                            onSelectNode = vm::selectNode,
                            onBeginInteraction = vm::pushUndoSnapshot,
                            onMoveSelected = vm::moveSelected,
                            onResizeNode = vm::resizeNode,
                            onRotateNode = vm::rotateNode,
                            onDoubleTapNode = vm::openInlineTextEdit,
                            onCanvasCreateAt = { x, y -> vm.createNodeAt(x, y) },
                            onAddGuide = vm::addGuide,
                            onDropCommentAt = { x, y -> pendingCommentPos = x to y; pendingCommentText = "" },
                            onClickCommentPin = { landscapeLeftTab = 4 },
                            onCommitVectorNode = vm::commitVectorNode
                        )
                        FloatingCanvasHud(
                            zoom = uiState.zoom,
                            preferences = preferences,
                            activeTool = uiState.activeTool,
                            onFit = vm::fitToScreen,
                            onToggleGrid = vm::toggleGrid,
                            onToggleRulers = vm::toggleRulers,
                            onToolChange = vm::setTool,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                        )
                    }

                    // Right docked glass inspector
                    GlassContainer(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.width(292.dp).fillMaxHeight()
                    ) {
                        PropertiesPanel(
                            document = uiState.document,
                            selectedNode = selectedNode,
                            selectedCount = uiState.selectedIds.size,
                            onUpdateNode = vm::updateSelectedNode,
                            onAlignSelected = vm::alignSelected,
                            onDistributeSelected = vm::distributeSelected,
                            onCreateComponentFromSelected = vm::createComponentFromSelected
                        )
                    }
                }
            }
        } else {
            // ===== PORTRAIT MOBILE GLASS STUDIO =====
            DesignCanvasViewport(
                document = uiState.document,
                activeTool = uiState.activeTool,
                selectedIds = uiState.selectedIds,
                zoom = uiState.zoom,
                pan = uiState.pan,
                showGrid = preferences.showGrid,
                showRulers = preferences.showRulers,
                snapToGrid = preferences.snapToGrid,
                showSmartGuides = preferences.showSmartGuides,
                gridSize = preferences.gridSize,
                gridStyle = preferences.gridStyle,
                canvasBgHex = preferences.canvasBgHex,
                showFrameLabels = preferences.showFrameLabels,
                devMode = uiState.devModeEnabled,
                showComments = uiState.showComments,
                onZoomPanChange = vm::setZoomPan,
                onSelectNode = vm::selectNode,
                onBeginInteraction = vm::pushUndoSnapshot,
                onMoveSelected = vm::moveSelected,
                onResizeNode = vm::resizeNode,
                onRotateNode = vm::rotateNode,
                onDoubleTapNode = vm::openInlineTextEdit,
                onCanvasCreateAt = { x, y -> vm.createNodeAt(x, y) },
                onAddGuide = vm::addGuide,
                onDropCommentAt = { x, y -> pendingCommentPos = x to y; pendingCommentText = "" },
                onClickCommentPin = { vm.setDrawer(StudioDrawer.REVIEW) },
                onCommitVectorNode = vm::commitVectorNode,
                modifier = Modifier.fillMaxSize()
            )

            // Focus mode exit chip
            if (uiState.focusMode) {
                GlassChip(
                    label = "Exit Focus",
                    selected = true,
                    onClick = vm::toggleFocusMode,
                    modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(14.dp)
                )
            }

            if (!uiState.focusMode) {
            // Floating Glass Top Bar
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorTopBar(
                    uiState = uiState,
                    onBack = { vm.saveNow(); vm.navigate(AppScreen.PROJECTS) },
                    onRenameClick = { renameBuffer = uiState.document.name; showRenameDialog = true },
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onPlay = { vm.navigate(AppScreen.PROTOTYPE) },
                    onCode = { vm.navigate(AppScreen.CODE_PREVIEW) },
                    onExport = { vm.setDrawer(StudioDrawer.EXPORT) }
                )

                // Compact Floating Status / View Pill Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassContainer(shape = RoundedCornerShape(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                "${(uiState.zoom * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(start = 8.dp, end = 2.dp)
                            )
                            GlassIconButton(Icons.Default.CenterFocusStrong, "Fit to screen", vm::fitToScreen)
                            GlassIconButton(Icons.Default.GridOn, "Toggle grid", vm::toggleGrid, selected = preferences.showGrid)
                            GlassIconButton(Icons.Default.Straighten, "Toggle rulers", vm::toggleRulers, selected = preferences.showRulers)
                        }
                    }

                    // Context menu trigger
                    Box {
                        GlassContainer(shape = RoundedCornerShape(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectedNode != null) {
                                    Text(
                                        selectedNode.name.take(12),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentVioletBright,
                                        modifier = Modifier.padding(start = 10.dp)
                                    )
                                }
                                GlassIconButton(Icons.Default.MoreVert, "More actions", { showContextMenu = true })
                            }
                        }
                        DropdownMenu(
                            expanded = showContextMenu,
                            onDismissRequest = { showContextMenu = false },
                            containerColor = PanelObsidian
                        ) {
                            DropdownMenuItem(text = { Text("Copy Layer", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = TextSecondary) }, onClick = { showContextMenu = false; vm.copySelected() })
                            DropdownMenuItem(text = { Text("Paste Layer", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.ContentPaste, null, tint = TextSecondary) }, onClick = { showContextMenu = false; vm.pasteClipboard() })
                            DropdownMenuItem(text = { Text("Duplicate", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = AccentCyan) }, onClick = { showContextMenu = false; vm.duplicateSelected() })
                            DropdownMenuItem(text = { Text(if (preferences.snapToGrid) "Snap: ON" else "Snap: OFF", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.GridOn, null, tint = AccentVioletBright) }, onClick = { showContextMenu = false; vm.toggleSnap() })
                            DropdownMenuItem(text = { Text(if (uiState.devModeEnabled) "Dev Mode: ON" else "Dev Mode: OFF", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Code, null, tint = AccentCyan) }, onClick = { showContextMenu = false; vm.toggleDevMode() })
                            DropdownMenuItem(text = { Text(if (uiState.showComments) "Hide Pins" else "Show Pins", color = TextPrimary) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Comment, null, tint = AccentVioletBright) }, onClick = { showContextMenu = false; vm.toggleComments() })
                            DropdownMenuItem(text = { Text("Focus Mode", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Fullscreen, null, tint = TextSecondary) }, onClick = { showContextMenu = false; vm.toggleFocusMode() })
                            DropdownMenuItem(text = { Text("Shortcuts Guide", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Keyboard, null, tint = TextSecondary) }, onClick = { showContextMenu = false; showShortcutsDialog = true })
                            DropdownMenuItem(text = { Text("Clear Guides", color = TextPrimary) }, leadingIcon = { Icon(Icons.Default.Straighten, null, tint = TextMuted) }, onClick = { showContextMenu = false; vm.clearGuides() })
                            DropdownMenuItem(text = { Text("Delete Layer", color = AccentRose) }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = AccentRose) }, onClick = { showContextMenu = false; vm.deleteSelected() })
                        }
                    }
                }
            }

            // Floating Boolean Operations bar when 2+ shapes are selected
            if (uiState.selectedIds.size >= 2 && uiState.activeDrawer == StudioDrawer.NONE) {
                GlassContainer(
                    shape = RoundedCornerShape(18.dp),
                    elevated = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BooleanOpType.entries.forEach { op ->
                            GlassChip(op.label, false, { vm.applyBooleanOp(op) }, accent = AccentCyan)
                        }
                    }
                }
            }

            // Floating Glass Bottom Toolbar
            GlassContainer(
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        ToolbarTabButton(Icons.Default.NearMe, "Select", uiState.activeTool == EditorTool.SELECT && uiState.activeDrawer == StudioDrawer.NONE) {
                            vm.setTool(EditorTool.SELECT); vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.PanTool, "Pan", uiState.activeTool == EditorTool.HAND) {
                            vm.setTool(EditorTool.HAND); vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.CropFree, "Frame", uiState.activeTool == EditorTool.FRAME) {
                            vm.setTool(EditorTool.FRAME); vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.Draw, "Pen", uiState.activeTool == EditorTool.PEN) {
                            vm.setTool(if (uiState.activeTool == EditorTool.PEN) EditorTool.SELECT else EditorTool.PEN)
                            vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.Brush, "Pencil", uiState.activeTool == EditorTool.PENCIL) {
                            vm.setTool(if (uiState.activeTool == EditorTool.PENCIL) EditorTool.SELECT else EditorTool.PENCIL)
                            vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.AddBox, "Insert", uiState.activeDrawer == StudioDrawer.COMPONENTS) {
                            vm.setDrawer(StudioDrawer.COMPONENTS)
                        }
                    }
                    item {
                        LayersCountToolbarButton(
                            count = uiState.document.activePage.nodes.size,
                            selected = uiState.activeDrawer == StudioDrawer.LAYERS
                        ) {
                            vm.setDrawer(
                                if (uiState.activeDrawer == StudioDrawer.LAYERS) StudioDrawer.NONE
                                else StudioDrawer.LAYERS
                            )
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.Tune, "Inspect", uiState.activeDrawer == StudioDrawer.PROPERTIES) {
                            vm.setDrawer(StudioDrawer.PROPERTIES)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.DataObject, "Vars", uiState.activeDrawer == StudioDrawer.VARIABLES) {
                            vm.setDrawer(StudioDrawer.VARIABLES)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.PermMedia, "Assets", uiState.activeDrawer == StudioDrawer.ASSETS) {
                            vm.setDrawer(StudioDrawer.ASSETS)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.AutoAwesome, "AI", uiState.activeDrawer == StudioDrawer.AI) {
                            vm.setDrawer(StudioDrawer.AI)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.AutoMirrored.Filled.Comment, "Review", uiState.activeDrawer == StudioDrawer.REVIEW) {
                            vm.setDrawer(StudioDrawer.REVIEW)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.AutoMirrored.Filled.Comment, "Pin", uiState.activeTool == EditorTool.COMMENT) {
                            vm.setTool(if (uiState.activeTool == EditorTool.COMMENT) EditorTool.SELECT else EditorTool.COMMENT)
                            vm.setDrawer(StudioDrawer.NONE)
                        }
                    }
                    item {
                        ToolbarTabButton(Icons.Default.Timeline, "Proto", uiState.activeTool == EditorTool.PROTOTYPE) {
                            vm.setTool(if (uiState.activeTool == EditorTool.PROTOTYPE) EditorTool.SELECT else EditorTool.PROTOTYPE)
                        }
                    }
                }
            }
            } // end !focusMode

            // Slide-up Glass Drawer Sheet
            AnimatedVisibility(
                visible = uiState.activeDrawer != StudioDrawer.NONE && uiState.activeDrawer != StudioDrawer.EXPORT,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 8.dp, end = 8.dp, bottom = 78.dp)
            ) {
                GlassContainer(
                    shape = RoundedCornerShape(26.dp),
                    elevated = true,
                    borderColor = HairlineBorder,
                    modifier = Modifier.fillMaxWidth().height(470.dp)
                ) {
                    when (uiState.activeDrawer) {
                        StudioDrawer.LAYERS -> LayersPanel(
                            document = uiState.document,
                            selectedIds = uiState.selectedIds,
                            canvasBgHex = preferences.canvasBgHex,
                            onSelectPage = vm::selectPage,
                            onAddPage = vm::addPage,
                            onDeletePage = vm::deletePage,
                            onSelectNode = vm::selectNode,
                            onToggleVisible = vm::toggleVisible,
                            onToggleLocked = vm::toggleLocked,
                            onDuplicateSelected = vm::duplicateSelected,
                            onDeleteSelected = vm::deleteSelected,
                            onGroupSelected = vm::groupSelected,
                            onUngroupSelected = vm::ungroupSelected,
                            onBringForward = vm::bringForward,
                            onSendBackward = vm::sendBackward,
                            onBringToFront = vm::bringToFront,
                            onSendToBack = vm::sendToBack,
                            onRenameNode = vm::renameNode,
                            onSelectAll = vm::selectAllLayers,
                            onClearSelection = { vm.selectNode(null) },
                            onShowAll = vm::showAllLayers,
                            onUnlockAll = vm::unlockAllLayers,
                            onSetColorTag = vm::setNodeColorTag,
                            onSetOpacity = vm::setSelectedOpacity,
                            onSetBlendMode = vm::setSelectedBlendMode,
                            onToggleClipping = vm::toggleSelectedClipping,
                            onFlipX = vm::toggleSelectedFlipX,
                            onFlipY = vm::toggleSelectedFlipY,
                            onInvertColors = vm::invertSelectedColors,
                            onCenterSelected = vm::centerSelectedInParent,
                            onClearFill = vm::clearSelectedFill,
                            onSetCanvasBg = vm::setCanvasBgHex,
                            onAddNodeType = { vm.insertNode(it) },
                            onInsertPhoto = vm::insertPhotoLayer,
                            onOpenEffects = { vm.setDrawer(StudioDrawer.PROPERTIES) },
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.PROPERTIES -> PropertiesPanel(
                            document = uiState.document,
                            selectedNode = selectedNode,
                            selectedCount = uiState.selectedIds.size,
                            onUpdateNode = vm::updateSelectedNode,
                            onAlignSelected = vm::alignSelected,
                            onDistributeSelected = vm::distributeSelected,
                            onCreateComponentFromSelected = vm::createComponentFromSelected,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.COMPONENTS -> ComponentsPanel(
                            document = uiState.document,
                            onInsertNodeType = {
                                vm.insertNode(it)
                                vm.setDrawer(StudioDrawer.NONE)
                            },
                            onInsertFramePreset = vm::insertFramePreset,
                            onInsertComponentInstance = vm::insertComponentInstance,
                            onCreateComponentFromSelected = vm::createComponentFromSelected,
                            onAddColorToken = vm::addColorToken,
                            onAddSpacingToken = vm::addSpacingToken,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.VARIABLES -> VariablesPanel(
                            document = uiState.document,
                            hasSelection = uiState.selectedIds.isNotEmpty(),
                            onUpdateCollections = vm::updateVariableCollections,
                            onApplyVariableToSelected = vm::applyVariableToSelected,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.ASSETS -> AssetsPanel(
                            assets = assets,
                            hasSelectedImageNode = selectedNode?.type == NodeType.IMAGE,
                            onAddAssetRecord = vm::addAssetRecord,
                            onDeleteAssetRecord = vm::deleteAssetRecord,
                            onInsertImageAsset = {
                                vm.insertNode(NodeType.IMAGE, imageKey = it.filePath)
                                vm.setDrawer(StudioDrawer.NONE)
                            },
                            onReplaceSelectedImage = {
                                vm.replaceSelectedImage(it)
                                vm.setDrawer(StudioDrawer.NONE)
                            },
                            onInsertSvgAsset = {
                                vm.insertNode(NodeType.SVG, svgPath = it.filePath)
                                vm.setDrawer(StudioDrawer.NONE)
                            },
                            onInsertIcon = {
                                vm.insertNode(NodeType.ICON, iconName = it)
                                vm.setDrawer(StudioDrawer.NONE)
                            },
                            onToast = vm::emitToast,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.AI -> AiStudioPanel(
                            document = uiState.document,
                            selectedNode = selectedNode,
                            aiRepo = vm.aiRepository,
                            onInsertGeneratedFrame = vm::insertGeneratedFrame,
                            onApplyCopyToSelected = vm::applyCopyToSelected,
                            onApplyPaletteTokens = vm::applyPaletteTokens,
                            onFixContrast = vm::fixNodeContrast,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        StudioDrawer.REVIEW -> StudioCollaborationPanel(
                            document = uiState.document,
                            selectedNode = selectedNode,
                            devModeEnabled = uiState.devModeEnabled,
                            onToggleDevMode = vm::toggleDevMode,
                            onAddComment = { msg -> vm.addComment(msg) },
                            onReplyComment = vm::replyComment,
                            onToggleResolveComment = vm::toggleResolveComment,
                            onDeleteComment = vm::deleteComment,
                            onSaveSnapshot = vm::saveVersionSnapshot,
                            onRestoreSnapshot = vm::restoreVersionSnapshot,
                            onDeleteSnapshot = vm::deleteVersionSnapshot,
                            onToast = vm::emitToast,
                            onClose = { vm.setDrawer(StudioDrawer.NONE) }
                        )
                        else -> Unit
                    }
                }
            }
        }
    }

    if (showShortcutsDialog) {
        KeyboardShortcutsDialog(onDismiss = { showShortcutsDialog = false })
    }

    pendingCommentPos?.let { (cx, cy) ->
        AlertDialog(
            onDismissRequest = { pendingCommentPos = null },
            containerColor = PanelObsidian,
            title = { Text("Add Canvas Comment", color = TextPrimary) },
            text = { GlassTextField(pendingCommentText, { pendingCommentText = it }, "Leave a note...") },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingCommentText.isNotBlank()) vm.addComment(pendingCommentText.trim(), cx, cy)
                    pendingCommentPos = null
                    vm.setTool(EditorTool.SELECT)
                }) { Text("Pin", color = AccentVioletBright) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCommentPos = null }) { Text("Cancel", color = TextMuted) }
            }
        )
    }

    // Export Dialog Modal
    if (uiState.activeDrawer == StudioDrawer.EXPORT) {
        ExportOptionsDialog(
            onDismiss = { vm.setDrawer(StudioDrawer.NONE) },
            onExport = { fmt, scale, transparent, allFrames ->
                vm.setDrawer(StudioDrawer.NONE)
                vm.exportSelectedOrAll(context, fmt, scale, transparent, allFrames)
            }
        )
    }

    // Inline Text Edit Dialog (triggered by double-tap on Text / Button)
    if (uiState.inlineTextTargetId != null) {
        AlertDialog(
            onDismissRequest = vm::dismissInlineText,
            containerColor = PanelObsidian,
            title = { Text("Edit Text", color = TextPrimary) },
            text = {
                GlassTextField(inlineTextBuffer, { inlineTextBuffer = it }, "Enter text...", singleLine = false)
            },
            confirmButton = {
                TextButton(onClick = { vm.commitInlineText(inlineTextBuffer) }) {
                    Text("Apply", color = AccentVioletBright)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissInlineText) { Text("Cancel", color = TextMuted) }
            }
        )
    }

    // Project Rename Dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = PanelObsidian,
            title = { Text("Rename Design", color = TextPrimary) },
            text = { GlassTextField(renameBuffer, { renameBuffer = it }, "Project name") },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameActiveProject(renameBuffer)
                    showRenameDialog = false
                }) { Text("Save", color = AccentVioletBright) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    uiState: EditorUiState,
    onBack: () -> Unit,
    onRenameClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPlay: () -> Unit,
    onCode: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassContainer(
        shape = RoundedCornerShape(18.dp),
        elevated = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Projects hub", onBack, testTag = "editor_back_btn")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onRenameClick)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    uiState.document.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (uiState.saveStatus == "Saved") AccentEmerald else AccentVioletBright,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(uiState.saveStatus, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            GlassIconButton(Icons.AutoMirrored.Filled.Undo, "Undo", onUndo, enabled = uiState.canUndo, testTag = "undo_btn")
            GlassIconButton(Icons.AutoMirrored.Filled.Redo, "Redo", onRedo, enabled = uiState.canRedo, testTag = "redo_btn")
            GlassIconButton(Icons.Default.PlayArrow, "Run prototype", onPlay, tint = AccentCyan, testTag = "proto_play_btn")
            GlassIconButton(Icons.Default.Code, "UI to code", onCode, tint = AccentVioletBright, testTag = "code_view_btn")
            GlassIconButton(Icons.Default.FileDownload, "Export", onExport, selected = uiState.activeDrawer == StudioDrawer.EXPORT, testTag = "export_btn")
        }
    }
}

@Composable
private fun FloatingCanvasHud(
    zoom: Float,
    preferences: EditorPreferences,
    activeTool: EditorTool,
    onFit: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleRulers: () -> Unit,
    onToolChange: (EditorTool) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassContainer(shape = RoundedCornerShape(18.dp), elevated = true, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            GlassIconButton(Icons.Default.NearMe, "Select tool", { onToolChange(EditorTool.SELECT) }, selected = activeTool == EditorTool.SELECT)
            GlassIconButton(Icons.Default.PanTool, "Pan tool", { onToolChange(EditorTool.HAND) }, selected = activeTool == EditorTool.HAND)
            GlassIconButton(Icons.Default.CropFree, "Frame tool", { onToolChange(EditorTool.FRAME) }, selected = activeTool == EditorTool.FRAME)
            GlassIconButton(Icons.Default.Draw, "Pen vector tool", { onToolChange(EditorTool.PEN) }, selected = activeTool == EditorTool.PEN)
            GlassIconButton(Icons.Default.Brush, "Pencil sketch tool", { onToolChange(EditorTool.PENCIL) }, selected = activeTool == EditorTool.PENCIL)
            GlassIconButton(Icons.AutoMirrored.Filled.Comment, "Comment pin tool", {
                onToolChange(if (activeTool == EditorTool.COMMENT) EditorTool.SELECT else EditorTool.COMMENT)
            }, selected = activeTool == EditorTool.COMMENT)
            GlassIconButton(Icons.Default.Timeline, "Prototype wires", {
                onToolChange(if (activeTool == EditorTool.PROTOTYPE) EditorTool.SELECT else EditorTool.PROTOTYPE)
            }, selected = activeTool == EditorTool.PROTOTYPE)
            Spacer(Modifier.width(4.dp))
            Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            GlassIconButton(Icons.Default.CenterFocusStrong, "Fit", onFit)
            GlassIconButton(Icons.Default.GridOn, "Grid", onToggleGrid, selected = preferences.showGrid)
            GlassIconButton(Icons.Default.Straighten, "Rulers", onToggleRulers, selected = preferences.showRulers)
        }
    }
}

@Composable
private fun ToolbarTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(
                    if (selected) AccentViolet.copy(alpha = 0.28f) else Color.Transparent,
                    RoundedCornerShape(9.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) AccentVioletBright else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextMuted
        )
    }
}

@Composable
private fun LayersCountToolbarButton(
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val badgeText = if (count > 99) "99+" else count.toString()
    Column(
        modifier = Modifier
            .testTag("toolbar_layers_count_button")
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(
                    if (selected) palette.primary.copy(alpha = 0.28f) else Color.Transparent,
                    RoundedCornerShape(9.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(22.dp)) {
                // Back stacked card 2
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.BottomEnd)
                        .background(
                            if (selected) palette.primaryBright.copy(alpha = 0.55f) else palette.textMuted.copy(alpha = 0.55f),
                            RoundedCornerShape(2.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = palette.panel.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(2.dp)
                        )
                )
                // Back stacked card 1
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.Center)
                        .background(
                            if (selected) palette.primaryBright.copy(alpha = 0.8f) else palette.textSecondary.copy(alpha = 0.8f),
                            RoundedCornerShape(2.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = palette.panel.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(2.dp)
                        )
                )
                // Front layer card with live count
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.TopStart)
                        .background(
                            if (selected) Color.White else palette.textPrimary,
                            RoundedCornerShape(2.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) palette.primary else palette.panel,
                            shape = RoundedCornerShape(2.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = if (selected) palette.primary else palette.panel,
                        fontSize = if (badgeText.length >= 3) 6.sp else if (badgeText.length == 2) 8.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = "Layers",
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.textPrimary else palette.textMuted
        )
    }
}

@Composable
private fun ExportOptionsDialog(
    onDismiss: () -> Unit,
    onExport: (ExportImageFormat, Int, Boolean, Boolean) -> Unit
) {
    var format by remember { mutableStateOf(ExportImageFormat.PNG) }
    var scale by remember { mutableIntStateOf(2) }
    var transparentBg by remember { mutableStateOf(false) }
    var allFrames by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelObsidian,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Export Design", color = TextPrimary)
                StatusPill("READY", AccentCyan)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Format")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExportImageFormat.entries) { fmt ->
                        GlassChip(fmt.label, format == fmt, { format = fmt })
                    }
                }
                if (format in listOf(ExportImageFormat.PNG, ExportImageFormat.JPG, ExportImageFormat.WEBP, ExportImageFormat.PDF)) {
                    if (format != ExportImageFormat.PDF) {
                        SectionHeader("Resolution Scale")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3).forEach { s ->
                                GlassChip("${s}x", scale == s, { scale = s }, Modifier.weight(1f))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Transparent Background", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Switch(checked = transparentBg, onCheckedChange = { transparentBg = it }, colors = SwitchDefaults.colors(checkedTrackColor = AccentViolet))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (format == ExportImageFormat.PDF) "Export All Frames (Multi-page PDF)" else "Export All Frames (ZIP)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Switch(checked = allFrames, onCheckedChange = { allFrames = it }, colors = SwitchDefaults.colors(checkedTrackColor = AccentViolet))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onExport(format, scale, transparentBg, allFrames) }) {
                Text("Export & Share", color = AccentVioletBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) }
        }
    )
}
