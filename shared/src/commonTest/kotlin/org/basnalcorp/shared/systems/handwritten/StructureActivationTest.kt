package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StructureActivationTest {
    private val pitch = 28f

    private fun blockAt(): TextBlock {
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
            add(left, bottom, left, (top + bottom) * 0.5f)
        }
        return Stroke(color = 0xFF000000L, width = 3f, points = pts)
    }

    private fun dashInBand(band: RectF): Stroke {
        val y = band.centerY
        val x0 = band.left + 4f
        val x1 = x0 + pitch * 0.55f
        return Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(x0, y, 1f, 0),
                StrokePoint(x1, y + 0.5f, 1f, 1),
            ),
        )
    }

    private fun bulletInBand(band: RectF): Stroke {
        val cx = band.left + pitch * 0.18f
        val cy = band.centerY
        val r = pitch * 0.12f
        return Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(cx - r, cy, 1f, 0),
                StrokePoint(cx, cy - r, 1f, 1),
                StrokePoint(cx + r, cy, 1f, 2),
                StrokePoint(cx, cy + r, 1f, 3),
                StrokePoint(cx - r * 0.5f, cy, 1f, 4),
            ),
        )
    }

    @Test
    fun guides_flushUnderSnappedBlock_singleListLine() {
        val block = blockAt()
        assertEquals(0f, block.bounds.top % pitch, absoluteTolerance = 0.1f)
        assertEquals(0f, block.bounds.bottom % pitch, absoluteTolerance = 0.1f)
        val guides = GuideZones.layout(block, pitch)
        assertEquals(1, guides.listColumns.size)
        val band = guides.listColumns.first()
        assertEquals(block.bounds.bottom, band.top, absoluteTolerance = 0.1f)
        assertEquals(pitch, band.height, absoluteTolerance = 0.1f)
        val expectedLeft = GuideZones.listContentLeft(block, pitch)
        assertEquals(expectedLeft, band.left, absoluteTolerance = 0.1f)
        assertTrue(expectedLeft > block.bounds.left + pitch * 0.5f)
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
        assertNull(StructureActivation.recognize(stroke, block, guides, pitch))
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
    fun dashInListBand_activatesListItem() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val band = guides.listColumns.first()
        val result = StructureActivation.recognize(dashInBand(band), block, guides, pitch)
        assertIs<StructureActivated.ListItem>(result)
        assertEquals(block.id, result.parentId)
        assertEquals(1, result.indentLevel)
    }

    @Test
    fun bulletInListBand_activatesListItem() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val band = guides.listColumns[0]
        val result = StructureActivation.recognize(bulletInBand(band), block, guides, pitch)
        assertIs<StructureActivated.ListItem>(result)
        assertEquals(1, result.indentLevel)
    }

    @Test
    fun longProseInListBand_doesNotActivateList() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val band = guides.listColumns[0]
        val y = band.centerY
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(band.left + 4f, y, 1f, 0),
                StrokePoint(band.right - 4f, y + 1f, 1f, 1),
            ),
        )
        assertNull(StructureActivation.recognize(stroke, block, guides, pitch))
    }

    @Test
    fun shortVerticalInListBand_doesNotActivateList() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val band = guides.listColumns[0]
        val x = band.left + 8f
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(x, band.top + 2f, 1f, 0),
                StrokePoint(x + 1f, band.bottom - 2f, 1f, 1),
            ),
        )
        assertNull(StructureActivation.recognize(stroke, block, guides, pitch))
    }

    @Test
    fun applyListBindings_splitsChildFromParent() {
        val parentStroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(100f, 100f, 1f, 0),
                StrokePoint(200f, 100f, 1f, 1),
            ),
        )
        val marker = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(100f, 150f, 1f, 2),
                StrokePoint(118f, 150f, 1f, 3),
            ),
        )
        val strokes = listOf(parentStroke, marker)
        val clustered = StrokeBlockSystem.cluster(strokes, pitch)
        val parentIndices = clustered.first().strokeIndices.toSet()
        val bindings = listOf(
            ListBinding(
                parentStrokeIndices = setOf(0),
                childStrokeIndices = setOf(1),
                indentLevel = 1,
            ),
        )
        val result = StrokeBlockSystem.applyListBindings(clustered, strokes, bindings, pitch)
        val paragraphs = result.filter { it.kind == BlockKind.Paragraph }
        val lists = result.filter { it.kind == BlockKind.ListItem }
        assertEquals(1, paragraphs.size)
        assertEquals(1, lists.size)
        assertEquals(paragraphs.first().id, lists.first().parentId)
        assertEquals(1, lists.first().indentLevel)
        assertTrue(0 in paragraphs.first().strokeIndices)
        assertTrue(1 in lists.first().strokeIndices)
        assertTrue(parentIndices.isNotEmpty())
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
        assertNull(StructureActivation.recognize(stroke, block, guides, pitch))
        assertNull(StructureActivation.recognizeCallout(stroke, listOf(block)))
    }
}
