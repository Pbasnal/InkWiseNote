package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

sealed class StructureActivated {
    data class Callout(val blockId: Int) : StructureActivated()
    data class Heading(val blockId: Int) : StructureActivated()
    data class ListItem(
        /** Child list block id (assigned by engine after binding). */
        val blockId: Int,
        val parentId: Int,
        val indentLevel: Int,
    ) : StructureActivated()
}

/**
 * Recognizes structure gestures from a committed stroke.
 *
 * Callout: near-closed rectangular enclosure around a text block.
 * List: bullet/dash marker starting in a list guide band (numbered later).
 */
object StructureActivation {
    private const val MIN_COVERAGE = 0.7f
    private const val MIN_AXIS_ALIGNED_RATIO = 0.72f
    private const val CLOSURE_FRAC = 0.15f
    private const val MIN_BOX_SIDE = 24f
    private const val MIN_POINTS = 8
    /** Max outward pad beyond ink on any side (rejects page-sized doodles). */
    private const val MAX_OUTWARD_PAD = 48f

    private const val DASH_MAX_WIDTH_FACTOR = 1.8f
    private const val DASH_MAX_HEIGHT_FACTOR = 0.55f
    private const val BULLET_MAX_SIDE_FACTOR = 0.65f
    /** Single full-width list line — allow marker across most of the band. */
    private const val MARKER_LEFT_FRAC = 0.75f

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
     * List activation: bullet/dash marker in a list band under [block] (parent).
     * [blockId] on the result is placeholder (-1); engine assigns the child id.
     */
    fun recognize(
        stroke: Stroke,
        block: TextBlock,
        guides: GuideZoneLayout,
        pitch: Float,
    ): StructureActivated.ListItem? {
        if (stroke.points.isEmpty()) return null
        val start = stroke.points.first()
        val p = pitch.coerceAtLeast(1f)

        // List bands first: shared edge y == block.bottom is both ink bottom and guide top.
        for (level in guides.listColumns.indices.reversed()) {
            val band = guides.listColumns[level]
            if (!band.contains(start.x, start.y)) continue
            val markerOk = looksLikeListMarker(stroke, band, p)
            // #region agent log
            agentDebugLog(
                hypothesisId = "list_marker",
                location = "StructureActivation.recognize",
                message = "list band stroke",
                data = mapOf(
                    "runId" to "aim-post-fix",
                    "markerOk" to markerOk.toString(),
                    "startX" to start.x.toString(),
                    "startY" to start.y.toString(),
                    "bandT" to band.top.toString(),
                    "bandB" to band.bottom.toString(),
                    "aabbW" to (strokeAabb(stroke)?.width?.toString() ?: ""),
                    "aabbH" to (strokeAabb(stroke)?.height?.toString() ?: ""),
                    "parentId" to block.id.toString(),
                ),
            )
            // #endregion
            if (!markerOk) continue
            return StructureActivated.ListItem(
                blockId = -1,
                parentId = block.id,
                indentLevel = level + 1,
            )
        }

        val body = block.inkBounds.padded(-4f)
        if (body.contains(start.x, start.y)) return null
        return null
    }

    /** Bullet (compact blob) or dash (short horizontal) near the left of the band. */
    fun looksLikeListMarker(stroke: Stroke, band: RectF, pitch: Float): Boolean {
        val aabb = strokeAabb(stroke) ?: return false
        val p = pitch.coerceAtLeast(1f)
        // Reject tall vertical ticks (l / I).
        if (aabb.height > aabb.width * 1.8f && aabb.height > p * 0.5f) return false
        // Must start / live toward the left of the band (marker gutter).
        val leftLimit = band.left + band.width * MARKER_LEFT_FRAC
        if (aabb.centerX > leftLimit) return false

        if (isDashMarker(aabb, stroke, p)) return true
        if (isBulletMarker(aabb, stroke, p)) return true
        return false
    }

    private fun isDashMarker(aabb: RectF, stroke: Stroke, pitch: Float): Boolean {
        if (aabb.width < pitch * 0.2f || aabb.width > pitch * DASH_MAX_WIDTH_FACTOR) return false
        if (aabb.height > pitch * DASH_MAX_HEIGHT_FACTOR) return false
        if (aabb.width < aabb.height * 1.4f) return false
        // Mostly horizontal travel.
        var hLen = 0f
        var total = 0f
        for (i in 1 until stroke.points.size) {
            val a = stroke.points[i - 1]
            val b = stroke.points[i]
            val dx = abs(b.x - a.x)
            val dy = abs(b.y - a.y)
            val len = hypot(dx, dy)
            total += len
            if (dx >= dy * 1.5f) hLen += len
        }
        if (total < 1f) return aabb.width >= pitch * 0.25f
        return hLen / total >= 0.65f
    }

    private fun isBulletMarker(aabb: RectF, stroke: Stroke, pitch: Float): Boolean {
        val side = max(aabb.width, aabb.height)
        if (side > pitch * BULLET_MAX_SIDE_FACTOR) return false
        if (side < pitch * 0.08f) return false
        val aspect = max(aabb.width, aabb.height) / min(aabb.width, aabb.height).coerceAtLeast(0.1f)
        if (aspect > 2.2f) return false
        // Short path length relative to pitch (dot / filled blob).
        var path = 0f
        for (i in 1 until stroke.points.size) {
            val a = stroke.points[i - 1]
            val b = stroke.points[i]
            path += hypot(b.x - a.x, b.y - a.y)
        }
        return path <= pitch * 1.2f
    }

    private fun strokeAabb(stroke: Stroke): RectF? {
        if (stroke.points.isEmpty()) return null
        return RectF.fromPoints(stroke.points, strokeWidth = 0f)
    }

    private fun looksLikeNearClosedRectangle(stroke: Stroke, aabb: RectF): Boolean {
        if (aabb.width < MIN_BOX_SIDE || aabb.height < MIN_BOX_SIDE) return false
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
            if (ax >= ay * 2.1f || ay >= ax * 2.1f) {
                axisLen += len
            }
        }
        if (totalLen < MIN_BOX_SIDE * 2.5f) return false
        return axisLen / totalLen >= MIN_AXIS_ALIGNED_RATIO
    }
}
