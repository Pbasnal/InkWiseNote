package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Figma-aligned chrome icons (24×24 viewBox, stroke icons).
 * @see docs/figma-design/src/app/Home.tsx
 */
enum class InkWiseIconName {
    Search,
    Trash,
    Edit,
    Link,
    More,
    Chevron,
    Menu,
    Bookmark,
    Folder,
    Book,
    Page,
    Plus,
    Theme,
    Close,
}

@Composable
fun InkWiseIcon(
    name: InkWiseIconName,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null,
) {
    val color = if (tint == Color.Unspecified) LocalContentColor.current else tint
    val descMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.size(size).then(descMod)) {
        val scale = this.size.width / 24f
        fun sx(v: Float) = v * scale
        fun sy(v: Float) = v * scale
        fun pt(x: Float, y: Float) = Offset(sx(x), sy(y))
        val stroke = Stroke(width = 1.6f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (name) {
            InkWiseIconName.Search -> {
                drawCircle(color, radius = sx(6.5f), center = pt(10.5f, 10.5f), style = stroke)
                drawLine(color, pt(16f, 16f), pt(20.5f, 20.5f), strokeWidth = 1.8f * scale)
            }
            InkWiseIconName.Trash -> {
                drawLine(color, pt(5f, 7f), pt(19f, 7f), strokeWidth = 1.6f * scale)
                drawLine(color, pt(9f, 7f), pt(9f, 4f), strokeWidth = 1.6f * scale)
                drawLine(color, pt(15f, 7f), pt(15f, 4f), strokeWidth = 1.6f * scale)
                drawLine(color, pt(9f, 4f), pt(15f, 4f), strokeWidth = 1.6f * scale)
                val bin = Path().apply {
                    moveTo(sx(7f), sy(7f))
                    lineTo(sx(8f), sy(20f))
                    lineTo(sx(16f), sy(20f))
                    lineTo(sx(17f), sy(7f))
                }
                drawPath(bin, color, style = stroke)
                drawLine(color, pt(10f, 11f), pt(10f, 16f), strokeWidth = 1.4f * scale)
                drawLine(color, pt(14f, 11f), pt(14f, 16f), strokeWidth = 1.4f * scale)
            }
            InkWiseIconName.Edit -> {
                val pen = Path().apply {
                    moveTo(sx(14.5f), sy(5.5f))
                    lineTo(sx(18.5f), sy(9.5f))
                    lineTo(sx(9f), sy(19f))
                    lineTo(sx(4f), sy(20f))
                    lineTo(sx(5f), sy(15f))
                    close()
                }
                drawPath(pen, color, style = stroke)
                drawLine(color, pt(12.5f, 7.5f), pt(16.5f, 11.5f), strokeWidth = 1.6f * scale)
            }
            InkWiseIconName.Link -> {
                drawArc(
                    color,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = pt(5f, 11f),
                    size = androidx.compose.ui.geometry.Size(sx(8f), sy(6f)),
                    style = stroke,
                )
                drawArc(
                    color,
                    startAngle = -20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = pt(11f, 11f),
                    size = androidx.compose.ui.geometry.Size(sx(8f), sy(6f)),
                    style = stroke,
                )
                drawLine(color, pt(9f, 12f), pt(15f, 12f), strokeWidth = 1.6f * scale)
            }
            InkWiseIconName.More -> {
                listOf(5f, 12f, 19f).forEach { cx ->
                    drawCircle(color, radius = sx(1.2f), center = pt(cx, 12f))
                }
            }
            InkWiseIconName.Chevron -> {
                val p = Path().apply {
                    moveTo(sx(9f), sy(6f))
                    lineTo(sx(15f), sy(12f))
                    lineTo(sx(9f), sy(18f))
                }
                drawPath(p, color, style = stroke)
            }
            InkWiseIconName.Menu -> {
                listOf(7f, 12f, 17f).forEach { y ->
                    drawLine(color, pt(4f, y), pt(20f, y), strokeWidth = 1.6f * scale)
                }
            }
            InkWiseIconName.Plus -> {
                drawLine(color, pt(12f, 5f), pt(12f, 19f), strokeWidth = 1.8f * scale)
                drawLine(color, pt(5f, 12f), pt(19f, 12f), strokeWidth = 1.8f * scale)
            }
            InkWiseIconName.Close -> {
                drawLine(color, pt(6f, 6f), pt(18f, 18f), strokeWidth = 1.8f * scale)
                drawLine(color, pt(18f, 6f), pt(6f, 18f), strokeWidth = 1.8f * scale)
            }
            InkWiseIconName.Bookmark -> {
                val p = Path().apply {
                    moveTo(sx(6f), sy(4f))
                    lineTo(sx(18f), sy(4f))
                    lineTo(sx(18f), sy(20f))
                    lineTo(sx(12f), sy(16.5f))
                    lineTo(sx(6f), sy(20f))
                    close()
                }
                drawPath(p, color, style = stroke)
            }
            InkWiseIconName.Folder -> {
                val p = Path().apply {
                    moveTo(sx(3.5f), sy(7.5f))
                    lineTo(sx(9.5f), sy(7.5f))
                    lineTo(sx(11.5f), sy(5.5f))
                    lineTo(sx(20.5f), sy(5.5f))
                    lineTo(sx(20.5f), sy(18.5f))
                    lineTo(sx(3.5f), sy(18.5f))
                    close()
                }
                drawPath(p, color, style = stroke)
            }
            InkWiseIconName.Book -> {
                val p = Path().apply {
                    moveTo(sx(5f), sy(4.5f))
                    quadraticTo(sx(12f), sy(2f), sx(19f), sy(7f))
                    lineTo(sx(19f), sy(20f))
                    lineTo(sx(7.5f), sy(20f))
                    quadraticTo(sx(5f), sy(17f), sx(5f), sy(12f))
                    close()
                }
                drawPath(p, color, style = stroke)
                drawLine(color, pt(8f, 4.5f), pt(8f, 19.5f), strokeWidth = 1.4f * scale)
            }
            InkWiseIconName.Page -> {
                val p = Path().apply {
                    moveTo(sx(6f), sy(3.5f))
                    lineTo(sx(15f), sy(3.5f))
                    lineTo(sx(18f), sy(6.5f))
                    lineTo(sx(18f), sy(20.5f))
                    lineTo(sx(6f), sy(20.5f))
                    close()
                }
                drawPath(p, color, style = stroke)
            }
            InkWiseIconName.Theme -> {
                drawArc(
                    color,
                    startAngle = -60f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = pt(4f, 4f),
                    size = androidx.compose.ui.geometry.Size(sx(16f), sy(16f)),
                    style = stroke,
                )
            }
        }
    }
}