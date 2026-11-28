package org.basnalcorp.shared.systems.handwritten

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.max
import kotlin.math.min

/**
 * Maps between screen coordinates inside the canvas and fixed logical note coordinates.
 * [scale] is letterbox-fit × user zoom; [offsetX]/[offsetY] include letterbox centering + pan.
 */
data class ViewportTransform(
    val logicalSize: Size,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    fun screenToLogical(screenPos: Offset): Offset {
        if (scale <= 0f) return Offset.Zero
        val invScale = 1f / scale
        return Offset(
            x = (screenPos.x - offsetX) * invScale,
            y = (screenPos.y - offsetY) * invScale,
        )
    }

    companion object {
        const val MIN_USER_ZOOM = 1f
        const val MAX_USER_ZOOM = 4f

        fun calculate(
            viewportSize: Size,
            logicalSize: Size,
            userScale: Float = 1f,
            panX: Float = 0f,
            panY: Float = 0f,
        ): ViewportTransform {
            if (viewportSize.width <= 0f || viewportSize.height <= 0f) {
                return ViewportTransform(logicalSize)
            }
            if (logicalSize.width <= 0f || logicalSize.height <= 0f) {
                return ViewportTransform(logicalSize)
            }
            val zoom = userScale.coerceIn(MIN_USER_ZOOM, MAX_USER_ZOOM)
            val fit = min(
                viewportSize.width / logicalSize.width,
                viewportSize.height / logicalSize.height,
            )
            val scale = fit * zoom
            val baseOffsetX = (viewportSize.width - logicalSize.width * scale) / 2f
            val baseOffsetY = (viewportSize.height - logicalSize.height * scale) / 2f
            val (clampedPanX, clampedPanY) = clampPan(
                viewportSize = viewportSize,
                logicalSize = logicalSize,
                scale = scale,
                panX = panX,
                panY = panY,
            )
            return ViewportTransform(
                logicalSize = logicalSize,
                scale = scale,
                offsetX = baseOffsetX + clampedPanX,
                offsetY = baseOffsetY + clampedPanY,
            )
        }

        /**
         * Keeps at least a fraction of the page on-screen.
         * When zoomed out to fit (page smaller than viewport), pan is forced to 0.
         */
        fun clampPan(
            viewportSize: Size,
            logicalSize: Size,
            scale: Float,
            panX: Float,
            panY: Float,
        ): Pair<Float, Float> {
            val pageW = logicalSize.width * scale
            val pageH = logicalSize.height * scale
            val maxPanX = max(0f, (pageW - viewportSize.width) / 2f)
            val maxPanY = max(0f, (pageH - viewportSize.height) / 2f)
            return panX.coerceIn(-maxPanX, maxPanX) to panY.coerceIn(-maxPanY, maxPanY)
        }
    }
}
