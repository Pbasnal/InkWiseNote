package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

sealed class StructureActivated {
    data class Callout(val blockId: Int) : StructureActivated()
    data class ListItem(val blockId: Int, val indentLevel: Int) : StructureActivated()
}

/**
 * Recognizes structure gestures from a committed stroke.
 *
 * Callout: near-closed rectangular enclosure around a text block (no guide strip).
 * List: stroke start in a list guide band below the block.
 */
object StructureActivation {
    private const val MIN_COVERAGE = 0.7f
    private const val MIN_AXIS_ALIGNED_RATIO = 0.72f
    private const val CLOSURE_FRAC = 0.15f
    private const val MIN_BOX_SIDE = 24f
    private const val MIN_POINTS = 8
    /** Max outward pad beyond ink on any side (rejects page-sized doodles). */
    private const val MAX_OUTWARD_PAD = 48f

    /**
     * Box-around-text callout: scan all blocks, pick best inkBounds coverage.
     * Does not require hover or guide zones.
     */
    fun recognizeCallout(stroke: Stroke, blocks: List<TextBlock>): StructureActivated.Callout? {
        if (blocks.isEmpty() || stroke.points.size < MIN_POINTS) return null
        val aabb = strokeAabb(stroke) ?: return null
        if (!looksLikeNearClosedRectangle(stroke, aabb)) return null

        var best: TextBlock? = null
        var bestCoverage = 0f
        for (block in blocks) {
            val ink = block.inkBounds
            if (ink.area < 1f) continue
            val inter = aabb.intersect(ink) ?: continue
            val coverage = inter.area / ink.area
            if (coverage < MIN_COVERAGE) continue
            if (!fitsAroundInk(aabb, ink)) continue
            if (coverage > bestCoverage) {
                bestCoverage = coverage
                best = block
            }
        }
        return best?.let { StructureActivated.Callout(it.id) }
    }

    private fun fitsAroundInk(aabb: RectF, ink: RectF): Boolean {
        val maxPad = max(MAX_OUTWARD_PAD, max(ink.width, ink.height) * 0.75f)
        if (aabb.left < ink.left - maxPad) return false
        if (aabb.top < ink.top - maxPad) return false
        if (aabb.right > ink.right + maxPad) return false
        if (aabb.bottom > ink.bottom + maxPad) return false
        return true
    }

    /**
     * List activation against guide bands. Callout strip is no longer used.
     * Ink starting on the block body does not activate.
     */
    fun recognize(
        stroke: Stroke,
        block: TextBlock,
        guides: GuideZoneLayout,
    ): StructureActivated? {
        if (stroke.points.isEmpty()) return null
        val start = stroke.points.first()
        val body = block.inkBounds.padded(-4f)
        if (body.contains(start.x, start.y)) return null

        for (level in guides.listColumns.indices.reversed()) {
            val band = guides.listColumns[level]
            if (band.contains(start.x, start.y)) {
                return StructureActivated.ListItem(block.id, indentLevel = level + 1)
            }
        }
        return null
    }

    private fun strokeAabb(stroke: Stroke): RectF? {
        if (stroke.points.isEmpty()) return null
        return RectF.fromPoints(stroke.points, strokeWidth = 0f)
    }

    private fun looksLikeNearClosedRectangle(stroke: Stroke, aabb: RectF): Boolean {
        if (aabb.width < MIN_BOX_SIDE || aabb.height < MIN_BOX_SIDE) return false
        // Reject thin ticks (l / I / |) and open lines.
        val aspect = max(aabb.width, aabb.height) / min(aabb.width, aabb.height).coerceAtLeast(1f)
        if (aspect > 6f) return false

        val first = stroke.points.first()
        val last = stroke.points.last()
        val closureLimit = CLOSURE_FRAC * max(aabb.width, aabb.height)
        if (hypot(last.x - first.x, last.y - first.y) > closureLimit) return false

        var axisLen = 0f
        var totalLen = 0f
        for (i in 1 until stroke.points.size) {
            val a = stroke.points[i - 1]
            val b = stroke.points[i]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy)
            if (len < 0.01f) continue
            totalLen += len
            val ax = abs(dx)
            val ay = abs(dy)
            // Axis-aligned if one component dominates (~within ~25° of H/V).
            if (ax >= ay * 2.1f || ay >= ax * 2.1f) {
                axisLen += len
            }
        }
        if (totalLen < MIN_BOX_SIDE * 2.5f) return false
        return axisLen / totalLen >= MIN_AXIS_ALIGNED_RATIO
    }
}
