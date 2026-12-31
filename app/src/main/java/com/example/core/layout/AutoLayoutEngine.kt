package com.example.core.layout

import com.example.core.model.CrossAxisAlign
import com.example.core.model.DesignNode
import com.example.core.model.DesignPage
import com.example.core.model.HorizontalConstraint
import com.example.core.model.LayoutMode
import com.example.core.model.MainAxisAlign
import com.example.core.model.SizingMode
import com.example.core.model.VerticalConstraint

/**
 * Real recursive Auto Layout & Constraints engine.
 * Recomputes child geometry for HORIZONTAL and VERTICAL auto-layout containers
 * supporting spacing, padding, alignment, distribution, HUG, FILL, and FIXED modes.
 */
object AutoLayoutEngine {

    fun reflowPage(page: DesignPage): DesignPage {
        val mutableNodes = page.nodes.toMutableMap()
        page.rootIds.forEach { rootId ->
            reflowSubtree(rootId, mutableNodes)
        }
        return page.copy(nodes = mutableNodes)
    }

    fun reflowSubtree(nodeId: String, nodes: MutableMap<String, DesignNode>) {
        val parent = nodes[nodeId] ?: return
        // First reflow nested children recursively so HUG sizes are accurate bottom-up
        parent.childrenIds.forEach { childId ->
            reflowSubtree(childId, nodes)
        }

        val al = parent.autoLayout
        if (al.mode == LayoutMode.NONE || parent.childrenIds.isEmpty()) return

        val children = parent.childrenIds.mapNotNull { nodes[it] }.filter { it.visible }
        if (children.isEmpty()) return

        val padL = al.padding.left
        val padR = al.padding.right
        val padT = al.padding.top
        val padB = al.padding.bottom
        val gap = al.spacing

        if (al.mode == LayoutMode.VERTICAL) {
            val contentW = (parent.width - padL - padR).coerceAtLeast(1f)
            val contentH = (parent.height - padT - padB).coerceAtLeast(1f)

            val fixedHeightSum = children.filter { it.autoLayout.heightSizing != SizingMode.FILL }
                .sumOf { (it.height + it.margin.top + it.margin.bottom).toDouble() }.toFloat()
            val fillCount = children.count { it.autoLayout.heightSizing == SizingMode.FILL }
            val totalGap = gap * (children.size - 1).coerceAtLeast(0)
            val remainingForFill = (contentH - fixedHeightSum - totalGap).coerceAtLeast(24f * fillCount)
            val fillHeight = if (fillCount > 0) remainingForFill / fillCount else 0f

            val laidOutHeights = children.map { c ->
                if (c.autoLayout.heightSizing == SizingMode.FILL && al.heightSizing != SizingMode.HUG) fillHeight
                else c.height
            }

            val totalChildrenH = laidOutHeights.sum() + children.sumOf { (it.margin.top + it.margin.bottom).toDouble() }.toFloat() + totalGap
            val newParentHeight = if (al.heightSizing == SizingMode.HUG) {
                (totalChildrenH + padT + padB).coerceAtLeast(24f)
            } else parent.height

            val effectiveContentH = (newParentHeight - padT - padB).coerceAtLeast(1f)
            var currentY = padT + when (al.mainAxisAlign) {
                MainAxisAlign.START, MainAxisAlign.SPACE_BETWEEN -> 0f
                MainAxisAlign.CENTER -> ((effectiveContentH - totalChildrenH) / 2f).coerceAtLeast(0f)
                MainAxisAlign.END -> (effectiveContentH - totalChildrenH).coerceAtLeast(0f)
            }
            val effectiveGap = if (al.mainAxisAlign == MainAxisAlign.SPACE_BETWEEN && children.size > 1) {
                ((effectiveContentH - (totalChildrenH - totalGap)) / (children.size - 1)).coerceAtLeast(gap)
            } else gap

            var maxChildW = 0f
            children.forEachIndexed { idx, child ->
                val h = laidOutHeights[idx]
                val w = when {
                    al.crossAxisAlign == CrossAxisAlign.STRETCH || child.autoLayout.widthSizing == SizingMode.FILL ->
                        (contentW - child.margin.left - child.margin.right).coerceAtLeast(12f)
                    else -> child.width
                }
                maxChildW = maxOf(maxChildW, w + child.margin.left + child.margin.right)
                val x = when (al.crossAxisAlign) {
                    CrossAxisAlign.START, CrossAxisAlign.STRETCH -> padL + child.margin.left
                    CrossAxisAlign.CENTER -> padL + (contentW - w) / 2f
                    CrossAxisAlign.END -> padL + contentW - w - child.margin.right
                }
                val y = currentY + child.margin.top
                nodes[child.id] = child.copy(x = x, y = y, width = w, height = h)
                currentY += child.margin.top + h + child.margin.bottom + effectiveGap
            }

            val newParentWidth = clampAxis(
                if (al.widthSizing == SizingMode.HUG) (maxChildW + padL + padR).coerceAtLeast(48f) else parent.width,
                al.minWidth, al.maxWidth
            )
            val clampedParentHeight = clampAxis(newParentHeight, al.minHeight, al.maxHeight)

            nodes[parent.id] = parent.copy(width = newParentWidth, height = clampedParentHeight)
        } else {
            // HORIZONTAL (with optional wrap)
            val contentW = (parent.width - padL - padR).coerceAtLeast(1f)
            val contentH = (parent.height - padT - padB).coerceAtLeast(1f)

            if (al.wrap) {
                var cursorX = padL
                var cursorY = padT
                var rowMaxH = 0f
                var maxRowW = 0f
                children.forEach { child ->
                    val cw = clampAxis(child.width, child.autoLayout.minWidth, child.autoLayout.maxWidth)
                    val ch = clampAxis(child.height, child.autoLayout.minHeight, child.autoLayout.maxHeight)
                    val itemW = child.margin.left + cw + child.margin.right
                    if (cursorX > padL && cursorX + itemW > padL + contentW) {
                        maxRowW = maxOf(maxRowW, cursorX - gap - padL)
                        cursorX = padL
                        cursorY += rowMaxH + gap
                        rowMaxH = 0f
                    }
                    nodes[child.id] = child.copy(
                        x = cursorX + child.margin.left,
                        y = cursorY + child.margin.top,
                        width = cw,
                        height = ch
                    )
                    cursorX += itemW + gap
                    rowMaxH = maxOf(rowMaxH, child.margin.top + ch + child.margin.bottom)
                }
                maxRowW = maxOf(maxRowW, (cursorX - gap - padL).coerceAtLeast(0f))
                val totalH = (cursorY + rowMaxH - padT).coerceAtLeast(0f)
                val newW = clampAxis(
                    if (al.widthSizing == SizingMode.HUG) (maxRowW + padL + padR).coerceAtLeast(48f) else parent.width,
                    al.minWidth, al.maxWidth
                )
                val newH = clampAxis(
                    if (al.heightSizing == SizingMode.HUG) (totalH + padT + padB).coerceAtLeast(24f) else parent.height,
                    al.minHeight, al.maxHeight
                )
                nodes[parent.id] = parent.copy(width = newW, height = newH)
                return
            }

            val fixedWidthSum = children.filter { it.autoLayout.widthSizing != SizingMode.FILL }
                .sumOf { (it.width + it.margin.left + it.margin.right).toDouble() }.toFloat()
            val fillCount = children.count { it.autoLayout.widthSizing == SizingMode.FILL }
            val totalGap = gap * (children.size - 1).coerceAtLeast(0)
            val remainingForFill = (contentW - fixedWidthSum - totalGap).coerceAtLeast(24f * fillCount)
            val fillWidth = if (fillCount > 0) remainingForFill / fillCount else 0f

            val laidOutWidths = children.map { c ->
                val raw = if (c.autoLayout.widthSizing == SizingMode.FILL && al.widthSizing != SizingMode.HUG) fillWidth
                else c.width
                clampAxis(raw, c.autoLayout.minWidth, c.autoLayout.maxWidth)
            }

            val totalChildrenW = laidOutWidths.sum() + children.sumOf { (it.margin.left + it.margin.right).toDouble() }.toFloat() + totalGap
            val newParentWidth = clampAxis(
                if (al.widthSizing == SizingMode.HUG) (totalChildrenW + padL + padR).coerceAtLeast(48f) else parent.width,
                al.minWidth, al.maxWidth
            )

            val effectiveContentW = (newParentWidth - padL - padR).coerceAtLeast(1f)
            var currentX = padL + when (al.mainAxisAlign) {
                MainAxisAlign.START, MainAxisAlign.SPACE_BETWEEN -> 0f
                MainAxisAlign.CENTER -> ((effectiveContentW - totalChildrenW) / 2f).coerceAtLeast(0f)
                MainAxisAlign.END -> (effectiveContentW - totalChildrenW).coerceAtLeast(0f)
            }
            val effectiveGap = if (al.mainAxisAlign == MainAxisAlign.SPACE_BETWEEN && children.size > 1) {
                ((effectiveContentW - (totalChildrenW - totalGap)) / (children.size - 1)).coerceAtLeast(gap)
            } else gap

            var maxChildH = 0f
            children.forEachIndexed { idx, child ->
                val w = laidOutWidths[idx]
                val rawH = when {
                    al.crossAxisAlign == CrossAxisAlign.STRETCH || child.autoLayout.heightSizing == SizingMode.FILL ->
                        (contentH - child.margin.top - child.margin.bottom).coerceAtLeast(12f)
                    else -> child.height
                }
                val h = clampAxis(rawH, child.autoLayout.minHeight, child.autoLayout.maxHeight)
                maxChildH = maxOf(maxChildH, h + child.margin.top + child.margin.bottom)
                val y = when (al.crossAxisAlign) {
                    CrossAxisAlign.START, CrossAxisAlign.STRETCH -> padT + child.margin.top
                    CrossAxisAlign.CENTER -> padT + (contentH - h) / 2f
                    CrossAxisAlign.END -> padT + contentH - h - child.margin.bottom
                }
                val x = currentX + child.margin.left
                nodes[child.id] = child.copy(x = x, y = y, width = w, height = h)
                currentX += child.margin.left + w + child.margin.right + effectiveGap
            }

            val newParentHeight = clampAxis(
                if (al.heightSizing == SizingMode.HUG) (maxChildH + padT + padB).coerceAtLeast(24f) else parent.height,
                al.minHeight, al.maxHeight
            )

            nodes[parent.id] = parent.copy(width = newParentWidth, height = newParentHeight)
        }
    }

