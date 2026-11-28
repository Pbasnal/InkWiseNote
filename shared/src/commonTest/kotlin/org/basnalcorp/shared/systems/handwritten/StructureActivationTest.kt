package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StructureActivationTest {
    private val pitch = 28f

    private fun blockAt(): TextBlock {
        // Two strokes on one ruled line → realistic ink height for boxing.
        val strokes = listOf(
            Stroke(
                color = 0xFF000000L,
                width = 3f,
                points = listOf(
                    StrokePoint(100f, 96f, 1f, 0),
                    StrokePoint(180f, 96f, 1f, 1),
                ),
            ),
            Stroke(
                color = 0xFF000000L,
                width = 3f,
                points = listOf(
                    StrokePoint(100f, 112f, 1f, 2),
                    StrokePoint(160f, 112f, 1f, 3),
                ),
            ),
        )
        return StrokeBlockSystem.cluster(strokes, pitch).first()
    }

    private fun rectStroke(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        closed: Boolean = true,
    ): Stroke {
        // Dense axis-aligned path around a rectangle (enough points for recognizer).
        val pts = mutableListOf<StrokePoint>()
        var t = 0L
        fun add(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 6) {
            for (i in 0..steps) {
                val f = i / steps.toFloat()
                pts.add(StrokePoint(x0 + (x1 - x0) * f, y0 + (y1 - y0) * f, 1f, t++))
            }
        }
        add(left, top, right, top)
        add(right, top, right, bottom)
        add(right, bottom, left, bottom)
        if (closed) {
            add(left, bottom, left, top)
        } else {
            // Leave a large gap: stop mid-left side.
            add(left, bottom, left, (top + bottom) * 0.5f)
        }
        return Stroke(color = 0xFF000000L, width = 3f, points = pts)
    }

    @Test
    fun guides_flushUnderSnappedBlock_listsFitInTwoLines() {
        val block = blockAt()
        assertEquals(0f, block.bounds.top % pitch, absoluteTolerance = 0.1f)
        assertEquals(0f, block.bounds.bottom % pitch, absoluteTolerance = 0.1f)
        val guides = GuideZones.layout(block, pitch)
        assertEquals(block.bounds.bottom, guides.calloutStrip.top, absoluteTolerance = 0.1f)
        assertEquals(pitch * 2f, guides.calloutStrip.height, absoluteTolerance = 0.1f)
        assertTrue(guides.calloutStrip.width <= pitch * 0.6f)
        val c0 = guides.listColumns[0]
        val c2 = guides.listColumns[2]
        assertTrue(c0.left >= guides.calloutStrip.right - 0.1f)
        assertTrue(c2.bottom <= guides.calloutStrip.bottom + 0.1f)
        assertEquals(c0.width, guides.listColumns[1].width, absoluteTolerance = 0.1f)
        assertTrue(c0.height < pitch)
    }

    @Test
    fun closedBoxAroundBlock_activatesCallout() {
        val block = blockAt()
        val ink = block.inkBounds
        assertTrue(ink.height >= 10f, "test block ink should have height, got ${ink.height}")
        val box = rectStroke(
            left = ink.left - 12f,
            top = ink.top - 12f,
            right = ink.right + 12f,
            bottom = ink.bottom + 12f,
        )
        val result = StructureActivation.recognizeCallout(box, listOf(block))
        assertIs<StructureActivated.Callout>(result)
        assertEquals(block.id, result.blockId)
    }

    @Test
    fun shortVerticalInOldStrip_doesNotActivateCallout() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val calloutX = guides.calloutStrip.centerX
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(calloutX, guides.calloutStrip.top + 4f, 1f, 0),
                StrokePoint(calloutX + 1f, guides.calloutStrip.bottom - 4f, 1f, 1),
            ),
        )
        assertNull(StructureActivation.recognizeCallout(stroke, listOf(block)))
        assertNull(StructureActivation.recognize(stroke, block, guides))
    }

    @Test
    fun openIncompleteBox_doesNotActivateCallout() {
        val block = blockAt()
        val ink = block.inkBounds
        val box = rectStroke(
            left = ink.left - 8f,
            top = ink.top - 8f,
            right = ink.right + 8f,
            bottom = ink.bottom + 8f,
            closed = false,
        )
        assertNull(StructureActivation.recognizeCallout(box, listOf(block)))
    }

    @Test
    fun rectangleWithPoorCoverage_doesNotActivateCallout() {
        val block = blockAt()
        val ink = block.inkBounds
        // Small box covering only a corner of the ink.
        val box = rectStroke(
            left = ink.left - 4f,
            top = ink.top - 4f,
            right = ink.left + ink.width * 0.25f,
            bottom = ink.top + ink.height.coerceAtLeast(28f) * 0.25f + 4f,
        )
        assertNull(StructureActivation.recognizeCallout(box, listOf(block)))
    }

    @Test
    fun scribbleOverBlock_doesNotActivateCallout() {
        val block = blockAt()
        val ink = block.inkBounds
        val pts = (0..20).map { i ->
            StrokePoint(
                x = ink.centerX + (i % 3) * 12f,
                y = ink.centerY + (i % 5) * 7f,
                pressure = 1f,
                timestamp = i.toLong(),
            )
        }
        val stroke = Stroke(color = 0xFF000000L, width = 3f, points = pts)
        assertNull(StructureActivation.recognizeCallout(stroke, listOf(block)))
    }

    @Test
    fun strokeStartingInListBand_activatesListItem() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val band = guides.listColumns[1]
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(band.centerX, band.centerY, 1f, 0),
                StrokePoint(band.centerX + 40f, band.centerY + 2f, 1f, 1),
            ),
        )
        val result = StructureActivation.recognize(stroke, block, guides)
        assertIs<StructureActivated.ListItem>(result)
        assertEquals(2, result.indentLevel)
    }

    @Test
    fun normalInkOutsideZones_activatesNothing() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(block.bounds.right + 80f, block.bounds.centerY, 1f, 0),
                StrokePoint(block.bounds.right + 120f, block.bounds.centerY, 1f, 1),
            ),
        )
        assertNull(StructureActivation.recognize(stroke, block, guides))
        assertNull(StructureActivation.recognizeCallout(stroke, listOf(block)))
    }
}
