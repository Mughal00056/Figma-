package com.example.editor

import android.app.Application
import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStudioRepository
import com.example.ai.DynamicAiStudioRepository
import com.example.ai.PlaceholderAiStudioRepository
import com.example.canvas.SmartGuideLine
import com.example.canvas.computeSmartGuides
import com.example.codegenerator.GeneratedFile
import com.example.core.layout.AutoLayoutEngine
import com.example.core.model.BlendModeType
import com.example.core.model.CodeFormat
import com.example.core.model.ColorToken
import com.example.core.model.CommentPin
import com.example.core.model.ComponentDef
import com.example.core.model.CornerRadius
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.VersionSnapshot
import com.example.core.model.EditorTool
import com.example.core.model.ExportImageFormat
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.FramePreset
import com.example.core.model.NodeType
import com.example.core.model.SpacingToken
import com.example.core.model.StrokeStyle
import com.example.core.model.TextAlignMode
import com.example.core.model.TextStyleData
import com.example.core.model.newId
import com.example.core.serialization.DocumentJsonCodec
import com.example.core.templates.ProjectTemplates
import com.example.database.AssetEntity
import com.example.database.ProjectEntity
import com.example.database.StudioRepository
import com.example.export.ExportEngine
import com.example.core.model.DesignVariable
import com.example.core.model.VariableCollection
import com.example.core.model.VariableType
import com.example.filemanager.BitmapMemoryCache
import com.example.filemanager.EditorPreferences
import com.example.filemanager.EditorPreferencesManager
import com.example.filemanager.StudioFileManager
import com.example.memory_manager.AdaptiveMemoryManager
import com.example.vector_engine.BooleanOpType
import com.example.vector_engine.VectorEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

enum class AppScreen { PROJECTS, SETTINGS, EDITOR, CODE_PREVIEW, PROTOTYPE }

enum class StudioDrawer { NONE, LAYERS, PROPERTIES, COMPONENTS, VARIABLES, ASSETS, AI, REVIEW, EXPORT }

