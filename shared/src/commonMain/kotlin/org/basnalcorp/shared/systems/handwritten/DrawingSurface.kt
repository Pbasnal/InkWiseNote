package org.basnalcorp.shared.systems.handwritten

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as StrokeStyle
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Clock
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceStyle
import org.basnalcorp.shared.systems.pagesurface.render.drawPagePattern
import org.basnalcorp.shared.systems.pagesurface.render.rememberPageTextureBrush
import org.basnalcorp.shared.systems.pagesurface.render.toComposePaperColor
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette

private const val DefaultEraserRadiusPx = 30f

private val BlockHighlightColor = Color(0xFF6B7280).copy(alpha = 0.22f)
/** Parent behind a nested list item — very faint so the child reads clearly. */
private val ParentNestHighlightColor = Color(0xFF6B7280).copy(alpha = 0.06f)
private val HeadingHighlightColor = Color(0xFFD97706).copy(alpha = 0.24f)
private val ListItemHighlightColor = Color(0xFF059669).copy(alpha = 0.22f)
private val CalloutCardFill = Color(0xFF2563EB).copy(alpha = 0.14f)
private val CalloutCardStroke = Color(0xFF1D4ED8).copy(alpha = 0.55f)
private val ListGuideColor = Color(0xFF059669).copy(alpha = 0.14f)
private val ListGuidePlaceholderColor = Color(0xFF047857).copy(alpha = 0.72f)
private val GuideStrokeColor = Color(0xFF374151).copy(alpha = 0.35f)
private const val ListGuidePlaceholder = "-  List item..."

