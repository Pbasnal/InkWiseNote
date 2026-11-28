package org.basnalcorp.shared.systems.handwritten

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeadingDetectionTest {
    private val pitch = 28f

    private fun block(
        kind: BlockKind,
        blockH: Float,
        lineH: Float,
        inkH: Float = lineH,
        top: Float = 40f,
    ): TextBlock {
        val bounds = RectF(left = 80f, top = top, right = 220f, bottom = top + blockH)
        val ink = RectF(left = 80f, top = top, right = 220f, bottom = top + inkH)
        val line = TextLine(
            bounds = RectF(left = 80f, top = top, right = 220f, bottom = top + lineH),
            strokeIndices = listOf(0),
        )
        return TextBlock(
            id = 0,
            bounds = bounds,
            inkBounds = ink,
            strokeIndices = listOf(0),
            lines = listOf(line),
            kind = kind,
        )
    }

    @Test
    fun tallShortBlock_isHeading() {
        val b = block(
            kind = BlockKind.Paragraph,
            blockH = pitch * 2f,
            lineH = pitch * 1.5f,
        )
        assertTrue(StrokeBlockSystem.looksLikeHeading(b, pitch))
        val tagged = StrokeBlockSystem.applyHeadingTags(listOf(b), pitch)
        assertEquals(BlockKind.Heading, tagged.single().kind)
    }

    @Test
    fun normalBodyLine_staysParagraph() {
        val b = block(
            kind = BlockKind.Paragraph,
            blockH = pitch,
            lineH = pitch * 0.6f,
        )
        assertFalse(StrokeBlockSystem.looksLikeHeading(b, pitch))
        val tagged = StrokeBlockSystem.applyHeadingTags(listOf(b), pitch)
        assertEquals(BlockKind.Paragraph, tagged.single().kind)
    }

    @Test
    fun tallInkInTallMultiLineBlock_staysParagraph() {
        val b = block(
            kind = BlockKind.Paragraph,
            blockH = pitch * 3f,
            lineH = pitch * 1.8f,
        )
        assertFalse(StrokeBlockSystem.looksLikeHeading(b, pitch))
        val tagged = StrokeBlockSystem.applyHeadingTags(listOf(b), pitch)
        assertEquals(BlockKind.Paragraph, tagged.single().kind)
    }

    @Test
    fun listItemWithTallInk_staysListItem() {
        val b = block(
            kind = BlockKind.ListItem,
            blockH = pitch,
            lineH = pitch * 1.8f,
        ).copy(parentId = 0, indentLevel = 1)
        assertFalse(StrokeBlockSystem.looksLikeHeading(b, pitch))
        val tagged = StrokeBlockSystem.applyHeadingTags(listOf(b), pitch)
        assertEquals(BlockKind.ListItem, tagged.single().kind)
        assertEquals(1, tagged.single().indentLevel)
    }

    @Test
    fun headingDropsWhenBlockGrowsPastTwoLines() {
        val heading = block(
            kind = BlockKind.Heading,
            blockH = pitch * 2f,
            lineH = pitch * 1.6f,
        )
        assertEquals(BlockKind.Heading, StrokeBlockSystem.applyHeadingTags(listOf(heading), pitch).single().kind)

        val grown = heading.copy(
            bounds = heading.bounds.copy(bottom = heading.bounds.top + pitch * 3f),
        )
        assertEquals(BlockKind.Paragraph, StrokeBlockSystem.applyHeadingTags(listOf(grown), pitch).single().kind)
    }

    @Test
    fun paragraphClassHelper() {
        assertTrue(BlockKind.Paragraph.isParagraphClass())
        assertTrue(BlockKind.Heading.isParagraphClass())
        assertFalse(BlockKind.ListItem.isParagraphClass())
    }

    @Test
    fun oneTallStrokeAmongBody_staysParagraph() {
        // Max line-union height would look like a heading; median stroke height does not.
        fun stroke(y0: Float, y1: Float, x: Float): Stroke = Stroke(
            color = 0xFF000000L,
            width = 2f,
            points = listOf(
                StrokePoint(x, y0, 1f, 0),
                StrokePoint(x + 8f, y1, 1f, 1),
            ),
        )
        val top = 40f
        val body = (0 until 8).map { i ->
            stroke(top + pitch * 0.2f, top + pitch * 0.75f, 80f + i * 12f)
        }
        val tall = stroke(top, top + pitch * 1.8f, 200f)
        val strokes = body + tall
        val indices = strokes.indices.toList()
        val lineBounds = indices.fold(RectF.fromPoints(strokes[0].points, 2f)) { acc, i ->
            acc.union(RectF.fromPoints(strokes[i].points, 2f))
        }
        val b = TextBlock(
            id = 0,
            bounds = RectF(80f, top, 220f, top + pitch),
            inkBounds = RectF(80f, top, 220f, top + pitch),
            strokeIndices = indices,
            lines = listOf(TextLine(bounds = lineBounds, strokeIndices = indices)),
            kind = BlockKind.Paragraph,
        )
        assertTrue(lineBounds.height >= pitch * 1.5f)
        assertFalse(StrokeBlockSystem.looksLikeHeading(b, pitch, strokes))
        assertEquals(
            BlockKind.Paragraph,
            StrokeBlockSystem.applyHeadingTags(listOf(b), pitch, strokes).single().kind,
        )
    }

    @Test
    fun headingHighlightExpandsToTwoRuledLines() {
        // Conservative snap often yields 1 row; tall ink still spans into the next.
        val top = pitch * 2f
        val ink = RectF(left = 80f, top = top + 2f, right = 220f, bottom = top + pitch * 1.6f)
        val oneRow = RectF(left = 80f, top = top, right = 220f, bottom = top + pitch)
        val b = TextBlock(
            id = 0,
            bounds = oneRow,
            inkBounds = RectF(
                left = ink.left,
                top = ink.top.coerceAtLeast(oneRow.top),
                right = ink.right,
                bottom = ink.bottom.coerceAtMost(oneRow.bottom),
            ),
            strokeIndices = listOf(0),
            lines = listOf(TextLine(bounds = ink, strokeIndices = listOf(0))),
            kind = BlockKind.Paragraph,
        )
        assertTrue(StrokeBlockSystem.looksLikeHeading(b, pitch))
        val tagged = StrokeBlockSystem.applyHeadingTags(listOf(b), pitch).single()
        assertEquals(BlockKind.Heading, tagged.kind)
        assertEquals(pitch * 2f, tagged.bounds.height, absoluteTolerance = 0.5f)
        assertEquals(pitch * 2f, tagged.inkBounds.height, absoluteTolerance = 0.5f)
    }
}
