package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.basnalcorp.shared.systems.handwritten.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import org.basnalcorp.shared.systems.handwritten.newcanvas.GPUCanvasCache
import org.basnalcorp.shared.systems.handwritten.newcanvas.StrokeDataStore
import org.basnalcorp.shared.systems.handwritten.newcanvas.ViewportTransform
import androidx.compose.ui.tooling.preview.Preview


@Preview
@Composable
fun DrawingSurfacePreview() {
    DrawingSurface(
        modifier = Modifier.fillMaxSize(),
        onStrokesChanged = {}
    )
}

@Preview
@Composable
fun HandwritingCanvasPreview() {
    HandwritingCanvas()
}

/**
 * Shared contract for the drawing surface. Renders a fixed-size canvas in pixels.
 * Touch/pointer coordinates are stored directly; Pen appends points and reports via
 * [onStrokesChanged]; Eraser removes whole strokes. No knowledge of noteId, paths, or save timing.
 */
@Composable
fun DrawingSurface(
    modifier: Modifier = Modifier,
//    strokes: List<Stroke>,
    onStrokesChanged: (List<Stroke>) -> Unit,
//    tool: DrawingTool,
//    penConfig: PenConfig,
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
//                .verticalScroll(verticalScroll)
//                .horizontalScroll(horizontalScroll)
        ) {
            HandwritingCanvas()
//            Box(
//                modifier = Modifier
//                    .size(canvasWidthDp, canvasHeightDp)
//                    .pointerInput(tool, penConfig, strokes, onStrokesChanged) {
//                        detectDragGestures(
//                            onDragStart = { offset ->
//                                when (tool) {
//                                    DrawingTool.Pen -> {
//                                        currentStrokePoints.clear()
//                                        currentStrokePoints.add(
//                                            StrokePoint(
//                                                x = offset.x,
//                                                y = offset.y,
//                                                pressure = 1f,
//                                                timestamp = Clock.System.now().toEpochMilliseconds()
//                                            )
//                                        )
//                                    }
//                                    DrawingTool.Eraser -> {
//                                        val toRemove = hitTestStroke(offset, strokes)
//                                        if (toRemove >= 0) {
//                                            onStrokesChanged(strokes.filterIndexed { i, _ -> i != toRemove })
//                                        }
//                                    }
//                                }
//                            },
//                            onDrag = { change, _ ->
//                                val position = change.position
//                                val pressure = change.pressure.coerceIn(0f, 1f)
//                                when (tool) {
//                                    DrawingTool.Pen -> {
//                                        currentStrokePoints.add(
//                                            StrokePoint(
//                                                x = position.x,
//                                                y = position.y,
//                                                pressure = pressure,
//                                                timestamp = Clock.System.now().toEpochMilliseconds()
//                                            )
//                                        )
//                                    }
//                                    DrawingTool.Eraser -> {}
//                                }
//                            },
//                            onDragEnd = {
//                                when (tool) {
//                                    DrawingTool.Pen -> {
//                                        if (currentStrokePoints.isNotEmpty()) {
//                                            val newStroke = Stroke(
//                                                color = penConfig.color,
//                                                width = penConfig.width,
//                                                points = currentStrokePoints.toList()
//                                            )
//                                            onStrokesChanged(strokes + newStroke)
//                                            currentStrokePoints.clear()
//                                        }
//                                    }
//                                    DrawingTool.Eraser -> {}
//                                }
//                            }
//                        )
//                    }
//            ) {
//                Canvas(Modifier.fillMaxSize()) {
//                    strokes.forEach { stroke ->
//                        drawStroke(stroke)
//                    }
//                    if (currentStrokePoints.isNotEmpty()) {
//                        drawStroke(
//                            Stroke(
//                                color = penConfig.color,
//                                width = penConfig.width,
//                                points = currentStrokePoints.toList()
//                            )
//                        )
//                    }
//                }
//            }
        }
    }
}


