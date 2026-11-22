package org.basnalcorp.shared.systems.handwritten

/**
 * Fixed logical page size for Chronicle ink. Stroke [StrokePoint] x/y are always in this space
 * (default 595×842, A4 at 72dpi). The UI letterboxes that page inside the card; resizing the card
 * does not change stored coordinates.
 */
data class HandwrittenConfig(
    val defaultColor: Long,
    val defaultThickness: Float,
    val canvasWidth: Int,
    val canvasHeight: Int,
) {
    companion object {
        const val DEFAULT_CANVAS_WIDTH = 595
        const val DEFAULT_CANVAS_HEIGHT = 842

        /** Default pen: blue (ARGB), thickness 3. */
        const val DEFAULT_PEN_COLOR = 0xFF0000FFL
        const val DEFAULT_PEN_THICKNESS = 3f

        /** Default config (no config file in v1). */
        fun default(): HandwrittenConfig = HandwrittenConfig(
            defaultColor = DEFAULT_PEN_COLOR,
            defaultThickness = DEFAULT_PEN_THICKNESS,
            canvasWidth = DEFAULT_CANVAS_WIDTH,
            canvasHeight = DEFAULT_CANVAS_HEIGHT,
        )
    }
}
