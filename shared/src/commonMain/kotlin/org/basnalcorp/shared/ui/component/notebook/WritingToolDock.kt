package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.basnalcorp.shared.systems.handwritten.DrawingTool
import org.basnalcorp.shared.systems.handwritten.PenConfig
import org.basnalcorp.shared.systems.handwritten.toComposeColor
import org.basnalcorp.shared.ui.theme.DesignRadius
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens
import org.basnalcorp.shared.ui.theme.inkWiseChrome

enum class NotebookPageViewMode {
    Ink,
    Text,
}

/** Stroke widths (px) for the four pen size presets. */
val PenWidthPresets: List<Float> = listOf(2f, 5f, 10f, 18f)

internal fun nearestPenWidthPreset(width: Float): Float =
    PenWidthPresets.minByOrNull { abs(it - width) } ?: width

/** Top padding for page content below the overlay [WritingToolDock]. */
fun writingToolDockTopInset(
    compact: Boolean,
    penSettingsVisible: Boolean,
): Dp {
    val dock = if (compact) 48.dp else FigmaChromeTokens.toolDockHeight
    val outerPad = if (compact) 12.dp else 20.dp
    val penBar = if (penSettingsVisible && compact) 52.dp else 0.dp
    return dock + outerPad + penBar
}

@Composable
fun WritingToolDock(
    viewMode: NotebookPageViewMode,
    onViewModeChange: (NotebookPageViewMode) -> Unit,
    currentTool: DrawingTool,
    onSelectPen: () -> Unit,
    onSelectEraser: () -> Unit,
    penConfig: PenConfig,
    showPenSettings: Boolean,
    onTogglePenSettings: () -> Unit,
    onPenWidthChange: (Float) -> Unit,
    onPenColorChange: (Long) -> Unit,
    penColorSwatches: List<Long>,
    userZoom: Float,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomFit: () -> Unit,
    ocrAvailable: Boolean,
    ocrBusy: Boolean,
    onRefreshOcr: () -> Unit,
    onRunOcr: () -> Unit,
    modifier: Modifier = Modifier,
    showInkTools: Boolean = true,
    pager: NotebookPagerUiState? = null,
    compact: Boolean = false,
) {
    val chrome = inkWiseChrome()
    val dockHeight = if (compact) 48.dp else FigmaChromeTokens.toolDockHeight
    val penPanelVisible = showInkTools &&
        showPenSettings &&
        viewMode == NotebookPageViewMode.Ink &&
        currentTool == DrawingTool.Pen
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = dockHeight)
                .clip(RoundedCornerShape(15.dp))
                .background(chrome.dockBackground)
                .border(1.dp, chrome.line, RoundedCornerShape(15.dp))
                .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp),
            ) {
                if (showInkTools) {
                    ModeChip(
                        label = "Ink",
                        selected = viewMode == NotebookPageViewMode.Ink,
                        onClick = { onViewModeChange(NotebookPageViewMode.Ink) },
                        compact = compact,
                    )
                    ModeChip(
                        label = "Text",
                        selected = viewMode == NotebookPageViewMode.Text,
                        onClick = { onViewModeChange(NotebookPageViewMode.Text) },
                        enabled = ocrAvailable,
                        compact = compact,
                    )
                    DockDivider(compact = compact)
                }
                if (showInkTools && viewMode == NotebookPageViewMode.Ink) {
                    DockAction(
                        label = "Pen",
                        selected = currentTool == DrawingTool.Pen,
                        onClick = onTogglePenSettings,
                        compact = compact,
                    )
                    DockAction(
                        label = "Eraser",
                        selected = currentTool == DrawingTool.Eraser,
                        onClick = onSelectEraser,
                        compact = compact,
                    )
                    if (!compact && penPanelVisible) {
                        DockDivider(compact = compact)
                        PenSettingsInlineRow(
                            penConfig = penConfig,
                            penColorSwatches = penColorSwatches,
                            onWidthChange = onPenWidthChange,
                            onColorChange = onPenColorChange,
                        )
                    }
                    DockDivider(compact = compact)
                    DockIconAction(label = "−", onClick = onZoomOut, compact = compact)
                    Text(
                        text = "${(userZoom * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = chrome.ink,
                        modifier = Modifier.padding(horizontal = if (compact) 2.dp else 4.dp),
                    )
                    DockIconAction(label = "+", onClick = onZoomIn, compact = compact)
                    DockAction(
                        label = "Fit",
                        selected = userZoom <= 1.01f,
                        onClick = onZoomFit,
                        compact = compact,
                    )
                } else if (showInkTools && ocrAvailable) {
                    DockAction(label = "Refresh", selected = false, onClick = onRefreshOcr, compact = compact)
                    DockAction(
                        label = if (ocrBusy) "OCR…" else "Run OCR",
                        selected = false,
                        onClick = onRunOcr,
                        enabled = !ocrBusy,
                        compact = compact,
                    )
                }
            }
            if (pager != null) {
                DockDivider(compact = compact)
                NotebookPagePagerControls(state = pager, compact = compact)
            }
        }
        if (compact && penPanelVisible) {
            PenSettingsBar(
                penConfig = penConfig,
                penColorSwatches = penColorSwatches,
                onWidthChange = onPenWidthChange,
                onColorChange = onPenColorChange,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

/** Second row under the dock on narrow screens. */
@Composable
private fun PenSettingsBar(
    penConfig: PenConfig,
    penColorSwatches: List<Long>,
    onWidthChange: (Float) -> Unit,
    onColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = inkWiseChrome()
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(12.dp))
            .background(chrome.dockBackground)
            .border(1.dp, chrome.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PenWidthPicker(
            currentWidth = penConfig.width,
            strokeColor = penConfig.toComposeColor(),
            onSelect = onWidthChange,
            compact = true,
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(28.dp)
                .background(chrome.line),
        )
        penColorSwatches.forEach { argb ->
            PenColorSwatch(
                argb = argb,
                selected = penConfig.color == argb,
                size = 26.dp,
                onClick = { onColorChange(argb) },
            )
        }
    }
}

/** Inline pen width + colors inside the main dock on wide screens. */
@Composable
private fun PenSettingsInlineRow(
    penConfig: PenConfig,
    penColorSwatches: List<Long>,
    onWidthChange: (Float) -> Unit,
    onColorChange: (Long) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PenWidthPicker(
            currentWidth = penConfig.width,
            strokeColor = penConfig.toComposeColor(),
            onSelect = onWidthChange,
            compact = false,
        )
        DockDivider(compact = false)
        penColorSwatches.forEach { argb ->
            PenColorSwatch(
                argb = argb,
                selected = penConfig.color == argb,
                size = 24.dp,
                onClick = { onColorChange(argb) },
            )
        }
    }
}

