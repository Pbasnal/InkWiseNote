package org.basnalcorp.shared.systems.handwritten

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class RectF(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun padded(pad: Float): RectF = RectF(left - pad, top - pad, right + pad, bottom + pad)

    val area: Float get() = (width * height).coerceAtLeast(0f)

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom

    fun intersect(other: RectF): RectF? {
        val l = max(left, other.left)
        val t = max(top, other.top)
        val r = min(right, other.right)
        val b = min(bottom, other.bottom)
        if (r <= l || b <= t) return null
        return RectF(l, t, r, b)
    }

    fun union(other: RectF): RectF = RectF(
        left = min(left, other.left),
        top = min(top, other.top),
        right = max(right, other.right),
        bottom = max(bottom, other.bottom),
    )

    companion object {
        fun fromPoints(points: List<StrokePoint>, strokeWidth: Float): RectF {
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (p in points) {
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
            val half = strokeWidth * 0.5f
            return RectF(minX - half, minY - half, maxX + half, maxY + half)
        }
    }
}

data class TextLine(
    val bounds: RectF,
    val strokeIndices: List<Int>,
)

enum class BlockKind {
    Paragraph,
    Heading,
    ListItem,
}

/** Paragraph or heading — both host list guides / list children. */
fun BlockKind.isParagraphClass(): Boolean =
    this == BlockKind.Paragraph || this == BlockKind.Heading

/**
 * Links list-item strokes to a parent paragraph across reclusters (ids change; stroke sets do not).
 */
data class ListBinding(
    val parentStrokeIndices: Set<Int>,
    val childStrokeIndices: Set<Int>,
    val indentLevel: Int,
)

data class TextBlock(
    val id: Int,
    /** Grid-snapped bounds for guides / hit-testing. */
    val bounds: RectF,
    /** Tight ink AABB for the grey highlight (no full-row expand). */
    val inkBounds: RectF,
    val strokeIndices: List<Int>,
    val lines: List<TextLine>,
    val kind: BlockKind = BlockKind.Paragraph,
    val parentId: Int? = null,
    val indentLevel: Int = 0,
)

/**
 * Clusters strokes into lines then blocks using [linePitchPx] (page rule spacing in logical px).
 *
 * Block splits use line **center** distance so one blank ruled line separates paragraphs,
 * even when stroke AABBs overlap vertically. Tall outlier strokes are height-clamped.
 */
object StrokeBlockSystem {
    private const val LINE_Y_FACTOR = 0.55f
    /** Centers ≥ this × pitch → new block (~one blank ruled line between text lines). */
    private const val BLOCK_CENTER_GAP_FACTOR = 1.55f
    private const val HIT_PAD_FACTOR = 0.35f
    private const val OUTLIER_HEIGHT_FACTOR = 2.2f
    /** Tallest line ink ≥ this × pitch → heading (single level). */
    const val HEADING_MIN_LINE_PITCH_FACTOR = 1.5f
    /** Snapped block taller than this × pitch stays a paragraph. */
    const val HEADING_MAX_BLOCK_PITCH_FACTOR = 2f

    /**
     * Size-based heading: non-list, short block (≤ 2 ruled lines), tallest line ≥ 1.5× pitch.
     */
    fun looksLikeHeading(block: TextBlock, pitch: Float): Boolean {
        if (block.kind == BlockKind.ListItem) return false
        val p = pitch.coerceAtLeast(1f)
        if (block.bounds.height > p * HEADING_MAX_BLOCK_PITCH_FACTOR + 0.5f) return false
        val tallestLine = block.lines.maxOfOrNull { it.bounds.height } ?: block.inkBounds.height
        return tallestLine >= p * HEADING_MIN_LINE_PITCH_FACTOR
    }

    /** Retag qualifying paragraphs as [BlockKind.Heading]; leave list items unchanged. */
    fun applyHeadingTags(blocks: List<TextBlock>, linePitchPx: Float): List<TextBlock> {
        val pitch = linePitchPx.coerceAtLeast(1f)
        return blocks.map { block ->
            when {
                block.kind == BlockKind.ListItem -> block
                looksLikeHeading(block.copy(kind = BlockKind.Paragraph), pitch) ->
                    expandHeadingBand(block, pitch).copy(kind = BlockKind.Heading)
                else -> block.copy(kind = BlockKind.Paragraph, indentLevel = 0)
            }
        }
    }

    /**
     * Tall heading ink often votes as a single ruled row under conservative snap,
     * which also clips [TextBlock.inkBounds]. Expand from raw line AABBs (capped at
     * 2× pitch) so highlight + guides cover the full heading band.
     */
    private fun expandHeadingBand(block: TextBlock, pitch: Float): TextBlock {
        var rawInk = block.inkBounds
        for (line in block.lines) {
            rawInk = rawInk.union(line.bounds)
        }
        val expanded = PageRuledGrid.snapExpandVertical(rawInk, pitch)
        val top = minOf(block.bounds.top, expanded.top)
        val bottom = minOf(expanded.bottom, top + pitch * HEADING_MAX_BLOCK_PITCH_FACTOR)
        val bounds = RectF(
            left = block.bounds.left,
            top = top,
            right = block.bounds.right,
            bottom = maxOf(block.bounds.bottom, bottom),
        ).let {
            // Cap total height at 2× pitch from [top].
            if (it.height <= pitch * HEADING_MAX_BLOCK_PITCH_FACTOR + 0.5f) it
            else RectF(it.left, top, it.right, top + pitch * HEADING_MAX_BLOCK_PITCH_FACTOR)
        }
        val ink = RectF(
            left = block.inkBounds.left,
            top = bounds.top,
            right = block.inkBounds.right,
            bottom = bounds.bottom,
        )
        return block.copy(bounds = bounds, inkBounds = ink)
    }

    fun cluster(strokes: List<Stroke>, linePitchPx: Float): List<TextBlock> {
        if (strokes.isEmpty()) return emptyList()
        val pitch = linePitchPx.coerceAtLeast(1f)
        val rawBounds = strokes.mapIndexed { index, stroke ->
            index to RectF.fromPoints(stroke.points, stroke.width)
        }

        val heights = rawBounds.map { it.second.height }.sorted()
        val medianH = if (heights.isEmpty()) 0f else heights[heights.size / 2]
        val maxStrokeH = max(medianH * OUTLIER_HEIGHT_FACTOR, pitch)
        val tallOutliers = rawBounds.count { it.second.height > maxStrokeH }

        val strokeBounds = rawBounds.map { (index, rect) ->
            index to clampStrokeHeight(rect, maxStrokeH)
        }

        val lines = clusterLines(strokeBounds, pitch)
        val blocks = clusterBlocks(lines, pitch)

        // #region agent log
        val centerSplit = pitch * BLOCK_CENTER_GAP_FACTOR
        val sortedLines = lines.sortedBy { it.bounds.centerY }
        val aabbGaps = if (sortedLines.size < 2) emptyList() else {
            (1 until sortedLines.size).map { i ->
                sortedLines[i].bounds.top - sortedLines[i - 1].bounds.bottom
            }
        }
        val centerGaps = if (sortedLines.size < 2) emptyList() else {
            (1 until sortedLines.size).map { i ->
                sortedLines[i].bounds.centerY - sortedLines[i - 1].bounds.centerY
            }
        }
        agentDebugLog(
            hypothesisId = "A_B_C",
            location = "StrokeBlockSystem.cluster",
            message = "cluster result",
            data = mapOf(
                "runId" to "post-fix",
                "strokeCount" to strokes.size.toString(),
                "pitch" to pitch.toString(),
                "centerSplit" to centerSplit.toString(),
                "medianStrokeH" to medianH.toString(),
                "tallOutliers" to tallOutliers.toString(),
                "lineCount" to lines.size.toString(),
                "blockCount" to blocks.size.toString(),
                "lineGaps" to aabbGaps.joinToString(",") { it.toInt().toString() },
                "centerGaps" to centerGaps.joinToString(",") { it.toInt().toString() },
                "lineHeights" to lines.joinToString(",") { it.bounds.height.toInt().toString() },
                "blockHeights" to blocks.joinToString(",") { it.bounds.height.toInt().toString() },
            ),
        )
        // #endregion

        return blocks
    }

    fun hitTest(blocks: List<TextBlock>, x: Float, y: Float, linePitchPx: Float): TextBlock? {
        val pad = linePitchPx.coerceAtLeast(1f) * HIT_PAD_FACTOR
        // Exact (unpadded) hits win over padded ones so a list item's pad doesn't steal
        // the sibling line below it (pad ≈ 0.35×pitch overlaps the next ruled row).
        var bestExact: TextBlock? = null
        var bestExactScore = Float.POSITIVE_INFINITY
        var bestPad: TextBlock? = null
        var bestPadScore = Float.POSITIVE_INFINITY
        for (block in blocks) {
            val exact = block.bounds.contains(x, y)
            if (!exact && !block.bounds.padded(pad).contains(x, y)) continue
            val depth = if (block.kind == BlockKind.ListItem) block.indentLevel else 0
            val area = block.bounds.width * block.bounds.height
            // Lower score wins: deeper first, then nearer centerY, then smaller area.
            val score = -depth * 1_000_000f + abs(block.bounds.centerY - y) * 10f + area * 0.001f
            if (exact) {
                if (score < bestExactScore) {
                    bestExactScore = score
                    bestExact = block
                }
            } else if (score < bestPadScore) {
                bestPadScore = score
                bestPad = block
            }
        }
        return bestExact ?: bestPad
    }

    /**
     * After geometric clustering, peel list-bound strokes into child [BlockKind.ListItem] blocks
     * and retag parents. Stroke index sets survive recluster id churn.
     */
    fun applyListBindings(
        blocks: List<TextBlock>,
        strokes: List<Stroke>,
        bindings: List<ListBinding>,
        linePitchPx: Float,
    ): List<TextBlock> {
        val pitch = linePitchPx.coerceAtLeast(1f)
        if (bindings.isEmpty()) {
            return blocks.map {
                it.copy(kind = BlockKind.Paragraph, parentId = null, indentLevel = 0)
            }
        }
        val childOwned = bindings.flatMap { it.childStrokeIndices }.toSet()
        val paragraphs = mutableListOf<TextBlock>()
        for (block in blocks) {
            val remaining = block.strokeIndices.filter { it !in childOwned }
            if (remaining.isEmpty()) continue
            paragraphs.add(
                if (remaining.size == block.strokeIndices.size) {
                    block.copy(kind = BlockKind.Paragraph, parentId = null, indentLevel = 0)
                } else {
                    blockFromStrokeIndices(
                        indices = remaining,
                        strokes = strokes,
                        pitch = pitch,
                        kind = BlockKind.Paragraph,
                        parentId = null,
                        indentLevel = 0,
                    )
                },
            )
        }

        val listBlocks = bindings.mapNotNull { binding ->
            val indices = binding.childStrokeIndices.filter { it in strokes.indices }.sorted()
            if (indices.isEmpty()) return@mapNotNull null
            blockFromStrokeIndices(
                indices = indices,
                strokes = strokes,
                pitch = pitch,
                kind = BlockKind.ListItem,
                parentId = null, // resolved after ids assigned
                indentLevel = binding.indentLevel.coerceIn(1, 3),
            ) to binding.parentStrokeIndices
        }

        // Assign stable ids: paragraphs first, then list children.
        val withIds = mutableListOf<TextBlock>()
        paragraphs.forEachIndexed { index, block ->
            withIds.add(block.copy(id = index))
        }
        listBlocks.forEach { (child, parentStrokes) ->
            val parent = withIds
                .filter { it.kind.isParagraphClass() }
                .maxByOrNull { b -> b.strokeIndices.count { it in parentStrokes } }
            val id = withIds.size
            withIds.add(
                child.copy(
                    id = id,
                    parentId = parent?.id,
                    kind = BlockKind.ListItem,
                ),
            )
        }
        return withIds
    }

    fun blockFromStrokeIndices(
        indices: List<Int>,
        strokes: List<Stroke>,
        pitch: Float,
        kind: BlockKind,
        parentId: Int?,
        indentLevel: Int,
        id: Int = 0,
    ): TextBlock {
        val lines = indices.mapNotNull { idx ->
            val stroke = strokes.getOrNull(idx) ?: return@mapNotNull null
            val bounds = RectF.fromPoints(stroke.points, stroke.width)
            TextLine(bounds = bounds, strokeIndices = listOf(idx))
        }
        if (lines.isEmpty()) {
            return TextBlock(
                id = id,
                bounds = RectF(0f, 0f, 0f, 0f),
                inkBounds = RectF(0f, 0f, 0f, 0f),
                strokeIndices = emptyList(),
                lines = emptyList(),
                kind = kind,
                parentId = parentId,
                indentLevel = indentLevel,
            )
        }
        var raw = lines.first().bounds
        for (i in 1 until lines.size) raw = raw.union(lines[i].bounds)
        val snapped = PageRuledGrid.snapConservativeVertical(lines, pitch, raw)
        val ink = RectF(
            left = raw.left,
            top = raw.top.coerceAtLeast(snapped.top),
            right = raw.right,
            bottom = raw.bottom.coerceAtMost(snapped.bottom),
        )
        return TextBlock(
            id = id,
            bounds = snapped,
            inkBounds = ink,
            strokeIndices = indices.distinct().sorted(),
            lines = lines,
            kind = kind,
            parentId = parentId,
            indentLevel = indentLevel,
        )
    }

    private fun clampStrokeHeight(rect: RectF, maxH: Float): RectF {
        if (rect.height <= maxH) return rect
        val cy = rect.centerY
        val half = maxH * 0.5f
        return RectF(rect.left, cy - half, rect.right, cy + half)
    }

    private fun clusterLines(
        strokeBounds: List<Pair<Int, RectF>>,
        pitch: Float,
    ): List<TextLine> {
        val sorted = strokeBounds.sortedBy { it.second.centerY }
        val lineYTol = pitch * LINE_Y_FACTOR
        val groups = mutableListOf<MutableList<Pair<Int, RectF>>>()

        for (item in sorted) {
            val last = groups.lastOrNull()
            if (last != null) {
                val lastCy = last.map { it.second.centerY }.average().toFloat()
                if (abs(item.second.centerY - lastCy) <= lineYTol) {
                    last.add(item)
                    continue
                }
            }
            groups.add(mutableListOf(item))
        }

        return groups.map { group ->
            var bounds = group.first().second
            for (i in 1 until group.size) bounds = bounds.union(group[i].second)
            TextLine(
                bounds = bounds,
                strokeIndices = group.map { it.first }.sorted(),
            )
        }
    }

    private fun clusterBlocks(lines: List<TextLine>, pitch: Float): List<TextBlock> {
        if (lines.isEmpty()) return emptyList()
        val sorted = lines.sortedBy { it.bounds.centerY }
        val centerSplit = pitch * BLOCK_CENTER_GAP_FACTOR
        val groups = mutableListOf<MutableList<TextLine>>()

        for (line in sorted) {
            val last = groups.lastOrNull()
            if (last != null) {
                val prevCy = last.last().bounds.centerY
                val centerGap = line.bounds.centerY - prevCy
                // Keep in same block for consecutive handwriting lines (~1 pitch apart).
                if (centerGap < centerSplit) {
                    last.add(line)
                    continue
                }
            }
            groups.add(mutableListOf(line))
        }

        return groups.mapIndexed { index, group ->
            var bounds = group.first().bounds
            val indices = mutableListOf<Int>()
            for (line in group) {
                bounds = bounds.union(line.bounds)
                indices.addAll(line.strokeIndices)
            }
            val snapped = PageRuledGrid.snapConservativeVertical(
                lines = group,
                pitch = pitch,
                horizontalBounds = bounds,
            )
            // Highlight hugs ink; never extend past grid bottom (where guides start).
            val inkHighlight = RectF(
                left = bounds.left,
                top = bounds.top.coerceAtLeast(snapped.top),
                right = bounds.right,
                bottom = bounds.bottom.coerceAtMost(snapped.bottom),
            )
            // #region agent log
            agentDebugLog(
                hypothesisId = "block_snap",
                location = "StrokeBlockSystem.clusterBlocks",
                message = "conservative snap",
                data = mapOf(
                    "runId" to "post-fix",
                    "rawT" to bounds.top.toString(),
                    "rawB" to bounds.bottom.toString(),
                    "snapT" to snapped.top.toString(),
                    "snapB" to snapped.bottom.toString(),
                    "inkT" to inkHighlight.top.toString(),
                    "inkB" to inkHighlight.bottom.toString(),
                    "inkH" to inkHighlight.height.toString(),
                    "snapH" to snapped.height.toString(),
                    "pitch" to pitch.toString(),
                    "lineCount" to group.size.toString(),
                ),
            )
            // #endregion
            TextBlock(
                id = index,
                bounds = snapped,
                inkBounds = inkHighlight,
                strokeIndices = indices.distinct().sorted(),
                lines = group,
            )
        }
    }
}
