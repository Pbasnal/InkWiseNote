package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StructureActivationTest {
    private val pitch = 28f

    private fun blockAt(): TextBlock {
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(100f, 100f, 1f, 0),
                StrokePoint(180f, 100f, 1f, 1),
            ),
        )
        return StrokeBlockSystem.cluster(listOf(stroke), pitch).first()
    }

    @Test
    fun guides_flushUnderSnappedBlock_listsFitInTwoLines() {
        val block = blockAt()
        // Block highlight snapped to ruled lines
        assertEquals(0f, block.bounds.top % pitch, absoluteTolerance = 0.1f)
        assertEquals(0f, block.bounds.bottom % pitch, absoluteTolerance = 0.1f)
        val guides = GuideZones.layout(block, pitch)
        // No empty ruled line between highlight and guides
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
    fun verticalStrokeInCallout_activatesCallout() {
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
        val result = StructureActivation.recognize(stroke, block, guides)
        assertIs<StructureActivated.Callout>(result)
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
    }
}