@Composable
private fun PenWidthPicker(
    currentWidth: Float,
    strokeColor: Color,
    onSelect: (Float) -> Unit,
    compact: Boolean,
) {
    val activePreset = nearestPenWidthPreset(currentWidth)
    val maxPreset = PenWidthPresets.last()
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PenWidthPresets.forEach { width ->
            val selected = width == activePreset
            val chipSize = if (compact) 32.dp else 28.dp
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(chipSize)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                    )
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { onSelect(width) },
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                    val maxR = size.minDimension * 0.38f
                    val r = maxR * (width / maxPreset).coerceIn(0.35f, 1f)
                    drawCircle(
                        color = strokeColor,
                        radius = r,
                        center = Offset(size.width / 2f, size.height / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PenColorSwatch(
    argb: Long,
    selected: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val chrome = inkWiseChrome()
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(argb.toComposeColor())
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else chrome.line,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    )
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (selected) scheme.primary else scheme.surfaceVariant
    val fg = if (selected) scheme.onPrimary else scheme.onSurface
    Text(
        text = label,
        color = if (enabled) fg else fg.copy(alpha = 0.4f),
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
    )
}

@Composable
private fun DockAction(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    Text(
        text = label,
        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
        color = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            selected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(
                horizontal = if (compact) 5.dp else 8.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
    )
}

@Composable
private fun DockIconAction(label: String, onClick: () -> Unit, compact: Boolean = false) {
    DockAction(label = label, selected = false, onClick = onClick, compact = compact)
}

@Composable
private fun DockDivider(compact: Boolean = false) {
    val chrome = inkWiseChrome()
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(if (compact) 22.dp else 28.dp)
            .background(chrome.line),
    )
}