    private fun clampAxis(value: Float, minVal: Float, maxVal: Float): Float {
        var v = value
        if (minVal > 0f) v = maxOf(v, minVal)
        if (maxVal > 0f) v = minOf(v, maxVal)
        return v
    }

    /**
     * Applies responsive constraints when a parent frame without Auto Layout is resized.
     */
    fun applyConstraintsOnResize(
        oldParent: DesignNode,
        newParent: DesignNode,
        nodes: MutableMap<String, DesignNode>
    ) {
        if (oldParent.autoLayout.mode != LayoutMode.NONE) return
        val dx = newParent.width - oldParent.width
        val dy = newParent.height - oldParent.height
        if (dx == 0f && dy == 0f) return
        val scaleX = if (oldParent.width > 0f) newParent.width / oldParent.width else 1f
        val scaleY = if (oldParent.height > 0f) newParent.height / oldParent.height else 1f

        newParent.childrenIds.forEach { cid ->
            val child = nodes[cid] ?: return@forEach
            val (nx, nw) = when (child.constraints.horizontal) {
                HorizontalConstraint.LEFT -> child.x to child.width
                HorizontalConstraint.RIGHT -> (child.x + dx) to child.width
                HorizontalConstraint.CENTER -> (child.x + dx / 2f) to child.width
                HorizontalConstraint.LEFT_RIGHT -> child.x to (child.width + dx).coerceAtLeast(8f)
                HorizontalConstraint.SCALE -> (child.x * scaleX) to (child.width * scaleX).coerceAtLeast(8f)
            }
            val (ny, nh) = when (child.constraints.vertical) {
                VerticalConstraint.TOP -> child.y to child.height
                VerticalConstraint.BOTTOM -> (child.y + dy) to child.height
                VerticalConstraint.CENTER -> (child.y + dy / 2f) to child.height
                VerticalConstraint.TOP_BOTTOM -> child.y to (child.height + dy).coerceAtLeast(8f)
                VerticalConstraint.SCALE -> (child.y * scaleY) to (child.height * scaleY).coerceAtLeast(8f)
            }
            nodes[cid] = child.copy(x = nx, y = ny, width = nw, height = nh)
        }
    }

    /**
     * Returns absolute canvas position (world X, Y) of a node by accumulating parent offsets.
     */
    fun absolutePosition(nodeId: String, page: DesignPage): Pair<Float, Float> {
        var curr = page.nodes[nodeId] ?: return 0f to 0f
        var x = curr.x
        var y = curr.y
        var guard = 0
        while (curr.parentId != null && guard < 24) {
            val parent = page.nodes[curr.parentId] ?: break
            x += parent.x
            y += parent.y
            curr = parent
            guard++
        }
        return x to y
    }

    /**
     * Finds the containing root frame id of any node.
     */
    fun rootFrameId(nodeId: String, page: DesignPage): String? {
        var curr = page.nodes[nodeId] ?: return null
        var guard = 0
        while (curr.parentId != null && guard < 24) {
            val parent = page.nodes[curr.parentId] ?: return curr.id
            curr = parent
            guard++
        }
        return curr.id
    }
}
