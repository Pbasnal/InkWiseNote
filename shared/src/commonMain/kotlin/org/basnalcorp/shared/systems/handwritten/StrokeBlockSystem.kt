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

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom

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
    val bounds: RectF,
    val strokeIndices: List<Int>,
    val lines: List<TextLine>,
)

/**
 * Clusters strokes into lines then blocks using [linePitchPx] (page rule spacing in logical px).
 */
object StrokeBlockSystem {
    private const val LINE_Y_FACTOR = 0.55f
    private const val BLOCK_GAP_FACTOR = 1.35f
    private const val HIT_PAD_FACTOR = 0.35f

    fun cluster(strokes: List<Stroke>, linePitchPx: Float): List<TextBlock> {
        if (strokes.isEmpty()) return emptyList()
        val pitch = linePitchPx.coerceAtLeast(1f)
        val strokeBounds = strokes.mapIndexed { index, stroke ->
            index to RectF.fromPoints(stroke.points, stroke.width)
        }

        val lines = clusterLines(strokeBounds, pitch)
        return clusterBlocks(lines, pitch)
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
        val sorted = lines.sortedBy { it.bounds.top }
        val maxGap = pitch * BLOCK_GAP_FACTOR
        val groups = mutableListOf<MutableList<TextLine>>()

        for (line in sorted) {
            val last = groups.lastOrNull()
            if (last != null) {
                val prevBottom = last.maxOf { it.bounds.bottom }
                val gap = line.bounds.top - prevBottom
                if (gap <= maxGap) {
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
            TextBlock(
                id = index,
                bounds = bounds,
                strokeIndices = indices.distinct().sorted(),
                lines = group,
            )
        }
    }
}
