package com.wordpress.swiateklukasz.gk2.presentation.linear_intersection

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.max
import kotlin.math.min

/**
 * Komponent rysujący wizualizację geometryczną wcięcia liniowego.
 * Rysuje punkty bazowe A i B, okręgi o zadanych promieniach oraz punkty przecięcia.
 */
@Composable
fun LinearIntersectionSketch(
    pointA: GeoPoint,
    pointB: GeoPoint,
    distanceA: Double,
    distanceB: Double,
    solutions: List<GeoPoint>,
    modifier: Modifier = Modifier
) {
    // 1. Wyznaczanie Bounding Box uwzględniającego punkty i zasięg okręgów
    val allX = listOf(pointA.x, pointB.x) + solutions.map { it.x }
    val allY = listOf(pointA.y, pointB.y) + solutions.map { it.y }
    val maxDist = max(distanceA, distanceB)

    val minX = (allX.minOrNull() ?: 0.0) - maxDist
    val maxX = (allX.maxOrNull() ?: 0.0) + maxDist
    val minY = (allY.minOrNull() ?: 0.0) - maxDist
    val maxY = (allY.maxOrNull() ?: 0.0) + maxDist

    // 2. Zakresy
    val rangeX = (maxX - minX).takeIf { it != 0.0 } ?: 1.0
    val rangeY = (maxY - minY).takeIf { it != 0.0 } ?: 1.0

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val padding = 40f

        // 3. Obliczanie skali (zachowanie proporcji)
        val scaleX = (width - 2 * padding) / rangeY
        val scaleY = (height - 2 * padding) / rangeX
        val scale = min(scaleX, scaleY).toFloat()

        // Centrowanie
        val offsetX = (width - (rangeY * scale).toFloat()) / 2f
        val offsetY = (height - (rangeX * scale).toFloat()) / 2f

        // Funkcja pomocnicza do transformacji współrzędnych geodezyjnych na ekranowe
        fun toScreen(pointX: Double, pointY: Double): Offset {
            val sx = offsetX + ((pointY - minY) * scale).toFloat()
            val sy = (height - offsetY) - ((pointX - minX) * scale).toFloat()
            return Offset(sx, sy)
        }

        // 1. Rysowanie okręgów (zasięgi odległości)
        drawCircle(
            color = Color.Blue.copy(alpha = 0.3f),
            radius = (distanceA * scale).toFloat(),
            center = toScreen(pointA.x, pointA.y),
            style = Stroke(width = 2f)
        )

        drawCircle(
            color = Color.Green.copy(alpha = 0.3f),
            radius = (distanceB * scale).toFloat(),
            center = toScreen(pointB.x, pointB.y),
            style = Stroke(width = 2f)
        )

        // 2. Rysowanie punktów bazowych
        val posA = toScreen(pointA.x, pointA.y)
        val posB = toScreen(pointB.x, pointB.y)
        
        drawCircle(Color.Black, 8f, posA)
        drawCircle(Color.Black, 8f, posB)

        // 3. Rysowanie punktów rozwiązania
        solutions.forEachIndexed { index, point ->
            val pos = toScreen(point.x, point.y)
            drawCircle(
                color = Color(0xFFFF9800),
                radius = 10f,
                center = pos
            )
            
            // Podpisy P1, P2
            drawContext.canvas.nativeCanvas.drawText(
                "P${index + 1}",
                pos.x + 15f,
                pos.y - 15f,
                Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 35f
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                }
            )
        }

        // Podpisy A i B
        val paintBase = Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 30f
        }
        drawContext.canvas.nativeCanvas.drawText("A", posA.x - 20f, posA.y - 20f, paintBase)
        drawContext.canvas.nativeCanvas.drawText("B", posB.x - 20f, posB.y - 20f, paintBase)
    }
}
