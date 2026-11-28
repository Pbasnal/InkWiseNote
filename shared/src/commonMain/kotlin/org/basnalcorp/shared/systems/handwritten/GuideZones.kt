package org.basnalcorp.shared.systems.handwritten

/**
 * Soft spatial guides relative to a text block.
 */
data class GuideZoneLayout(
    val calloutStrip: RectF,
    val listColumns: List<RectF>,
)

object GuideZones {
    private const val CALLOUT_WIDTH_FACTOR = 1.5f
    private const val LIST_COLUMN_WIDTH_FACTOR = 2f
    private const val LIST_LEVELS = 3
    private const val VERTICAL_PAD_FACTOR = 0.25f

    fun layout(block: TextBlock, linePitchPx: Float): GuideZoneLayout {
        val pitch = linePitchPx.coerceAtLeast(1f)
        val calloutW = pitch * CALLOUT_WIDTH_FACTOR
        val colW = pitch * LIST_COLUMN_WIDTH_FACTOR
        val vPad = pitch * VERTICAL_PAD_FACTOR
        val top = block.bounds.top - vPad
        val bottom = block.bounds.bottom + vPad

        val callout = RectF(
            left = block.bounds.left - calloutW,
            top = top,
            right = block.bounds.left,
            bottom = bottom,
        )

        val columns = (0 until LIST_LEVELS).map { level ->
            val left = block.bounds.left + level * colW
            RectF(
                left = left,
                top = top,
                right = left + colW,
                bottom = bottom,
            )
        }

        return GuideZoneLayout(calloutStrip = callout, listColumns = columns)
    }
}