data class EditorUiState(
    val screen: AppScreen = AppScreen.PROJECTS,
    val document: DesignDocument = ProjectTemplates.create("blank_mobile"),
    val activeTool: EditorTool = EditorTool.SELECT,
    val activeDrawer: StudioDrawer = StudioDrawer.NONE,
    val selectedIds: Set<String> = emptySet(),
    val zoom: Float = 0.72f,
    val pan: Offset = Offset(48f, 110f),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val saveStatus: String = "Saved",
    val inlineTextTargetId: String? = null,
    val devModeEnabled: Boolean = false,
    val showComments: Boolean = true,
    val focusMode: Boolean = false
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = StudioRepository.getInstance(application)
    private val prefsManager = EditorPreferencesManager(application)

    val aiRepository: AiStudioRepository = DynamicAiStudioRepository(
        prefsProvider = { preferences.value },
        fallback = PlaceholderAiStudioRepository()
    )

    val projects: StateFlow<List<ProjectEntity>> = repo.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assets: StateFlow<List<AssetEntity>> = repo.allAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<EditorPreferences> = prefsManager.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EditorPreferences())

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast = _toast.asSharedFlow()

    private val undoStack = ArrayDeque<DesignDocument>()
    private val redoStack = ArrayDeque<DesignDocument>()
    private var clipboardNodes: List<DesignNode> = emptyList()
    private var autoSaveJob: Job? = null
    private val maxHistory = 50

    init {
        viewModelScope.launch {
            StudioFileManager.preloadCustomFonts(getApplication())
            repo.ensureSeeded()
        }
    }

    fun emitToast(msg: String) {
        _toast.tryEmit(msg)
    }

    // ---- Navigation ----
    fun navigate(screen: AppScreen) {
        _uiState.value = _uiState.value.copy(screen = screen)
    }

    fun setDrawer(drawer: StudioDrawer) {
        val current = _uiState.value.activeDrawer
        _uiState.value = _uiState.value.copy(
            activeDrawer = if (current == drawer) StudioDrawer.NONE else drawer
        )
    }

    fun setTool(tool: EditorTool) {
        _uiState.value = _uiState.value.copy(activeTool = tool)
    }

    fun setZoomPan(zoom: Float, pan: Offset) {
        _uiState.value = _uiState.value.copy(zoom = zoom.coerceIn(0.18f, 4f), pan = pan)
    }

    fun fitToScreen() {
        val page = _uiState.value.document.activePage
        val first = page.rootIds.firstOrNull()?.let { page.nodes[it] }
        if (first != null) {
            _uiState.value = _uiState.value.copy(zoom = 0.72f, pan = Offset(60f, 120f))
        } else {
            _uiState.value = _uiState.value.copy(zoom = 1f, pan = Offset(60f, 120f))
        }
    }

    // ---- Preferences ----
    fun toggleGrid() = viewModelScope.launch { prefsManager.setShowGrid(!preferences.value.showGrid) }
    fun toggleSnap() = viewModelScope.launch { prefsManager.setSnapToGrid(!preferences.value.snapToGrid) }
    fun toggleRulers() = viewModelScope.launch { prefsManager.setShowRulers(!preferences.value.showRulers) }
    fun toggleSmartGuides() = viewModelScope.launch { prefsManager.setShowSmartGuides(!preferences.value.showSmartGuides) }
    fun toggleFrameLabels() = viewModelScope.launch { prefsManager.setShowFrameLabels(!preferences.value.showFrameLabels) }
    fun toggleAutoSave() = viewModelScope.launch { prefsManager.setAutoSaveEnabled(!preferences.value.autoSaveEnabled) }
    fun setGridSize(size: Int) = viewModelScope.launch { prefsManager.setGridSize(size) }
    fun setGridStyle(style: String) = viewModelScope.launch { prefsManager.setGridStyle(style) }
    fun setCanvasBgHex(hex: String) = viewModelScope.launch { prefsManager.setCanvasBgHex(hex) }
    fun setAppTheme(themeId: String) = viewModelScope.launch { prefsManager.setAppTheme(themeId) }
    fun setRamProfile(profileId: String) = viewModelScope.launch {
        prefsManager.setRamProfile(profileId)
        AdaptiveMemoryManager.setOverride(getApplication(), profileId)
        emitToast("RAM profile: ${if (profileId == "auto") "Auto" else profileId.uppercase()}")
    }
    fun setDefaultExport(fmt: String, scale: Int) = viewModelScope.launch { prefsManager.setDefaultExport(fmt, scale) }
    fun saveAiConfig(
        mode: String,
        providerPreset: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        useTemperature: Boolean,
        temperature: Float,
        useMaxTokens: Boolean,
        maxTokens: Int,
        systemPrompt: String
    ) = viewModelScope.launch {
        prefsManager.saveAiConfig(
            mode,
            providerPreset,
            baseUrl,
            apiKey,
            model,
            useTemperature,
            temperature,
            useMaxTokens,
            maxTokens,
            systemPrompt
        )
    }
    fun saveFetchedModels(models: List<String>) = viewModelScope.launch { prefsManager.saveFetchedModels(models) }
    fun clearBitmapCache() {
        BitmapMemoryCache.clear()
        emitToast("Image cache cleared")
    }
    fun resetAllPreferences() = viewModelScope.launch {
        prefsManager.resetAllDefaults()
        emitToast("Settings reset to defaults")
    }
    fun toggleDevMode() { _uiState.value = _uiState.value.copy(devModeEnabled = !_uiState.value.devModeEnabled) }
    fun toggleComments() { _uiState.value = _uiState.value.copy(showComments = !_uiState.value.showComments) }
    fun toggleFocusMode() { _uiState.value = _uiState.value.copy(focusMode = !_uiState.value.focusMode) }

    // ---- Project Management ----
    fun createFromTemplate(templateId: String, customName: String? = null) {
        viewModelScope.launch {
            val doc = ProjectTemplates.create(templateId, customName)
            repo.saveDocument(doc)
            generateAndSaveThumbnail(doc)
            undoStack.clear()
            redoStack.clear()
            _uiState.value = EditorUiState(
                screen = AppScreen.EDITOR,
                document = doc,
                selectedIds = setOfNotNull(doc.activePage.rootIds.firstOrNull()),
                saveStatus = "Saved"
            )
            prefsManager.setLastProjectId(doc.id)
        }
    }

    fun createCustomCanvas(
        name: String,
        width: Float,
        height: Float,
        cornerRadius: Float,
        bgHex: String
    ) {
        viewModelScope.launch {
            val doc = ProjectTemplates.createCustomCanvas(name, width, height, cornerRadius, bgHex)
            repo.saveDocument(doc)
            generateAndSaveThumbnail(doc)
            undoStack.clear()
            redoStack.clear()
            val fitZoom = when {
                maxOf(width, height) >= 1400f -> 0.42f
                maxOf(width, height) >= 1000f -> 0.56f
                else -> 0.72f
            }
            _uiState.value = EditorUiState(
                screen = AppScreen.EDITOR,
                document = doc,
                selectedIds = setOfNotNull(doc.activePage.rootIds.firstOrNull()),
                zoom = fitZoom,
                pan = Offset(48f, 110f),
                saveStatus = "Saved"
            )
            prefsManager.setLastProjectId(doc.id)
        }
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val doc = repo.loadDocument(projectId)
            if (doc == null) {
                emitToast("Failed to load project")
                return@launch
            }
            undoStack.clear()
            redoStack.clear()
            _uiState.value = EditorUiState(
                screen = AppScreen.EDITOR,
                document = doc,
                selectedIds = setOfNotNull(doc.activePage.rootIds.firstOrNull()),
                saveStatus = "Saved"
            )
            prefsManager.setLastProjectId(doc.id)
        }
    }

    fun duplicateProject(projectId: String) = viewModelScope.launch {
        repo.duplicateProject(projectId)
        emitToast("Project duplicated")
    }

    fun renameProject(projectId: String, newName: String) = viewModelScope.launch {
        repo.renameProject(projectId, newName)
        if (_uiState.value.document.id == projectId) {
            _uiState.value = _uiState.value.copy(document = _uiState.value.document.copy(name = newName))
        }
    }

    fun renameActiveProject(newName: String) {
        val clean = newName.trim().ifEmpty { return }
        mutateDocument(recordHistory = true) { it.copy(name = clean) }
    }

    fun deleteProject(projectId: String) = viewModelScope.launch {
        repo.deleteProject(projectId)
        emitToast("Project deleted")
    }

    fun importProjectJson(rawJson: String) = viewModelScope.launch {
        runCatching { DocumentJsonCodec.decode(rawJson) }.onSuccess { doc ->
            val imported = doc.copy(id = newId("proj"), updatedAt = System.currentTimeMillis())
            repo.saveDocument(imported)
            generateAndSaveThumbnail(imported)
            emitToast("Imported ${imported.name}")
            openProject(imported.id)
        }.onFailure {
            emitToast("Invalid PixelForge JSON file")
        }
    }

    fun exportProjectJson(context: Context, projectId: String) = viewModelScope.launch {
        val doc = repo.loadDocument(projectId) ?: return@launch
        val firstFrame = doc.activePage.rootIds.firstOrNull()?.let { doc.activePage.nodes[it] } ?: return@launch
        val file = ExportEngine.exportFrameToFile(context, doc, firstFrame, ExportImageFormat.JSON, 1, false)
        ExportEngine.shareFile(context, file, ExportImageFormat.JSON.mimeType, "Export ${doc.name}")
    }

    fun saveNow() {
        val doc = _uiState.value.document
        _uiState.value = _uiState.value.copy(saveStatus = "Saving...")
        viewModelScope.launch {
            repo.saveDocument(doc)
            generateAndSaveThumbnail(doc)
            _uiState.value = _uiState.value.copy(saveStatus = "Saved")
        }
    }

    private fun scheduleAutoSave() {
        _uiState.value = _uiState.value.copy(saveStatus = "Unsaved")
        if (!preferences.value.autoSaveEnabled) return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(850)
            val doc = _uiState.value.document
            repo.saveDocument(doc)
            generateAndSaveThumbnail(doc)
            _uiState.value = _uiState.value.copy(saveStatus = "Saved")
        }
    }

    private suspend fun generateAndSaveThumbnail(doc: DesignDocument) = withContext(Dispatchers.IO) {
        val page = doc.activePage
        val frame = page.rootIds.firstOrNull()?.let { page.nodes[it] } ?: return@withContext
        runCatching {
            val bmp = ExportEngine.renderFrameBitmap(getApplication(), page, frame, scale = 0.55f, transparentBg = false)
            val path = StudioFileManager.saveThumbnail(getApplication(), doc.id, bmp)
            bmp.recycle()
            if (path != null) repo.updateThumbnail(doc.id, path)
        }
    }

    // ---- Undo / Redo ----
    fun pushUndoSnapshot() {
        val snap = _uiState.value.document
        if (undoStack.lastOrNull() !== snap) {
            undoStack.addLast(snap)
            while (undoStack.size > maxHistory) undoStack.removeFirst()
            redoStack.clear()
            syncHistoryFlags()
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_uiState.value.document)
        val prev = undoStack.removeLast()
        _uiState.value = _uiState.value.copy(document = prev)
        syncHistoryFlags()
        scheduleAutoSave()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_uiState.value.document)
        val next = redoStack.removeLast()
        _uiState.value = _uiState.value.copy(document = next)
        syncHistoryFlags()
        scheduleAutoSave()
    }

    private fun syncHistoryFlags() {
        _uiState.value = _uiState.value.copy(
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty()
        )
    }

    private fun mutateDocument(recordHistory: Boolean = true, transform: (DesignDocument) -> DesignDocument) {
        if (recordHistory) pushUndoSnapshot()
        val updated = transform(_uiState.value.document).let { doc ->
            doc.updateActivePage { AutoLayoutEngine.reflowPage(it) }
        }
        _uiState.value = _uiState.value.copy(document = updated)
        scheduleAutoSave()
    }

    // ---- Pages ----
    fun selectPage(pageId: String) {
        val doc = _uiState.value.document
        if (doc.pages.none { it.id == pageId }) return
        val newDoc = doc.copy(activePageId = pageId)
        _uiState.value = _uiState.value.copy(
            document = newDoc,
            selectedIds = setOfNotNull(newDoc.activePage.rootIds.firstOrNull())
        )
    }

    fun addPage() {
        mutateDocument { doc ->
            val idx = doc.pages.size + 1
            val fId = newId("frame")
            val frame = DesignNode(
                id = fId, name = "Frame $idx", type = NodeType.FRAME,
                x = 60f, y = 80f, width = 390f, height = 844f,
                cornerRadius = CornerRadius.all(34f),
                fill = FillStyle(FillType.SOLID, "#12121A"),
                stroke = StrokeStyle(true, "#2D2D42", 1.5f),
                clipContent = true
            )
            val newPage = DesignPage(
                name = "Page $idx",
                nodes = mapOf(fId to frame),
                rootIds = listOf(fId)
            )
            doc.copy(pages = doc.pages + newPage, activePageId = newPage.id)
        }
    }

    fun deletePage(pageId: String) {
        mutateDocument { doc ->
            if (doc.pages.size <= 1) return@mutateDocument doc
            val rem = doc.pages.filterNot { it.id == pageId }
            doc.copy(pages = rem, activePageId = rem.first().id)
        }
    }

    // ---- Selection & Editing ----
    fun selectNode(id: String?, multiSelect: Boolean = false) {
        if (id == null) {
            _uiState.value = _uiState.value.copy(selectedIds = emptySet())
            return
        }
        val curr = _uiState.value.selectedIds
        val next = if (multiSelect) {
            if (curr.contains(id)) curr - id else curr + id
        } else setOf(id)
        _uiState.value = _uiState.value.copy(selectedIds = next)
    }

    fun getSelectedNode(): DesignNode? {
        val state = _uiState.value
        val id = state.selectedIds.firstOrNull() ?: return null
        return state.document.activePage.nodes[id]
    }

    fun updateSelectedNode(transform: (DesignNode) -> DesignNode) {
        val selIds = _uiState.value.selectedIds
        if (selIds.isEmpty()) return
        mutateDocument(recordHistory = true) { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                selIds.forEach { id ->
                    val old = map[id] ?: return@forEach
                    val updated = transform(old)
                    map[id] = updated
                    if (old.width != updated.width || old.height != updated.height) {
                        AutoLayoutEngine.applyConstraintsOnResize(old, updated, map)
                    }
                }
                page.copy(nodes = map)
            }
        }
    }

    fun moveSelected(dx: Float, dy: Float, guidesOut: (List<SmartGuideLine>) -> Unit) {
        val state = _uiState.value
        val selIds = state.selectedIds
        if (selIds.isEmpty()) return
        val prefs = preferences.value
        val doc = state.document
        val page = doc.activePage
        val map = page.nodes.toMutableMap()
        var emittedGuides: List<SmartGuideLine> = emptyList()

        selIds.forEachIndexed { idx, id ->
            val n = map[id] ?: return@forEachIndexed
            if (n.locked) return@forEachIndexed
            var nx = n.x + dx
            var ny = n.y + dy
            if (idx == 0 && prefs.showSmartGuides && selIds.size == 1) {
                val (sx, sy, g) = computeSmartGuides(page, n, nx, ny)
                nx = sx; ny = sy; emittedGuides = g
            } else if (prefs.snapToGrid && prefs.gridSize > 0) {
                nx = (nx / prefs.gridSize).roundToInt() * prefs.gridSize.toFloat()
                ny = (ny / prefs.gridSize).roundToInt() * prefs.gridSize.toFloat()
            }
            map[id] = n.copy(x = nx, y = ny)
        }
        guidesOut(emittedGuides)
        _uiState.value = state.copy(document = doc.updateActivePage { it.copy(nodes = map) })
        scheduleAutoSave()
    }

    fun resizeNode(nodeId: String, newX: Float, newY: Float, newW: Float, newH: Float) {
        val state = _uiState.value
        val doc = state.document
        val updated = doc.updateActivePage { page ->
            val old = page.nodes[nodeId] ?: return@updateActivePage page
            val map = page.nodes.toMutableMap()
            var targetW = newW.coerceAtLeast(16f)
            var targetH = newH.coerceAtLeast(8f)
            if (old.aspectLocked && old.width > 0f && old.height > 0f) {
                val ratio = old.width / old.height
                val dw = kotlin.math.abs(targetW - old.width)
                val dh = kotlin.math.abs(targetH - old.height)
                if (dh > dw) {
                    targetW = (targetH * ratio).coerceAtLeast(16f)
                } else {
                    targetH = (targetW / ratio).coerceAtLeast(8f)
                }
            }
            val resized = old.copy(x = newX, y = newY, width = targetW, height = targetH)
            map[nodeId] = resized
            AutoLayoutEngine.applyConstraintsOnResize(old, resized, map)
            AutoLayoutEngine.reflowPage(page.copy(nodes = map))
        }
        _uiState.value = state.copy(document = updated)
        scheduleAutoSave()
    }

    fun rotateNode(nodeId: String, degrees: Float) {
        val state = _uiState.value
        val updated = state.document.updateActivePage { page ->
            val n = page.nodes[nodeId] ?: return@updateActivePage page
            page.copy(nodes = page.nodes + (nodeId to n.copy(rotation = degrees)))
        }
        _uiState.value = state.copy(document = updated)
        scheduleAutoSave()
    }

    fun openInlineTextEdit(node: DesignNode) {
        if (node.type in listOf(NodeType.TEXT, NodeType.BUTTON, NodeType.NAV_BAR, NodeType.INPUT, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SWITCH)) {
            _uiState.value = _uiState.value.copy(inlineTextTargetId = node.id)
        }
    }

    fun commitInlineText(newText: String) {
        val targetId = _uiState.value.inlineTextTargetId ?: return
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val n = page.nodes[targetId] ?: return@updateActivePage page
                val ts = (n.textStyle ?: TextStyleData(n.name)).copy(content = newText)
                page.copy(nodes = page.nodes + (targetId to n.copy(textStyle = ts)))
            }
        }
        _uiState.value = _uiState.value.copy(inlineTextTargetId = null)
    }

    fun dismissInlineText() {
        _uiState.value = _uiState.value.copy(inlineTextTargetId = null)
    }

    fun addGuide(isHorizontal: Boolean, worldPos: Float) {
        mutateDocument { doc ->
            doc.updateActivePage { p ->
                if (isHorizontal) p.copy(guidesHorizontal = p.guidesHorizontal + worldPos)
                else p.copy(guidesVertical = p.guidesVertical + worldPos)
            }
        }
        emitToast("Guide added")
    }

    fun clearGuides() {
        mutateDocument { doc -> doc.updateActivePage { it.copy(guidesHorizontal = emptyList(), guidesVertical = emptyList()) } }
    }

    // ---- Node Insertion ----
    fun createNodeAt(worldX: Float, worldY: Float, explicitType: NodeType? = null) {
        val tool = _uiState.value.activeTool
        val type = explicitType ?: when (tool) {
            EditorTool.FRAME -> NodeType.FRAME
            EditorTool.RECT -> NodeType.RECTANGLE
            EditorTool.CIRCLE -> NodeType.CIRCLE
            EditorTool.LINE -> NodeType.LINE
            EditorTool.TEXT -> NodeType.TEXT
            EditorTool.BUTTON -> NodeType.BUTTON
            EditorTool.IMAGE -> NodeType.IMAGE
            else -> NodeType.RECTANGLE
        }
        insertNode(type, worldX, worldY)
        if (explicitType == null) setTool(EditorTool.SELECT)
    }

    fun insertNode(type: NodeType, worldX: Float? = null, worldY: Float? = null, imageKey: String = "sample_gradient", iconName: String = "Star", svgPath: String = "") {
        var createdId = ""
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                val roots = page.rootIds.toMutableList()
                val id = newId("n")
                createdId = id

                val isRootFrame = type == NodeType.FRAME
                val targetFrame = if (!isRootFrame) {
                    val selId = _uiState.value.selectedIds.firstOrNull()
                    val selRoot = selId?.let { AutoLayoutEngine.rootFrameId(it, page) }
                    (selRoot ?: page.rootIds.firstOrNull())?.let { map[it] }
                } else null

                val localX = if (targetFrame != null) {
                    if (worldX != null) (worldX - targetFrame.x).coerceIn(0f, targetFrame.width - 40f) else 24f
                } else worldX ?: ((roots.size * 440f) + 60f)

                val localY = if (targetFrame != null) {
                    if (worldY != null) (worldY - targetFrame.y).coerceIn(0f, targetFrame.height - 40f) else 120f + (targetFrame.childrenIds.size * 18f) % 280f
                } else worldY ?: 80f

                val node = defaultNodeForType(id, type, targetFrame, localX, localY, imageKey, iconName, svgPath)
                map[id] = node
                if (targetFrame != null) {
                    map[targetFrame.id] = targetFrame.copy(childrenIds = targetFrame.childrenIds + id)
                } else {
                    roots.add(id)
                }
                page.copy(nodes = map, rootIds = roots)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(createdId))
        emitToast("Added ${type.label}")
    }

    fun insertFramePreset(preset: FramePreset) {
        var createdId = ""
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val id = newId("frame")
                createdId = id
                val xOffset = 60f + page.rootIds.size * (preset.width + 60f).coerceAtMost(480f)
                val frame = DesignNode(
                    id = id,
                    name = preset.name,
                    type = NodeType.FRAME,
                    x = xOffset, y = 80f, width = preset.width, height = preset.height,
                    cornerRadius = CornerRadius.all(preset.cornerRadius),
                    fill = FillStyle(FillType.SOLID, "#0F0F17"),
                    stroke = StrokeStyle(true, "#2D2D44", 1.5f),
                    clipContent = true
                )
                page.copy(nodes = page.nodes + (id to frame), rootIds = page.rootIds + id)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(createdId), activeDrawer = StudioDrawer.NONE)
        emitToast("Added ${preset.name}")
    }

    // ---- Layer Ops: Visibility, Lock, Reorder, Duplicate, Delete, Copy/Paste, Group/Ungroup, Align ----
    fun toggleVisible(id: String) = mutateDocument { doc ->
        doc.updateActivePage { p ->
            val n = p.nodes[id] ?: return@updateActivePage p
            p.copy(nodes = p.nodes + (id to n.copy(visible = !n.visible)))
        }
    }

    fun toggleLocked(id: String) = mutateDocument { doc ->
        doc.updateActivePage { p ->
            val n = p.nodes[id] ?: return@updateActivePage p
            p.copy(nodes = p.nodes + (id to n.copy(locked = !n.locked)))
        }
    }

    fun bringForward(id: String) = reorderNode(id, +1)
    fun sendBackward(id: String) = reorderNode(id, -1)
    fun bringToFront(id: String) = reorderNodeExtreme(id, toFront = true)
    fun sendToBack(id: String) = reorderNodeExtreme(id, toFront = false)

    fun renameNode(id: String, newName: String) {
        val clean = newName.trim().ifEmpty { return }
        mutateDocument { doc ->
            doc.updateActivePage { p ->
                val n = p.nodes[id] ?: return@updateActivePage p
                p.copy(nodes = p.nodes + (id to n.copy(name = clean)))
            }
        }
    }

    fun setNodeColorTag(id: String, hex: String) = mutateDocument { doc ->
        doc.updateActivePage { p ->
            val n = p.nodes[id] ?: return@updateActivePage p
            p.copy(nodes = p.nodes + (id to n.copy(colorTagHex = hex)))
        }
    }

    fun selectAllLayers() {
        val allIds = _uiState.value.document.activePage.nodes.keys
        _uiState.value = _uiState.value.copy(selectedIds = allIds)
        emitToast("Selected ${allIds.size} layers")
    }

    fun showAllLayers() = mutateDocument { doc ->
        doc.updateActivePage { p ->
            p.copy(nodes = p.nodes.mapValues { it.value.copy(visible = true) })
        }
    }

    fun unlockAllLayers() = mutateDocument { doc ->
        doc.updateActivePage { p ->
            p.copy(nodes = p.nodes.mapValues { it.value.copy(locked = false) })
        }
    }

    fun setSelectedOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0f, 1f)
        val selIds = _uiState.value.selectedIds
        if (selIds.isEmpty()) return
        _uiState.value = _uiState.value.copy(
            document = _uiState.value.document.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                selIds.forEach { id ->
                    map[id]?.let { n -> map[id] = n.copy(opacity = clamped) }
                }
                page.copy(nodes = map)
            }
        )
        scheduleAutoSave()
    }

    fun setSelectedBlendMode(mode: BlendModeType) {
        updateSelectedNode { it.copy(blendMode = mode) }
    }

    fun toggleSelectedClipping() {
        val sel = getSelectedNode() ?: return
        val targetId = if (sel.type.isContainer || sel.childrenIds.isNotEmpty()) sel.id else sel.parentId ?: sel.id
        mutateDocument { doc ->
            doc.updateActivePage { p ->
                val n = p.nodes[targetId] ?: return@updateActivePage p
                p.copy(nodes = p.nodes + (targetId to n.copy(clipContent = !n.clipContent)))
            }
        }
        emitToast(if (!sel.clipContent) "Clipping enabled" else "Clipping disabled")
    }

    fun toggleSelectedFlipX() {
        updateSelectedNode { it.copy(flipX = !it.flipX) }
    }

    fun toggleSelectedFlipY() {
        updateSelectedNode { it.copy(flipY = !it.flipY) }
    }

    fun invertSelectedColors() {
        fun invertHex(hex: String): String {
            val clean = hex.trim().removePrefix("#")
            if (clean.length != 6 && clean.length != 8) return hex
            return runCatching {
                val offset = if (clean.length == 8) 2 else 0
                val alpha = if (clean.length == 8) clean.substring(0, 2) else ""
                val r = 255 - clean.substring(offset, offset + 2).toInt(16)
                val g = 255 - clean.substring(offset + 2, offset + 4).toInt(16)
                val b = 255 - clean.substring(offset + 4, offset + 6).toInt(16)
                String.format("#%s%02X%02X%02X", alpha, r, g, b)
            }.getOrDefault(hex)
        }
        updateSelectedNode { n ->
            n.copy(
                fill = n.fill.copy(
                    colorHex = invertHex(n.fill.colorHex),
                    gradientStartHex = invertHex(n.fill.gradientStartHex),
                    gradientEndHex = invertHex(n.fill.gradientEndHex)
                ),
                textStyle = n.textStyle?.copy(colorHex = invertHex(n.textStyle.colorHex))
            )
        }
        emitToast("Colors inverted")
    }

    fun centerSelectedInParent() {
        alignSelected("hcenter")
        alignSelected("vcenter")
        emitToast("Centered layer")
    }

    fun clearSelectedFill() {
        updateSelectedNode { n ->
            n.copy(fill = n.fill.copy(type = FillType.NONE))
        }
        emitToast("Cleared fill")
    }

    fun insertPhotoLayer(filePath: String, name: String) {
        insertNode(type = NodeType.IMAGE, imageKey = filePath)
        val createdId = _uiState.value.selectedIds.firstOrNull() ?: return
        renameNode(createdId, name.substringBeforeLast('.').take(24).ifBlank { "Photo Layer" })
    }

    private fun reorderNodeExtreme(id: String, toFront: Boolean) = mutateDocument { doc ->
        doc.updateActivePage { page ->
            val node = page.nodes[id] ?: return@updateActivePage page
            val pid = node.parentId
            if (pid == null) {
                val list = page.rootIds.toMutableList()
                if (list.remove(id)) {
                    if (toFront) list.add(id) else list.add(0, id)
                }
                page.copy(rootIds = list)
            } else {
                val parent = page.nodes[pid] ?: return@updateActivePage page
                val list = parent.childrenIds.toMutableList()
                if (list.remove(id)) {
                    if (toFront) list.add(id) else list.add(0, id)
                }
                page.copy(nodes = page.nodes + (pid to parent.copy(childrenIds = list)))
            }
        }
    }

    private fun reorderNode(id: String, delta: Int) = mutateDocument { doc ->
        doc.updateActivePage { page ->
            val node = page.nodes[id] ?: return@updateActivePage page
            val pid = node.parentId
            if (pid == null) {
                val list = page.rootIds.toMutableList()
                val idx = list.indexOf(id)
                val target = (idx + delta).coerceIn(0, list.lastIndex)
                if (idx in list.indices && idx != target) {
                    list.removeAt(idx); list.add(target, id)
                }
                page.copy(rootIds = list)
            } else {
                val parent = page.nodes[pid] ?: return@updateActivePage page
                val list = parent.childrenIds.toMutableList()
                val idx = list.indexOf(id)
                val target = (idx + delta).coerceIn(0, list.lastIndex)
                if (idx in list.indices && idx != target) {
                    list.removeAt(idx); list.add(target, id)
                }
                page.copy(nodes = page.nodes + (pid to parent.copy(childrenIds = list)))
            }
        }
    }

    private var clipboardSubtrees: List<Pair<DesignNode, List<DesignNode>>> = emptyList()

    fun copySelected() {
        val page = _uiState.value.document.activePage
        val selected = _uiState.value.selectedIds.mapNotNull { page.nodes[it] }
        clipboardNodes = selected
        fun collectDescendants(n: DesignNode, out: MutableList<DesignNode>) {
            n.childrenIds.forEach { cid ->
                page.nodes[cid]?.let { child ->
                    out += child
                    collectDescendants(child, out)
                }
            }
        }
        clipboardSubtrees = selected.map { root ->
            val desc = mutableListOf<DesignNode>()
            collectDescendants(root, desc)
            root to desc
        }
        if (clipboardNodes.isNotEmpty()) emitToast("Copied ${clipboardNodes.size} layer(s)")
    }

    fun pasteClipboard() {
        if (clipboardSubtrees.isEmpty() && clipboardNodes.isEmpty()) return
        val newSel = mutableSetOf<String>()
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                val roots = page.rootIds.toMutableList()
                clipboardSubtrees.forEach { (src, descendants) ->
                    val idMap = mutableMapOf<String, String>()
                    val newRootId = newId("n")
                    idMap[src.id] = newRootId
                    descendants.forEach { d -> idMap[d.id] = newId("n") }

                    val dupRoot = src.copy(
                        id = newRootId,
                        name = "${src.name} Copy",
                        x = src.x + 20f,
                        y = src.y + 20f,
                        childrenIds = src.childrenIds.mapNotNull { idMap[it] }
                    )
                    map[newRootId] = dupRoot
                    newSel += newRootId

                    descendants.forEach { d ->
                        val ndId = idMap[d.id]!!
                        map[ndId] = d.copy(
                            id = ndId,
                            parentId = d.parentId?.let { idMap[it] },
                            childrenIds = d.childrenIds.mapNotNull { idMap[it] }
                        )
                    }

                    val pid = dupRoot.parentId
                    if (pid != null && map.containsKey(pid)) {
                        val p = map[pid]!!
                        map[pid] = p.copy(childrenIds = p.childrenIds + newRootId)
                    } else {
                        roots.add(newRootId)
                    }
                }
                page.copy(nodes = map, rootIds = roots)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = newSel)
        emitToast("Pasted ${newSel.size} layer(s)")
    }

    fun duplicateSelected() {
        copySelected()
        pasteClipboard()
    }

    fun deleteSelected() {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                val roots = page.rootIds.toMutableList()
                ids.forEach { id ->
                    val node = map.remove(id) ?: return@forEach
                    roots.remove(id)
                    node.parentId?.let { pid ->
                        map[pid]?.let { p -> map[pid] = p.copy(childrenIds = p.childrenIds - id) }
                    }
                    // Also remove descendants
                    fun removeChildren(ch: List<String>) {
                        ch.forEach { cid ->
                            val child = map.remove(cid)
                            if (child != null) removeChildren(child.childrenIds)
                        }
                    }
                    removeChildren(node.childrenIds)
                }
                page.copy(nodes = map, rootIds = roots)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = emptySet())
    }

    fun groupSelected() {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.size < 2) return
        val groupId = newId("grp")
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val nodes = ids.mapNotNull { page.nodes[it] }
                val parentId = nodes.first().parentId
                val minX = nodes.minOf { it.x }
                val minY = nodes.minOf { it.y }
                val maxX = nodes.maxOf { it.x + it.width }
                val maxY = nodes.maxOf { it.y + it.height }
                val map = page.nodes.toMutableMap()
                val roots = page.rootIds.toMutableList()
                nodes.forEach { n ->
                    map[n.id] = n.copy(parentId = groupId, x = n.x - minX, y = n.y - minY)
                    roots.remove(n.id)
                }
                val grp = DesignNode(
                    id = groupId, name = "Group", type = NodeType.GROUP, parentId = parentId,
                    x = minX, y = minY, width = maxX - minX, height = maxY - minY,
                    fill = FillStyle(FillType.NONE), childrenIds = ids
                )
                map[groupId] = grp
                if (parentId != null && map.containsKey(parentId)) {
                    val p = map[parentId]!!
                    map[parentId] = p.copy(childrenIds = (p.childrenIds - ids.toSet()) + groupId)
                } else roots.add(groupId)
                page.copy(nodes = map, rootIds = roots)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(groupId))
        emitToast("Grouped ${ids.size} layers")
    }

    fun ungroupSelected() {
        val gid = _uiState.value.selectedIds.firstOrNull() ?: return
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val grp = page.nodes[gid] ?: return@updateActivePage page
                if (grp.childrenIds.isEmpty()) return@updateActivePage page
                val map = page.nodes.toMutableMap()
                val roots = page.rootIds.toMutableList()
                grp.childrenIds.forEach { cid ->
                    map[cid]?.let { ch ->
                        map[cid] = ch.copy(parentId = grp.parentId, x = ch.x + grp.x, y = ch.y + grp.y)
                    }
                }
                map.remove(gid)
                if (grp.parentId != null && map.containsKey(grp.parentId)) {
                    val p = map[grp.parentId]!!
                    map[grp.parentId] = p.copy(childrenIds = (p.childrenIds - gid) + grp.childrenIds)
                } else {
                    roots.remove(gid)
                    roots.addAll(grp.childrenIds)
                }
                page.copy(nodes = map, rootIds = roots)
            }
        }
        emitToast("Ungrouped")
    }

    fun alignSelected(mode: String) {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                val selectedNodes = ids.mapNotNull { map[it] }
                val rootMinX = selectedNodes.minOfOrNull { it.x } ?: 0f
                val rootMaxX = selectedNodes.maxOfOrNull { it.x + it.width } ?: 390f
                val rootMinY = selectedNodes.minOfOrNull { it.y } ?: 0f
                val rootMaxY = selectedNodes.maxOfOrNull { it.y + it.height } ?: 844f
                val rootSpanW = (rootMaxX - rootMinX).coerceAtLeast(1f)
                val rootSpanH = (rootMaxY - rootMinY).coerceAtLeast(1f)

                ids.forEach { id ->
                    val n = map[id] ?: return@forEach
                    val parent = n.parentId?.let { map[it] }
                    val aligned = if (parent != null) {
                        when (mode) {
                            "left" -> n.copy(x = 0f)
                            "hcenter" -> n.copy(x = (parent.width - n.width) / 2f)
                            "right" -> n.copy(x = parent.width - n.width)
                            "top" -> n.copy(y = 0f)
                            "vcenter" -> n.copy(y = (parent.height - n.height) / 2f)
                            "bottom" -> n.copy(y = parent.height - n.height)
                            else -> n
                        }
                    } else if (ids.size > 1) {
                        when (mode) {
                            "left" -> n.copy(x = rootMinX)
                            "hcenter" -> n.copy(x = rootMinX + (rootSpanW - n.width) / 2f)
                            "right" -> n.copy(x = rootMaxX - n.width)
                            "top" -> n.copy(y = rootMinY)
                            "vcenter" -> n.copy(y = rootMinY + (rootSpanH - n.height) / 2f)
                            "bottom" -> n.copy(y = rootMaxY - n.height)
                            else -> n
                        }
                    } else n
                    map[id] = aligned
                }
                page.copy(nodes = map)
            }
        }
    }

    fun distributeSelected(horizontal: Boolean) {
        val ids = _uiState.value.selectedIds
        if (ids.size < 3) return
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val nodes = ids.mapNotNull { page.nodes[it] }.sortedBy { if (horizontal) it.x else it.y }
                val map = page.nodes.toMutableMap()
                if (horizontal) {
                    val min = nodes.first().x
                    val max = nodes.last().x + nodes.last().width
                    val sumW = nodes.sumOf { it.width.toDouble() }.toFloat()
                    val gap = (max - min - sumW) / (nodes.size - 1)
                    var cur = min
                    nodes.forEach { n ->
                        map[n.id] = n.copy(x = cur); cur += n.width + gap
                    }
                } else {
                    val min = nodes.first().y
                    val max = nodes.last().y + nodes.last().height
                    val sumH = nodes.sumOf { it.height.toDouble() }.toFloat()
                    val gap = (max - min - sumH) / (nodes.size - 1)
                    var cur = min
                    nodes.forEach { n ->
                        map[n.id] = n.copy(y = cur); cur += n.height + gap
                    }
                }
                page.copy(nodes = map)
            }
        }
    }

    // ---- Components & Tokens ----
    fun createComponentFromSelected() {
        val sel = getSelectedNode() ?: return
        val comp = ComponentDef(
            name = sel.name,
            category = sel.type.label,
            rootNode = sel.copy(id = newId("cmpn"), parentId = null, x = 0f, y = 0f, childrenIds = emptyList())
        )
        mutateDocument { it.copy(components = it.components + comp) }
        emitToast("Saved component: ${comp.name}")
    }

    fun insertComponentInstance(comp: ComponentDef, variantName: String) {
        val variant = comp.variants.firstOrNull { it.name == variantName } ?: comp.variants.firstOrNull()
        val id = newId("inst")
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val frame = page.rootIds.firstOrNull()?.let { page.nodes[it] }
                val instance = comp.rootNode.copy(
                    id = id,
                    name = "${comp.name} ($variantName)",
                    parentId = frame?.id,
                    x = 32f,
                    y = 140f,
                    componentId = comp.id,
                    variantName = variantName,
                    fill = if (variant != null) comp.rootNode.fill.copy(type = FillType.SOLID, colorHex = variant.fillHex) else comp.rootNode.fill,
                    stroke = if (variant != null && variant.strokeHex.isNotBlank()) StrokeStyle(true, variant.strokeHex, 1.5f) else comp.rootNode.stroke,
                    textStyle = comp.rootNode.textStyle?.copy(colorHex = variant?.textHex ?: "#FFFFFF")
                )
                val map = page.nodes.toMutableMap()
                map[id] = instance
                if (frame != null) map[frame.id] = frame.copy(childrenIds = frame.childrenIds + id)
                page.copy(nodes = map, rootIds = if (frame == null) page.rootIds + id else page.rootIds)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(id), activeDrawer = StudioDrawer.NONE)
        emitToast("Inserted ${comp.name}")
    }

    fun addColorToken(name: String, hex: String) = mutateDocument { doc ->
        doc.copy(designSystem = doc.designSystem.copy(colorTokens = doc.designSystem.colorTokens + ColorToken(name = name, hex = hex)))
    }

    fun addSpacingToken(name: String, value: Float) = mutateDocument { doc ->
        doc.copy(designSystem = doc.designSystem.copy(spacingTokens = doc.designSystem.spacingTokens + SpacingToken(name = name, value = value)))
    }

    // ---- Assets ----
    fun addAssetRecord(asset: AssetEntity) = viewModelScope.launch { repo.upsertAsset(asset) }
    fun deleteAssetRecord(assetId: String) = viewModelScope.launch { repo.deleteAsset(assetId) }

    fun replaceSelectedImage(asset: AssetEntity) {
        updateSelectedNode { it.copy(imageAssetKey = asset.filePath, name = asset.name) }
        emitToast("Replaced image")
    }

    // ---- AI Studio Actions ----
    fun insertGeneratedFrame(frame: DesignNode, children: List<DesignNode>) {
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val map = page.nodes.toMutableMap()
                map[frame.id] = frame
                children.forEach { map[it.id] = it }
                page.copy(nodes = map, rootIds = page.rootIds + frame.id)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(frame.id), activeDrawer = StudioDrawer.NONE)
        emitToast("Generated ${frame.name}")
    }

    fun applyCopyToSelected(newText: String) {
        updateSelectedNode { n ->
            val ts = (n.textStyle ?: TextStyleData(n.name)).copy(content = newText)
            n.copy(textStyle = ts)
        }
        emitToast("Applied UX copy")
    }

    fun applyPaletteTokens(newTokens: List<ColorToken>) {
        mutateDocument { doc ->
            doc.copy(designSystem = doc.designSystem.copy(colorTokens = newTokens))
        }
        emitToast("Applied palette to design tokens")
    }

    fun fixNodeContrast(nodeId: String, suggestedHex: String) {
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                val n = page.nodes[nodeId] ?: return@updateActivePage page
                val ts = n.textStyle ?: return@updateActivePage page
                page.copy(nodes = page.nodes + (nodeId to n.copy(textStyle = ts.copy(colorHex = suggestedHex))))
            }
        }
        emitToast("Contrast fixed ($suggestedHex)")
    }

    // ---- Comments & Annotations ----
    fun addComment(message: String, worldX: Float = 120f, worldY: Float = 140f) {
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                page.copy(comments = page.comments + CommentPin(x = worldX, y = worldY, message = message))
            }
        }
        emitToast("Comment pinned")
    }

    fun replyComment(commentId: String, reply: String) = mutateDocument { doc ->
        doc.updateActivePage { page ->
            page.copy(comments = page.comments.map { if (it.id == commentId) it.copy(replies = it.replies + reply) else it })
        }
    }

    fun toggleResolveComment(commentId: String) = mutateDocument { doc ->
        doc.updateActivePage { page ->
            page.copy(comments = page.comments.map { if (it.id == commentId) it.copy(resolved = !it.resolved) else it })
        }
    }

    fun deleteComment(commentId: String) = mutateDocument { doc ->
        doc.updateActivePage { page ->
            page.copy(comments = page.comments.filterNot { it.id == commentId })
        }
    }

    // ---- Version History Snapshots ----
    fun saveVersionSnapshot(label: String) {
        mutateDocument(recordHistory = false) { doc ->
            val snapshotJson = DocumentJsonCodec.encode(doc.copy(versions = emptyList()), pretty = false)
            val snap = VersionSnapshot(
                label = label,
                pageJson = snapshotJson,
                frameCount = doc.pages.sumOf { it.rootIds.size },
                nodeCount = doc.pages.sumOf { it.nodes.size }
            )
            doc.copy(versions = (doc.versions + snap).takeLast(20))
        }
        emitToast("Saved snapshot: $label")
    }

    fun restoreVersionSnapshot(snap: VersionSnapshot) {
        runCatching { DocumentJsonCodec.decode(snap.pageJson) }.onSuccess { restored ->
            pushUndoSnapshot()
            val merged = restored.copy(
                id = _uiState.value.document.id,
                versions = _uiState.value.document.versions,
                updatedAt = System.currentTimeMillis()
            )
            _uiState.value = _uiState.value.copy(
                document = merged,
                selectedIds = setOfNotNull(merged.activePage.rootIds.firstOrNull())
            )
            scheduleAutoSave()
            emitToast("Restored: ${snap.label}")
        }.onFailure {
            emitToast("Snapshot could not be restored")
        }
    }

    fun deleteVersionSnapshot(snapId: String) = mutateDocument(recordHistory = false) { doc ->
        doc.copy(versions = doc.versions.filterNot { it.id == snapId })
    }

    // ---- Vector Pen / Pencil & Boolean Engine ----
    fun commitVectorNode(node: DesignNode) {
        mutateDocument { doc ->
            doc.updateActivePage { page ->
                page.copy(
                    nodes = page.nodes + (node.id to node),
                    rootIds = page.rootIds + node.id
                )
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(node.id))
        emitToast("Added ${node.name}")
    }

    fun applyBooleanOp(opType: BooleanOpType) {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.size < 2) {
            emitToast("Select 2+ shapes for ${opType.label}")
            return
        }
        val doc = _uiState.value.document
        val page = doc.activePage
        val resultNode = VectorEngine.applyBooleanOperation(page, ids, opType)
        if (resultNode == null) {
            emitToast("${opType.label} failed on selected shapes")
            return
        }
        mutateDocument { d ->
            d.updateActivePage { p ->
                val nodes = p.nodes.toMutableMap()
                ids.forEach { oldId ->
                    val old = nodes.remove(oldId)
                    old?.parentId?.let { pid ->
                        nodes[pid]?.let { parent ->
                            nodes[pid] = parent.copy(childrenIds = parent.childrenIds.filterNot { it == oldId })
                        }
                    }
                }
                nodes[resultNode.id] = resultNode
                val newRoots = p.rootIds.filterNot { it in ids }.toMutableList()
                val pid = resultNode.parentId
                if (pid != null) {
                    nodes[pid]?.let { parent ->
                        nodes[pid] = parent.copy(childrenIds = parent.childrenIds + resultNode.id)
                    }
                } else {
                    newRoots.add(resultNode.id)
                }
                p.copy(nodes = nodes, rootIds = newRoots)
            }
        }
        _uiState.value = _uiState.value.copy(selectedIds = setOf(resultNode.id))
        emitToast("Applied ${opType.label}")
    }

    // ---- Figma-Style Variables & Modes ----
    fun updateVariableCollections(collections: List<VariableCollection>) {
        mutateDocument { doc ->
            doc.copy(designSystem = doc.designSystem.copy(variableCollections = collections))
        }
    }

    fun applyVariableToSelected(variable: DesignVariable, modeValue: String) {
        if (_uiState.value.selectedIds.isEmpty()) {
            emitToast("Select a layer first")
            return
        }
        updateSelectedNode { node ->
            when (variable.type) {
                VariableType.COLOR -> {
                    if (node.type == NodeType.TEXT && node.textStyle != null) {
                        node.copy(textStyle = node.textStyle.copy(colorHex = modeValue))
                    } else {
                        node.copy(fill = node.fill.copy(type = FillType.SOLID, colorHex = modeValue))
                    }
                }
                VariableType.NUMBER -> {
                    val num = modeValue.toFloatOrNull() ?: 12f
                    val lowName = variable.name.lowercase()
                    when {
                        "gap" in lowName || "space" in lowName -> node.copy(autoLayout = node.autoLayout.copy(spacing = num.coerceIn(0f, 120f)))
                        "pad" in lowName -> node.copy(autoLayout = node.autoLayout.copy(padding = com.example.core.model.PaddingValuesData.all(num.coerceIn(0f, 120f))))
                        "font" in lowName || "text" in lowName -> node.copy(textStyle = node.textStyle?.copy(fontSize = num.coerceIn(8f, 96f)))
                        else -> node.copy(cornerRadius = CornerRadius.all(num.coerceIn(0f, 120f)))
                    }
                }
                VariableType.STRING -> {
                    node.copy(textStyle = (node.textStyle ?: TextStyleData(node.name)).copy(content = modeValue))
                }
                VariableType.BOOLEAN -> {
                    node.copy(visible = modeValue.equals("true", true))
                }
            }
        }
        emitToast("Applied ${variable.name} = $modeValue")
    }

    // ---- Export ----
    fun exportSelectedOrAll(context: Context, format: ExportImageFormat, scale: Int, transparentBg: Boolean, allFrames: Boolean) {
        viewModelScope.launch {
            val doc = _uiState.value.document
            val page = doc.activePage
            val targetFrame = if (allFrames) {
                page.rootIds.firstOrNull()?.let { page.nodes[it] }
            } else {
                val sel = _uiState.value.selectedIds.firstOrNull()?.let { AutoLayoutEngine.rootFrameId(it, page) }
                (sel ?: page.rootIds.firstOrNull())?.let { page.nodes[it] }
            }
            if (targetFrame == null) {
                emitToast("No frame available to export")
                return@launch
            }
            if (allFrames && format == ExportImageFormat.PDF) {
                runCatching {
                    val file = ExportEngine.exportAllFramesPdf(context, doc, transparentBg)
                    ExportEngine.shareFile(context, file, format.mimeType, "Export ${doc.name} PDF")
                    emitToast("Exported ${file.name}")
                }.onFailure {
                    emitToast("PDF export failed: ${it.message}")
                }
                return@launch
            }
            val effectiveFmt = if (allFrames && format in listOf(ExportImageFormat.PNG, ExportImageFormat.JPG, ExportImageFormat.WEBP)) ExportImageFormat.ZIP else format
            runCatching {
                val file: File = ExportEngine.exportFrameToFile(context, doc, targetFrame, effectiveFmt, scale, transparentBg)
                ExportEngine.shareFile(context, file, effectiveFmt.mimeType, "Export ${doc.name}")
                emitToast("Exported ${file.name}")
            }.onFailure {
                emitToast("Export failed: ${it.message}")
            }
        }
    }

    fun exportCodeZip(context: Context, format: CodeFormat, files: List<GeneratedFile>) {
        viewModelScope.launch {
            runCatching {
                val zip = ExportEngine.exportCodeZip(context, _uiState.value.document, format, files)
                ExportEngine.shareFile(context, zip, "application/zip", "Export ${format.label} ZIP")
                emitToast("Exported ${zip.name}")
            }.onFailure {
                emitToast("ZIP export failed: ${it.message}")
            }
        }
    }

    private fun defaultNodeForType(
        id: String,
        type: NodeType,
        parentFrame: DesignNode?,
        x: Float,
        y: Float,
        imageKey: String,
        iconName: String,
        svgPath: String
    ): DesignNode {
        val parentId = parentFrame?.id
        val fw = parentFrame?.width ?: 390f
        val fh = parentFrame?.height ?: 844f
        return when (type) {
            NodeType.FRAME -> DesignNode(id = id, name = "Frame", type = type, x = x, y = y, width = 390f, height = 844f, cornerRadius = CornerRadius.all(34f), fill = FillStyle(FillType.SOLID, "#12121A"), stroke = StrokeStyle(true, "#2D2D42", 1.5f), clipContent = true)
            NodeType.TEXT -> DesignNode(id = id, name = "Heading", type = type, parentId = parentId, x = x, y = y, width = 220f, height = 34f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("New Headline", "Space Grotesk", 24f, 700, -0.3f, 28f, TextAlignMode.START, "#F8FAFC"))
            NodeType.BUTTON -> DesignNode(id = id, name = "Button", type = type, parentId = parentId, x = x, y = y, width = 180f, height = 48f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#8B5CF6", "#38BDF8", 120f), textStyle = TextStyleData("Tap Action", "Inter", 14f, 600, 0.2f, 18f, TextAlignMode.CENTER, "#FFFFFF"))
            NodeType.CIRCLE -> DesignNode(id = id, name = "Circle", type = type, parentId = parentId, x = x, y = y, width = 96f, height = 96f, fill = FillStyle(FillType.LINEAR_GRADIENT, "#8B5CF6", "#A78BFA", "#38BDF8", 135f))
            NodeType.LINE -> DesignNode(id = id, name = "Divider", type = type, parentId = parentId, x = x, y = y, width = 240f, height = 16f, fill = FillStyle(FillType.NONE), stroke = StrokeStyle(true, "#475569", 2f))
            NodeType.CARD -> DesignNode(id = id, name = "Glass Card", type = type, parentId = parentId, x = x, y = y, width = 300f, height = 150f, cornerRadius = CornerRadius.all(20f), fill = FillStyle(FillType.SOLID, "#1B1B2A"), stroke = StrokeStyle(true, "#33334B", 1f))
            NodeType.IMAGE -> DesignNode(id = id, name = "Image", type = type, parentId = parentId, x = x, y = y, width = 260f, height = 170f, cornerRadius = CornerRadius.all(18f), imageAssetKey = imageKey)
            NodeType.ICON -> DesignNode(id = id, name = iconName, type = type, parentId = parentId, x = x, y = y, width = 40f, height = 40f, fill = FillStyle(FillType.SOLID, "#A78BFA"), iconName = iconName)
            NodeType.SVG -> DesignNode(id = id, name = "Vector SVG", type = type, parentId = parentId, x = x, y = y, width = 72f, height = 72f, fill = FillStyle(FillType.SOLID, "#38BDF8"), svgPathData = svgPath.ifBlank { "M12,2 L22,12 L12,22 L2,12 Z" })
            NodeType.INPUT -> DesignNode(id = id, name = "Input Field", type = type, parentId = parentId, x = x, y = y, width = 290f, height = 50f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.SOLID, "#181824"), stroke = StrokeStyle(true, "#33334B", 1f), placeholderText = "Enter value...")
            NodeType.NAV_BAR -> DesignNode(id = id, name = "Top Nav Bar", type = type, parentId = parentId, x = 0f, y = 0f, width = fw, height = 64f, fill = FillStyle(FillType.SOLID, "#12121C"), textStyle = TextStyleData("Screen Title", "Space Grotesk", 20f, 700), iconName = "Notifications")
            NodeType.BOTTOM_NAV -> DesignNode(id = id, name = "Bottom Nav", type = type, parentId = parentId, x = 0f, y = (fh - 76f).coerceAtLeast(0f), width = fw, height = 76f, fill = FillStyle(FillType.SOLID, "#12121C"), stroke = StrokeStyle(true, "#2A2A3F", 1f), items = listOf("Home", "Explore", "Cards", "Profile"))
            NodeType.TABS -> DesignNode(id = id, name = "Tabs", type = type, parentId = parentId, x = x, y = y, width = 300f, height = 42f, cornerRadius = CornerRadius.all(12f), fill = FillStyle(FillType.SOLID, "#181824"), items = listOf("Overview", "Details", "Code"))
            NodeType.LIST -> DesignNode(id = id, name = "List View", type = type, parentId = parentId, x = x, y = y, width = 320f, height = 190f, cornerRadius = CornerRadius.all(18f), fill = FillStyle(FillType.SOLID, "#161622"), stroke = StrokeStyle(true, "#2A2A3F", 1f), items = listOf("Item One|+$120|Today", "Item Two|-$45|Yesterday", "Item Three|+$80|Dec 26"))
            NodeType.CHECKBOX -> DesignNode(id = id, name = "Checkbox", type = type, parentId = parentId, x = x, y = y, width = 220f, height = 34f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Accept terms", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1"))
            NodeType.RADIO -> DesignNode(id = id, name = "Radio Button", type = type, parentId = parentId, x = x, y = y, width = 220f, height = 34f, fill = FillStyle(FillType.NONE), textStyle = TextStyleData("Select option", "Inter", 14f, 400, 0f, 18f, TextAlignMode.START, "#CBD5E1"))
            NodeType.SWITCH -> DesignNode(id = id, name = "Toggle Switch", type = type, parentId = parentId, x = x, y = y, width = 290f, height = 50f, cornerRadius = CornerRadius.all(14f), fill = FillStyle(FillType.SOLID, "#181824"), textStyle = TextStyleData("Notifications", "Inter", 14f, 500, 0f, 18f, TextAlignMode.START, "#F1F5F9"))
            NodeType.SLIDER -> DesignNode(id = id, name = "Slider", type = type, parentId = parentId, x = x, y = y, width = 260f, height = 40f, fill = FillStyle(FillType.SOLID, "#8B5CF6"), sliderValue = 0.65f)
            else -> DesignNode(id = id, name = "Rectangle", type = NodeType.RECTANGLE, parentId = parentId, x = x, y = y, width = 160f, height = 100f, cornerRadius = CornerRadius.all(16f), fill = FillStyle(FillType.SOLID, "#252538"), stroke = StrokeStyle(true, "#3C3C58", 1f))
        }
    }
}
