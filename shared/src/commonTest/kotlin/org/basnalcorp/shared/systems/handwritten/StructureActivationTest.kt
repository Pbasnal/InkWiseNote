package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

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
    fun verticalStrokeInCallout_activatesCallout() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val calloutX = (guides.calloutStrip.left + guides.calloutStrip.right) * 0.5f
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
    fun strokeStartingInListColumn_activatesListItem() {
        val block = blockAt()
        val guides = GuideZones.layout(block, pitch)
        val col = guides.listColumns[1]
        // Start below the block body so we don't treat in-block writing as a list gesture.
        val startY = block.bounds.bottom + 2f
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(col.centerX, startY, 1f, 0),
                StrokePoint(col.centerX + 40f, startY + 2f, 1f, 1),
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
        val pastColumns = guides.listColumns.last().right + 40f
        val stroke = Stroke(
            color = 0xFF000000L,
            width = 3f,
            points = listOf(
                StrokePoint(pastColumns, block.bounds.centerY, 1f, 0),
                StrokePoint(pastColumns + 40f, block.bounds.centerY, 1f, 1),
            ),
        )
        assertNull(StructureActivation.recognize(stroke, block, guides))
    }
}
