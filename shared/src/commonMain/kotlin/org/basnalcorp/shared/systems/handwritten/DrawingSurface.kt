package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as StrokeStyle
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.time.Clock

/**
 * Shared contract for the drawing surface. Renders a fixed-size canvas in pixels.
 * Touch/pointer coordinates are stored directly; Pen appends points and reports via
 * [onStrokesChanged]; Eraser removes whole strokes. No knowledge of noteId, paths, or save timing.
 */
@Composable
fun DrawingSurface(
    modifier: Modifier = Modifier,
    strokes: List<Stroke>,
    onStrokesChanged: (List<Stroke>) -> Unit,
    tool: DrawingTool,
    penConfig: PenConfig,
    config: HandwrittenConfig = HandwrittenConfig.default()
) {
    val density = LocalDensity.current
    val canvasWidthDp = with(density) { config.canvasWidth.toDp() }
    val canvasHeightDp = with(density) { config.canvasHeight.toDp() }
    val currentStrokePoints = remember { mutableStateListOf<StrokePoint>() }
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
                .horizontalScroll(horizontalScroll)
        ) {
            Box(
                modifier = Modifier
                    .size(canvasWidthDp, canvasHeightDp)
                    .pointerInput(tool, penConfig, strokes, onStrokesChanged) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                when (tool) {
                                    DrawingTool.Pen -> {
                                        currentStrokePoints.clear()
                                        currentStrokePoints.add(
                                            StrokePoint(
                                                x = offset.x,
                                                y = offset.y,
                                                pressure = 1f,
                                                timestamp = Clock.System.now().toEpochMilliseconds()
                                            )
                                        )
                                    }
                                    DrawingTool.Eraser -> {
                                        val toRemove = hitTestStroke(offset, strokes)
                                        if (toRemove >= 0) {
                                            onStrokesChanged(strokes.filterIndexed { i, _ -> i != toRemove })
                                        }
                                    }
                                }
                            },
                            onDrag = { change, _ ->
                                val position = change.position
                                val pressure = change.pressure.coerceIn(0f, 1f)
                                when (tool) {
                                    DrawingTool.Pen -> {
                                        currentStrokePoints.add(
                                            StrokePoint(
                                                x = position.x,
                                                y = position.y,
                                                pressure = pressure,
                                                timestamp = Clock.System.now().toEpochMilliseconds()
                                            )
                                        )
                                    }
                                    DrawingTool.Eraser -> {}
                                }
                            },
                            onDragEnd = {
                                when (tool) {
                                    DrawingTool.Pen -> {
                                        if (currentStrokePoints.isNotEmpty()) {
                                            val newStroke = Stroke(
                                                color = penConfig.color,
                                                width = penConfig.width,
                                                points = currentStrokePoints.toList()
                                            )
                                            onStrokesChanged(strokes + newStroke)
                                            currentStrokePoints.clear()
                                        }
                                    }
                                    DrawingTool.Eraser -> {}
                                }
                            }
                        )
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    strokes.forEach { stroke ->
                        drawStroke(stroke)
                    }
                    if (currentStrokePoints.isNotEmpty()) {
                        drawStroke(
                            Stroke(
                                color = penConfig.color,
                                width = penConfig.width,
                                points = currentStrokePoints.toList()
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun hitTestStroke(point: Offset, strokes: List<Stroke>, threshold: Float = 20f): Int {
    strokes.forEachIndexed { index, stroke ->
        for (p in stroke.points) {
            val dx = p.x - point.x
            val dy = p.y - point.y
            if (dx * dx + dy * dy <= threshold * threshold) return index
        }
    }
    return -1
}

private fun DrawScope.drawStroke(stroke: Stroke) {
    if (stroke.points.size < 2) return
    val path = Path().apply {
        moveTo(stroke.points[0].x, stroke.points[0].y)
        stroke.points.drop(1).forEach { point -> lineTo(point.x, point.y) }
    }
    drawPath(
        path = path,
        color = stroke.color.toComposeColor(),
        style = StrokeStyle(
            width = stroke.width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