/**
 * Chronicle handwritten surface. Strokes are stored in a fixed logical page ([HandwrittenConfig.canvasWidth] × [HandwrittenConfig.canvasHeight]),
 * letterboxed inside the available viewport (card / screen) so ink does not stretch with the card size.
 *
 * Page paper/pattern/texture come from [style] (resolved by [org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem]).
 *
 * Spatial structure (blocks / guides / activation) is driven by [SpatialInkEngine] when [onShowToast] is provided
 * or spatial overlays are enabled by default.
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
    onShowToast: ((String) -> Unit)? = null,
    onPenEvent: ((PenEvent) -> Unit)? = null,
    onStructureActivated: ((StructureActivated) -> Unit)? = null,
    userZoom: Float = 1f,
    panX: Float = 0f,
    panY: Float = 0f,
    onViewportChanged: ((userZoom: Float, panX: Float, panY: Float) -> Unit)? = null,
) {
    val logicalSize = remember(config) {
        Size(config.canvasWidth.toFloat(), config.canvasHeight.toFloat())
    }
    val chromeColor = ArchivalStudioPalette.MatCenter
    val textureBrush = rememberPageTextureBrush(style, notesRoot, storageRoot)
    val paperColor = remember(style.paperColorArgb) { style.paperColorArgb.toComposePaperColor() }
    val spacingDp = style.patternSpacingDp.dp
    val density = LocalDensity.current
    val linePitchPx = with(density) { spacingDp.toPx() }
    val textMeasurer = rememberTextMeasurer()

    val inProgress = remember { mutableStateListOf<StrokePoint>() }
    val eraserRadius = remember(penConfig.width) {
        maxOf(penConfig.width * 4f, DefaultEraserRadiusPx)
    }

    val toastCallback = rememberUpdatedState(onShowToast)
    val activatedCallback = rememberUpdatedState(onStructureActivated)
    // pointerInput closures must not capture a stale strokes list (was always size 0 → bad list bindings).
    val strokesRef = rememberUpdatedState(strokes)
    val engine = remember {
        SpatialInkEngine(
            onToast = { toastCallback.value?.invoke(it) },
            onStructureActivated = { activatedCallback.value?.invoke(it) },
        )
    }

    var boundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var latestTransform by remember { mutableStateOf(ViewportTransform(logicalSize)) }
    val zoomRef = rememberUpdatedState(userZoom.coerceIn(ViewportTransform.MIN_USER_ZOOM, ViewportTransform.MAX_USER_ZOOM))
    val panXRef = rememberUpdatedState(panX)
    val panYRef = rememberUpdatedState(panY)
    val viewportChangedRef = rememberUpdatedState(onViewportChanged)

    fun buildTransform(viewport: Size): ViewportTransform =
        ViewportTransform.calculate(
            viewportSize = viewport,
            logicalSize = logicalSize,
            userScale = zoomRef.value,
            panX = panXRef.value,
            panY = panYRef.value,
        )

    LaunchedEffect(Unit) {
        engine.onSurfaceReady()
    }

    LaunchedEffect(strokes, linePitchPx) {
        engine.setLinePitchAndRecluster(linePitchPx, strokes)
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameMillis { frame ->
                val dt = if (last == 0L) 16L else (frame - last).coerceIn(1L, 50L)
                last = frame
                engine.tickGuideAnimation(dt)
            }
        }
    }

    val onPenEventCallback = rememberUpdatedState(onPenEvent)
    val emitPenCallback = rememberUpdatedState<(PenEvent) -> Unit> { event ->
        engine.onPenEvent(event)
        onPenEventCallback.value?.invoke(event)
    }

    fun emitHoverFromLocal(screenPos: Offset, exiting: Boolean, transform: ViewportTransform) {
        val pageRect = transform.logicalPageScreenRect()
        if (exiting || !pageRect.contains(screenPos)) {
            val logical = transform.screenToLogical(screenPos)
            emitPenCallback.value(
                PenEvent(
                    x = logical.x,
                    y = logical.y,
                    state = PenState.HoverExit,
                    tool = PenToolKind.Stylus,
                    timestamp = Clock.System.now().toEpochMilliseconds(),
                ),
            )
            return
        }
        val logical = transform.screenToLogical(screenPos)
        emitPenCallback.value(
            PenEvent(
                x = logical.x,
                y = logical.y,
                state = PenState.Hover,
                pressure = 1f,
                tool = PenToolKind.Stylus,
                timestamp = Clock.System.now().toEpochMilliseconds(),
            ),
        )
    }

    fun screenWindowToLogical(xInWindow: Float, yInWindow: Float): Offset? {
        val bounds = boundsInWindow ?: return null
        val localX = xInWindow - bounds.left
        val localY = yInWindow - bounds.top
        return latestTransform.screenToLogical(Offset(localX, localY))
    }

    // Read spatial state during composition so highlight/guide/callout changes invalidate UI.
    val hoveredBlockId = engine.hoveredBlockId
    val guideAlpha = engine.guideAlpha
    val guideLayout = engine.guideLayout
    val spatialBlocks = engine.blocks
    val calloutCards = engine.calloutCards

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                boundsInWindow = coords.boundsInWindow()
                val size = coords.size
                if (size.width > 0 && size.height > 0) {
                    latestTransform = buildTransform(
                        Size(size.width.toFloat(), size.height.toFloat()),
                    )
                }
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(logicalSize) {
                    // Two-finger pinch / pan only; single-pointer ink stays on the draw handler.
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false)
                        var secondId = first.id
                        var haveSecond = false
                        while (!haveSecond) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                secondId = pressed.first { it.id != first.id }.id
                                haveSecond = true
                                pressed.forEach { it.consume() }
                            } else if (pressed.isEmpty()) {
                                return@awaitEachGesture
                            }
                        }
                        var prevCentroid = Offset.Zero
                        var prevSpan = 0f
                        var zoom = zoomRef.value
                        var panXLocal = panXRef.value
                        var panYLocal = panYRef.value
                        fun updateCentroid(changes: List<PointerInputChange>): Boolean {
                            val a = changes.firstOrNull { it.id == first.id } ?: return false
                            val b = changes.firstOrNull { it.id == secondId } ?: return false
                            if (!a.pressed || !b.pressed) return false
                            val c = Offset((a.position.x + b.position.x) / 2f, (a.position.y + b.position.y) / 2f)
                            val span = (a.position - b.position).getDistance().coerceAtLeast(1f)
                            if (prevSpan > 0f) {
                                val factor = span / prevSpan
                                zoom = (zoom * factor).coerceIn(
                                    ViewportTransform.MIN_USER_ZOOM,
                                    ViewportTransform.MAX_USER_ZOOM,
                                )
                                panXLocal += c.x - prevCentroid.x
                                panYLocal += c.y - prevCentroid.y
                                val viewport = Size(size.width.toFloat(), size.height.toFloat())
                                val fit = ViewportTransform.calculate(viewport, logicalSize, zoom, 0f, 0f)
                                val (cx, cy) = ViewportTransform.clampPan(
                                    viewport,
                                    logicalSize,
                                    fit.scale,
                                    panXLocal,
                                    panYLocal,
                                )
                                panXLocal = cx
                                panYLocal = cy
                                viewportChangedRef.value?.invoke(zoom, panXLocal, panYLocal)
                            }
                            prevCentroid = c
                            prevSpan = span
                            a.consume()
                            b.consume()
                            return true
                        }
                        do {
                            val event = awaitPointerEvent()
                            if (!updateCentroid(event.changes)) break
                        } while (true)
                    }
                }
                .stylusHoverInput(boundsInWindow) { xInWindow, yInWindow, exiting ->
                    val logical = screenWindowToLogical(xInWindow, yInWindow)
                    val bounds = boundsInWindow
                    val local = if (bounds != null) {
                        Offset(xInWindow - bounds.left, yInWindow - bounds.top)
                    } else {
                        Offset.Zero
                    }
                    if (exiting || logical == null) {
                        emitPenCallback.value(
                            PenEvent(
                                x = logical?.x ?: 0f,
                                y = logical?.y ?: 0f,
                                state = PenState.HoverExit,
                                tool = PenToolKind.Stylus,
                                timestamp = Clock.System.now().toEpochMilliseconds(),
                            ),
                        )
                    } else {
                        emitHoverFromLocal(local, exiting = false, transform = latestTransform)
                    }
                }
                // Compose-native hover (stylus/mouse): separate from draw gesture loop.
                .pointerInput(logicalSize) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            if (event.type != PointerEventType.Enter &&
                                event.type != PointerEventType.Move &&
                                event.type != PointerEventType.Exit
                            ) {
                                continue
                            }
                            val change = event.changes.firstOrNull() ?: continue
                            // Contact stream is handled by the draw gesture pointerInput.
                            if (change.pressed) continue
                            val viewport = Size(size.width.toFloat(), size.height.toFloat())
                            val transform = buildTransform(viewport)
                            latestTransform = transform
                            emitHoverFromLocal(
                                screenPos = change.position,
                                exiting = event.type == PointerEventType.Exit,
                                transform = transform,
                            )
                        }
                    }
                }
                .pointerInput(penConfig, logicalSize, tool, eraserRadius, userZoom, panX, panY) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (size.width <= 0 || size.height <= 0) return@awaitEachGesture

                        val viewport = Size(size.width.toFloat(), size.height.toFloat())
                        val transform = buildTransform(viewport)
                        latestTransform = transform
                        val pageRect = transform.logicalPageScreenRect()
                        if (!pageRect.contains(down.position)) return@awaitEachGesture

                        down.consume()
                        val toolKind = down.type.toPenToolKind()
                        val downLogical = down.position.toLogicalPoint(transform, down.pressure)
                        emitPenCallback.value(
                            PenEvent(
                                x = downLogical.x,
                                y = downLogical.y,
                                state = PenState.Down,
                                pressure = downLogical.pressure,
                                tool = toolKind,
                                timestamp = downLogical.timestamp,
                            ),
                        )

                        if (tool == DrawingTool.Eraser) {
                            eraseAt(down.position, transform, eraserRadius, onEraseNear)
                            do {
                                val event = awaitPointerEvent()
                                // Abort stroke if a second finger arrives (pinch owns the gesture).
                                if (event.changes.count { it.pressed } >= 2) {
                                    inProgress.clear()
                                    return@awaitEachGesture
                                }
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.pressed) {
                                    if (pageRect.contains(change.position)) {
                                        eraseAt(change.position, transform, eraserRadius, onEraseNear)
                                        val p = change.position.toLogicalPoint(transform, change.pressure)
                                        emitPenCallback.value(
                                            PenEvent(
                                                x = p.x,
                                                y = p.y,
                                                state = PenState.Move,
                                                pressure = p.pressure,
                                                tool = PenToolKind.Eraser,
                                                timestamp = p.timestamp,
                                            ),
                                        )
                                    }
                                    change.consume()
                                } else {
                                    val p = change.position.toLogicalPoint(transform, change.pressure)
                                    emitPenCallback.value(
                                        PenEvent(
                                            x = p.x,
                                            y = p.y,
                                            state = PenState.Up,
                                            pressure = p.pressure,
                                            tool = PenToolKind.Eraser,
                                            timestamp = p.timestamp,
                                        ),
                                    )
                                    change.consume()
                                    break
                                }
                            } while (true)
                            return@awaitEachGesture
                        }

                        inProgress.clear()
                        inProgress.add(downLogical)

                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } >= 2) {
                                inProgress.clear()
                                return@awaitEachGesture
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                if (pageRect.contains(change.position)) {
                                    val p = change.position.toLogicalPoint(transform, change.pressure)
                                    inProgress.add(p)
                                    emitPenCallback.value(
                                        PenEvent(
                                            x = p.x,
                                            y = p.y,
                                            state = PenState.Move,
                                            pressure = p.pressure,
                                            tool = toolKind,
                                            timestamp = p.timestamp,
                                        ),
                                    )
                                }
                                change.consume()
                            } else {
                                val p = change.position.toLogicalPoint(transform, change.pressure)
                                emitPenCallback.value(
                                    PenEvent(
                                        x = p.x,
                                        y = p.y,
                                        state = PenState.Up,
                                        pressure = p.pressure,
                                        tool = toolKind,
                                        timestamp = p.timestamp,
                                    ),
                                )
                                change.consume()
                                break
                            }
                        } while (true)

                        if (inProgress.isNotEmpty()) {
                            val rawPoints = inProgress.toList()
                            val stroke = Stroke(
                                color = penConfig.color,
                                width = penConfig.width,
                                points = rawPoints,
                            )
                            // #region agent log
                            val scale = StrokePolish.strokeWidthScale(rawPoints)
                            val pMin = rawPoints.minOf { it.pressure }
                            val pMax = rawPoints.maxOf { it.pressure }
                            val pAvg = rawPoints.map { it.pressure }.average().toFloat()
                            agentDebugLog(
                                hypothesisId = "S_stroke",
                                location = "DrawingSurface.strokeUp",
                                message = "stroke commit metrics",
                                data = mapOf(
                                    "runId" to "stroke-round-v3",
                                    "points" to rawPoints.size.toString(),
                                    "baseW" to penConfig.width.toString(),
                                    "drawW" to (penConfig.width * scale).toString(),
                                    "scale" to scale.toString(),
                                    "pMin" to pMin.toString(),
                                    "pMax" to pMax.toString(),
                                    "pAvg" to pAvg.toString(),
                                ),
                            )
                            // #endregion
                            // Box callout consumes the stroke; list markers are kept as ink.
                            val nextIndex = strokesRef.value.size
                            val activated = engine.onStrokeCommitted(
                                stroke = stroke,
                                nextStrokeIndex = nextIndex,
                            )
                            if (activated !is StructureActivated.Callout) {
                                onStrokeCommitted(stroke)
                            }
                            inProgress.clear()
                        }
                    }
                },
        ) {
            val transform = buildTransform(size)
            latestTransform = transform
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

                    // Callout cards under ink (persistent after box gesture).
                    calloutCards.forEach { drawCalloutCard(it.bounds) }

                    if (hoveredBlockId != null) {
                        val block = spatialBlocks.firstOrNull { it.id == hoveredBlockId }
                        if (block != null) {
                            drawNestedBlockHighlights(block, spatialBlocks)
                        }
                    }

                    if (guideLayout != null && guideAlpha > 0.01f) {
                        drawGuideZones(guideLayout, guideAlpha, textMeasurer)
                    }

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

private fun DrawScope.drawNestedBlockHighlights(block: TextBlock, all: List<TextBlock>) {
    when (block.kind) {
        BlockKind.ListItem -> {
            val parent = block.parentId?.let { pid -> all.firstOrNull { it.id == pid } }
            if (parent != null) {
                val parentColor = if (parent.kind == BlockKind.Heading) {
                    HeadingHighlightColor.copy(alpha = 0.08f)
                } else {
                    ParentNestHighlightColor
                }
                drawBlockHighlight(parent.inkBounds, parentColor)
            }
            drawBlockHighlight(block.inkBounds, ListItemHighlightColor)
        }
        BlockKind.Heading -> {
            drawBlockHighlight(block.inkBounds, HeadingHighlightColor)
            all.filter { it.kind == BlockKind.ListItem && it.parentId == block.id }
                .forEach { child ->
                    drawBlockHighlight(child.inkBounds, ListItemHighlightColor.copy(alpha = 0.12f))
                }
        }
        BlockKind.Paragraph -> {
            drawBlockHighlight(block.inkBounds, BlockHighlightColor)
            // Faint outline of known list children under this parent.
            all.filter { it.kind == BlockKind.ListItem && it.parentId == block.id }
                .forEach { child ->
                    drawBlockHighlight(child.inkBounds, ListItemHighlightColor.copy(alpha = 0.12f))
                }
        }
    }
}

private fun DrawScope.drawBlockHighlight(inkBounds: RectF, color: Color = BlockHighlightColor) {
    // Horizontal pad only — vertical pad was overlapping guide zones below the block.
    val padX = 6f
    drawRoundRect(
        color = color,
        topLeft = Offset(inkBounds.left - padX, inkBounds.top),
        size = Size(inkBounds.width + padX * 2f, inkBounds.height),
        cornerRadius = CornerRadius(8f, 8f),
    )
}

private fun DrawScope.drawCalloutCard(bounds: RectF) {
    drawRoundRect(
        color = CalloutCardFill,
        topLeft = Offset(bounds.left, bounds.top),
        size = Size(bounds.width, bounds.height),
        cornerRadius = CornerRadius(10f, 10f),
    )
    drawRoundRect(
        color = CalloutCardStroke,
        topLeft = Offset(bounds.left, bounds.top),
        size = Size(bounds.width, bounds.height),
        cornerRadius = CornerRadius(10f, 10f),
        style = StrokeStyle(width = 2f),
    )
}

private fun DrawScope.drawGuideZones(
    guides: GuideZoneLayout,
    alpha: Float,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
) {
    fun drawZone(rect: RectF, fill: Color) {
        drawRoundRect(
            color = fill.copy(alpha = fill.alpha * alpha),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = GuideStrokeColor.copy(alpha = GuideStrokeColor.alpha * alpha),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            cornerRadius = CornerRadius(6f, 6f),
            style = StrokeStyle(width = 1.5f),
        )
    }
    // Single next-line list guide with bullet placeholder.
    guides.listColumns.forEach { band ->
        drawZone(band, ListGuideColor)
        val fontPx = (band.height * 0.42f).coerceIn(12f, 22f)
        val layout = textMeasurer.measure(
            text = ListGuidePlaceholder,
            style = TextStyle(
                color = ListGuidePlaceholderColor.copy(alpha = ListGuidePlaceholderColor.alpha * alpha),
                fontSize = with(density) { fontPx.toSp() },
            ),
        )
        val padX = band.height * 0.25f
        val textY = band.top + (band.height - layout.size.height) * 0.5f
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(band.left + padX, textY),
        )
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

private fun Offset.toLogicalPoint(transform: ViewportTransform, pressure: Float = 1f): StrokePoint {
    val logical = transform.screenToLogical(this)
    return StrokePoint(
        x = logical.x,
        y = logical.y,
        pressure = StrokePolish.effectivePressure(pressure),
        timestamp = Clock.System.now().toEpochMilliseconds(),
    )
}

private fun PointerType.toPenToolKind(): PenToolKind = when (this) {
    PointerType.Stylus -> PenToolKind.Stylus
    PointerType.Eraser -> PenToolKind.Eraser
    PointerType.Touch -> PenToolKind.Finger
    else -> PenToolKind.Unknown
}

private fun DrawScope.drawStroke(stroke: Stroke) {
    drawPencilStroke(stroke)
}
