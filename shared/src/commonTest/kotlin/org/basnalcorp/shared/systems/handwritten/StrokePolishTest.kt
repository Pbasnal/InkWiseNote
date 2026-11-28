package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StrokePolishTest {
    private fun pts(vararg xy: Float): List<StrokePoint> {
        val out = ArrayList<StrokePoint>()
        var t = 0L
        var i = 0
        while (i + 1 < xy.size) {
            out.add(StrokePoint(xy[i], xy[i + 1], 0.8f, t++))
            i += 2
        }
        return out
    }

    @Test
    fun lightSmooth_keepsEndpoints() {
        val raw = pts(0f, 0f, 10f, 10f, 20f, 0f, 30f, 10f)
        val s = StrokePolish.lightSmooth(raw)
        assertEquals(raw.first().x, s.first().x)
        assertEquals(raw.first().y, s.first().y)
        assertEquals(raw.last().x, s.last().x)
        assertEquals(raw.last().y, s.last().y)
        assertEquals(raw.size, s.size)
    }

    @Test
    fun pressureScale_staysNearBase() {
        assertTrue(StrokePolish.pressureScale(0.2f) >= 0.9f)
        assertTrue(StrokePolish.pressureScale(1f) <= StrokePolish.PRESSURE_MAX_SCALE + 0.001f)
        assertTrue(StrokePolish.strokeWidthScale(pts(0f, 0f, 10f, 0f)) in 0.9f..1.1f)
    }

    @Test
    fun effectivePressure_fallbackWhenZero() {
        assertEquals(0.75f, StrokePolish.effectivePressure(0f), 0.001f)
    }
}
