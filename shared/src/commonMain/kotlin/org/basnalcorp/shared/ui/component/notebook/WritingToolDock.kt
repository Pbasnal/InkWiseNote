package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 4.dp),
    ) {
        if (showInkTools && showPenSettings && viewMode == NotebookPageViewMode.Ink && currentTool == DrawingTool.Pen) {
            PenSettingsPopover(
                penConfig = penConfig,
                penColorSwatches = penColorSwatches,
                onWidthChange = onPenWidthChange,
                onColorChange = onPenColorChange,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .align(Alignment.CenterHorizontally),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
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
                    DockDivider(compact = compact)
                    DockIconAction(label = "−", onClick = onZoomOut, compact = compact)
                    Text(
                        text = "${(userZoom * 100).toInt()}%",
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelSmall,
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
    }
}

@Composable
private fun PenSettingsPopover(
    penConfig: PenConfig,
    penColorSwatches: List<Long>,
    onWidthChange: (Float) -> Unit,
    onColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = inkWiseChrome()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DesignRadius.card))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .padding(12.dp),
    ) {
        Text("Pen width", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = penConfig.width,
            onValueChange = onWidthChange,
            valueRange = 1f..24f,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            penColorSwatches.forEach { argb ->
                val selected = penConfig.color == argb
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(argb.toComposeColor())
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else chrome.line,
                            shape = CircleShape,
                        )
                        .clickable { onColorChange(argb) },
                )
            }
        }
    }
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