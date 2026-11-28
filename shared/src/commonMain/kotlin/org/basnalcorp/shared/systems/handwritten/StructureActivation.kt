package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs

sealed class StructureActivated {
    data class Callout(val blockId: Int) : StructureActivated()
    data class ListItem(val blockId: Int, val indentLevel: Int) : StructureActivated()
}

/**
 * Recognizes structure gestures from a committed stroke against guide zones.
 * Zones sit below the block; ink on the block body does not activate structure.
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
        val body = block.inkBounds.padded(-4f)
        if (body.contains(start.x, start.y)) return null

        // Callout: mostly vertical stroke inside the thin below-block callout strip.
        if (isVerticalStroke(stroke) && mostlyInside(stroke, guides.calloutStrip)) {
            return StructureActivated.Callout(block.id)
        }

        // List: start in a vertically stacked list band (prefer deepest matching level).
        for (level in guides.listColumns.indices.reversed()) {
            val band = guides.listColumns[level]
            if (band.contains(start.x, start.y)) {
                return StructureActivated.ListItem(block.id, indentLevel = level + 1)
            }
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
