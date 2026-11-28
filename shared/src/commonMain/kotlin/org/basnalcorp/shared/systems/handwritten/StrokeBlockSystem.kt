package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class RectF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun padded(pad: Float): RectF = RectF(left - pad, top - pad, right + pad, bottom + pad)

    val area: Float get() = (width * height).coerceAtLeast(0f)

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom

    fun intersect(other: RectF): RectF? {
        val l = max(left, other.left)
        val t = max(top, other.top)
        val r = min(right, other.right)
        val b = min(bottom, other.bottom)
        if (r <= l || b <= t) return null
        return RectF(l, t, r, b)
    }

    fun union(other: RectF): RectF = RectF(
        left = min(left, other.left),
        top = min(top, other.top),
        right = max(right, other.right),
        bottom = max(bottom, other.bottom),
    )

    companion object {
        fun fromPoints(points: List<StrokePoint>, strokeWidth: Float): RectF {
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (p in points) {
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
            val half = strokeWidth * 0.5f
            return RectF(minX - half, minY - half, maxX + half, maxY + half)
        }
    }
}

data class TextLine(
    val bounds: RectF,
    val strokeIndices: List<Int>,
)

data class TextBlock(
    val id: Int,
    /** Grid-snapped bounds for guides / hit-testing. */
    val bounds: RectF,
    /** Tight ink AABB for the grey highlight (no full-row expand). */
    val inkBounds: RectF,
    val strokeIndices: List<Int>,
    val lines: List<TextLine>,
)

/**
 * Clusters strokes into lines then blocks using [linePitchPx] (page rule spacing in logical px).
 *
 * Block splits use line **center** distance so one blank ruled line separates paragraphs,
 * even when stroke AABBs overlap vertically. Tall outlier strokes are height-clamped.
 */
object StrokeBlockSystem {
    private const val LINE_Y_FACTOR = 0.55f
    /** Centers ≥ this × pitch → new block (~one blank ruled line between text lines). */
    private const val BLOCK_CENTER_GAP_FACTOR = 1.55f
    private const val HIT_PAD_FACTOR = 0.35f
    private const val OUTLIER_HEIGHT_FACTOR = 2.2f

    fun cluster(strokes: List<Stroke>, linePitchPx: Float): List<TextBlock> {
        if (strokes.isEmpty()) return emptyList()
        val pitch = linePitchPx.coerceAtLeast(1f)
        val rawBounds = strokes.mapIndexed { index, stroke ->
            index to RectF.fromPoints(stroke.points, stroke.width)
        }

        val heights = rawBounds.map { it.second.height }.sorted()
        val medianH = if (heights.isEmpty()) 0f else heights[heights.size / 2]
        val maxStrokeH = max(medianH * OUTLIER_HEIGHT_FACTOR, pitch)
        val tallOutliers = rawBounds.count { it.second.height > maxStrokeH }

        val strokeBounds = rawBounds.map { (index, rect) ->
            index to clampStrokeHeight(rect, maxStrokeH)
        }

        val lines = clusterLines(strokeBounds, pitch)
        val blocks = clusterBlocks(lines, pitch)

        // #region agent log
        val centerSplit = pitch * BLOCK_CENTER_GAP_FACTOR
        val sortedLines = lines.sortedBy { it.bounds.centerY }
        val aabbGaps = if (sortedLines.size < 2) emptyList() else {
            (1 until sortedLines.size).map { i ->
                sortedLines[i].bounds.top - sortedLines[i - 1].bounds.bottom
            }
        }
        val centerGaps = if (sortedLines.size < 2) emptyList() else {
            (1 until sortedLines.size).map { i ->
                sortedLines[i].bounds.centerY - sortedLines[i - 1].bounds.centerY
            }
        }
        agentDebugLog(
            hypothesisId = "A_B_C",
            location = "StrokeBlockSystem.cluster",
            message = "cluster result",
            data = mapOf(
                "runId" to "post-fix",
                "strokeCount" to strokes.size.toString(),
                "pitch" to pitch.toString(),
                "centerSplit" to centerSplit.toString(),
                "medianStrokeH" to medianH.toString(),
                "tallOutliers" to tallOutliers.toString(),
                "lineCount" to lines.size.toString(),
                "blockCount" to blocks.size.toString(),
                "lineGaps" to aabbGaps.joinToString(",") { it.toInt().toString() },
                "centerGaps" to centerGaps.joinToString(",") { it.toInt().toString() },
                "lineHeights" to lines.joinToString(",") { it.bounds.height.toInt().toString() },
                "blockHeights" to blocks.joinToString(",") { it.bounds.height.toInt().toString() },
            ),
        )
        // #endregion

        return blocks
    }

