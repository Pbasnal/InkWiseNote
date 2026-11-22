package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import org.basnalcorp.shared.ui.resources.rememberTiledBrush
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.drawArchivalDotGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as StrokeStyle
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.time.Clock

private val DotGridSpacing = 24.dp

/**
 * Chronicle handwritten surface. Strokes are stored in a fixed logical page ([HandwrittenConfig.canvasWidth] × [HandwrittenConfig.canvasHeight]),
 * letterboxed inside the available viewport (card / screen) so ink does not stretch with the card size.
 */
@Composable
fun DrawingSurface(
    modifier: Modifier = Modifier,
    strokes: List<Stroke> = emptyList(),
    onStrokeCommitted: (Stroke) -> Unit,
    config: HandwrittenConfig = HandwrittenConfig.default(),
    penConfig: PenConfig = PenConfig(config.defaultColor, config.defaultThickness),
) {
    val logicalSize = remember(config) {
        Size(config.canvasWidth.toFloat(), config.canvasHeight.toFloat())
    }
    val chromeColor = ArchivalStudioPalette.MatCenter
    val paperGrainBrush = rememberTiledBrush(ArchivalImageResources.PaperGrain)
    val inProgress = remember { mutableStateListOf<StrokePoint>() }
    var viewportPx by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewportPx = it }
                .pointerInput(penConfig, viewportPx) {
                    if (viewportPx.width <= 0 || viewportPx.height <= 0) return@pointerInput
                    val viewport = Size(viewportPx.width.toFloat(), viewportPx.height.toFloat())
                    val transform = ViewportTransform.calculate(viewport, logicalSize)
                    val pageRect = transform.logicalPageScreenRect()

                    detectDragGestures(
                        onDragStart = { screenOffset ->
                            if (!pageRect.contains(screenOffset)) return@detectDragGestures
                            inProgress.clear()
                            inProgress.add(screenOffset.toLogicalPoint(transform))
                        },
                        onDrag = { change, _ ->
                            if (!pageRect.contains(change.position)) return@detectDragGestures
                            inProgress.add(change.position.toLogicalPoint(transform))
                        },
                        onDragEnd = {
                            if (inProgress.isEmpty()) return@detectDragGestures
                            onStrokeCommitted(
                                Stroke(
                                    color = penConfig.color,
                                    width = penConfig.width,
                                    points = inProgress.toList(),
                                ),
                            )
                            inProgress.clear()
                        },
                    )
                },
        ) {
            val transform = ViewportTransform.calculate(size, logicalSize)
            drawRect(chromeColor)

            withTransform({
                translate(left = transform.offsetX, top = transform.offsetY)
                scale(transform.scale, transform.scale, pivot = Offset.Zero)
            }) {
                drawRect(ArchivalStudioPalette.PaperIvory, topLeft = Offset.Zero, size = logicalSize)
                drawRect(
                    brush = paperGrainBrush,
                    topLeft = Offset.Zero,
                    size = logicalSize,
                    alpha = 0.18f,
                )
                clipRect(0f, 0f, logicalSize.width, logicalSize.height) {
                    drawArchivalDotGrid(DotGridSpacing.toPx())
                    strokes.forEach { stroke -> drawStroke(stroke) }
                    if (inProgress.isNotEmpty()) {
                        drawStroke(
                            Stroke(
                                color = penConfig.color,
                                width = penConfig.width,
                                points = inProgress.toList(),
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun ViewportTransform.logicalPageScreenRect(): Rect = Rect(
    offset = Offset(offsetX, offsetY),
    size = Size(logicalSize.width * scale, logicalSize.height * scale),
)

private fun Offset.toLogicalPoint(transform: ViewportTransform): StrokePoint {
    val logical = transform.screenToLogical(this)
    return StrokePoint(
        x = logical.x,
        y = logical.y,
        pressure = 1f,
        timestamp = Clock.System.now().toEpochMilliseconds(),
    )
}

private fun DrawScope.drawStroke(stroke: Stroke) {
    val color = stroke.color.toComposeColor()
    val style = StrokeStyle(
        width = stroke.width,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
    when (stroke.points.size) {
        0 -> return
        1 -> {
            val p = stroke.points[0]
            drawCircle(color, radius = stroke.width / 2f, center = Offset(p.x, p.y))
        }
        else -> {
            val path = Path().apply {
                moveTo(stroke.points[0].x, stroke.points[0].y)
                for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].x, stroke.points[i].y)
                }
            }
            drawPath(path, color, style = style)
        }
    }
}