@Composable
fun HandwritingCanvas() {
    val logicalSize = Size(1920f, 1080f)

    // Persistent DOD Engine State
    val store = remember { StrokeDataStore() }
    val cache = remember { GPUCanvasCache(logicalSize.width.toInt(), logicalSize.height.toInt()) }
    var transform by remember { mutableStateOf(ViewportTransform(logicalSize)) }

    // Frame invalidation counter (triggers redraw only when active stroke updates)
    var frameTick by remember { mutableIntStateOf(0) }

    // Configure GPU Shader Paint
    val inkPaint = remember {
        Paint().apply {
//            shader = createInkGrainShader()
            style = PaintingStyle.Stroke
            strokeWidth = 8f
            strokeCap = StrokeCap.Round
            strokeJoin = StrokeJoin.Round
            isAntiAlias = true
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E)) // Letterbox bars outside logical canvas
            .pointerInput(transform) {
                detectDragGestures(
                    onDragStart = { screenOffset ->
                        val logical = transform.screenToLogical(screenOffset)
                        store.appendPoint(logical.x, logical.y)
                        frameTick++
                    },
                    onDrag = { change, _ ->
                        val logical = transform.screenToLogical(change.position)
                        store.appendPoint(logical.x, logical.y)
                        frameTick++
                    },
                    onDragEnd = {
                        // 1. Bake active stroke into offscreen GPU texture
                        cache.bakeActiveStroke(store, inkPaint)
                        // 2. Clear primitive arrays for next stroke
                        store.resetActiveStroke()
                        frameTick++
                    }
                )
            }
    ) {
        // Read frameTick to subscribe DrawScope to pointer updates
        val currentTick = frameTick

        // Recalculate projection matrix if window resized
        if (size.width > 0f && size.height > 0f) {
            transform = ViewportTransform.calculate(size, logicalSize)
        }

        // Apply logical-to-screen matrix transformation
        withTransform({
            translate(left = transform.offsetX, top = transform.offsetY)
            scale(transform.scale, transform.scale, pivot = Offset.Zero)
        }) {
            // LAYER 1: Blit cached historical strokes in O(1) GPU operation
            drawImage(cache.textureBitmap)

            // LAYER 2: Draw currently active stroke from contiguous FloatArrays
            if (store.count > 1 && currentTick >= 0) {
                val activePath = Path().apply {
                    moveTo(store.posX[0], store.posY[0])
                    for (i in 1 until store.count) {
                        lineTo(store.posX[i], store.posY[i])
                    }
                }
                drawContext.canvas.drawPath(activePath, inkPaint)
            }

            drawDebugOverlay(
                logicalSize = logicalSize,
                transform = transform,
                lastLogicalPos = if (store.count > 0) Offset(
                    store.posX[store.count - 1],
                    store.posY[store.count - 1]
                ) else Offset.Unspecified
            )
        }
    }
}

private fun DrawScope.drawDebugOverlay(
    logicalSize: Size,
    transform: ViewportTransform,
    lastLogicalPos: Offset
) {
    val gridColor = Color.Blue.copy(alpha = 0.25f)
    val step = 120f // 16x9 grid squares on a 1920x1080 canvas

    // 1. Draw 120px Logical Grid Lines
    var x = 0f
    while (x <= logicalSize.width) {
        drawLine(gridColor, start = Offset(x, 0f), end = Offset(x, logicalSize.height), strokeWidth = 2f)
        x += step
    }
    var y = 0f
    while (y <= logicalSize.height) {
        drawLine(gridColor, start = Offset(0f, y), end = Offset(logicalSize.width, y), strokeWidth = 2f)
        y += step
    }

    // 2. Draw Logical Border & Center Crosshair (960, 540)
    drawRect(color = Color.Red, topLeft = Offset.Zero, size = logicalSize, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
    drawCircle(color = Color.Red, radius = 12f, center = Offset(logicalSize.width / 2f, logicalSize.height / 2f))

    // 3. Draw 4 Corner Calibration Targets
    val corners = listOf(
        Offset(0f, 0f),
        Offset(logicalSize.width, 0f),
        Offset(0f, logicalSize.height),
        Offset(logicalSize.width, logicalSize.height)
    )
    corners.forEach { corner ->
        drawCircle(color = Color.Green, radius = 24f, center = corner, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
    }

    // 4. Highlight Exact Transformed Pointer Tip
    if (lastLogicalPos != Offset.Unspecified) {
        drawCircle(color = Color.Magenta, radius = 16f, center = lastLogicalPos, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
    }
}


//private fun hitTestStroke(point: Offset, strokes: List<Stroke>, threshold: Float = 20f): Int {
//    strokes.forEachIndexed { index, stroke ->
//        for (p in stroke.points) {
//            val dx = p.x - point.x
//            val dy = p.y - point.y
//            if (dx * dx + dy * dy <= threshold * threshold) return index
//        }
//    }
//    return -1
//}
//
//private fun DrawScope.drawStroke(stroke: Stroke) {
//    if (stroke.points.size < 2) return
//    val path = Path().apply {
//        moveTo(stroke.points[0].x, stroke.points[0].y)
//        stroke.points.drop(1).forEach { point -> lineTo(point.x, point.y) }
//    }
//    drawPath(
//        path = path,
//        color = stroke.color.toComposeColor(),
//        style = StrokeStyle(
//            width = stroke.width,
//            cap = StrokeCap.Round,
//            join = StrokeJoin.Round
//        )
//    )
//}