    fun hitTest(blocks: List<TextBlock>, x: Float, y: Float, linePitchPx: Float): TextBlock? {
        val pad = linePitchPx.coerceAtLeast(1f) * HIT_PAD_FACTOR
        var best: TextBlock? = null
        var bestArea = Float.POSITIVE_INFINITY
        for (block in blocks) {
            if (block.bounds.padded(pad).contains(x, y)) {
                val area = block.bounds.width * block.bounds.height
                if (area < bestArea) {
                    bestArea = area
                    best = block
                }
            }
        }
        return best
    }

    private fun clampStrokeHeight(rect: RectF, maxH: Float): RectF {
        if (rect.height <= maxH) return rect
        val cy = rect.centerY
        val half = maxH * 0.5f
        return RectF(rect.left, cy - half, rect.right, cy + half)
    }

    private fun clusterLines(
        strokeBounds: List<Pair<Int, RectF>>,
        pitch: Float,
    ): List<TextLine> {
        val sorted = strokeBounds.sortedBy { it.second.centerY }
        val lineYTol = pitch * LINE_Y_FACTOR
        val groups = mutableListOf<MutableList<Pair<Int, RectF>>>()

        for (item in sorted) {
            val last = groups.lastOrNull()
            if (last != null) {
                val lastCy = last.map { it.second.centerY }.average().toFloat()
                if (abs(item.second.centerY - lastCy) <= lineYTol) {
                    last.add(item)
                    continue
                }
            }
            groups.add(mutableListOf(item))
        }

        return groups.map { group ->
            var bounds = group.first().second
            for (i in 1 until group.size) bounds = bounds.union(group[i].second)
            TextLine(
                bounds = bounds,
                strokeIndices = group.map { it.first }.sorted(),
            )
        }
    }

    private fun clusterBlocks(lines: List<TextLine>, pitch: Float): List<TextBlock> {
        if (lines.isEmpty()) return emptyList()
        val sorted = lines.sortedBy { it.bounds.centerY }
        val centerSplit = pitch * BLOCK_CENTER_GAP_FACTOR
        val groups = mutableListOf<MutableList<TextLine>>()

        for (line in sorted) {
            val last = groups.lastOrNull()
            if (last != null) {
                val prevCy = last.last().bounds.centerY
                val centerGap = line.bounds.centerY - prevCy
                // Keep in same block for consecutive handwriting lines (~1 pitch apart).
                if (centerGap < centerSplit) {
                    last.add(line)
                    continue
                }
            }
            groups.add(mutableListOf(line))
        }

        return groups.mapIndexed { index, group ->
            var bounds = group.first().bounds
            val indices = mutableListOf<Int>()
            for (line in group) {
                bounds = bounds.union(line.bounds)
                indices.addAll(line.strokeIndices)
            }
            val snapped = PageRuledGrid.snapConservativeVertical(
                lines = group,
                pitch = pitch,
                horizontalBounds = bounds,
            )
            // Highlight hugs ink; never extend past grid bottom (where guides start).
            val inkHighlight = RectF(
                left = bounds.left,
                top = bounds.top.coerceAtLeast(snapped.top),
                right = bounds.right,
                bottom = bounds.bottom.coerceAtMost(snapped.bottom),
            )
            // #region agent log
            agentDebugLog(
                hypothesisId = "block_snap",
                location = "StrokeBlockSystem.clusterBlocks",
                message = "conservative snap",
                data = mapOf(
                    "runId" to "post-fix",
                    "rawT" to bounds.top.toString(),
                    "rawB" to bounds.bottom.toString(),
                    "snapT" to snapped.top.toString(),
                    "snapB" to snapped.bottom.toString(),
                    "inkT" to inkHighlight.top.toString(),
                    "inkB" to inkHighlight.bottom.toString(),
                    "inkH" to inkHighlight.height.toString(),
                    "snapH" to snapped.height.toString(),
                    "pitch" to pitch.toString(),
                    "lineCount" to group.size.toString(),
                ),
            )
            // #endregion
            TextBlock(
                id = index,
                bounds = snapped,
                inkBounds = inkHighlight,
                strokeIndices = indices.distinct().sorted(),
                lines = group,
            )
        }
    }
}
