package org.basnalcorp.shared.systems.handwritten

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min

/**
 * Maps between screen coordinates inside the canvas and fixed logical note coordinates.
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
        fun calculate(viewportSize: Size, logicalSize: Size): ViewportTransform {
            if (viewportSize.width <= 0f || viewportSize.height <= 0f) {
                return ViewportTransform(logicalSize)
            }
            val scale = min(
                viewportSize.width / logicalSize.width,
                viewportSize.height / logicalSize.height,
            )
            val offsetX = (viewportSize.width - logicalSize.width * scale) / 2f
            val offsetY = (viewportSize.height - logicalSize.height * scale) / 2f
            return ViewportTransform(logicalSize, scale, offsetX, offsetY)
        }
    }
}