package com.example.prototype

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.canvas.RenderDesignNode
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.InteractionActionType
import com.example.core.model.NodeType
import com.example.core.model.TransitionType
import com.example.core_ui.GlassContainer
import com.example.core_ui.GlassIconButton
import com.example.core_ui.StatusPill
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay

@Composable
fun PrototypePlayerScreen(
    document: DesignDocument,
    initialFrameId: String?,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val page = document.activePage
    val primaryFrames = remember(page) { page.rootIds.mapNotNull { page.nodes[it] }.filter { !it.isOverlay } }
    val startId = initialFrameId?.takeIf { page.nodes.containsKey(it) && page.nodes[it]?.isOverlay == false }
        ?: primaryFrames.firstOrNull()?.id
        ?: page.rootIds.firstOrNull()

    val backStack = remember { mutableStateListOf<String>() }
    var currentFrameId by remember { mutableStateOf(startId) }
    var activeOverlayId by remember { mutableStateOf<String?>(null) }
    var currentTransition by remember { mutableStateOf(TransitionType.SLIDE_LEFT) }
    var showHotspotHint by remember { mutableStateOf(false) }

    val checkedState = remember { mutableStateMapOf<String, Boolean>() }
    val sliderState = remember { mutableStateMapOf<String, Float>() }
    val tabState = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(showHotspotHint) {
        if (showHotspotHint) {
            delay(500)
            showHotspotHint = false
        }
    }

    fun triggerInteraction(node: DesignNode) {
        val inter = node.interaction
        if (inter != null) {
            currentTransition = inter.transition
            when (inter.action) {
                InteractionActionType.NAVIGATE -> {
                    val target = inter.targetFrameId ?: return
                    if (page.nodes.containsKey(target)) {
                        activeOverlayId = null
                        currentFrameId?.let { backStack.add(it) }
                        currentFrameId = target
                    }
                }
                InteractionActionType.OVERLAY -> {
                    val target = inter.targetFrameId ?: return
                    if (page.nodes.containsKey(target)) activeOverlayId = target
                }
                InteractionActionType.BACK -> {
                    if (activeOverlayId != null) {
                        activeOverlayId = null
                    } else if (backStack.isNotEmpty()) {
                        currentFrameId = backStack.removeAt(backStack.lastIndex)
                    }
                }
                InteractionActionType.TOGGLE_STATE -> {
                    val curr = checkedState[node.id] ?: node.checked
                    checkedState[node.id] = !curr
                }
            }
            return
        }
        // Native interactive controls in preview
        when (node.type) {
            NodeType.SWITCH, NodeType.CHECKBOX, NodeType.RADIO -> {
                checkedState[node.id] = !(checkedState[node.id] ?: node.checked)
            }
            NodeType.TABS, NodeType.BOTTOM_NAV -> {
                val count = node.items.size.coerceAtLeast(3)
                val cur = tabState[node.id] ?: node.selectedIndex
                tabState[node.id] = (cur + 1) % count
            }
            else -> showHotspotHint = true
        }
    }

    val currentFrame = currentFrameId?.let { page.nodes[it] }
    val overlayFrame = activeOverlayId?.let { page.nodes[it] }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Floating Player Header
        GlassContainer(
            shape = RoundedCornerShape(16.dp),
            elevated = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(Icons.Default.Close, "Exit preview", onClose)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text(currentFrame?.name ?: "Prototype Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("${document.name} · Interactive Flow", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                StatusPill("LIVE", AccentCyan)
                GlassIconButton(Icons.Default.Replay, "Restart prototype", {
                    backStack.clear()
                    activeOverlayId = null
                    currentFrameId = startId
                    checkedState.clear()
                    sliderState.clear()
                    tabState.clear()
                })
            }
        }

        // Viewport rendering active frame scaled cleanly to device
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showHotspotHint = true },
            contentAlignment = Alignment.Center
        ) {
            if (currentFrame == null) {
                Text("No frames to preview yet", style = MaterialTheme.typography.titleMedium, color = TextMuted)
            } else {
                val availWidth = maxWidth
                val fitScaleX = availWidth.value / currentFrame.width
                val fitScaleY = maxHeight.value / currentFrame.height
                val fitScale = minOf(fitScaleX, fitScaleY, 1.25f)

                AnimatedContent(
                    targetState = currentFrame,
                    transitionSpec = {
                        when (currentTransition) {
                            TransitionType.INSTANT -> fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            TransitionType.FADE, TransitionType.SMART_ANIMATE ->
                                fadeIn(tween(280)) togetherWith fadeOut(tween(260))
                            TransitionType.SLIDE_LEFT ->
                                (slideInHorizontally(tween(300)) { it } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(200)))
                            TransitionType.SLIDE_RIGHT ->
                                (slideInHorizontally(tween(300)) { -it } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(200)))
                            TransitionType.SLIDE_UP ->
                                (slideInVertically(tween(300)) { it } + fadeIn(tween(200))) togetherWith fadeOut(tween(200))
                        }
                    },
                    label = "proto_screen"
                ) { frame ->
                    Box(
                        modifier = Modifier
                            .size((frame.width * fitScale).dp, (frame.height * fitScale).dp)
                            .clip(RoundedCornerShape((frame.cornerRadius.uniform * fitScale).dp))
                    ) {
                        val contentBox: @Composable () -> Unit = {
                            Box(
                                modifier = Modifier
                                    .size(frame.width.dp, frame.height.dp)
                                    .graphicsLayer {
                                        this.scaleX = fitScale
                                        this.scaleY = fitScale
                                        transformOrigin = TransformOrigin(0f, 0f)
                                    }
                            ) {
                                RenderDesignNode(
                                    node = frame.copy(x = 0f, y = 0f),
                                    page = page,
                                    overrideChecked = checkedState,
                                    overrideSliders = sliderState,
                                    overrideTabs = tabState
                                )
                                // Interactive hit targets overlaid on children
                                InteractiveHotspotsOverlay(
                                    container = frame,
                                    page = page,
                                    showHint = showHotspotHint,
                                    onTapNode = ::triggerInteraction,
                                    onSlideNode = { node, frac -> sliderState[node.id] = frac }
                                )
                            }
                        }
                        if (frame.scrollable) {
                            Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                contentBox()
                            }
                        } else {
                            contentBox()
                        }
                    }
                }

                // Overlay Screen (modal / bottom sheet)
                androidx.compose.animation.AnimatedVisibility(
                    visible = overlayFrame != null,
                    enter = fadeIn(tween(220)) + slideInVertically(tween(280)) { it / 2 },
                    exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 2 }
                ) {
                    overlayFrame?.let { ov ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.58f))
                                .clickable { activeOverlayId = null },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val ovScale = minOf(availWidth.value / ov.width, 1f)
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .size((ov.width * ovScale).dp, (ov.height * ovScale).dp)
                                    .clickable(enabled = false) {}
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(ov.width.dp, ov.height.dp)
                                        .graphicsLayer {
                                            this.scaleX = ovScale
                                            this.scaleY = ovScale
                                            transformOrigin = TransformOrigin(0f, 0f)
                                        }
                                ) {
                                    RenderDesignNode(
                                        node = ov.copy(x = 0f, y = 0f),
                                        page = page,
                                        overrideChecked = checkedState,
                                        overrideSliders = sliderState,
                                        overrideTabs = tabState
                                    )
                                    InteractiveHotspotsOverlay(
                                        container = ov,
                                        page = page,
                                        showHint = showHotspotHint,
                                        onTapNode = ::triggerInteraction,
                                        onSlideNode = { node, frac -> sliderState[node.id] = frac }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveHotspotsOverlay(
    container: DesignNode,
    page: DesignPage,
    showHint: Boolean,
    onTapNode: (DesignNode) -> Unit,
    onSlideNode: (DesignNode, Float) -> Unit
) {
    container.childrenIds.forEach { cid ->
        val child = page.nodes[cid] ?: return@forEach
        if (!child.visible) return@forEach
        val isInteractive = child.interaction != null || child.type in listOf(
            NodeType.SWITCH, NodeType.CHECKBOX, NodeType.RADIO, NodeType.SLIDER, NodeType.TABS, NodeType.BOTTOM_NAV
        )
        Box(
            modifier = Modifier
                .offset(child.x.dp, child.y.dp)
                .size(child.width.dp, child.height.dp)
                .let { m ->
                    if (showHint && child.interaction != null) {
                        m.background(AccentVioletBright.copy(alpha = 0.25f), RoundedCornerShape(child.cornerRadius.uniform.dp))
                    } else m
                }
                .let { m ->
                    if (child.type == NodeType.SLIDER) {
                        m.pointerInput(child.id) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSlideNode(child, frac)
                            }
                        }
                    } else if (isInteractive) {
                        m.clickable { onTapNode(child) }
                    } else m
                }
        ) {
            if (child.childrenIds.isNotEmpty()) {
                InteractiveHotspotsOverlay(child, page, showHint, onTapNode, onSlideNode)
            }
        }
    }
}
