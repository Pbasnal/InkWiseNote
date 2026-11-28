package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StrokeBlockSystemTest {
    private val pitch = 28f

    private fun stroke(vararg xy: Float, y: Float = 0f): Stroke {
        val points = mutableListOf<StrokePoint>()
        var i = 0
        while (i < xy.size - 1) {
            points.add(StrokePoint(xy[i], xy[i + 1], 1f, i.toLong()))
            i += 2
        }
        if (points.isEmpty()) {
            points.add(StrokePoint(0f, y, 1f, 0))
        }
        return Stroke(color = 0xFF000000L, width = 3f, points = points)
    }

    @Test
    fun emptyStrokes_yieldNoBlocks() {
        assertTrue(StrokeBlockSystem.cluster(emptyList(), pitch).isEmpty())
    }

    @Test
    fun nearbyStrokes_formSingleBlock() {
        val strokes = listOf(
            stroke(10f, 40f, 40f, 40f),
            stroke(50f, 42f, 80f, 41f),
            stroke(10f, 68f, 70f, 70f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        assertEquals(1, blocks.size)
        assertEquals(3, blocks[0].strokeIndices.size)
        assertTrue(blocks[0].lines.size >= 1)
    }

    @Test
    fun largeVerticalGap_splitsBlocks() {
        val strokes = listOf(
            stroke(10f, 40f, 80f, 40f),
            stroke(10f, 200f, 80f, 200f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        assertEquals(2, blocks.size)
    }

    @Test
    fun hitTest_returnsInnermostBlock() {
        val strokes = listOf(
            stroke(10f, 40f, 80f, 40f),
            stroke(10f, 200f, 80f, 200f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        assertEquals(2, blocks.size)
        val hit = StrokeBlockSystem.hitTest(blocks, 40f, 40f, pitch)
        assertNotNull(hit)
        assertEquals(blocks[0].id, hit.id)
        assertNull(StrokeBlockSystem.hitTest(blocks, 40f, 120f, pitch))
    }
}
