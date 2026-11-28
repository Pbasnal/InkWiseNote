package org.basnalcorp.shared.systems.handwritten

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as StrokeStyle

/**
 * Near the original round path stroke: light smooth only, whole-stroke pressure
 * (no per-point thinning), no tip taper, round caps/joins.
 */
object StrokePolish {
    const val SMOOTH_ALPHA = 0.12f
    /** Whole-stroke pressure stays close to base width. */
    const val PRESSURE_MIN_SCALE = 0.92f
    const val PRESSURE_MAX_SCALE = 1.06f

    fun lightSmooth(points: List<StrokePoint>): List<StrokePoint> {
        if (points.size < 3) return points
        val out = ArrayList<StrokePoint>(points.size)
        out.add(points.first())
        var prevX = points.first().x
        var prevY = points.first().y
        var prevP = points.first().pressure
        val a = SMOOTH_ALPHA.coerceIn(0.05f, 0.6f)
        for (i in 1 until points.lastIndex) {
            val p = points[i]
            val x = prevX * a + p.x * (1f - a)
            val y = prevY * a + p.y * (1f - a)
            val pr = prevP * (a * 0.5f) + p.pressure * (1f - a * 0.5f)
            out.add(StrokePoint(x, y, pr.coerceIn(0.01f, 1f), p.timestamp))
            prevX = x
            prevY = y
            prevP = pr
        }
        out.add(points.last())
        return out
    }

    fun effectivePressure(raw: Float): Float {
        if (raw.isNaN() || raw <= 0.01f) return 0.75f
        return raw.coerceIn(0.2f, 1f)
    }

    fun pressureScale(pressure: Float): Float {
        val t = effectivePressure(pressure)
        return PRESSURE_MIN_SCALE + (PRESSURE_MAX_SCALE - PRESSURE_MIN_SCALE) * t
    }

    /** Mean pressure scale for the whole stroke (avoids thin mid-segments). */
    fun strokeWidthScale(points: List<StrokePoint>): Float {
        if (points.isEmpty()) return 1f
        var sum = 0f
        for (p in points) sum += pressureScale(p.pressure)
        return (sum / points.size).coerceIn(PRESSURE_MIN_SCALE, PRESSURE_MAX_SCALE)
    }

    fun polishPoints(points: List<StrokePoint>): List<StrokePoint> = lightSmooth(points)
}

/**
 * Single round path — same silhouette as pre-shader ink, with mild overall pressure.
 */
fun DrawScope.drawPencilStroke(stroke: Stroke) {
    val polished = StrokePolish.polishPoints(stroke.points)
    if (polished.isEmpty()) return

    val color = stroke.color.toComposeColor()
    val scale = StrokePolish.strokeWidthScale(polished)
    val width = (stroke.width * scale).coerceAtLeast(stroke.width * StrokePolish.PRESSURE_MIN_SCALE)

    if (polished.size == 1) {
        drawCircle(
            color = color,
            radius = width * 0.5f,
            center = Offset(polished[0].x, polished[0].y),
        )
        return
    }

    val path = Path().apply {
        moveTo(polished[0].x, polished[0].y)
        for (i in 1 until polished.size) {
            lineTo(polished[i].x, polished[i].y)
        }
    }
    drawPath(
        path,
        color = color,
        style = StrokeStyle(
            width = width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
