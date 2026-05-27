package org.basnalcorp.shared.systems.handwritten

/**
 * Canvas and pen defaults for the handwritten drawing system.
 * Canvas size is in pixels; strokes are stored in this coordinate system.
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
