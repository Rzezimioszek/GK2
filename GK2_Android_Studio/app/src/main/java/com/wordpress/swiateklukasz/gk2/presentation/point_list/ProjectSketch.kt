package com.wordpress.swiateklukasz.gk2.presentation.point_list

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.min

/**
 * Komponent rysujący szkic punktów projektu na Canvasie.
 * Uwzględnia geodezyjny układ współrzędnych: X=Północ (pion), Y=Wschód (poziom).
 */
@Composable
fun ProjectSketch(
    points: List<GeoPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "Brak punktów",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    // 1. Wyznaczanie Bounding Box (zakresu współrzędnych)
    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }

    // 2. Obliczanie zakresów
    val rangeX = (maxX - minX).takeIf { it != 0.0 } ?: 1.0
    val rangeY = (maxY - minY).takeIf { it != 0.0 } ?: 1.0

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val padding = 40f

        // 3. Obliczanie skali z zachowaniem proporcji
        val scaleX = (width - 2 * padding) / rangeY
        val scaleY = (height - 2 * padding) / rangeX
        val scale = min(scaleX, scaleY).toFloat()

        // 4. Centrowanie szkicu na Canvasie
        val offsetX = (width - (rangeY * scale).toFloat()) / 2f
        val offsetY = (height - (rangeX * scale).toFloat()) / 2f

        points.forEach { point ->
            // 5. Transformacja współrzędnych
            // Geodezyjne Y (Wschód) -> Canvas X (Poziom)
            val screenX = offsetX + ((point.y - minY) * scale).toFloat()

            // Geodezyjne X (Północ) -> Canvas Y (Pion, odwrócony)
            // height - offsetY daje dół obszaru rysowania, odejmujemy wartość by iść w górę
            val screenY = (height - offsetY) - ((point.x - minX) * scale).toFloat()

            // 6. Rysowanie punktu
            drawCircle(
                color = Color(0xFFFF9800),
                radius = 6f,
                center = Offset(screenX, screenY)
            )

            // 7. Rysowanie nazwy punktu
            drawContext.canvas.nativeCanvas.drawText(
                point.name,
                screenX + 10f,
                screenY - 10f,
                Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 30f
                    isAntiAlias = true
                }
            )
        }
    }
}
