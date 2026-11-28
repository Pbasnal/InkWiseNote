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
    fun blockBounds_snapToRuledGrid() {
        val strokes = listOf(stroke(10f, 40f, 80f, 40f))
        val block = StrokeBlockSystem.cluster(strokes, pitch).first()
        assertEquals(0f, block.bounds.top % pitch, absoluteTolerance = 0.1f)
        assertEquals(0f, block.bounds.bottom % pitch, absoluteTolerance = 0.1f)
        assertTrue(block.bounds.top <= 40f)
        assertTrue(block.bounds.bottom >= 40f)
        // Highlight hugs ink and stays inside grid bounds (no guide overlap).
        assertTrue(block.inkBounds.top >= block.bounds.top - 0.1f)
        assertTrue(block.inkBounds.bottom <= block.bounds.bottom + 0.1f)
        assertTrue(block.inkBounds.height <= block.bounds.height + 0.1f)
    }

    @Test
    fun descender_doesNotPullExtraRuledRow() {
        // Main ink on one ruled row; a few points dip into the next row (like "g").
        val y = 40f
        val strokes = listOf(
            stroke(10f, y, 80f, y),
            stroke(20f, y, 40f, y),
            stroke(50f, y, 70f, y),
            stroke(30f, y, 30f, y + pitch * 0.85f), // descender
        )
        val block = StrokeBlockSystem.cluster(strokes, pitch).first()
        val aggressive = PageRuledGrid.snapExpandVertical(
            RectF.fromPoints(
                strokes.flatMap { it.points },
                3f,
            ),
            pitch,
        )
        // Conservative highlight should be shorter than min/max expand (drops descender row).
        assertTrue(block.bounds.height <= aggressive.height)
        assertTrue(block.bounds.height <= pitch * 1.01f)
    }

    @Test
    fun oneBlankRuledLine_splitsBlocks() {
        // Two lines of a paragraph (~1 pitch apart) stay together;
        // next paragraph after one blank ruled line (~2 pitch) splits.
        val strokes = listOf(
            stroke(10f, 40f, 80f, 40f),
            stroke(10f, 40f + pitch, 80f, 40f + pitch),
            stroke(10f, 40f + pitch * 3f, 80f, 40f + pitch * 3f),
            stroke(10f, 40f + pitch * 4f, 80f, 40f + pitch * 4f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        assertEquals(2, blocks.size)
    }

    @Test
    fun tallOutlier_doesNotBridgeParagraphs() {
        val strokes = listOf(
            stroke(10f, 40f, 80f, 40f),
            stroke(50f, 30f, 50f, 40f + pitch * 2.5f), // tall bridge
            stroke(10f, 40f + pitch * 3f, 80f, 40f + pitch * 3f),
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
