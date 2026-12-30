package com.example.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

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
    onZoomPanChange: (Float, Offset) -> Unit,
    onSelectNode: (String?, Boolean) -> Unit,
    onBeginInteraction: () -> Unit,
    onMoveSelected: (dx: Float, dy: Float, snapGuidesOut: (List<SmartGuideLine>) -> Unit) -> Unit,
    onResizeNode: (nodeId: String, newX: Float, newY: Float, newW: Float, newH: Float) -> Unit,
    onRotateNode: (nodeId: String, newRotation: Float) -> Unit,
    onDoubleTapNode: (DesignNode) -> Unit,
    onCanvasCreateAt: (worldX: Float, worldY: Float) -> Unit,
    onAddGuide: (isHorizontal: Boolean, worldPos: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val page = document.activePage
    val density = LocalDensity.current.density
    val rulerDp = if (showRulers) 22.dp else 0.dp
    val rulerPx = if (showRulers) rulerDp.value * density else 0f

    var smartGuides by remember { mutableStateOf<List<SmartGuideLine>>(emptyList()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasCharcoal)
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
                .pointerInput(activeTool, page, zoom, pan, density) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val worldX = (tapOffset.x - pan.x) / (zoom * density)
                            val worldY = (tapOffset.y - pan.y) / (zoom * density)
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
                            if (activeTool == EditorTool.HAND) return@detectTapGestures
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
            // Adaptive dot grid + guides canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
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
                        var x = startX
                        while (x < size.width) {
                            var y = startY
                            while (y < size.height) {
                                drawCircle(
                                    color = Color.White.copy(alpha = if (zoom > 0.9f) 0.11f else 0.06f),
                                    radius = if (zoom > 1.2f) 1.6f else 1.2f,
                                    center = Offset(x, y)
                                )
                                y += stepPx
                            }
                            x += stepPx
                        }
                    }
                }

                // Origin crosshairs
                val originX = pan.x
                val originY = pan.y
                drawLine(Color.White.copy(alpha = 0.06f), Offset(originX, 0f), Offset(originX, size.height), 1f)
                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, originY), Offset(size.width, originY), 1f)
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
                page.rootIds.forEach { rootId ->
                    val frame = page.nodes[rootId] ?: return@forEach
                    if (!frame.visible) return@forEach

                    // Frame name badge floating above artboard
                    Text(
                        text = if (frame.isOverlay) "◈ ${frame.name} (Overlay)" else frame.name,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (11f / zoom.coerceAtLeast(0.45f)).coerceIn(10f, 22f).sp,
                        color = if (selectedIds.contains(frame.id)) AccentVioletBright else TextMuted,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.offset(frame.x.dp, (frame.y - 22f / zoom.coerceAtLeast(0.55f)).dp)
                    )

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
                        onBeginDrag = onBeginInteraction,
                        onDrag = { dx, dy ->
                            onMoveSelected(dx, dy) { guides -> smartGuides = guides }
                        },
                        onDragEnd = { smartGuides = emptyList() },
                        onResize = { newX, newY, newW, newH -> onResizeNode(selId, newX, newY, newW, newH) },
                        onRotate = { deg -> onRotateNode(selId, deg) }
                    )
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
    onBeginDrag: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onResize: (Float, Float, Float, Float) -> Unit,
    onRotate: (Float) -> Unit
) {
    val invScale = (1f / zoom.coerceIn(0.25f, 3.5f))
    val handleSize = (11f * invScale).dp
    val borderWidth = (1.6f * invScale).dp

    Box(
        modifier = Modifier
            .offset(absX.dp, absY.dp)
            .size(node.width.dp, node.height.dp)
            .border(borderWidth, AccentVioletBright, RoundedCornerShape(2.dp))
            .pointerInput(node.id, node.locked) {
                if (node.locked) return@pointerInput
                detectDragGestures(
                    onDragStart = { onBeginDrag() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x / density, dragAmount.y / density)
                    }
                )
            }
    ) {
        if (isPrimary && !node.locked) {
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
                    text = "${node.width.roundToInt()} × ${node.height.roundToInt()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9.5f * invScale).coerceIn(8f, 20f).sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Rotation handle above top center
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24f * invScale).dp)
                    .size((14f * invScale).dp)
                    .clip(CircleShape)
                    .background(TextPrimary)
                    .border(borderWidth, AccentCyan, CircleShape)
                    .pointerInput(node.id, node.rotation) {
                        var currentRot = node.rotation
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                currentRot = (currentRot + (atan2(drag.y.toDouble(), drag.x.toDouble()) * 0.6f).toFloat() + drag.x * 0.5f) % 360f
                                onRotate(currentRot)
                            }
                        )
                    }
            )

            // Bottom-Right Resize Handle
            ResizeCornerHandle(
                sizeDp = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = handleSize / 2, y = handleSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val nw = (node.width + drag.x / density).coerceAtLeast(16f)
                                val nh = (node.height + drag.y / density).coerceAtLeast(8f)
                                onResize(node.x, node.y, nw, nh)
                            }
                        )
                    }
            )
            // Bottom-Left Resize Handle
            ResizeCornerHandle(
                sizeDp = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = -handleSize / 2, y = handleSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val dx = drag.x / density
                                val nw = (node.width - dx).coerceAtLeast(16f)
                                val nx = if (nw > 16f) node.x + dx else node.x
                                val nh = (node.height + drag.y / density).coerceAtLeast(8f)
                                onResize(nx, node.y, nw, nh)
                            }
                        )
                    }
            )
            // Top-Right Resize Handle
            ResizeCornerHandle(
                sizeDp = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = handleSize / 2, y = -handleSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val dy = drag.y / density
                                val nw = (node.width + drag.x / density).coerceAtLeast(16f)
                                val nh = (node.height - dy).coerceAtLeast(8f)
                                val ny = if (nh > 8f) node.y + dy else node.y
                                onResize(node.x, ny, nw, nh)
                            }
                        )
                    }
            )
            // Top-Left Resize Handle
            ResizeCornerHandle(
                sizeDp = handleSize,
                borderWidth = borderWidth,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = -handleSize / 2, y = -handleSize / 2)
                    .pointerInput(node.id) {
                        detectDragGestures(
                            onDragStart = { onBeginDrag() },
                            onDrag = { change, drag ->
                                change.consume()
                                val dx = drag.x / density
                                val dy = drag.y / density
                                val nw = (node.width - dx).coerceAtLeast(16f)
                                val nh = (node.height - dy).coerceAtLeast(8f)
                                onResize(
                                    if (nw > 16f) node.x + dx else node.x,
                                    if (nh > 8f) node.y + dy else node.y,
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
    sizeDp: androidx.compose.ui.unit.Dp,
    borderWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .background(Color.White, RoundedCornerShape(2.dp))
            .border(borderWidth, AccentViolet, RoundedCornerShape(2.dp))
    )
}

/**
 * Top-most visible, unlocked node hit test traversing reverse draw order.
 */
fun hitTestNode(page: DesignPage, worldX: Float, worldY: Float): DesignNode? {
    fun searchList(ids: List<String>, offsetX: Float, offsetY: Float): DesignNode? {
        for (i in ids.lastIndex downTo 0) {
            val node = page.nodes[ids[i]] ?: continue
            if (!node.visible || node.locked) continue
            val nx = offsetX + node.x
            val ny = offsetY + node.y
            val inside = worldX in nx..(nx + node.width) && worldY in ny..(ny + node.height)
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
