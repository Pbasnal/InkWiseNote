package org.basnalcorp.shared.systems.handwritten.newcanvas

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.collections.get
import kotlin.compareTo

class GPUCanvasCache(
    val logicalWidth: Int = 1920,
    val logicalHeight: Int = 1080
) {
    val textureBitmap = ImageBitmap(logicalWidth, logicalHeight, ImageBitmapConfig.Argb8888)
    private val offscreenCanvas = Canvas(textureBitmap)
    private val drawScope = CanvasDrawScope()

    init {
        // Fill initial background paper color
        clear()
    }

    fun clear() {
        drawScope.draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = offscreenCanvas,
            size = Size(logicalWidth.toFloat(), logicalHeight.toFloat())
        ) {
            drawRect(color = Color(0xFFFDFBF7)) // Warm paper background
        }
    }

    fun bakeActiveStroke(store: StrokeDataStore, paint: Paint) {
        if (store.count < 2) return

        val path = Path().apply {
            moveTo(store.posX[0], store.posY[0])
            for (i in 1 until store.count) {
                lineTo(store.posX[i], store.posY[i])
            }
        }

        // Draw permanently into the offscreen GPU bitmap
        offscreenCanvas.drawPath(path, paint)
    }
}