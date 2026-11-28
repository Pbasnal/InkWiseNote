package org.basnalcorp.shared.systems.handwritten

/**
 * Soft spatial guides relative to a text block, snapped to the page ruled/dot grid.
 *
 * Flush under the (grid-snapped) block:
 * - One list guide = the next ruled line below the block (full block width)
 * - Callout strip kept in the model for compatibility but unused in UI (box callout)
 */
data class GuideZoneLayout(
    val calloutStrip: RectF,
    /** Single list line band (size 1). Named listColumns for compatibility. */
    val listColumns: List<RectF>,
)

object GuideZones {
    /** Reserved thin strip (undrawn); list uses the full line. */
    private const val CALLOUT_WIDTH_FACTOR = 0.45f
    /** Exactly one ruled line below the block. */
    private const val GUIDE_HEIGHT_LINES = 1f
    /** Horizontal inset for the list guide under [block], in multiples of pitch. */
    const val LIST_INDENT_PITCH_FACTOR = 1f

    /** Left edge of the list guide / marker column under [block] (one indent step in). */
    fun listContentLeft(block: TextBlock, linePitchPx: Float): Float {
        val pitch = linePitchPx.coerceAtLeast(1f)
        return block.bounds.left + pitch * LIST_INDENT_PITCH_FACTOR
    }

    fun layout(block: TextBlock, linePitchPx: Float, debugLog: Boolean = false): GuideZoneLayout {
        val pitch = linePitchPx.coerceAtLeast(1f)
        val regionTop = PageRuledGrid.ruledLineAtOrBelow(block.bounds.bottom, pitch)
        return layoutOnLine(block, regionTop, pitch, debugLog)
    }

    /**
     * Guide band forced onto [regionTop] (one pitch tall), indented under [block].
     * Used when the pen is on a child's next line but X selects an ancestor host.
     */
    fun layoutOnLine(
        block: TextBlock,
        regionTop: Float,
        linePitchPx: Float,
        debugLog: Boolean = false,
    ): GuideZoneLayout {
        val pitch = linePitchPx.coerceAtLeast(1f)
        val regionBottom = regionTop + pitch * GUIDE_HEIGHT_LINES
        val contentLeft = listContentLeft(block, pitch)

        val calloutW = pitch * CALLOUT_WIDTH_FACTOR
        val callout = RectF(
            left = contentLeft,
            top = regionTop,
            right = contentLeft + calloutW,
            bottom = regionBottom,
        )

        val listBand = RectF(
            left = contentLeft,
            top = regionTop,
            right = maxOf(block.bounds.right, contentLeft + pitch * 4f),
            bottom = regionBottom,
        )

        val layout = GuideZoneLayout(calloutStrip = callout, listColumns = listOf(listBand))

        // #region agent log
        if (debugLog) {
            agentDebugLog(
                hypothesisId = "guides_layout",
                location = "GuideZones.layoutOnLine",
                message = "guide layout single list line",
                data = mapOf(
                    "runId" to "guide-x",
                    "blockT" to block.bounds.top.toString(),
                    "blockB" to block.bounds.bottom.toString(),
                    "regionTop" to regionTop.toString(),
                    "regionBottom" to regionBottom.toString(),
                    "listBandCount" to "1",
                    "listH" to (listBand.height / pitch).toString(),
                    "gapBelowBlock" to (regionTop - block.bounds.bottom).toString(),
                    "pitch" to pitch.toString(),
                ),
            )
        }
        // #endregion

        return layout
    }
}
