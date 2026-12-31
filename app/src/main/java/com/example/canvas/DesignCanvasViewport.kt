package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.vector_engine.VectorEngine
import com.example.core.layout.AutoLayoutEngine
import com.example.core.model.DesignDocument
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.EditorTool
import com.example.core.model.NodeType
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.AccentVioletBright
import com.example.ui.theme.CanvasCharcoal
import com.example.ui.theme.GuideMagenta
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PanelObsidian
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.parseHexColor
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class SmartGuideLine(val isVertical: Boolean, val worldPos: Float)

/**
 * Infinite expandable design canvas with zoom/pan, dynamic rulers, adaptive snap grid,
 * smart alignment guides, direct drag/resize/rotate handles, and prototype wiring overlay.
 */
@Composable
fun DesignCanvasViewport(
    document: DesignDocument,
    activeTool: EditorTool,
    selectedIds: Set<String>,
    zoom: Float,
    pan: Offset,
    showGrid: Boolean,
    showRulers: Boolean,
    snapToGrid: Boolean,
    showSmartGuides: Boolean,
    gridSize: Int,
    gridStyle: String = "DOTS",
    canvasBgHex: String = "#101018",
    showFrameLabels: Boolean = true,
    devMode: Boolean = false,
    showComments: Boolean = true,
    onZoomPanChange: (Float, Offset) -> Unit,
    onSelectNode: (String?, Boolean) -> Unit,
    onBeginInteraction: () -> Unit,
    onMoveSelected: (dx: Float, dy: Float, snapGuidesOut: (List<SmartGuideLine>) -> Unit) -> Unit,
    onResizeNode: (nodeId: String, newX: Float, newY: Float, newW: Float, newH: Float) -> Unit,
    onRotateNode: (nodeId: String, newRotation: Float) -> Unit,
    onDoubleTapNode: (DesignNode) -> Unit,
    onCanvasCreateAt: (worldX: Float, worldY: Float) -> Unit,
    onAddGuide: (isHorizontal: Boolean, worldPos: Float) -> Unit,
    onDropCommentAt: (worldX: Float, worldY: Float) -> Unit = { _, _ -> },
    onClickCommentPin: () -> Unit = {},
    onCommitVectorNode: (DesignNode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val page = document.activePage
    val density = LocalDensity.current.density
    val rulerDp = if (showRulers) 22.dp else 0.dp
    val rulerPx = if (showRulers) rulerDp.value * density else 0f

    var smartGuides by remember { mutableStateOf<List<SmartGuideLine>>(emptyList()) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val penPoints = remember { mutableStateListOf<Offset>() }
    val pencilPoints = remember { mutableStateListOf<Offset>() }
    val isCheckerLight = canvasBgHex == "CHECKER_LIGHT"
    val isCheckerDark = canvasBgHex == "CHECKER_DARK"
    val bgColor = remember(canvasBgHex) {
        when (canvasBgHex) {
            "CHECKER_LIGHT" -> Color(0xFFE5E7EB)
            "CHECKER_DARK" -> Color(0xFF1F2430)
            else -> parseHexColor(canvasBgHex, CanvasCharcoal)
        }
    }
    val gridInk = remember(bgColor, isCheckerLight) {
        val lum = 0.2126f * bgColor.red + 0.7152f * bgColor.green + 0.0722f * bgColor.blue
        if (isCheckerLight || lum > 0.55f) Color.Black else Color.White
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .onSizeChanged { viewportSize = it }
    ) {
        // 1. Background Grid + Pan/Zoom + Tap gesture layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activeTool, zoom, pan) {
                    detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                        val newZoom = (zoom * gestureZoom).coerceIn(0.18f, 4.0f)
                        val zoomFactor = newZoom / zoom
                        val newPan = if (gestureZoom != 1f) {
                            Offset(
                                x = centroid.x - (centroid.x - pan.x) * zoomFactor + gesturePan.x,
                                y = centroid.y - (centroid.y - pan.y) * zoomFactor + gesturePan.y
                            )
                        } else {
                            pan + gesturePan
                        }
                        onZoomPanChange(newZoom, newPan)
                    }
                }
                .pointerInput(activeTool, page, zoom, pan, density, snapToGrid, gridSize) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val worldX = (tapOffset.x - pan.x) / (zoom * density)
                            val worldY = (tapOffset.y - pan.y) / (zoom * density)
                            if (activeTool == EditorTool.PEN) {
                                val sx = if (snapToGrid) (worldX / gridSize).roundToInt() * gridSize.toFloat() else worldX
                                val sy = if (snapToGrid) (worldY / gridSize).roundToInt() * gridSize.toFloat() else worldY
                                val pt = Offset(sx, sy)
                                // Close path if tapping near the first anchor point
                                if (penPoints.size >= 3) {
                                    val first = penPoints.first()
                                    val dist = kotlin.math.hypot(pt.x - first.x, pt.y - first.y)
                                    if (dist < (22f / zoom.coerceAtLeast(0.4f))) {
                                        VectorEngine.buildPenNode(penPoints.toList(), closed = true)?.let {
                                            onCommitVectorNode(it.node)
                                        }
                                        penPoints.clear()
                                        return@detectTapGestures
                                    }
                                }
                                penPoints.add(pt)
                                return@detectTapGestures
                            }
                            if (activeTool == EditorTool.COMMENT) {
                                onDropCommentAt(worldX, worldY)
                                return@detectTapGestures
                            }
                            if (activeTool in listOf(
                                    EditorTool.FRAME,
                                    EditorTool.RECT,
                                    EditorTool.CIRCLE,
                                    EditorTool.LINE,
                                    EditorTool.TEXT,
                                    EditorTool.BUTTON,
                                    EditorTool.IMAGE
                                )
                            ) {
                                val sx = if (snapToGrid) (worldX / gridSize).roundToInt() * gridSize.toFloat() else worldX
                                val sy = if (snapToGrid) (worldY / gridSize).roundToInt() * gridSize.toFloat() else worldY
                                onCanvasCreateAt(sx, sy)
                                return@detectTapGestures
                            }
                            if (activeTool == EditorTool.HAND || activeTool == EditorTool.PENCIL) return@detectTapGestures
                            val hit = hitTestNode(page, worldX, worldY)
                            onSelectNode(hit?.id, false)
                        },
                        onDoubleTap = { tapOffset ->
                            val worldX = (tapOffset.x - pan.x) / (zoom * density)
                            val worldY = (tapOffset.y - pan.y) / (zoom * density)
                            val hit = hitTestNode(page, worldX, worldY)
                            if (hit != null) {
                                onSelectNode(hit.id, false)
                                onDoubleTapNode(hit)
                            }
                        }
                    )
                }
        ) {
            // Adaptive grid + optional transparency checkerboard canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (isCheckerLight || isCheckerDark) {
                    val cell = (16f * density).coerceAtLeast(10f)
                    val c1 = if (isCheckerLight) Color(0xFFFFFFFF) else Color(0xFF282D3B)
                    val c2 = if (isCheckerLight) Color(0xFFD9DEE6) else Color(0xFF1B1F2A)
                    var y = 0f
                    var row = 0
                    while (y < size.height) {
                        var x = 0f
                        var col = 0
                        while (x < size.width) {
                            drawRect(
                                color = if ((row + col) % 2 == 0) c1 else c2,
                                topLeft = Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(cell, cell)
                            )
                            x += cell
                            col++
                        }
                        y += cell
                        row++
                    }
                }
                if (showGrid) {
                    val stepWorld = when {
                        zoom < 0.35f -> gridSize * 8f
                        zoom < 0.7f -> gridSize * 4f
                        zoom < 1.3f -> gridSize * 2f
                        else -> gridSize.toFloat()
                    }
                    val stepPx = stepWorld * zoom * density
                    if (stepPx >= 12f) {
                        val startX = ((pan.x % stepPx) + stepPx) % stepPx
                        val startY = ((pan.y % stepPx) + stepPx) % stepPx
                        val alpha = if (zoom > 0.9f) 0.11f else 0.06f
                        when (gridStyle) {
                            "LINES" -> {
                                var x = startX
                                while (x < size.width) {
                                    drawLine(gridInk.copy(alpha = alpha * 0.65f), Offset(x, 0f), Offset(x, size.height), 1f)
                                    x += stepPx
                                }
                                var y = startY
                                while (y < size.height) {
                                    drawLine(gridInk.copy(alpha = alpha * 0.65f), Offset(0f, y), Offset(size.width, y), 1f)
                                    y += stepPx
                                }
                            }
                            "CROSS" -> {
                                val arm = 3.5f
                                var x = startX
                                while (x < size.width) {
                                    var y = startY
                                    while (y < size.height) {
                                        drawLine(gridInk.copy(alpha = alpha), Offset(x - arm, y), Offset(x + arm, y), 1f)
                                        drawLine(gridInk.copy(alpha = alpha), Offset(x, y - arm), Offset(x, y + arm), 1f)
                                        y += stepPx
                                    }
                                    x += stepPx
                                }
                            }
                            else -> {
                                var x = startX
                                while (x < size.width) {
                                    var y = startY
                                    while (y < size.height) {
                                        drawCircle(
                                            color = gridInk.copy(alpha = alpha),
                                            radius = if (zoom > 1.2f) 1.6f else 1.2f,
                                            center = Offset(x, y)
                                        )
                                        y += stepPx
                                    }
                                    x += stepPx
                                }
                            }
                        }
                    }
                }

                // Origin crosshairs
                val originX = pan.x
                val originY = pan.y
                drawLine(gridInk.copy(alpha = 0.08f), Offset(originX, 0f), Offset(originX, size.height), 1f)
                drawLine(gridInk.copy(alpha = 0.08f), Offset(0f, originY), Offset(size.width, originY), 1f)
            }

            // 2. Transformed World Space Layer
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = pan.x
                        translationY = pan.y
                        scaleX = zoom
                        scaleY = zoom
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    }
            ) {
                // Viewport culling bounds (with generous margin for shadows/labels)
                val hasBounds = viewportSize.width > 0 && viewportSize.height > 0
                val padWorld = 180f / zoom.coerceAtLeast(0.25f)
                val visMinX = if (hasBounds) (-pan.x) / (zoom * density) - padWorld else -99999f
                val visMinY = if (hasBounds) (-pan.y) / (zoom * density) - padWorld else -99999f
                val visMaxX = if (hasBounds) (viewportSize.width - pan.x) / (zoom * density) + padWorld else 99999f
                val visMaxY = if (hasBounds) (viewportSize.height - pan.y) / (zoom * density) + padWorld else 99999f

                page.rootIds.forEach { rootId ->
                    val frame = page.nodes[rootId] ?: return@forEach
                    if (!frame.visible) return@forEach
                    val isSelected = selectedIds.contains(frame.id)
                    val inView = isSelected || (
                        frame.x + frame.width >= visMinX &&
                            frame.x <= visMaxX &&
                            frame.y + frame.height >= visMinY &&
                            frame.y <= visMaxY
                        )
                    if (!inView) return@forEach

                    // Frame name badge floating above artboard
                    if (showFrameLabels) {
                        Text(
                            text = when {
                                frame.isSection -> "▣ ${frame.name}"
                                frame.isOverlay -> "◈ ${frame.name} (Overlay)"
                                else -> frame.name
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (11f / zoom.coerceAtLeast(0.45f)).coerceIn(10f, 22f).sp,
                            color = if (selectedIds.contains(frame.id)) AccentVioletBright else TextMuted,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.offset(frame.x.dp, (frame.y - 22f / zoom.coerceAtLeast(0.55f)).dp)
                        )
                    }

                    RenderDesignNode(
                        node = frame,
                        page = page,
                        modifier = Modifier.offset(frame.x.dp, frame.y.dp)
                    )
                }

                // User guides (cyan dashed lines)
                Canvas(modifier = Modifier.size(4000.dp)) {
                    page.guidesHorizontal.forEach { gy ->
                        val py = gy * density
                        drawLine(
                            color = AccentCyan.copy(alpha = 0.7f),
                            start = Offset(-2000f * density, py),
                            end = Offset(4000f * density, py),
                            strokeWidth = 1.5f / zoom,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    }
                    page.guidesVertical.forEach { gx ->
                        val px = gx * density
                        drawLine(
                            color = AccentCyan.copy(alpha = 0.7f),
                            start = Offset(px, -2000f * density),
                            end = Offset(px, 4000f * density),
                            strokeWidth = 1.5f / zoom,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                        )
                    }
                    // Smart alignment guides while dragging
                    if (showSmartGuides) {
                        smartGuides.forEach { g ->
                            if (g.isVertical) {
                                val px = g.worldPos * density
                                drawLine(GuideMagenta, Offset(px, -2000f * density), Offset(px, 4000f * density), strokeWidth = 1.6f / zoom)
                            } else {
                                val py = g.worldPos * density
                                drawLine(GuideMagenta, Offset(-2000f * density, py), Offset(4000f * density, py), strokeWidth = 1.6f / zoom)
                            }
                        }
                    }

                    // Prototype wiring overlay
                    if (activeTool == EditorTool.PROTOTYPE) {
                        page.nodes.values.forEach { src ->
                            val targetId = src.interaction?.targetFrameId ?: return@forEach
                            val dst = page.nodes[targetId] ?: return@forEach
                            val (sx, sy) = AutoLayoutEngine.absolutePosition(src.id, page)
                            val start = Offset((sx + src.width) * density, (sy + src.height / 2f) * density)
                            val end = Offset(dst.x * density, (dst.y + dst.height * 0.25f) * density)
                            val ctrlOffset = maxOf(80f * density, abs(end.x - start.x) * 0.45f)
                            val path = Path().apply {
                                moveTo(start.x, start.y)
                                cubicTo(start.x + ctrlOffset, start.y, end.x - ctrlOffset, end.y, end.x, end.y)
                            }
                            drawPath(path, color = AccentVioletBright, style = Stroke(width = 3f / zoom, cap = StrokeCap.Round))
                            drawCircle(AccentVioletBright, radius = 6f / zoom, center = start)
                            drawCircle(AccentCyan, radius = 7f / zoom, center = end)
                        }
                    }
                }

                // Selection Bounding Boxes + Drag + Resize + Rotate Handles
                selectedIds.forEach { selId ->
                    val selNode = page.nodes[selId] ?: return@forEach
                    val (absX, absY) = AutoLayoutEngine.absolutePosition(selId, page)
                    SelectionOverlayBox(
                        node = selNode,
                        absX = absX,
                        absY = absY,
                        zoom = zoom,
                        isPrimary = selectedIds.size == 1,
                        devMode = devMode,
                        allowDirectDrag = activeTool == EditorTool.SELECT,
                        onBeginDrag = onBeginInteraction,
                        onDrag = { dx, dy ->
                            onMoveSelected(dx, dy) { guides -> smartGuides = guides }
                        },
                        onDragEnd = { smartGuides = emptyList() },
                        onResize = { newX, newY, newW, newH -> onResizeNode(selId, newX, newY, newW, newH) },
                        onRotate = { deg -> onRotateNode(selId, deg) }
                    )
                }

                // Canvas Comment Pins
                if (showComments) {
                    val inv = 1f / zoom.coerceIn(0.35f, 2.5f)
                    page.comments.forEachIndexed { idx, pin ->
                        Box(
                            modifier = Modifier
                                .offset(pin.x.dp, pin.y.dp)
                                .size((28f * inv).dp)
                                .clip(CircleShape)
                                .background(if (pin.resolved) Color(0xFF10B981) else AccentViolet)
                                .border((1.8f * inv).dp, Color.White, CircleShape)
                                .pointerInput(pin.id) {
                                    detectTapGestures { onClickCommentPin() }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                fontSize = (11f * inv).coerceIn(9f, 18f).sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Freehand Pencil drawing overlay (captures drags only when PENCIL tool is active)
        if (activeTool == EditorTool.PENCIL) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(zoom, pan, density) {
                        detectDragGestures(
                            onDragStart = { start ->
                                pencilPoints.clear()
                                pencilPoints.add(Offset((start.x - pan.x) / (zoom * density), (start.y - pan.y) / (zoom * density)))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val wp = Offset((change.position.x - pan.x) / (zoom * density), (change.position.y - pan.y) / (zoom * density))
                                val last = pencilPoints.lastOrNull()
                                if (last == null || kotlin.math.hypot(wp.x - last.x, wp.y - last.y) >= 2.5f) {
                                    pencilPoints.add(wp)
                                }
                            },
                            onDragEnd = {
                                if (pencilPoints.size >= 2) {
                                    VectorEngine.buildPencilNode(pencilPoints.toList())?.let {
                                        onCommitVectorNode(it.node)
                                    }
                                }
                                pencilPoints.clear()
                            },
                            onDragCancel = { pencilPoints.clear() }
                        )
                    }
            ) {
                if (pencilPoints.size >= 2) {
                    val p = Path().apply {
                        moveTo(pencilPoints[0].x * zoom * density + pan.x, pencilPoints[0].y * zoom * density + pan.y)
                        for (i in 1 until pencilPoints.size) {
                            lineTo(pencilPoints[i].x * zoom * density + pan.x, pencilPoints[i].y * zoom * density + pan.y)
                        }
                    }
                    drawPath(p, color = AccentCyan, style = Stroke(width = 3.5f * density / 2f, cap = StrokeCap.Round))
                }
            }
        }

        // Pen tool live Bezier anchor overlay & Finish/Close/Clear controls
        if (activeTool == EditorTool.PEN && penPoints.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val screenPts = penPoints.map { Offset(it.x * zoom * density + pan.x, it.y * zoom * density + pan.y) }
                if (screenPts.size >= 2) {
                    val p = Path().apply {
                        moveTo(screenPts[0].x, screenPts[0].y)
                        for (i in 1 until screenPts.lastIndex) {
                            val midX = (screenPts[i].x + screenPts[i + 1].x) * 0.5f
                            val midY = (screenPts[i].y + screenPts[i + 1].y) * 0.5f
                            quadraticTo(screenPts[i].x, screenPts[i].y, midX, midY)
                        }
                        lineTo(screenPts.last().x, screenPts.last().y)
                    }
                    drawPath(p, color = AccentVioletBright, style = Stroke(width = 3f, cap = StrokeCap.Round))
                }
                screenPts.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx == 0) AccentCyan else Color.White,
                        radius = if (idx == 0) 7f else 5.5f,
                        center = pt
                    )
                    drawCircle(
                        color = AccentViolet,
                        radius = if (idx == 0) 7f else 5.5f,
                        center = pt,
                        style = Stroke(width = 2f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 160.dp)
                    .background(PanelObsidian.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
                    .border(1.dp, AccentVioletBright.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${penPoints.size} pts",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AccentViolet)
                        .clickable {
                            VectorEngine.buildPenNode(penPoints.toList(), closed = false)?.let {
                                onCommitVectorNode(it.node)
                            }
                            penPoints.clear()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Open Path", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
                if (penPoints.size >= 3) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentCyan)
                            .clickable {
                                VectorEngine.buildPenNode(penPoints.toList(), closed = true)?.let {
                                    onCommitVectorNode(it.node)
                                }
                                penPoints.clear()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Close", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { penPoints.clear() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Clear", fontSize = 11.sp, color = TextPrimary)
                }
            }
        }

        // 3. Dynamic Rulers (tap ruler to drop a cyan guide!)
        if (showRulers) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(zoom, pan, density) {
                        detectTapGestures { pos ->
                            if (pos.y < rulerPx && pos.x > rulerPx) {
                                val wx = (pos.x - pan.x) / (zoom * density)
                                onAddGuide(false, wx)
                            } else if (pos.x < rulerPx && pos.y > rulerPx) {
                                val wy = (pos.y - pan.y) / (zoom * density)
                                onAddGuide(true, wy)
                            }
                        }
                    }
            ) {
                // Top ruler bar
                drawRect(PanelObsidian.copy(alpha = 0.94f), Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width, rulerPx))
                // Left ruler bar
                drawRect(PanelObsidian.copy(alpha = 0.94f), Offset(0f, 0f), androidx.compose.ui.geometry.Size(rulerPx, size.height))
                // Borders
                drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, rulerPx), Offset(size.width, rulerPx), 1f)
                drawLine(Color.White.copy(alpha = 0.1f), Offset(rulerPx, 0f), Offset(rulerPx, size.height), 1f)

                val tickWorld = when {
                    zoom < 0.35f -> 200f
                    zoom < 0.7f -> 100f
                    zoom < 1.5f -> 50f
                    else -> 25f
                }
                val startWorldX = ((-pan.x / (zoom * density)) / tickWorld).toInt() * tickWorld
                var wx = startWorldX
                while (wx * zoom * density + pan.x < size.width) {
                    val sx = wx * zoom * density + pan.x
                    if (sx > rulerPx) {
                        drawLine(TextMuted.copy(alpha = 0.55f), Offset(sx, rulerPx - 8f), Offset(sx, rulerPx), 1f)
                    }
                    wx += tickWorld
                }
                val startWorldY = ((-pan.y / (zoom * density)) / tickWorld).toInt() * tickWorld
                var wy = startWorldY
                while (wy * zoom * density + pan.y < size.height) {
                    val sy = wy * zoom * density + pan.y
                    if (sy > rulerPx) {
                        drawLine(TextMuted.copy(alpha = 0.55f), Offset(rulerPx - 8f, sy), Offset(rulerPx, sy), 1f)
                    }
                    wy += tickWorld
                }
                // Corner square
                drawRect(PanelObsidian, Offset.Zero, androidx.compose.ui.geometry.Size(rulerPx, rulerPx))
            }
        }
    }
}

