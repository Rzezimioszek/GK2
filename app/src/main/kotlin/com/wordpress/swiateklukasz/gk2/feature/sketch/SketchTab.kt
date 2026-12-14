package com.wordpress.swiateklukasz.gk2.feature.sketch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.floor
import kotlin.math.log10

/**
 * Przekształcenie współrzędnych geodezyjnych na ekran: północ (X) w górę, wschód (Y) w prawo,
 * jednakowa skala na obu osiach, dopasowane do [size] z marginesem.
 */
class SketchProjection(points: List<Point>, width: Float, height: Float, margin: Float) {
    private val minX = points.minOf { it.x }
    private val maxX = points.maxOf { it.x }
    private val minY = points.minOf { it.y }
    private val maxY = points.maxOf { it.y }
    private val extent = max(max(maxX - minX, maxY - minY), 1.0)
    val scale = (minOf(width, height) - 2 * margin) / extent // px na metr
    private val offsetX = width / 2 - ((minY + maxY) / 2) * scale
    private val offsetY = height / 2 + ((minX + maxX) / 2) * scale

    fun toScreen(p: Point) = Offset((p.y * scale + offsetX).toFloat(), (-p.x * scale + offsetY).toFloat())
}

/** „Ładna” długość podziałki (1, 2, 5 × 10ⁿ m) nie dłuższa niż [maxMeters]. */
internal fun niceScaleLength(maxMeters: Double): Double {
    if (maxMeters <= 0) return 1.0
    val magnitude = 10.0.pow(floor(log10(maxMeters)))
    return listOf(5.0, 2.0, 1.0).map { it * magnitude }.first { it <= maxMeters }
}

@Composable
fun SketchTab(points: List<Point>) {
    if (points.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("Szkic pokaże punkty projektu, gdy jakieś dodasz.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer()
    val pointColor = MaterialTheme.colorScheme.primary
    val controlColor = MaterialTheme.colorScheme.tertiary
    val labelColor = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(fontSize = 12.sp, color = labelColor)

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Szkic ${points.size} punktów, północ u góry" }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        val newZoom = (zoom * zoomChange).coerceIn(0.2f, 200f)
                        // Powiększenie względem środka gestu.
                        pan = centroid - (centroid - pan) * (newZoom / zoom) + panChange
                        zoom = newZoom
                    }
                },
        ) {
            val projection = SketchProjection(points, size.width, size.height, 48.dp.toPx())
            fun screen(p: Point) = projection.toScreen(p) * zoom + pan
            val visible = Rect(Offset.Zero, size).inflate(40f)
            points.forEach { p ->
                val s = screen(p)
                if (!visible.contains(s)) return@forEach
                if (p.isControl) {
                    // Osnowa: trójkąt.
                    val r = 7.dp.toPx()
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(s.x, s.y - r); lineTo(s.x + r, s.y + r * 0.7f); lineTo(s.x - r, s.y + r * 0.7f); close()
                    }
                    drawPath(path, controlColor, style = Stroke(2.dp.toPx()))
                } else {
                    drawCircle(pointColor, radius = 4.dp.toPx(), center = s)
                }
                if (points.size <= 400 || zoom > 2f) {
                    drawText(measurer, p.name, topLeft = s + Offset(6.dp.toPx(), -16.dp.toPx()), style = labelStyle)
                }
            }
            // Podziałka liniowa w lewym dolnym rogu.
            val pxPerMeter = projection.scale * zoom
            val meters = niceScaleLength(size.width * 0.3 / pxPerMeter)
            val barPx = (meters * pxPerMeter).toFloat()
            val y0 = size.height - 24.dp.toPx()
            val x0 = 16.dp.toPx()
            drawLine(labelColor, Offset(x0, y0), Offset(x0 + barPx, y0), strokeWidth = 2.dp.toPx())
            drawLine(gridColor, Offset(x0, y0 - 6.dp.toPx()), Offset(x0, y0 + 6.dp.toPx()), strokeWidth = 2.dp.toPx())
            drawLine(gridColor, Offset(x0 + barPx, y0 - 6.dp.toPx()), Offset(x0 + barPx, y0 + 6.dp.toPx()), strokeWidth = 2.dp.toPx())
            val label = if (meters >= 1) "${formatFixed(meters, 0)} m" else "${formatFixed(meters * 100, 0)} cm"
            drawText(measurer, label, topLeft = Offset(x0, y0 - 22.dp.toPx()), style = labelStyle)
        }
        Column(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("N ↑", style = MaterialTheme.typography.titleMedium)
            SmallFloatingActionButton(onClick = { zoom = 1f; pan = Offset.Zero }, modifier = Modifier.padding(top = 8.dp)) {
                Text("⤢", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
