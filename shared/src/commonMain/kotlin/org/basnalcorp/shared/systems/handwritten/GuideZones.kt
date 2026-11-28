package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs

/**
 * Soft spatial guides relative to a text block, snapped to the page ruled/dot grid.
 *
 * Flush under the (grid-snapped) block — no empty ruled line between highlight and guides:
 * - Callout: thin strip on the **left**, exactly **2 line pitches** tall
 * - List levels: bands to the **right of the callout**, stacked vertically,
 *   equal width, all three fitting inside that same 2-line band
 */
data class GuideZoneLayout(
    val calloutStrip: RectF,
    val listColumns: List<RectF>,
)

object GuideZones {
    /** Thin callout width relative to line pitch. */
    private const val CALLOUT_WIDTH_FACTOR = 0.45f
    /** Callout / list stack height in ruled lines. */
    private const val GUIDE_HEIGHT_LINES = 2f
    private const val LIST_LEVELS = 3
    /** Tiny gap between list bands inside the 2-line band. */
    private const val LIST_INNER_GAP_FACTOR = 0.04f

    fun layout(block: TextBlock, linePitchPx: Float): GuideZoneLayout {
        val pitch = linePitchPx.coerceAtLeast(1f)
        // Block bounds are grid-snapped; start guides at block bottom (no skipped line).
        val regionTop = PageRuledGrid.ruledLineAtOrBelow(block.bounds.bottom, pitch)
        val regionBottom = regionTop + pitch * GUIDE_HEIGHT_LINES

        val calloutW = pitch * CALLOUT_WIDTH_FACTOR
        val callout = RectF(
            left = block.bounds.left,
            top = regionTop,
            right = block.bounds.left + calloutW,
            bottom = regionBottom,
        )

        val listLeft = callout.right + pitch * LIST_INNER_GAP_FACTOR
        val listRight = maxOf(block.bounds.right, listLeft + pitch * 4f)
        val innerGap = pitch * LIST_INNER_GAP_FACTOR
        val usableH = (regionBottom - regionTop) - innerGap * (LIST_LEVELS - 1)
        val bandH = usableH / LIST_LEVELS
        val columns = (0 until LIST_LEVELS).map { level ->
            val top = regionTop + level * (bandH + innerGap)
            RectF(
                left = listLeft,
                top = top,
                right = listRight,
                bottom = top + bandH,
            )
        }

        val layout = GuideZoneLayout(calloutStrip = callout, listColumns = columns)

        // #region agent log
        val col0 = columns.firstOrNull()
        val col2 = columns.getOrNull(2)
        val gapBelowBlock = regionTop - block.bounds.bottom
        agentDebugLog(
            hypothesisId = "guides_layout",
            location = "GuideZones.layout",
            message = "guide layout v5 flush grid",
            data = mapOf(
                "runId" to "post-fix",
                "blockT" to block.bounds.top.toString(),
                "blockB" to block.bounds.bottom.toString(),
                "blockOnGrid" to (abs(block.bounds.bottom % pitch) < 0.01f ||
                    abs(block.bounds.bottom % pitch - pitch) < 0.01f).toString(),
                "regionTop" to regionTop.toString(),
                "gapBelowBlock" to gapBelowBlock.toString(),
                "calloutLines" to (callout.height / pitch).toString(),
                "listFitsInTwoLines" to ((col2?.bottom ?: 0f) <= regionBottom + 0.5f).toString(),
                "listToRightOfCallout" to ((col0?.left ?: 0f) >= callout.right - 0.5f).toString(),
                "pitch" to pitch.toString(),
            ),
        )
        // #endregion

        return layout
    }
}
