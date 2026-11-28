package org.basnalcorp.shared.systems.handwritten

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ViewportTransformTest {

    @Test
    fun screenToLogicalAt2xMapsThroughCombinedScale() {
        val viewport = Size(600f, 800f)
        val logical = Size(300f, 400f)
        val t = ViewportTransform.calculate(viewport, logical, userScale = 2f, panX = 0f, panY = 0f)
        // fit = min(600/300, 800/400) = 2; with userScale 2 → scale 4
        assertEquals(4f, t.scale, 0.001f)
        val centerScreen = Offset(viewport.width / 2f, viewport.height / 2f)
        val logicalPt = t.screenToLogical(centerScreen)
        assertEquals(logical.width / 2f, logicalPt.x, 1f)
        assertEquals(logical.height / 2f, logicalPt.y, 1f)
    }

    @Test
    fun userScaleClampedToMax() {
        val t = ViewportTransform.calculate(
            Size(100f, 100f),
            Size(100f, 100f),
            userScale = 99f,
        )
        assertEquals(ViewportTransform.MAX_USER_ZOOM, t.scale, 0.001f)
    }

    @Test
    fun clampPanZerosWhenPageFits() {
        val (x, y) = ViewportTransform.clampPan(
            viewportSize = Size(800f, 800f),
            logicalSize = Size(100f, 100f),
            scale = 1f,
            panX = 50f,
            panY = 50f,
        )
        assertEquals(0f, x, 0.001f)
        assertEquals(0f, y, 0.001f)
    }

    @Test
    fun clampPanAllowsOffsetWhenZoomed() {
        val (x, y) = ViewportTransform.clampPan(
            viewportSize = Size(100f, 100f),
            logicalSize = Size(100f, 100f),
            scale = 3f,
            panX = 1000f,
            panY = -1000f,
        )
        assertTrue(x <= 100f)
        assertTrue(y >= -100f)
    }
}