@Composable
private fun SelectionOverlayBox(
    node: DesignNode,
    absX: Float,
    absY: Float,
    zoom: Float,
    isPrimary: Boolean,
    devMode: Boolean,
    allowDirectDrag: Boolean,
    onBeginDrag: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onResize: (Float, Float, Float, Float) -> Unit,
    onRotate: (Float) -> Unit
) {
    val latestNode by rememberUpdatedState(node)
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnResize by rememberUpdatedState(onResize)
    val latestOnRotate by rememberUpdatedState(onRotate)

    val invScale = (1f / zoom.coerceIn(0.25f, 3.5f))
    val handleSize = (11f * invScale).dp
    val handleTouchSize = (28f * invScale).dp
    val borderWidth = (1.6f * invScale).dp
    val rimColor = if (devMode) AccentCyan else AccentVioletBright

    Box(
        modifier = Modifier
            .zIndex(10f)
            .offset(absX.dp, absY.dp)
            .size(node.width.dp, node.height.dp)
            .graphicsLayer {
                rotationZ = node.rotation
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(node.pivotX.coerceIn(0f, 1f), node.pivotY.coerceIn(0f, 1f))
            }
            .border(borderWidth, rimColor, RoundedCornerShape(2.dp))
            .pointerInput(node.id, node.locked, allowDirectDrag) {
                if (node.locked || !allowDirectDrag) return@pointerInput
                detectDragGestures(
                    onDragStart = { onBeginDrag() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val rawDx = dragAmount.x / density
                        val rawDy = dragAmount.y / density
                        val rot = latestNode.rotation
                        if (rot != 0f) {
                            val rad = Math.toRadians(rot.toDouble())
                            val c = cos(rad).toFloat()
                            val s = sin(rad).toFloat()
                            latestOnDrag(rawDx * c - rawDy * s, rawDx * s + rawDy * c)
                        } else {
                            latestOnDrag(rawDx, rawDy)
                        }
                    }
                )
            }
    ) {
        if (isPrimary && !node.locked && allowDirectDrag) {
            // Dimension badge centered below box
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (22f * invScale).dp)
                    .clip(RoundedCornerShape((5f * invScale).dp))
                    .background(AccentViolet)
                    .padding(horizontal = (6f * invScale).dp, vertical = (2f * invScale).dp)
            ) {
                Text(
                    text = if (devMode) "W:${node.width.roundToInt()} H:${node.height.roundToInt()} R:${node.cornerRadius.uniform.roundToInt()} ${node.fill.colorHex}"
                    else "${node.width.roundToInt()} × ${node.height.roundToInt()}${if (node.rotation != 0f) " · ${node.rotation.roundToInt()}°" else ""}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9.5f * invScale).coerceIn(8f, 20f).sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Rotation handle above top center (generous touch area, never restarts mid-drag!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-28f * invScale).dp)
                    .size(handleTouchSize)
                    .pointerInput(node.id) {
                        var currentRot = 0f
                        detectDragGestures(
                            onDragStart = {
                                currentRot = latestNode.rotation
                                onBeginDrag()
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                currentRot = (currentRot + drag.x * 0.6f) % 360f
                                latestOnRotate(currentRot)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((14f * invScale).dp)
                        .clip(CircleShape)
                        .background(TextPrimary)
                        .border(borderWidth, AccentCyan, CircleShape)
                )
            }

            // Bottom-Right Resize Handle (live state via rememberUpdatedState)
            ResizeCornerHandle(
                touchSize = handleTouchSize,
                visualSize = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = handleTouchSize / 2, y = handleTouchSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val n = latestNode
                                val nw = (n.width + drag.x / density).coerceAtLeast(16f)
                                val nh = (n.height + drag.y / density).coerceAtLeast(8f)
                                latestOnResize(n.x, n.y, nw, nh)
                            }
                        )
                    }
            )
            // Bottom-Left Resize Handle
            ResizeCornerHandle(
                touchSize = handleTouchSize,
                visualSize = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = -handleTouchSize / 2, y = handleTouchSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val n = latestNode
                                val dx = drag.x / density
                                val nw = (n.width - dx).coerceAtLeast(16f)
                                val nx = if (nw > 16f) n.x + dx else n.x
                                val nh = (n.height + drag.y / density).coerceAtLeast(8f)
                                latestOnResize(nx, n.y, nw, nh)
                            }
                        )
                    }
            )
            // Top-Right Resize Handle
            ResizeCornerHandle(
                touchSize = handleTouchSize,
                visualSize = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = handleTouchSize / 2, y = -handleTouchSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val n = latestNode
                                val dy = drag.y / density
                                val nw = (n.width + drag.x / density).coerceAtLeast(16f)
                                val nh = (n.height - dy).coerceAtLeast(8f)
                                val ny = if (nh > 8f) n.y + dy else n.y
                                latestOnResize(n.x, ny, nw, nh)
                            }
                        )
                    }
            )
            // Top-Left Resize Handle
            ResizeCornerHandle(
                touchSize = handleTouchSize,
                visualSize = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = -handleTouchSize / 2, y = -handleTouchSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val n = latestNode
                                val dx = drag.x / density
                                val dy = drag.y / density
                                val nw = (n.width - dx).coerceAtLeast(16f)
                                val nh = (n.height - dy).coerceAtLeast(8f)
                                latestOnResize(
                                    if (nw > 16f) n.x + dx else n.x,
                                    if (nh > 8f) n.y + dy else n.y,
                                    nw,
                                    nh
                                )
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun ResizeCornerHandle(
    touchSize: androidx.compose.ui.unit.Dp,
    visualSize: androidx.compose.ui.unit.Dp,
    borderWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(touchSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .background(Color.White, RoundedCornerShape(2.dp))
                .border(borderWidth, AccentViolet, RoundedCornerShape(2.dp))
        )
    }
}

