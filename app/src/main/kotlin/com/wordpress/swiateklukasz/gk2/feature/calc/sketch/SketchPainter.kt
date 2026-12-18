package com.wordpress.swiateklukasz.gk2.feature.calc.sketch

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Szkic na zwykłym [Canvas] (np. strona PDF) — te same zasady co [SketchCanvas]:
 * północ w górę, jednakowa skala, łuki kątów o stałym promieniu. Wymiary w punktach (1/72").
 */
object SketchPainter {
    private const val KNOWN = 0xFF212121.toInt()
    private const val NEW = 0xFFB34700.toInt()
    private const val CONSTRUCTION = 0xFF757575.toInt()
    private const val ACCENT = 0xFF00695C.toInt()
    private const val FILL = 0x22B34700
    private const val CUT = 0x47E53935
    private const val FILL_TONE = 0x471E88E5
    private const val CONTOUR = 0xFFA1662F.toInt()

    fun draw(canvas: Canvas, model: SketchModel, area: RectF) {
        val b = model.bounds() ?: return
        val (minX, maxX, minY, maxY) = listOf(b[0], b[1], b[2], b[3])
        val margin = 28f
        val w = area.width() - 2 * margin
        val h = area.height() - 2 * margin
        val scale = min(w / max(maxY - minY, 1e-6), h / max(maxX - minX, 1e-6))
        val midX = (minX + maxX) / 2
        val midY = (minY + maxY) / 2
        fun px(c: Coordinates) = floatArrayOf(
            (area.centerX() + (c.y - midY) * scale).toFloat(),
            (area.centerY() - (c.x - midX) * scale).toFloat(),
        )

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 7.5f; color = KNOWN }
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = 0xE6FFFFFF.toInt() }
        val labels = mutableListOf<Triple<String, FloatArray, Int>>()

        fun setLine(style: SketchLineStyle) {
            stroke.pathEffect = null
            when (style) {
                SketchLineStyle.SOLID -> { stroke.color = KNOWN; stroke.strokeWidth = 0.8f }
                SketchLineStyle.DASHED -> { stroke.color = CONSTRUCTION; stroke.strokeWidth = 0.6f; stroke.pathEffect = DashPathEffect(floatArrayOf(3f, 2f), 0f) }
                SketchLineStyle.THIN -> { stroke.color = CONSTRUCTION; stroke.strokeWidth = 0.4f }
                SketchLineStyle.ARROW -> { stroke.color = ACCENT; stroke.strokeWidth = 0.9f }
                SketchLineStyle.BOLD -> { stroke.color = NEW; stroke.strokeWidth = 1.6f }
                SketchLineStyle.CONTOUR -> { stroke.color = CONTOUR; stroke.strokeWidth = 0.5f }
                SketchLineStyle.CONTOUR_INDEX -> { stroke.color = CONTOUR; stroke.strokeWidth = 1.1f }
            }
        }

        fun arrowHead(ax: Float, ay: Float, bx: Float, by: Float, color: Int) {
            val ang = atan2((by - ay).toDouble(), (bx - ax).toDouble())
            val len = 5f
            val spread = Math.toRadians(25.0)
            val path = Path().apply {
                moveTo(bx, by)
                lineTo((bx - len * cos(ang - spread)).toFloat(), (by - len * sin(ang - spread)).toFloat())
                lineTo((bx - len * cos(ang + spread)).toFloat(), (by - len * sin(ang + spread)).toFloat())
                close()
            }
            fill.color = color
            canvas.drawPath(path, fill)
        }

        canvas.save()
        canvas.clipRect(area)
        model.elements.filterIsInstance<SketchElement.Polygon>().forEach { g ->
            if (g.points.size < 3) return@forEach
            val path = Path()
            g.points.map(::px).forEachIndexed { i, p -> if (i == 0) path.moveTo(p[0], p[1]) else path.lineTo(p[0], p[1]) }
            path.close()
            fill.color = when (g.tone) {
                SketchTone.DEFAULT -> FILL
                SketchTone.CUT -> CUT
                SketchTone.FILL -> FILL_TONE
            }
            canvas.drawPath(path, fill)
            if (g.tone == SketchTone.DEFAULT) {
                setLine(SketchLineStyle.BOLD)
                canvas.drawPath(path, stroke)
            } else {
                setLine(SketchLineStyle.THIN)
                canvas.drawPath(path, stroke)
            }
            g.label?.let { l ->
                val pts = g.points.map(::px)
                labels += Triple(l, floatArrayOf(pts.map { it[0] }.average().toFloat(), pts.map { it[1] }.average().toFloat()), KNOWN)
            }
        }
        model.elements.forEach { el ->
            when (el) {
                is SketchElement.Line -> {
                    val a = px(el.a)
                    val c = px(el.b)
                    setLine(el.style)
                    canvas.drawLine(a[0], a[1], c[0], c[1], stroke)
                    if (el.style == SketchLineStyle.ARROW) arrowHead(a[0], a[1], c[0], c[1], ACCENT)
                    val len = kotlin.math.hypot(c[0] - a[0], c[1] - a[1])
                    if (el.label != null && len > 20f) {
                        val t = if (el.style == SketchLineStyle.ARROW) 0.4f else 0.5f
                        val nx = (c[1] - a[1]) / len
                        val ny = -(c[0] - a[0]) / len
                        labels += Triple(el.label, floatArrayOf(a[0] + (c[0] - a[0]) * t + nx * 6f, a[1] + (c[1] - a[1]) * t + ny * 6f), KNOWN)
                    }
                }
                is SketchElement.Polyline -> if (el.points.size >= 2) {
                    val path = Path()
                    el.points.map(::px).forEachIndexed { i, p -> if (i == 0) path.moveTo(p[0], p[1]) else path.lineTo(p[0], p[1]) }
                    if (el.closed) path.close()
                    setLine(el.style)
                    canvas.drawPath(path, stroke)
                    el.label?.let { l -> labels += Triple(l, px(el.points[el.points.size / 2]), CONTOUR) }
                }
                else -> Unit
            }
        }
        model.elements.forEach { el ->
            when (el) {
                is SketchElement.AngleArc -> {
                    val c = px(el.at)
                    val r = el.radiusDp * 0.6f
                    stroke.pathEffect = null; stroke.color = ACCENT; stroke.strokeWidth = 0.7f
                    canvas.drawArc(
                        RectF(c[0] - r, c[1] - r, c[0] + r, c[1] + r),
                        Math.toDegrees(el.from).toFloat() - 90f, Math.toDegrees(el.sweep).toFloat(), false, stroke,
                    )
                    val mid = el.from + el.sweep / 2
                    val lr = r + 9f
                    labels += Triple(el.label, floatArrayOf((c[0] + lr * sin(mid)).toFloat(), (c[1] - lr * cos(mid)).toFloat()), ACCENT)
                }
                is SketchElement.Ellipse -> {
                    val c = px(el.center)
                    val a = (el.semiMajor * scale).toFloat()
                    val bb = (el.semiMinor * scale).toFloat()
                    canvas.save()
                    canvas.rotate(Math.toDegrees(el.azimuth).toFloat(), c[0], c[1])
                    val oval = RectF(c[0] - bb, c[1] - a, c[0] + bb, c[1] + a)
                    fill.color = 0x2200695C
                    canvas.drawOval(oval, fill)
                    stroke.pathEffect = null; stroke.color = ACCENT; stroke.strokeWidth = 0.6f
                    canvas.drawOval(oval, stroke)
                    canvas.restore()
                }
                is SketchElement.NorthArrow -> {
                    val c = px(el.at)
                    setLine(SketchLineStyle.DASHED)
                    canvas.drawLine(c[0], c[1], c[0], c[1] - 30f, stroke)
                    arrowHead(c[0], c[1], c[0], c[1] - 30f, CONSTRUCTION)
                    labels += Triple("N", floatArrayOf(c[0], c[1] - 36f), CONSTRUCTION)
                }
                else -> Unit
            }
        }
        model.elements.filterIsInstance<SketchElement.Point>().forEach { pt ->
            val c = px(pt.at)
            stroke.pathEffect = null
            when (pt.kind) {
                SketchPointKind.KNOWN -> {
                    val s = 4f
                    val path = Path().apply {
                        moveTo(c[0], c[1] - s); lineTo(c[0] + s * 0.87f, c[1] + s * 0.5f); lineTo(c[0] - s * 0.87f, c[1] + s * 0.5f); close()
                    }
                    canvas.drawPath(path, halo)
                    stroke.color = KNOWN; stroke.strokeWidth = 0.9f
                    canvas.drawPath(path, stroke)
                }
                SketchPointKind.NEW -> { fill.color = NEW; canvas.drawCircle(c[0], c[1], 2.8f, fill) }
                SketchPointKind.AUX -> {
                    canvas.drawCircle(c[0], c[1], 1.8f, halo)
                    stroke.color = CONSTRUCTION; stroke.strokeWidth = 0.5f
                    canvas.drawCircle(c[0], c[1], 1.8f, stroke)
                }
            }
            if (pt.label.isNotBlank()) {
                val color = when (pt.kind) { SketchPointKind.NEW -> NEW; SketchPointKind.AUX -> CONSTRUCTION; else -> KNOWN }
                val w = text.measureText(pt.label)
                labels += Triple(pt.label, floatArrayOf(c[0] + 5f + w / 2, c[1] - 6f), color)
            }
        }
        labels.forEach { (label, at, color) ->
            text.color = color
            val w = text.measureText(label)
            canvas.drawRect(at[0] - w / 2 - 1f, at[1] - 6.5f, at[0] + w / 2 + 1f, at[1] + 2.5f, halo)
            canvas.drawText(label, at[0] - w / 2, at[1], text)
        }
        canvas.restore()
    }
}
