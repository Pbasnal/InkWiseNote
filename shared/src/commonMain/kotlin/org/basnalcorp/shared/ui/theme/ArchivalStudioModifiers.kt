package org.basnalcorp.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val MatGridSpacing = 32.dp
private val DotGridSpacing = 24.dp

/**
 * Cool sage-slate drafting mat with a diagonal gradient and faint 32.dp micro-grid.
 * Follows the active Material theme so library light/dark toggle is visible.
 */
@Composable
fun Modifier.draftingMatSurface(): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val topLeft: Color
    val center: Color
    val bottomRight: Color
    val gridBase: Color
    if (dark) {
        topLeft = DesignColors.darkModeBase
        center = DesignColors.surfaceCardDark
        bottomRight = Color(0xFF163032)
        gridBase = DesignColors.textInverse
    } else {
        topLeft = ArchivalStudioPalette.MatTopLeft
        center = ArchivalStudioPalette.MatCenter
        bottomRight = ArchivalStudioPalette.MatBottomRight
        gridBase = ArchivalStudioPalette.MatMicroGrid
    }
    return this.then(
        Modifier.drawBehind {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(topLeft, center, bottomRight),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            val gridColor = gridBase.copy(alpha = if (dark) 0.08f else 0.045f)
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
}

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