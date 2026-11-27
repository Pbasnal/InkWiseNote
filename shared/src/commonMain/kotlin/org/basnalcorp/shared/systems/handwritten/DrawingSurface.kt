package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import kotlin.time.Clock
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceStyle
import org.basnalcorp.shared.systems.pagesurface.render.drawPagePattern
import org.basnalcorp.shared.systems.pagesurface.render.rememberPageTextureBrush
import org.basnalcorp.shared.systems.pagesurface.render.toComposePaperColor
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette

private const val DefaultEraserRadiusPx = 30f

/**
 * Chronicle handwritten surface. Strokes are stored in a fixed logical page ([HandwrittenConfig.canvasWidth] × [HandwrittenConfig.canvasHeight]),
 * letterboxed inside the available viewport (card / screen) so ink does not stretch with the card size.
 *
 * Page paper/pattern/texture come from [style] (resolved by [org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem]).
 */
@Composable
fun DrawingSurface(
    modifier: Modifier = Modifier,
    strokes: List<Stroke> = emptyList(),
    onStrokeCommitted: (Stroke) -> Unit,
    onEraseNear: (x: Float, y: Float, radius: Float) -> Unit = { _, _, _ -> },
    tool: DrawingTool = DrawingTool.Pen,
    config: HandwrittenConfig = HandwrittenConfig.default(),
    penConfig: PenConfig = PenConfig(config.defaultColor, config.defaultThickness),
    style: PageSurfaceStyle = PageSurfaceStyle.BuiltIn,
    notesRoot: String? = null,
    storageRoot: String? = null,
) {
    val logicalSize = remember(config) {
        Size(config.canvasWidth.toFloat(), config.canvasHeight.toFloat())
    }
    val chromeColor = ArchivalStudioPalette.MatCenter
    val textureBrush = rememberPageTextureBrush(style, notesRoot, storageRoot)
    val paperColor = remember(style.paperColorArgb) { style.paperColorArgb.toComposePaperColor() }
    val spacingDp = style.patternSpacingDp.dp
    val inProgress = remember { mutableStateListOf<StrokePoint>() }
    val eraserRadius = remember(penConfig.width) {
        maxOf(penConfig.width * 4f, DefaultEraserRadiusPx)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(penConfig, logicalSize, tool, eraserRadius) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (size.width <= 0 || size.height <= 0) return@awaitEachGesture

                        val viewport = Size(size.width.toFloat(), size.height.toFloat())
                        val transform = ViewportTransform.calculate(viewport, logicalSize)
                        val pageRect = transform.logicalPageScreenRect()
                        if (!pageRect.contains(down.position)) return@awaitEachGesture

                        down.consume()

                        if (tool == DrawingTool.Eraser) {
                            eraseAt(down.position, transform, eraserRadius, onEraseNear)
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.pressed) {
                                    if (pageRect.contains(change.position)) {
                                        eraseAt(change.position, transform, eraserRadius, onEraseNear)
                                    }
                                    change.consume()
                                } else {
                                    change.consume()
                                    break
                                }
                            } while (true)
                            return@awaitEachGesture
                        }

                        inProgress.clear()
                        inProgress.add(down.position.toLogicalPoint(transform))

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                if (pageRect.contains(change.position)) {
                                    inProgress.add(change.position.toLogicalPoint(transform))
                                }
                                change.consume()
                            } else {
                                change.consume()
                                break
                            }
                        } while (true)

                        if (inProgress.isNotEmpty()) {
                            onStrokeCommitted(
                                Stroke(
                                    color = penConfig.color,
                                    width = penConfig.width,
                                    points = inProgress.toList(),
                                ),
                            )
                            inProgress.clear()
                        }
                    }
                },
        ) {
            val transform = ViewportTransform.calculate(size, logicalSize)
            drawRect(chromeColor)

            withTransform({
                translate(left = transform.offsetX, top = transform.offsetY)
                scale(transform.scale, transform.scale, pivot = Offset.Zero)
            }) {
                drawRect(paperColor, topLeft = Offset.Zero, size = logicalSize)
                if (textureBrush != null) {
                    drawRect(
                        brush = textureBrush,
                        topLeft = Offset.Zero,
                        size = logicalSize,
                        alpha = 0.18f,
                    )
                }
                clipRect(0f, 0f, logicalSize.width, logicalSize.height) {
                    drawPagePattern(style.pattern, logicalSize, spacingDp.toPx())
                    strokes.forEach { stroke -> drawStroke(stroke) }
                    if (tool == DrawingTool.Pen && inProgress.isNotEmpty()) {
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

private fun eraseAt(
    screenOffset: Offset,
    transform: ViewportTransform,
    radius: Float,
    onEraseNear: (x: Float, y: Float, radius: Float) -> Unit,
) {
    val logical = transform.screenToLogical(screenOffset)
    onEraseNear(logical.x, logical.y, radius)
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
