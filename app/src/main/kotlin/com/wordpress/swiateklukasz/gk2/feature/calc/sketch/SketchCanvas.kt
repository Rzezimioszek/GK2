package com.wordpress.swiateklukasz.gk2.feature.calc.sketch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Kolory szkicu z motywu — w jasnym i ciemnym trybie. */
private data class SketchColors(
    val known: Color,
    val new: Color,
    val aux: Color,
    val line: Color,
    val construction: Color,
    val accent: Color,
    val text: Color,
    val halo: Color,
    val fill: Color,
    val cut: Color,
    val fillTone: Color,
    val contour: Color,
)

@Composable
private fun sketchColors(): SketchColors {
    val cs = MaterialTheme.colorScheme
    return SketchColors(
        known = cs.onSurface,
        new = cs.primary,
        aux = cs.outline,
        line = cs.onSurface,
        construction = cs.outline,
        accent = cs.tertiary,
        text = cs.onSurface,
        halo = cs.surface.copy(alpha = 0.85f),
        fill = cs.primary.copy(alpha = 0.12f),
        // Wykop — czerwonawy, nasyp — niebieski, warstwice — brąz (jak na mapach).
        cut = Color(0xFFE53935).copy(alpha = 0.28f),
        fillTone = Color(0xFF1E88E5).copy(alpha = 0.28f),
        contour = Color(0xFFA1662F),
    )
}

/** Granice wszystkich elementów szkicu (X, Y). */
internal fun SketchModel.bounds(): DoubleArray? {
    val xs = mutableListOf<Double>()
    val ys = mutableListOf<Double>()
    fun add(c: Coordinates) { xs += c.x; ys += c.y }
    elements.forEach { el ->
        when (el) {
            is SketchElement.Point -> add(el.at)
            is SketchElement.Line -> { add(el.a); add(el.b) }
            is SketchElement.Polyline -> el.points.forEach(::add)
            is SketchElement.Polygon -> el.points.forEach(::add)
            is SketchElement.AngleArc -> add(el.at)
            is SketchElement.Ellipse -> {
                add(Coordinates(el.center.x + el.semiMajor, el.center.y + el.semiMajor))
                add(Coordinates(el.center.x - el.semiMajor, el.center.y - el.semiMajor))
            }
            is SketchElement.NorthArrow -> add(el.at)
        }
    }
    if (xs.isEmpty()) return null
    return doubleArrayOf(xs.min(), xs.max(), ys.min(), ys.max())
}

/** Rysuje szkic dopasowany do obszaru: północ w górę, jednakowa skala; [zoom] i [pan] z gestów. */
@Composable
fun SketchCanvas(model: SketchModel, modifier: Modifier = Modifier, zoom: Float = 1f, pan: Offset = Offset.Zero) {
    val colors = sketchColors()
    val measurer = rememberTextMeasurer()
    val bounds = remember(model) { model.bounds() }
    Canvas(modifier.semantics { contentDescription = "Szkic obliczenia" }) {
        if (bounds == null) return@Canvas
        val (minX, maxX, minY, maxY) = bounds.let { listOf(it[0], it[1], it[2], it[3]) }
        val margin = 40.dp.toPx()
        val extent = max(max(maxX - minX, maxY - minY), 1e-6)
        val base = (min(size.width, size.height) - 2 * margin).coerceAtLeast(1f) / extent
        // Gdy szkic wydłużony, wykorzystaj dłuższy bok obszaru.
        val fit = min(
            (size.width - 2 * margin) / max(maxY - minY, 1e-6),
            (size.height - 2 * margin) / max(maxX - minX, 1e-6),
        ).coerceAtLeast(base)
        val scale = fit * zoom
        // Środek szkicu: X (północ) w pionie ekranu, Y (wschód) w poziomie.
        val midX = (minX + maxX) / 2
        val midY = (minY + maxY) / 2
        fun p(c: Coordinates) = Offset(
            (size.width / 2 + (c.y - midY) * scale).toFloat() + pan.x,
            (size.height / 2 - (c.x - midX) * scale).toFloat() + pan.y,
        )
        val ctx = DrawCtx(this, measurer, colors, ::p, scale.toFloat())
        // Kolejność: wypełnienia, linie, łuki, elipsy, punkty, etykiety (etykiety na wierzchu).
        val labels = mutableListOf<() -> Unit>()
        model.elements.filterIsInstance<SketchElement.Polygon>().forEach { ctx.polygon(it, labels) }
        model.elements.forEach { el ->
            when (el) {
                is SketchElement.Line -> ctx.line(el, labels)
                is SketchElement.Polyline -> ctx.polyline(el, labels)
                else -> Unit
            }
        }
        model.elements.forEach { el ->
            when (el) {
                is SketchElement.AngleArc -> ctx.arc(el, labels)
                is SketchElement.Ellipse -> ctx.ellipse(el)
                is SketchElement.NorthArrow -> ctx.north(el)
                else -> Unit
            }
        }
        model.elements.filterIsInstance<SketchElement.Point>().forEach { ctx.point(it, labels) }
        labels.forEach { it() }
    }
}

