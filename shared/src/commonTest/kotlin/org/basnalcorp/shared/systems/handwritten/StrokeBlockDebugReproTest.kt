package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StrokeBlockDebugReproTest {
    private fun lineStroke(y: Float, x0: Float = 40f, x1: Float = 200f): Stroke =
        Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(x0, y, 1f, 0),
                StrokePoint(x1, y, 1f, 1),
            ),
        )

    @Test
    fun guideZonesSitBelowBlock() {
        val pitch = 28f
        val strokes = listOf(lineStroke(40f), lineStroke(40f + pitch))
        val block = StrokeBlockSystem.cluster(strokes, pitch).first()
        val guides = GuideZones.layout(block, pitch)
        val col0 = guides.listColumns.first()
        assertTrue(guides.calloutStrip.top >= block.bounds.bottom - 0.1f)
        assertEquals(1, guides.listColumns.size)
        assertEquals(block.bounds.bottom, col0.top, absoluteTolerance = 0.1f)
        assertEquals(pitch, col0.height, absoluteTolerance = 0.1f)
    }
}
