package org.basnalcorp.shared.systems.pagesurface.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import org.basnalcorp.shared.systems.pagesurface.PagePatternId
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette

fun DrawScope.drawPagePattern(
    pattern: PagePatternId,
    pageSize: Size,
    spacingPx: Float,
) {
    when (pattern) {
        PagePatternId.Blank -> Unit
        PagePatternId.Dotted -> drawDotted(pageSize, spacingPx)
        PagePatternId.Ruled -> drawRuled(pageSize, spacingPx, englishMargin = false)
        PagePatternId.EnglishRuled -> drawRuled(pageSize, spacingPx, englishMargin = true)
        PagePatternId.Grid -> drawGrid(pageSize, spacingPx)
    }
}

private fun DrawScope.drawDotted(pageSize: Size, spacingPx: Float) {
    val step = spacingPx.coerceAtLeast(1f)
    val color = ArchivalStudioPalette.GridDot
    var y = step
    while (y < pageSize.height) {
        var x = step
        while (x < pageSize.width) {
            drawCircle(color = color, radius = 1.2f, center = Offset(x, y))
            x += step
        }
        y += step
    }
}

private fun DrawScope.drawRuled(pageSize: Size, spacingPx: Float, englishMargin: Boolean) {
    val step = spacingPx.coerceAtLeast(1f)
    val lineColor = ArchivalStudioPalette.HairlineRule.copy(alpha = 0.55f)
    var y = step
    while (y < pageSize.height) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(pageSize.width, y),
            strokeWidth = 1f,
        )
        y += step
    }
    if (englishMargin) {
        val marginX = pageSize.width * 0.12f
        drawLine(
            color = ArchivalStudioPalette.RibbonCrimson.copy(alpha = 0.35f),
            start = Offset(marginX, 0f),
            end = Offset(marginX, pageSize.height),
            strokeWidth = 1.5f,
        )
    }
}

private fun DrawScope.drawGrid(pageSize: Size, spacingPx: Float) {
    val step = spacingPx.coerceAtLeast(1f)
    val lineColor = ArchivalStudioPalette.HairlineRule.copy(alpha = 0.45f)
    var x = step
    while (x < pageSize.width) {
        drawLine(lineColor, Offset(x, 0f), Offset(x, pageSize.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < pageSize.height) {
        drawLine(lineColor, Offset(0f, y), Offset(pageSize.width, y), strokeWidth = 1f)
        y += step
    }
}

fun Long.toComposePaperColor(): Color {
    val a = ((this shr 24) and 0xFF).toInt()
    val r = ((this shr 16) and 0xFF).toInt()
    val g = ((this shr 8) and 0xFF).toInt()
    val b = (this and 0xFF).toInt()
    return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = a / 255f)
}
