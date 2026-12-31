package com.example.vector_engine

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.example.core.layout.AutoLayoutEngine
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.FillStyle
import com.example.core.model.FillType
import com.example.core.model.NodeType
import com.example.core.model.StrokeStyle
import com.example.core.model.newId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class BooleanOpType(val label: String) {
    UNION("Union"),
    SUBTRACT("Subtract"),
    INTERSECT("Intersect"),
    EXCLUDE("Exclude")
}

data class BezierNodeResult(
    val node: DesignNode,
    val pathData: String
)

/**
 * Native Android vector geometry engine supporting:
 * - Freehand Pencil stroke simplification (Ramer-Douglas-Peucker)
 * - Pen tool polyline & smooth Bezier curve path serialization
 * - Native Path.Op Boolean operations (Union, Subtract, Intersect, Exclude)
 */
object VectorEngine {

    /**
     * Simplifies raw freehand touch points using Ramer-Douglas-Peucker.
     */
    fun simplifyPoints(points: List<Offset>, epsilon: Float = 2.2f): List<Offset> {
        if (points.size < 3) return points
        var maxDist = 0f
        var index = 0
        val start = points.first()
        val end = points.last()
        for (i in 1 until points.lastIndex) {
            val d = perpendicularDistance(points[i], start, end)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilon) {
            val left = simplifyPoints(points.subList(0, index + 1), epsilon)
            val right = simplifyPoints(points.subList(index, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistance(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = hypot(dx, dy)
        if (len < 0.0001f) return hypot(p.x - a.x, p.y - a.y)
        return abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x) / len
    }

    /**
     * Builds a normalized SVG DesignNode from world-space Pen anchor points.
     * Supports optional quadratic smoothing and closed paths.
     */
    fun buildPenNode(
        worldPoints: List<Offset>,
        closed: Boolean,
        smooth: Boolean = true,
        strokeColorHex: String = "#A78BFA",
        fillColorHex: String = "#8B5CF6",
        strokeWidth: Float = 2.5f
    ): BezierNodeResult? {
        if (worldPoints.size < 2) return null
        val minX = worldPoints.minOf { it.x }
        val minY = worldPoints.minOf { it.y }
        val maxX = worldPoints.maxOf { it.x }
        val maxY = worldPoints.maxOf { it.y }
        val pad = strokeWidth + 6f
        val w = (maxX - minX + pad * 2f).coerceAtLeast(24f)
        val h = (maxY - minY + pad * 2f).coerceAtLeast(24f)
        val ox = minX - pad
        val oy = minY - pad

        val local = worldPoints.map { Offset(it.x - ox, it.y - oy) }
        val d = buildSvgPath(local, closed, smooth)

        val node = DesignNode(
            id = newId("vec"),
            name = if (closed) "Vector Shape" else "Vector Path",
            type = NodeType.SVG,
            x = ox,
            y = oy,
            width = w,
            height = h,
            fill = FillStyle(
                type = if (closed) FillType.SOLID else FillType.NONE,
                colorHex = fillColorHex,
                opacity = if (closed) 0.85f else 0f
            ),
            stroke = StrokeStyle(
                enabled = true,
                colorHex = strokeColorHex,
                width = strokeWidth
            ),
            svgPathData = d
        )
        return BezierNodeResult(node, d)
    }

    /**
     * Builds a lightweight vector stroke node from freehand Pencil points.
     */
    fun buildPencilNode(
        rawWorldPoints: List<Offset>,
        strokeColorHex: String = "#38BDF8",
        strokeWidth: Float = 3f
    ): BezierNodeResult? {
        if (rawWorldPoints.size < 2) return null
        val simplified = simplifyPoints(rawWorldPoints, epsilon = 2.0f)
        val res = buildPenNode(
            worldPoints = simplified,
            closed = false,
            smooth = true,
            strokeColorHex = strokeColorHex,
            strokeWidth = strokeWidth
        ) ?: return null
        return res.copy(node = res.node.copy(name = "Sketch Path"))
    }

    private fun buildSvgPath(points: List<Offset>, closed: Boolean, smooth: Boolean): String {
        if (points.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append(fmt("M %.1f,%.1f", points[0].x, points[0].y))
        if (!smooth || points.size < 3) {
            for (i in 1 until points.size) {
                sb.append(fmt(" L %.1f,%.1f", points[i].x, points[i].y))
            }
        } else {
            for (i in 1 until points.lastIndex) {
                val p = points[i]
                val next = points[i + 1]
                val midX = (p.x + next.x) * 0.5f
                val midY = (p.y + next.y) * 0.5f
                sb.append(fmt(" Q %.1f,%.1f %.1f,%.1f", p.x, p.y, midX, midY))
            }
            val last = points.last()
            sb.append(fmt(" L %.1f,%.1f", last.x, last.y))
        }
        if (closed) sb.append(" Z")
        return sb.toString()
    }

    /**
     * Performs a real native Android Path.Op Boolean operation on two or more nodes.
     */
    fun applyBooleanOperation(
        page: DesignPage,
        selectedIds: List<String>,
        opType: BooleanOpType
    ): DesignNode? {
        val nodes = selectedIds.mapNotNull { page.nodes[it] }.filter {
            it.type in listOf(NodeType.RECTANGLE, NodeType.CIRCLE, NodeType.SVG, NodeType.FRAME, NodeType.CARD, NodeType.BUTTON)
        }
        if (nodes.size < 2) return null

        val first = nodes.first()
        var resultPath = nodeToWorldPath(first, page) ?: return null
        val pathOp = when (opType) {
            BooleanOpType.UNION -> Path.Op.UNION
            BooleanOpType.SUBTRACT -> Path.Op.DIFFERENCE
            BooleanOpType.INTERSECT -> Path.Op.INTERSECT
            BooleanOpType.EXCLUDE -> Path.Op.XOR
        }

        for (i in 1 until nodes.size) {
            val nextPath = nodeToWorldPath(nodes[i], page) ?: continue
            val combined = Path()
            if (!combined.op(resultPath, nextPath, pathOp)) return null
            resultPath = combined
        }

        val bounds = RectF()
        resultPath.computeBounds(bounds, true)
        if (bounds.isEmpty || bounds.width() < 2f || bounds.height() < 2f) return null

        // Shift path into local origin [0..W, 0..H]
        val localMatrix = Matrix().apply { postTranslate(-bounds.left, -bounds.top) }
        resultPath.transform(localMatrix)

        val svgData = sampleAndroidPathToSvg(resultPath)
        if (svgData.isBlank()) return null

        // Determine parent-local coordinates if all nodes share a parent
        val sharedParent = nodes.first().parentId.takeIf { pid -> nodes.all { it.parentId == pid } }
        val (parentAbsX, parentAbsY) = if (sharedParent != null) {
            AutoLayoutEngine.absolutePosition(sharedParent, page)
        } else 0f to 0f

        return DesignNode(
            id = newId("bool"),
            name = "${opType.label} Shape",
            type = NodeType.SVG,
            parentId = sharedParent,
            x = bounds.left - parentAbsX,
            y = bounds.top - parentAbsY,
            width = bounds.width().coerceAtLeast(16f),
            height = bounds.height().coerceAtLeast(16f),
            fill = first.fill.copy(
                type = if (first.fill.type == FillType.NONE) FillType.SOLID else first.fill.type
            ),
            stroke = first.stroke,
            opacity = first.opacity,
            svgPathData = svgData
        )
    }

    private fun nodeToWorldPath(node: DesignNode, page: DesignPage): Path? {
        val (absX, absY) = AutoLayoutEngine.absolutePosition(node.id, page)
        val path = Path()
        when (node.type) {
            NodeType.CIRCLE -> {
                path.addOval(RectF(absX, absY, absX + node.width, absY + node.height), Path.Direction.CW)
            }
            NodeType.SVG -> {
                if (node.svgPathData.isBlank()) return null
                val parsed = runCatching {
                    PathParser().parsePathString(node.svgPathData).toPath().asAndroidPath()
                }.getOrNull() ?: return null
                val b = RectF()
                parsed.computeBounds(b, true)
                val sx = if (b.width() > 0.1f) node.width / b.width() else 1f
                val sy = if (b.height() > 0.1f) node.height / b.height() else 1f
                val m = Matrix().apply {
                    postTranslate(-b.left, -b.top)
                    postScale(sx, sy)
                    postTranslate(absX, absY)
                }
                path.set(parsed)
                path.transform(m)
            }
            else -> {
                val r = node.cornerRadius.uniform.coerceAtMost(min(node.width, node.height) / 2f)
                path.addRoundRect(RectF(absX, absY, absX + node.width, absY + node.height), r, r, Path.Direction.CW)
            }
        }
        if (node.rotation != 0f) {
            val rm = Matrix().apply {
                postRotate(node.rotation, absX + node.width / 2f, absY + node.height / 2f)
            }
            path.transform(rm)
        }
        return path
    }

    private fun sampleAndroidPathToSvg(path: Path): String {
        val pm = PathMeasure(path, false)
        val sb = StringBuilder()
        val pos = FloatArray(2)
        var contourCount = 0
        do {
            val len = pm.length
            if (len < 1f) continue
            val steps = max(12, min(96, (len / 5f).toInt()))
            for (i in 0..steps) {
                val dist = (len * i) / steps
                if (pm.getPosTan(dist, pos, null)) {
                    if (i == 0) {
                        sb.append(fmt("M %.1f,%.1f", pos[0], pos[1]))
                    } else {
                        sb.append(fmt(" L %.1f,%.1f", pos[0], pos[1]))
                    }
                }
            }
            if (pm.isClosed) sb.append(" Z")
            sb.append(' ')
            contourCount++
        } while (pm.nextContour() && contourCount < 24)
        return sb.toString().trim()
    }

    private fun fmt(format: String, vararg args: Any): String = String.format(Locale.US, format, *args)
}
