package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Runtime repro for block-gap / guide-overlap hypotheses (writes agent debug NDJSON on JVM).
 */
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

    private fun tallOutlier(x: Float, y0: Float, y1: Float): Stroke =
        Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(x, y0, 1f, 0),
                StrokePoint(x, y1, 1f, 1),
            ),
        )

    @Test
    fun densityPitch_oneRuledGap_stillMerges() {
        // Hypothesis A: pitch from density.toPx() (~3x) makes maxGap too large
        val densityPitch = 28f * 3f // xxxhdpi-ish
        val strokes = listOf(
            lineStroke(40f),
            lineStroke(40f + densityPitch), // next ruled line
            // one blank ruled line, then next paragraph
            lineStroke(40f + densityPitch * 3f),
            lineStroke(40f + densityPitch * 4f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, densityPitch)
        agentDebugLog(
            hypothesisId = "A",
            location = "StrokeBlockDebugReproTest.densityPitch",
            message = "one blank ruled line between paragraphs",
            data = mapOf(
                "pitch" to densityPitch.toString(),
                "maxGap" to (densityPitch * 1.35f).toString(),
                "blockCount" to blocks.size.toString(),
                "expectedSplit" to "2",
            ),
        )
        // Document current (buggy) behavior for analysis; assertion soft for evidence run
        assertTrue(blocks.isNotEmpty())
    }

    @Test
    fun logicalPitch_oneRuledGap_behavior() {
        val pitch = 28f
        val strokes = listOf(
            lineStroke(40f),
            lineStroke(40f + pitch),
            lineStroke(40f + pitch * 3f),
            lineStroke(40f + pitch * 4f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        agentDebugLog(
            hypothesisId = "A",
            location = "StrokeBlockDebugReproTest.logicalPitch",
            message = "same geometry with logical pitch 28",
            data = mapOf(
                "pitch" to pitch.toString(),
                "maxGap" to (pitch * 1.35f).toString(),
                "blockCount" to blocks.size.toString(),
            ),
        )
        assertTrue(blocks.isNotEmpty())
    }

    @Test
    fun outlierInflatesGapAway() {
        val pitch = 28f
        val strokes = listOf(
            lineStroke(40f),
            tallOutlier(50f, 30f, 40f + pitch * 2.2f), // bridges toward next paragraph
            lineStroke(40f + pitch * 3f),
        )
        val blocks = StrokeBlockSystem.cluster(strokes, pitch)
        agentDebugLog(
            hypothesisId = "B",
            location = "StrokeBlockDebugReproTest.outlier",
            message = "tall outlier bridging paragraphs",
            data = mapOf(
                "blockCount" to blocks.size.toString(),
                "blockH" to blocks.joinToString(",") { it.bounds.height.toInt().toString() },
            ),
        )
        assertTrue(blocks.isNotEmpty())
    }

    @Test
    fun guideZonesSitBelowBlock() {
        val pitch = 28f
        val strokes = listOf(lineStroke(40f), lineStroke(40f + pitch))
        val block = StrokeBlockSystem.cluster(strokes, pitch).first()
        val guides = GuideZones.layout(block, pitch)
        val col0 = guides.listColumns.first()
        agentDebugLog(
            hypothesisId = "guides_layout",
            location = "StrokeBlockDebugReproTest.guides",
            message = "below-block guides",
            data = mapOf(
                "calloutT" to guides.calloutStrip.top.toString(),
                "col0T" to col0.top.toString(),
                "blockB" to block.bounds.bottom.toString(),
            ),
        )
        assertTrue(guides.calloutStrip.top >= block.bounds.bottom - 0.1f)
        assertEquals(1, guides.listColumns.size)
        assertEquals(block.bounds.bottom, col0.top, absoluteTolerance = 0.1f)
        assertEquals(pitch, col0.height, absoluteTolerance = 0.1f)
    }
}
