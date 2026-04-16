package com.wordpress.swiateklukasz.gk2.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import kotlin.math.min

/**
 * Uniwersalny komponent Canvas do wizualizacji geodezyjnej.
 * Obsługuje punkty, linie oraz okręgi (np. dla wcięć).
 */
@Composable
fun GeodesyCanvas(
    points: List<GeoPoint>,
    resultPoints: List<GeoPoint> = emptyList(),
    lines: List<Pair<GeoPoint, GeoPoint>> = emptyList(),
    circles: List<Pair<GeoPoint, Double>> = emptyList(),
    highlightedPoints: List<GeoPoint> = emptyList(),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (points.isEmpty() && resultPoints.isEmpty()) return@Canvas

        val padding = 40f
        val canvasWidth = size.width
        val canvasHeight = size.height

        // 1. Wyznaczanie Bounding Box (zakresu współrzędnych)
        val allRelevantPoints = points + resultPoints + lines.flatMap { listOf(it.first, it.second) } + circles.map { it.first }
        
        val minX = allRelevantPoints.minOf { it.x }
        val maxX = allRelevantPoints.maxOf { it.x }
        val minY = allRelevantPoints.minOf { it.y }
        val maxY = allRelevantPoints.maxOf { it.y }

        val rangeX = (maxX - minX).coerceAtLeast(1.0)
        val rangeY = (maxY - minY).coerceAtLeast(1.0)

        // 2. Obliczanie skali z zachowaniem proporcji
        val scaleX = (canvasWidth - 2 * padding) / rangeY
        val scaleY = (canvasHeight - 2 * padding) / rangeX
        val scale = min(scaleX, scaleY).toFloat()

        // 3. Centrowanie
        val offsetX = (canvasWidth - (rangeY * scale).toFloat()) / 2f
        val offsetY = (canvasHeight - (rangeX * scale).toFloat()) / 2f

        // Funkcja pomocnicza do transformacji współrzędnych
        fun GeoPoint.toOffset(): Offset {
            val sX = offsetX + ((y - minY) * scale).toFloat()
            val sY = (canvasHeight - offsetY) - ((x - minX) * scale).toFloat()
            return Offset(sX, sY)
        }

        // 4. Rysowanie linii
        lines.forEach { (p1, p2) ->
            drawLine(
                color = Color.Gray.copy(alpha = 0.5f),
                start = p1.toOffset(),
                end = p2.toOffset(),
                strokeWidth = 2f
            )
        }

        // 5. Rysowanie okręgów (np. promienie wcięć)
        circles.forEach { (center, radius) ->
            drawCircle(
                color = GeodeticOrange.copy(alpha = 0.3f),
                center = center.toOffset(),
                radius = (radius * scale).toFloat(),
                style = Stroke(width = 2f)
            )
        }

        // 6. Rysowanie punktów standardowych
        points.forEach { point ->
            drawCircle(
                color = GeodeticOrange,
                radius = 6f,
                center = point.toOffset()
            )
        }

        // 6a. Rysowanie punktów wynikowych (domyślnie błękitne, jeśli nie są wyróżnione)
        resultPoints.forEach { point ->
            if (point !in highlightedPoints) {
                drawCircle(
                    color = Color.Cyan,
                    radius = 6f,
                    center = point.toOffset()
                )
            }
        }

        // 7. Rysowanie punktów wyróżnionych (Highlighted)
        highlightedPoints.forEach { point ->
            drawCircle(
                color = Color.Red,
                radius = 8f,
                center = point.toOffset()
            )
            // Dodatkowy obrys dla widoczności
            drawCircle(
                color = Color.White,
                radius = 9f,
                center = point.toOffset(),
                style = Stroke(width = 2f)
            )
        }
    }
}
