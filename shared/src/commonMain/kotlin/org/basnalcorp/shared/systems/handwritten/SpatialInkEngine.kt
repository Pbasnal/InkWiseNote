package org.basnalcorp.shared.systems.handwritten

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

/** Persistent callout chrome under boxed text (bounds snap to block at activation). */
data class CalloutCard(
    val blockId: Int,
    val bounds: RectF,
)

/**
 * Holds spatial structure UI state driven by strokes + pen events.
 */
class SpatialInkEngine(
    private val onToast: ((String) -> Unit)? = null,
    private val onStructureActivated: ((StructureActivated) -> Unit)? = null,
) {
    private val capability = onToast?.let { PenCapabilityTracker(it) }

    var blocks: List<TextBlock> by mutableStateOf(emptyList())
        private set
    var hoveredBlockId: Int? by mutableStateOf(null)
        private set
    var guideLayout: GuideZoneLayout? by mutableStateOf(null)
        private set
    var guideAlpha: Float by mutableFloatStateOf(0f)
        private set
    var lastPenEvent: PenEvent? by mutableStateOf(null)
        private set
    /** Active callout cards drawn under ink (not toast-only). */
    var calloutCards: List<CalloutCard> by mutableStateOf(emptyList())
        private set

    private var linePitchPx: Float = 24f
    private var lastActiveBlockId: Int? = null
    private var guideTargetAlpha: Float = 0f
    private var listBindings: List<ListBinding> = emptyList()
    private var latestStrokes: List<Stroke> = emptyList()
    private var lastAimLogKey: String = ""

    fun onSurfaceReady() {
        capability?.onSurfaceReady()
    }

    fun onPenEvent(event: PenEvent) {
        lastPenEvent = event
        capability?.onPenEvent(event)
        when (event.state) {
            PenState.Hover, PenState.Move, PenState.Down -> {
                if (event.state != PenState.Down || event.tool != PenToolKind.Eraser) {
                    refreshHoverGuides(event)
                }
            }
            PenState.HoverExit -> {
                // True leave of surface — drop hover; guides fade out.
                hoveredBlockId = null
                guideTargetAlpha = 0f
            }
            PenState.Up -> Unit
        }
    }

    /**
     * After a stroke is committed, try callout enclosure first (all blocks),
     * then list marker activation. [nextStrokeIndex] is the index the stroke will have
     * if kept in the page stroke list (callouts consume ink and pass null).
     */
    fun onStrokeCommitted(stroke: Stroke, nextStrokeIndex: Int?): StructureActivated? {
        val callout = StructureActivation.recognizeCallout(stroke, blocks)
        if (callout != null) {
            lastActiveBlockId = callout.blockId
            addCalloutCard(callout.blockId)
            emitActivated(callout)
            return callout
        }

        if (nextStrokeIndex == null) return null

        val host = resolveListGuideHost()
        if (host != null && host.kind == BlockKind.ListItem) {
            val guidesForHost = guideLayout ?: GuideZones.layout(host, linePitchPx)
            val start = stroke.points.first()
            // Body only: guide line starts at bounds.bottom — do not grow into the next line.
            val inHostBody = start.y >= host.bounds.top && start.y < host.bounds.bottom - 1f

            // The line under host is often already a sibling's body. Prefer growing that
            // occupant — otherwise every stroke in host's guide spawns another stacked item.
            val paragraphParent = host.parentId?.let { pid -> blocks.firstOrNull { it.id == pid } }
            val lineOccupant = paragraphParent?.let { parent ->
                findListItemOccupyingY(start.y, parentId = parent.id, excludingId = host.id)
            }
            if (lineOccupant != null) {
                growListBinding(lineOccupant, nextStrokeIndex)
                lastActiveBlockId = lineOccupant.id
                hoveredBlockId = lineOccupant.id
                // #region agent log
                agentDebugLog(
                    hypothesisId = "list_stack",
                    location = "SpatialInkEngine.onStrokeCommitted",
                    message = "grow line occupant not new sibling",
                    data = mapOf(
                        "runId" to "stack-post-fix",
                        "hostId" to host.id.toString(),
                        "occupantId" to lineOccupant.id.toString(),
                        "occupantB" to "${lineOccupant.bounds.top}-${lineOccupant.bounds.bottom}",
                        "startY" to start.y.toString(),
                    ),
                )
                // #endregion
                return null
            }

            // Stroke on the empty next-line guide → new sibling under the paragraph parent.
            // Marker preferred; any ink in the active guide band still seeds a sibling so the
            // line doesn't get swallowed back into the paragraph cluster.
            if (!inHostBody && paragraphParent != null &&
                pointInGuideLayout(start.x, start.y, guidesForHost)
            ) {
                val sibling = StructureActivation.recognize(
                    stroke,
                    paragraphParent,
                    guidesForHost,
                    linePitchPx,
                )
                val indent = sibling?.indentLevel ?: host.indentLevel.coerceAtLeast(1)
                val childId = addListBinding(
                    parent = paragraphParent,
                    strokeIndex = nextStrokeIndex,
                    indentLevel = indent,
                )
                lastActiveBlockId = childId
                hoveredBlockId = childId
                val activated = StructureActivated.ListItem(
                    blockId = childId,
                    parentId = paragraphParent.id,
                    indentLevel = indent,
                )
                // #region agent log
                agentDebugLog(
                    hypothesisId = "list_grow",
                    location = "SpatialInkEngine.onStrokeCommitted",
                    message = "sibling list via item guide",
                    data = mapOf(
                        "runId" to "guide-x",
                        "hostId" to host.id.toString(),
                        "parentId" to paragraphParent.id.toString(),
                        "childId" to childId.toString(),
                        "hadMarker" to (sibling != null).toString(),
                    ),
                )
                // #endregion
                emitActivated(activated)
                return activated
            }

            if (inHostBody) {
                growListBinding(host, nextStrokeIndex)
                // #region agent log
                agentDebugLog(
                    hypothesisId = "list_grow",
                    location = "SpatialInkEngine.onStrokeCommitted",
                    message = "grow list body only",
                    data = mapOf(
                        "runId" to "stack-post-fix",
                        "hostId" to host.id.toString(),
                        "strokeIndex" to nextStrokeIndex.toString(),
                        "hostB" to "${host.bounds.top}-${host.bounds.bottom}",
                    ),
                )
                // #endregion
                lastActiveBlockId = host.id
                hoveredBlockId = host.id
            }
            return null
        }

        val parent = host ?: return null
        val guides = when {
            guideLayout != null && (hoveredBlockId == parent.id || lastActiveBlockId == parent.id) ->
                guideLayout!!
            else -> GuideZones.layout(parent, linePitchPx)
        }
        val start = stroke.points.firstOrNull() ?: return null
        // Paragraph guide band may already hold a list item — grow it, don't stack another.
        val existingOnLine = findListItemOccupyingY(start.y, parentId = parent.id, excludingId = -1)
        if (existingOnLine != null) {
            growListBinding(existingOnLine, nextStrokeIndex)
            lastActiveBlockId = existingOnLine.id
            hoveredBlockId = existingOnLine.id
            // #region agent log
            agentDebugLog(
                hypothesisId = "list_stack",
                location = "SpatialInkEngine.onStrokeCommitted",
                message = "grow line occupant via paragraph guide",
                data = mapOf(
                    "runId" to "stack-post-fix",
                    "parentId" to parent.id.toString(),
                    "occupantId" to existingOnLine.id.toString(),
                    "occupantB" to "${existingOnLine.bounds.top}-${existingOnLine.bounds.bottom}",
                    "startY" to start.y.toString(),
                ),
            )
            // #endregion
            return null
        }
        val pending = StructureActivation.recognize(stroke, parent, guides, linePitchPx)
        val inGuideBand = pointInGuideLayout(start.x, start.y, guides)
        if (pending == null && !inGuideBand) return null
        val indent = pending?.indentLevel ?: 1
        val childId = addListBinding(
            parent = parent,
            strokeIndex = nextStrokeIndex,
            indentLevel = indent,
        )
        lastActiveBlockId = childId
        hoveredBlockId = childId
        val activated = StructureActivated.ListItem(
            blockId = childId,
            parentId = parent.id,
            indentLevel = indent,
        )
        // #region agent log
        agentDebugLog(
            hypothesisId = "list_grow",
            location = "SpatialInkEngine.onStrokeCommitted",
            message = "list via paragraph guide",
            data = mapOf(
                "runId" to "guide-x",
                "parentId" to parent.id.toString(),
                "childId" to childId.toString(),
                "hadMarker" to (pending != null).toString(),
            ),
        )
        // #endregion
        emitActivated(activated)
        return activated
    }

    /** Block whose guides are active (paragraph or list item). */
    private fun resolveListGuideHost(): TextBlock? {
        val id = hoveredBlockId ?: lastActiveBlockId ?: return null
        return blocks.firstOrNull { it.id == id }
    }

    private fun addListBinding(parent: TextBlock, strokeIndex: Int, indentLevel: Int): Int {
        val binding = ListBinding(
            parentStrokeIndices = parent.strokeIndices.toSet(),
            childStrokeIndices = setOf(strokeIndex),
            indentLevel = indentLevel,
        )
        listBindings = listBindings + binding
        // Child materializes on next setLinePitchAndRecluster once the stroke is in the list.
        // Provisional id = upcoming list-block slot (paragraphs keep lower ids after apply).
        return blocks.count { it.kind == BlockKind.Paragraph } + listBindings.size - 1
    }

    private fun growListBinding(child: TextBlock, strokeIndex: Int) {
        val updated = listBindings.map { binding ->
            if (binding.childStrokeIndices.any { it in child.strokeIndices }) {
                binding.copy(childStrokeIndices = binding.childStrokeIndices + strokeIndex)
            } else {
                binding
            }
        }
        listBindings = updated
    }

    private fun addCalloutCard(blockId: Int) {
        val block = blocks.firstOrNull { it.id == blockId } ?: return
        val pad = (linePitchPx * 0.15f).coerceIn(6f, 14f)
        val card = CalloutCard(
            blockId = blockId,
            bounds = block.bounds.padded(pad),
        )
        calloutCards = calloutCards.filterNot { it.blockId == blockId } + card
    }

    private fun emitActivated(activated: StructureActivated) {
        // #region agent log
        agentDebugLog(
            hypothesisId = "list_v1",
            location = "SpatialInkEngine.emitActivated",
            message = "structure activated",
            data = mapOf(
                "runId" to "list-v1",
                "kind" to activated::class.simpleName.orEmpty(),
                "blockId" to when (activated) {
                    is StructureActivated.Callout -> activated.blockId.toString()
                    is StructureActivated.ListItem -> activated.blockId.toString()
                },
                "parentId" to when (activated) {
                    is StructureActivated.ListItem -> activated.parentId.toString()
                    else -> ""
                },
                "listBindingCount" to listBindings.size.toString(),
                "blockKinds" to blocks.joinToString(",") { "${it.id}:${it.kind}" },
            ),
        )
        // #endregion
        onStructureActivated?.invoke(activated)
        onToast?.invoke(
            when (activated) {
                is StructureActivated.Callout -> "Activated: Callout (block ${activated.blockId})"
                is StructureActivated.ListItem ->
                    "Activated: List L${activated.indentLevel} (parent ${activated.parentId} → ${activated.blockId})"
            },
        )
    }

    /** Tick guide fade toward target; returns whether still animating. */
    fun tickGuideAnimation(dtMs: Long): Boolean {
        val speed = 1f / 180f
        val step = dtMs.coerceAtLeast(1).toFloat() * speed
        val current = guideAlpha
        val target = guideTargetAlpha
        if (abs(current - target) < 0.01f) {
            guideAlpha = target
            if (target == 0f) guideLayout = null
            return false
        }
        guideAlpha = if (current < target) {
            (current + step).coerceAtMost(target)
        } else {
            (current - step).coerceAtLeast(target)
        }
        return true
    }

    fun setLinePitchAndRecluster(pitchPx: Float, strokes: List<Stroke>) {
        linePitchPx = pitchPx.coerceAtLeast(1f)
        latestStrokes = strokes
        // #region agent log
        agentDebugLog(
            hypothesisId = "A",
            location = "SpatialInkEngine.setLinePitchAndRecluster",
            message = "pitch input",
            data = mapOf(
                "pitchPx" to linePitchPx.toString(),
                "strokeCount" to strokes.size.toString(),
                "listBindings" to listBindings.size.toString(),
            ),
        )
        // #endregion
        val clustered = StrokeBlockSystem.cluster(strokes, linePitchPx)
        blocks = StrokeBlockSystem.applyListBindings(clustered, strokes, listBindings, linePitchPx)
        refreshHoverGuides(lastPenEvent)
    }

    private fun refreshHoverGuides(event: PenEvent?) {
        if (event == null) return
        if (event.state == PenState.HoverExit) return

        // Guides only on the next ruled line below a block — never while inside the block body.
        val pick = resolveNextLineGuideHost(event.x, event.y)
        if (pick != null) {
            hoveredBlockId = pick.host.id
            lastActiveBlockId = pick.host.id
            guideLayout = GuideZones.layoutOnLine(pick.host, pick.lineTop, linePitchPx)
            guideTargetAlpha = 1f
            // #region agent log
            logAim(
                path = "next_line_x",
                event = event,
                hit = pick.host,
                sticky = true,
                inGuides = true,
                bandAtPen = bandIndexAt(event.x, event.y, guideLayout!!),
                childOverlapGuide = false,
            )
            // #endregion
            return
        }

        // Inside a block: highlight + remember for grow, but hide guides.
        val hit = StrokeBlockSystem.hitTest(blocks, event.x, event.y, linePitchPx)
        if (hit != null) {
            hoveredBlockId = hit.id
            lastActiveBlockId = hit.id
            guideLayout = null
            guideTargetAlpha = 0f
            // #region agent log
            logAim(
                path = "body_no_guide",
                event = event,
                hit = hit,
                sticky = false,
                inGuides = false,
                bandAtPen = -1,
                childOverlapGuide = false,
            )
            // #endregion
            return
        }

        hoveredBlockId = null
        guideLayout = null
        guideTargetAlpha = 0f
        // #region agent log
        logAim(
            path = "clear",
            event = event,
            hit = null,
            sticky = false,
            inGuides = false,
            bandAtPen = -1,
            childOverlapGuide = false,
        )
        // #endregion
    }

    private data class NextLineGuidePick(val host: TextBlock, val lineTop: Float)

    /**
     * Host for the next-line guide under the pen.
     *
     * Blocks whose geometric next line contains [y] seed the line, excluding bands that
     * sit inside another list item's body (item N-1's guide == item N's line).
     * Pick by [x]: if `x` is at/after the block's left (with slack), use it; else walk parent.
     */
    private fun resolveNextLineGuideHost(x: Float, y: Float): NextLineGuidePick? {
        val pitch = linePitchPx.coerceAtLeast(1f)
        val candidates = blocks.mapNotNull { block ->
            val top = PageRuledGrid.ruledLineAtOrBelow(block.bounds.bottom, pitch)
            if (y < top || y >= top + pitch) return@mapNotNull null
            // Next-line of the block above must not be another list item's writing line.
            val occupiedByListBody = blocks.any { other ->
                other.kind == BlockKind.ListItem &&
                    other.id != block.id &&
                    y >= other.bounds.top &&
                    y < other.bounds.bottom
            }
            if (occupiedByListBody) return@mapNotNull null
            block to top
        }
        if (candidates.isEmpty()) return null

        val lineTop = candidates.minOf { it.second }
        val onLine = candidates.map { it.first }

        // Deepest / rightmost guide first (most specific list under the pen).
        val ordered = onLine.sortedWith(
            compareByDescending<TextBlock> {
                if (it.kind == BlockKind.ListItem) it.indentLevel else 0
            }.thenByDescending { GuideZones.listContentLeft(it, pitch) },
        )

        // Host if pen X is at/after that host's guide-zone left (not block ink left).
        fun xAfterGuide(block: TextBlock): Boolean =
            x >= GuideZones.listContentLeft(block, pitch)

        for (block in ordered) {
            if (xAfterGuide(block)) {
                // #region agent log
                logGuideXPick(
                    message = "picked next-line host by x",
                    x = x,
                    y = y,
                    host = block,
                    lineTop = lineTop,
                    fromId = null,
                    candidateIds = onLine.joinToString(",") { it.id.toString() },
                )
                // #endregion
                return NextLineGuidePick(block, lineTop)
            }
            // x is left of this host's guide — walk prior siblings (L3→L2→L1) then parents.
            for (ancestor in xWalkChain(block, pitch)) {
                if (xAfterGuide(ancestor)) {
                    // #region agent log
                    logGuideXPick(
                        message = "walked to prior host by x",
                        x = x,
                        y = y,
                        host = ancestor,
                        lineTop = lineTop,
                        fromId = block.id,
                        candidateIds = onLine.joinToString(",") { it.id.toString() },
                    )
                    // #endregion
                    return NextLineGuidePick(ancestor, lineTop)
                }
            }
        }

        // Pen left of every candidate guide — no guide.
        return null
    }

    /**
     * Prior list siblings above [from] (rightmost guide first), then the parentId chain.
     * Lets X-walk hit L2/L1 before jumping to the paragraph.
     */
    private fun xWalkChain(from: TextBlock, pitch: Float): List<TextBlock> {
        val chain = mutableListOf<TextBlock>()
        if (from.kind == BlockKind.ListItem) {
            val pid = from.parentId
            val priorSiblings = blocks
                .filter {
                    it.kind == BlockKind.ListItem &&
                        it.parentId == pid &&
                        it.id != from.id &&
                        it.bounds.bottom <= from.bounds.top + 1f
                }
                .sortedByDescending { GuideZones.listContentLeft(it, pitch) }
            chain.addAll(priorSiblings)
        }
        var pid = from.parentId
        while (pid != null) {
            val parent = blocks.firstOrNull { it.id == pid } ?: break
            chain.add(parent)
            if (parent.kind == BlockKind.ListItem) {
                val gp = parent.parentId
                val priorOfParent = blocks
                    .filter {
                        it.kind == BlockKind.ListItem &&
                            it.parentId == gp &&
                            it.id != parent.id &&
                            it.bounds.bottom <= parent.bounds.top + 1f
                    }
                    .sortedByDescending { GuideZones.listContentLeft(it, pitch) }
                chain.addAll(priorOfParent)
            }
            pid = parent.parentId
        }
        return chain
    }

    // #region agent log
    private var lastGuideXLogKey: String = ""
    private fun logGuideXPick(
        message: String,
        x: Float,
        y: Float,
        host: TextBlock,
        lineTop: Float,
        fromId: Int?,
        candidateIds: String,
    ) {
        val pitch = linePitchPx.coerceAtLeast(1f)
        val guideLeft = GuideZones.listContentLeft(host, pitch)
        val key = "$message:${host.id}:${lineTop.toInt()}:${fromId}:${x.toInt()}"
        if (key == lastGuideXLogKey) return
        lastGuideXLogKey = key
        agentDebugLog(
            hypothesisId = "guide_x",
            location = "SpatialInkEngine.resolveNextLineGuideHost",
            message = message,
            data = mapOf(
                "runId" to "post-fix-guideLeft",
                "penX" to x.toString(),
                "penY" to y.toString(),
                "hostId" to host.id.toString(),
                "hostKind" to host.kind.name,
                "hostLeft" to host.bounds.left.toString(),
                "guideLeft" to guideLeft.toString(),
                "indent" to host.indentLevel.toString(),
                "indentFactor" to GuideZones.LIST_INDENT_PITCH_FACTOR.toString(),
                "lineTop" to lineTop.toString(),
                "fromId" to (fromId?.toString() ?: ""),
                "candidateIds" to candidateIds,
            ),
        )
    }
    // #endregion

    /** Y falls on this list item's snapped line band (inclusive). */
    private fun listItemOwnsY(item: TextBlock, y: Float): Boolean =
        y >= item.bounds.top && y <= item.bounds.bottom

    private fun findListItemOccupyingY(y: Float, parentId: Int, excludingId: Int): TextBlock? =
        blocks
            .filter {
                it.kind == BlockKind.ListItem &&
                    it.parentId == parentId &&
                    (excludingId < 0 || it.id != excludingId) &&
                    listItemOwnsY(it, y)
            }
            .minWithOrNull(compareBy({ it.bounds.height }, { -it.id }))

    private fun pointInGuideLayout(x: Float, y: Float, guides: GuideZoneLayout): Boolean {
        if (guides.calloutStrip.contains(x, y)) return true
        return guides.listColumns.any { it.contains(x, y) }
    }

    private fun bandIndexAt(x: Float, y: Float, guides: GuideZoneLayout): Int {
        guides.listColumns.forEachIndexed { i, band ->
            if (band.contains(x, y)) return i
        }
        return -1
    }

    private fun guideUnion(guides: GuideZoneLayout): RectF {
        var u = guides.calloutStrip
        for (c in guides.listColumns) u = u.union(c)
        return u
    }

    private fun rectsOverlap(a: RectF, b: RectF): Boolean = a.intersect(b) != null

    // #region agent log
    private fun logAim(
        path: String,
        event: PenEvent,
        hit: TextBlock?,
        sticky: Boolean,
        inGuides: Boolean,
        bandAtPen: Int,
        childOverlapGuide: Boolean,
    ) {
        val key = "$path:${hit?.id}:${lastActiveBlockId}:$bandAtPen:$sticky"
        if (key == lastAimLogKey) return
        lastAimLogKey = key
        val pad = linePitchPx * 0.35f
        val hitsPadded = blocks.mapNotNull { b ->
            if (b.bounds.padded(pad).contains(event.x, event.y)) {
                "${b.id}:${b.kind}:d${b.indentLevel}"
            } else {
                null
            }
        }.joinToString("|")
        val guideHost = hit ?: blocks.firstOrNull { it.id == lastActiveBlockId }
        val g = guideLayout
        agentDebugLog(
            hypothesisId = "H_aim",
            location = "SpatialInkEngine.refreshHoverGuides",
            message = "hover aim",
            data = mapOf(
                "runId" to "aim-post-fix",
                "path" to path,
                "penX" to event.x.toString(),
                "penY" to event.y.toString(),
                "hitId" to (hit?.id?.toString() ?: "null"),
                "hitKind" to (hit?.kind?.name ?: "null"),
                "hitB" to (hit?.bounds?.let { "${it.top}-${it.bottom}" } ?: ""),
                "lastActive" to (lastActiveBlockId?.toString() ?: "null"),
                "sticky" to sticky.toString(),
                "inGuides" to inGuides.toString(),
                "bandAtPen" to bandAtPen.toString(),
                "childOverlapGuide" to childOverlapGuide.toString(),
                "hitsPadded" to hitsPadded,
                "guideHostKind" to (guideHost?.kind?.name ?: "null"),
                "guideTop" to (g?.listColumns?.firstOrNull()?.top?.toString() ?: ""),
                "guideBot" to (g?.listColumns?.lastOrNull()?.bottom?.toString() ?: ""),
                "blockSummaries" to blocks.joinToString(";") {
                    "${it.id}:${it.kind}:${it.bounds.top.toInt()}-${it.bounds.bottom.toInt()}:p${it.parentId}"
                },
            ),
        )
    }
    // #endregion
}
