package org.basnalcorp.shared.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val MatGridSpacing = 32.dp
private val DotGridSpacing = 24.dp

/**
 * Cool sage-slate drafting mat with a diagonal gradient and faint 32.dp micro-grid.
 */
fun Modifier.draftingMatSurface(): Modifier = this.then(
    Modifier.drawBehind {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    ArchivalStudioPalette.MatTopLeft,
                    ArchivalStudioPalette.MatCenter,
                    ArchivalStudioPalette.MatBottomRight,
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        val gridColor = ArchivalStudioPalette.MatMicroGrid.copy(alpha = 0.045f)
        val step = MatGridSpacing.toPx()
        if (step <= 0f) return@drawBehind
        var x = 0f
        while (x <= size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    },
)

/**
 * Ivory paper dot grid (5mm ≈ 24.dp); draw on the paper sheet, not the ink layer.
 */
fun Modifier.archivalDotGrid(dotSpacing: Dp = DotGridSpacing): Modifier = this.then(
    Modifier.drawBehind {
        drawArchivalDotGrid(dotSpacing.toPx())
    },
)

fun DrawScope.drawArchivalDotGrid(dotSpacingPx: Float) {
    if (dotSpacingPx <= 0f) return
    val dot = ArchivalStudioPalette.GridDot
    var y = dotSpacingPx
    while (y < size.height) {
        var x = dotSpacingPx
        while (x < size.width) {
            drawCircle(dot, radius = 1.2f, center = Offset(x, y))
            x += dotSpacingPx
        }
        y += dotSpacingPx
    }
}