/**
 * Top-most visible, unlocked node hit test traversing reverse draw order.
 * Supports inverse-rotated hit testing, scaleX/scaleY, and generous padding for thin lines/small icons.
 */
fun hitTestNode(page: DesignPage, worldX: Float, worldY: Float): DesignNode? {
    fun pointInNode(node: DesignNode, nx: Float, ny: Float, wx: Float, wy: Float): Boolean {
        val pad = when {
            node.type == NodeType.LINE -> 16f
            node.width < 32f || node.height < 32f -> 10f
            else -> 2f
        }
        val px = nx + node.width * node.pivotX.coerceIn(0f, 1f)
        val py = ny + node.height * node.pivotY.coerceIn(0f, 1f)
        var lx = wx - px
        var ly = wy - py
        if (node.rotation != 0f) {
            val rad = Math.toRadians((-node.rotation).toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            val rx = lx * c - ly * s
            val ry = lx * s + ly * c
            lx = rx
            ly = ry
        }
        val sx = node.scaleX.coerceAtLeast(0.1f)
        val sy = node.scaleY.coerceAtLeast(0.1f)
        lx /= sx
        ly /= sy
        val localX = lx + node.width * node.pivotX.coerceIn(0f, 1f)
        val localY = ly + node.height * node.pivotY.coerceIn(0f, 1f)
        return localX in (-pad)..(node.width + pad) && localY in (-pad)..(node.height + pad)
    }

    fun searchList(ids: List<String>, offsetX: Float, offsetY: Float): DesignNode? {
        for (i in ids.lastIndex downTo 0) {
            val node = page.nodes[ids[i]] ?: continue
            if (!node.visible || node.locked) continue
            val nx = offsetX + node.x
            val ny = offsetY + node.y
            val inside = pointInNode(node, nx, ny, worldX, worldY)
            if (node.childrenIds.isNotEmpty() && (!node.clipContent || inside)) {
                val childHit = searchList(node.childrenIds, nx, ny)
                if (childHit != null) return childHit
            }
            if (inside) return node
        }
        return null
    }
    return searchList(page.rootIds, 0f, 0f)
}

/**
 * Computes smart alignment snap guides against parent frame and siblings.
 */
fun computeSmartGuides(
    page: DesignPage,
    movingNode: DesignNode,
    proposedX: Float,
    proposedY: Float,
    threshold: Float = 5f
): Triple<Float, Float, List<SmartGuideLine>> {
    val guides = mutableListOf<SmartGuideLine>()
    val parentOffset = movingNode.parentId?.let { AutoLayoutEngine.absolutePosition(it, page) } ?: (0f to 0f)
    val absLeft = parentOffset.first + proposedX
    val absTop = parentOffset.second + proposedY
    val absCx = absLeft + movingNode.width / 2f
    val absCy = absTop + movingNode.height / 2f
    val absRight = absLeft + movingNode.width
    val absBottom = absTop + movingNode.height

    var snapX = proposedX
    var snapY = proposedY

    val siblingIds = movingNode.parentId?.let { page.nodes[it]?.childrenIds } ?: page.rootIds
    val candidatesX = mutableListOf<Float>()
    val candidatesY = mutableListOf<Float>()

    movingNode.parentId?.let { pid ->
        page.nodes[pid]?.let { p ->
            candidatesX.add(parentOffset.first + p.width / 2f)
            candidatesY.add(parentOffset.second + p.height / 2f)
        }
    }

    siblingIds.forEach { sid ->
        if (sid == movingNode.id) return@forEach
        val sib = page.nodes[sid] ?: return@forEach
        val (sx, sy) = AutoLayoutEngine.absolutePosition(sid, page)
        candidatesX.addAll(listOf(sx, sx + sib.width / 2f, sx + sib.width))
        candidatesY.addAll(listOf(sy, sy + sib.height / 2f, sy + sib.height))
    }

    for (cx in candidatesX) {
        if (abs(absLeft - cx) < threshold) {
            snapX = cx - parentOffset.first
            guides.add(SmartGuideLine(true, cx))
            break
        } else if (abs(absCx - cx) < threshold) {
            snapX = cx - parentOffset.first - movingNode.width / 2f
            guides.add(SmartGuideLine(true, cx))
            break
        } else if (abs(absRight - cx) < threshold) {
            snapX = cx - parentOffset.first - movingNode.width
            guides.add(SmartGuideLine(true, cx))
            break
        }
    }
    for (cy in candidatesY) {
        if (abs(absTop - cy) < threshold) {
            snapY = cy - parentOffset.second
            guides.add(SmartGuideLine(false, cy))
            break
        } else if (abs(absCy - cy) < threshold) {
            snapY = cy - parentOffset.second - movingNode.height / 2f
            guides.add(SmartGuideLine(false, cy))
            break
        } else if (abs(absBottom - cy) < threshold) {
            snapY = cy - parentOffset.second - movingNode.height
            guides.add(SmartGuideLine(false, cy))
            break
        }
    }

    return Triple(snapX, snapY, guides)
}