private class DrawCtx(
    val scope: DrawScope,
    val measurer: TextMeasurer,
    val colors: SketchColors,
    val p: (Coordinates) -> Offset,
    val scale: Float,
) {
    val density = scope.density
    fun dp(v: Float) = v * density
    val labelStyle = TextStyle(fontSize = 11.sp, color = colors.text)
    val smallStyle = TextStyle(fontSize = 10.sp, color = colors.construction)

    fun label(text: String, at: Offset, style: TextStyle = labelStyle, center: Boolean = true) {
        if (text.isBlank()) return
        val layout = measurer.measure(text, style)
        val w = layout.size.width.toFloat()
        val h = layout.size.height.toFloat()
        val topLeft = if (center) Offset(at.x - w / 2, at.y - h / 2) else at
        scope.drawRect(colors.halo, topLeft - Offset(dp(2f), 0f), Size(w + dp(4f), h))
        scope.drawText(layout, topLeft = topLeft)
    }

    fun stroke(style: SketchLineStyle): Pair<Color, Stroke> = when (style) {
        SketchLineStyle.SOLID -> colors.line to Stroke(dp(1.5f))
        SketchLineStyle.DASHED -> colors.construction to Stroke(dp(1.2f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dp(6f), dp(4f))))
        SketchLineStyle.THIN -> colors.construction to Stroke(dp(0.8f))
        SketchLineStyle.ARROW -> colors.accent to Stroke(dp(1.8f))
        SketchLineStyle.BOLD -> colors.new to Stroke(dp(3f), cap = StrokeCap.Round)
        SketchLineStyle.CONTOUR -> colors.contour to Stroke(dp(1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        SketchLineStyle.CONTOUR_INDEX -> colors.contour to Stroke(dp(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    }

    fun line(l: SketchElement.Line, labels: MutableList<() -> Unit>) {
        val a = p(l.a)
        val b = p(l.b)
        val (color, st) = stroke(l.style)
        scope.drawLine(color, a, b, st.width, st.cap, st.pathEffect)
        if (l.style == SketchLineStyle.ARROW) arrowHead(a, b, color)
        l.label?.let { text ->
            val len = (b - a).getDistance()
            if (len < dp(24f)) return@let
            // Etykieta przy środku (strzałki: bliżej początku, żeby etykiety przecinających się
            // przekątnych się nie nakładały), odsunięta w lewo od kierunku.
            val dir = (b - a) / len
            val normal = Offset(dir.y, -dir.x)
            val t = if (l.style == SketchLineStyle.ARROW) 0.4f else 0.5f
            val mid = a + (b - a) * t + normal * dp(10f)
            labels += { label(text, mid) }
        }
    }

    fun arrowHead(a: Offset, b: Offset, color: Color) {
        val ang = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
        val len = dp(10f)
        val spread = Math.toRadians(25.0)
        val path = Path().apply {
            moveTo(b.x, b.y)
            lineTo((b.x - len * cos(ang - spread)).toFloat(), (b.y - len * sin(ang - spread)).toFloat())
            lineTo((b.x - len * cos(ang + spread)).toFloat(), (b.y - len * sin(ang + spread)).toFloat())
            close()
        }
        scope.drawPath(path, color)
    }

    fun polyline(l: SketchElement.Polyline, labels: MutableList<() -> Unit>) {
        if (l.points.size < 2) return
        val path = Path().apply {
            val first = p(l.points.first())
            moveTo(first.x, first.y)
            l.points.drop(1).forEach { val o = p(it); lineTo(o.x, o.y) }
            if (l.closed) close()
        }
        val (color, st) = stroke(l.style)
        scope.drawPath(path, color, style = st)
        l.label?.let { text ->
            val at = p(l.points[l.points.size / 2])
            labels += { label(text, at, smallStyle.copy(color = colors.contour)) }
        }
    }

    fun polygon(g: SketchElement.Polygon, labels: MutableList<() -> Unit>) {
        if (g.points.size < 3) return
        val pts = g.points.map(p)
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        when (g.tone) {
            SketchTone.DEFAULT -> {
                scope.drawPath(path, colors.fill)
                scope.drawPath(path, colors.new, style = Stroke(dp(2f)))
            }
            SketchTone.CUT -> {
                scope.drawPath(path, colors.cut)
                scope.drawPath(path, colors.construction.copy(alpha = 0.5f), style = Stroke(dp(0.6f)))
            }
            SketchTone.FILL -> {
                scope.drawPath(path, colors.fillTone)
                scope.drawPath(path, colors.construction.copy(alpha = 0.5f), style = Stroke(dp(0.6f)))
            }
        }
        g.label?.let { text ->
            val c = Offset(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat())
            labels += { label(text, c, labelStyle.copy(fontSize = 13.sp)) }
        }
    }

    fun arc(a: SketchElement.AngleArc, labels: MutableList<() -> Unit>) {
        val c = p(a.at)
        val r = dp(a.radiusDp)
        val startDeg = Math.toDegrees(a.from).toFloat() - 90f
        val sweepDeg = Math.toDegrees(a.sweep).toFloat()
        scope.drawArc(
            colors.accent, startDeg, sweepDeg, useCenter = false,
            topLeft = c - Offset(r, r), size = Size(2 * r, 2 * r), style = Stroke(dp(1.4f)),
        )
        // Grot na końcu łuku — kąt mierzony w prawo.
        val endAz = a.from + a.sweep
        val end = c + Offset((r * sin(endAz)).toFloat(), (-r * cos(endAz)).toFloat())
        val tangent = Offset(cos(endAz).toFloat(), sin(endAz).toFloat())
        arrowHead(end - tangent * dp(6f), end, colors.accent)
        val midAz = a.from + a.sweep / 2
        val lr = r + dp(14f)
        val at = c + Offset((lr * sin(midAz)).toFloat(), (-lr * cos(midAz)).toFloat())
        labels += { label(a.label, at, labelStyle.copy(color = colors.accent)) }
    }

    fun ellipse(e: SketchElement.Ellipse) {
        val c = p(e.center)
        val a = (e.semiMajor * scale).toFloat()
        val b = (e.semiMinor * scale).toFloat()
        if (a < 0.5f) return
        scope.rotate(Math.toDegrees(e.azimuth).toFloat(), pivot = c) {
            // Półoś wielka wzdłuż azymutu: przed obrotem pionowo (na północ).
            drawOval(colors.accent.copy(alpha = 0.15f), topLeft = c - Offset(b, a), size = Size(2 * b, 2 * a))
            drawOval(colors.accent, topLeft = c - Offset(b, a), size = Size(2 * b, 2 * a), style = Stroke(dp(1.2f)))
            drawLine(colors.accent, c - Offset(0f, a), c + Offset(0f, a), dp(0.6f))
        }
    }

    fun north(n: SketchElement.NorthArrow) {
        val c = p(n.at)
        val len = dp(52f)
        val top = c - Offset(0f, len)
        scope.drawLine(colors.construction, c, top, dp(1f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dp(4f), dp(3f))))
        arrowHead(c, top, colors.construction)
        label("N", top - Offset(0f, dp(10f)), smallStyle)
    }

    fun point(pt: SketchElement.Point, labels: MutableList<() -> Unit>) {
        val c = p(pt.at)
        when (pt.kind) {
            SketchPointKind.KNOWN -> {
                val s = dp(7f)
                val path = Path().apply {
                    moveTo(c.x, c.y - s)
                    lineTo(c.x + s * 0.87f, c.y + s * 0.5f)
                    lineTo(c.x - s * 0.87f, c.y + s * 0.5f)
                    close()
                }
                scope.drawPath(path, colors.halo)
                scope.drawPath(path, colors.known, style = Stroke(dp(1.6f)))
            }
            SketchPointKind.NEW -> {
                scope.drawCircle(colors.new, dp(5f), c)
                scope.drawCircle(colors.halo, dp(5f), c, style = Stroke(dp(1f)))
            }
            SketchPointKind.AUX -> {
                scope.drawCircle(colors.halo, dp(3f), c)
                scope.drawCircle(colors.aux, dp(3f), c, style = Stroke(dp(1f)))
            }
        }
        if (pt.label.isNotBlank()) {
            val style = if (pt.kind == SketchPointKind.AUX) smallStyle else labelStyle.copy(
                color = if (pt.kind == SketchPointKind.NEW) colors.new else colors.known,
            )
            labels += { label(pt.label, c + Offset(dp(8f), -dp(18f)), style, center = false) }
        }
    }
}

/** Legenda symboli i uwagi pod szkicem. */
@Composable
private fun SketchNotes(model: SketchModel) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            "△ dany   ● wyznaczony   ○ pomocniczy",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        model.notes.forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Karta szkicu pod wynikiem: podgląd i przejście do pełnego ekranu. */
@Composable
fun SketchCard(model: SketchModel, title: String, modifier: Modifier = Modifier) {
    if (model.isEmpty) return
    var full by rememberSaveable { mutableStateOf(false) }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Szkic", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { full = true }) { Text("Pełny ekran") }
            }
            SketchCanvas(model, Modifier.fillMaxWidth().height(280.dp))
            SketchNotes(model)
        }
    }
    if (full) SketchFullScreen(model, title) { full = false }
}

/** Szkic na cały ekran z przybliżaniem i przesuwaniem dwoma palcami. */
@Composable
fun SketchFullScreen(model: SketchModel, title: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            var zoom by remember { mutableFloatStateOf(1f) }
            var pan by remember { mutableStateOf(Offset.Zero) }
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Zamknij") }
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Dopasuj") }
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .pointerInput(Unit) {
                            detectTransformGestures { centroid, panChange, zoomChange, _ ->
                                val newZoom = (zoom * zoomChange).coerceIn(0.5f, 40f)
                                // Przybliżanie względem punktu między palcami.
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val k = newZoom / zoom
                                pan = (pan - (centroid - center)) * k + (centroid - center) + panChange
                                zoom = newZoom
                            }
                        },
                ) {
                    SketchCanvas(model, Modifier.fillMaxSize(), zoom, pan)
                }
                Box(Modifier.padding(16.dp)) { SketchNotes(model) }
            }
        }
    }
}

