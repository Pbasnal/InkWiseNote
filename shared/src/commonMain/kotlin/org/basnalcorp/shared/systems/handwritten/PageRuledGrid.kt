package org.basnalcorp.shared.systems.handwritten

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Page rules / dots are drawn at y = pitch, 2*pitch, 3*pitch, … (see PagePatternPainters).
 */
object PageRuledGrid {
    /** Keep a ruled row if it has at least this fraction of the densest row's strokes. */
    private const val ROW_VOTE_FRACTION = 0.25f

    /**
     * Expand [bounds] vertically so top/bottom sit on ruled lines (containing all ink).
     * Prefer [snapConservativeVertical] for block highlights so descenders don't pull extra rows.
     */
    fun snapExpandVertical(bounds: RectF, pitch: Float): RectF {
        val p = pitch.coerceAtLeast(1f)
        var top = floor(bounds.top / p) * p
        var bottom = ceil(bounds.bottom / p) * p
        if (bottom <= top) bottom = top + p
        return RectF(bounds.left, top, bounds.right, bottom)
    }

    /**
     * Snap block highlight to ruled rows that carry most stroke mass (by line centerY votes).
     * Contiguous band around the densest row; sparse descender-only rows are dropped.
     */
    fun snapConservativeVertical(
        lines: List<TextLine>,
        pitch: Float,
        horizontalBounds: RectF,
    ): RectF {
        val p = pitch.coerceAtLeast(1f)
        if (lines.isEmpty()) {
            return snapExpandVertical(horizontalBounds, p)
        }

        val votes = linkedMapOf<Int, Int>()
        for (line in lines) {
            val row = floor(line.bounds.centerY / p).toInt()
            votes[row] = (votes[row] ?: 0) + max(1, line.strokeIndices.size)
        }

        val modeRow = votes.maxByOrNull { it.value }?.key
            ?: return snapExpandVertical(horizontalBounds, p)
        val modeVotes = votes[modeRow] ?: 1
        val thresh = max(1, (modeVotes * ROW_VOTE_FRACTION).roundToInt())

        var lo = modeRow
        var hi = modeRow
        while ((votes[lo - 1] ?: 0) >= thresh) lo--
        while ((votes[hi + 1] ?: 0) >= thresh) hi++

        val top = lo * p
        val bottom = (hi + 1) * p
        return RectF(horizontalBounds.left, top, horizontalBounds.right, bottom)
    }

    /** Ruled line at or below [y] on the grid (if [y] is already on a rule, returns [y]). */
    fun ruledLineAtOrBelow(y: Float, pitch: Float): Float {
        val p = pitch.coerceAtLeast(1f)
        val n = ceil(y / p).toInt().coerceAtLeast(0)
        return n * p
    }
}
