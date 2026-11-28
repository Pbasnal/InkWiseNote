package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs

sealed class StructureActivated {
    data class Callout(val blockId: Int) : StructureActivated()
    data class ListItem(val blockId: Int, val indentLevel: Int) : StructureActivated()
}

/**
 * Recognizes structure gestures from a committed stroke against guide zones.
 * Callout strip and list gutters outside the block body activate; ink on the block does not.
 */
object StructureActivation {
    private const val VERTICAL_RATIO = 1.6f
    private const val CALLOUT_COVERAGE = 0.55f

    fun recognize(
        stroke: Stroke,
        block: TextBlock,
        guides: GuideZoneLayout,
    ): StructureActivated? {
        if (stroke.points.isEmpty()) return null
        val start = stroke.points.first()

        // Callout: mostly vertical stroke inside callout strip (left of block).
        if (isVerticalStroke(stroke) && mostlyInside(stroke, guides.calloutStrip)) {
            return StructureActivated.Callout(block.id)
        }

        // List: start in a list column but not on the existing block body.
        val body = block.bounds.padded(-4f)
        for (level in guides.listColumns.indices.reversed()) {
            val col = guides.listColumns[level]
            if (!col.contains(start.x, start.y)) continue
            if (body.contains(start.x, start.y)) continue
            return StructureActivated.ListItem(block.id, indentLevel = level + 1)
        }

        return null
    }

    private fun isVerticalStroke(stroke: Stroke): Boolean {
        val xs = stroke.points.map { it.x }
        val ys = stroke.points.map { it.y }
        val dx = (xs.maxOrNull() ?: 0f) - (xs.minOrNull() ?: 0f)
        val dy = (ys.maxOrNull() ?: 0f) - (ys.minOrNull() ?: 0f)
        if (dy < 8f) return false
        return dy >= dx * VERTICAL_RATIO || (dx < 6f && dy > abs(dx))
    }

    private fun mostlyInside(stroke: Stroke, zone: RectF): Boolean {
        if (stroke.points.isEmpty()) return false
        val inside = stroke.points.count { zone.contains(it.x, it.y) }
        return inside.toFloat() / stroke.points.size >= CALLOUT_COVERAGE
    }
}
