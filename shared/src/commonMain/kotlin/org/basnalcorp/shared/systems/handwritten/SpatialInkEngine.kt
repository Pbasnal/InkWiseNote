package org.basnalcorp.shared.systems.handwritten

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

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

    private var linePitchPx: Float = 24f
    private var lastActiveBlockId: Int? = null
    private var guideTargetAlpha: Float = 0f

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
                hoveredBlockId = null
                guideTargetAlpha = 0f
            }
            PenState.Up -> Unit
        }
    }

    /**
     * After a stroke is committed, try structure activation against current guides.
     */
    fun onStrokeCommitted(stroke: Stroke): StructureActivated? {
        val blockId = hoveredBlockId ?: lastActiveBlockId ?: return null
        val block = blocks.firstOrNull { it.id == blockId } ?: return null
        val guides = guideLayout ?: GuideZones.layout(block, linePitchPx)
        val activated = StructureActivation.recognize(stroke, block, guides) ?: return null
        lastActiveBlockId = block.id
        onStructureActivated?.invoke(activated)
        onToast?.invoke(
            when (activated) {
                is StructureActivated.Callout -> "Activated: Callout (block ${activated.blockId})"
                is StructureActivated.ListItem ->
                    "Activated: List L${activated.indentLevel} (block ${activated.blockId})"
            },
        )
        return activated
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
        // #region agent log
        agentDebugLog(
            hypothesisId = "A",
            location = "SpatialInkEngine.setLinePitchAndRecluster",
            message = "pitch input",
            data = mapOf(
                "pitchPx" to linePitchPx.toString(),
                "strokeCount" to strokes.size.toString(),
            ),
        )
        // #endregion
        blocks = StrokeBlockSystem.cluster(strokes, linePitchPx)
        refreshHoverGuides(lastPenEvent)
    }

    private fun refreshHoverGuides(event: PenEvent?) {
        if (event == null) return
        if (event.state == PenState.HoverExit) return
        val hit = StrokeBlockSystem.hitTest(blocks, event.x, event.y, linePitchPx)
        hoveredBlockId = hit?.id
        if (hit != null) {
            lastActiveBlockId = hit.id
            guideLayout = GuideZones.layout(hit, linePitchPx)
            guideTargetAlpha = 1f
        } else {
            guideTargetAlpha = 0f
        }
    }
}
