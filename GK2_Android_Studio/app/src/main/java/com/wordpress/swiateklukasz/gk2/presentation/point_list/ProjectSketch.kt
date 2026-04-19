package com.wordpress.swiateklukasz.gk2.presentation.point_list

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import kotlin.math.min

/**
 * Komponent rysujący szkic punktów projektu na Canvasie.
 * Uwzględnia geodezyjny układ współrzędnych: X=Północ (pion), Y=Wschód (poziom).
 */
@Composable
fun ProjectSketch(
    points: List<GeoPoint>,
    selectedPointIds: Set<String>,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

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

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.5f, 10f)
                        offset += pan
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        ) {
            val width = size.width
            val height = size.height
            val padding = 40f

            // 3. Obliczanie skali z zachowaniem proporcji (bazowa skala dopasowująca do ekranu)
            val baseScaleX = (width - 2 * padding) / rangeY
            val baseScaleY = (height - 2 * padding) / rangeX
            val baseScale = min(baseScaleX, baseScaleY).toFloat()

            // 4. Centrowanie szkicu na Canvasie
            val sketchWidth = (rangeY * baseScale).toFloat()
            val sketchHeight = (rangeX * baseScale).toFloat()
            val initialOffsetX = (width - sketchWidth) / 2f
            val initialOffsetY = (height - sketchHeight) / 2f

            points.forEach { point ->
                // 5. Transformacja współrzędnych
                // Geodezyjne Y (Wschód) -> Canvas X (Poziom)
                val screenX = initialOffsetX + ((point.y - minY) * baseScale).toFloat()

                // Geodezyjne X (Północ) -> Canvas Y (Pion, odwrócony)
                val screenY = (height - initialOffsetY) - ((point.x - minX) * baseScale).toFloat()

                val isSelected = point.id in selectedPointIds
                val pointColor = if (isSelected) Color.Red else Color(0xFFFF9800)

                // 6. Rysowanie punktu
                drawCircle(
                    color = pointColor,
                    radius = if (isSelected) 8f else 6f,
                    center = Offset(screenX, screenY)
                )

                // 7. Rysowanie nazwy punktu
                drawContext.canvas.nativeCanvas.drawText(
                    point.name,
                    screenX + 10f,
                    screenY - 10f,
                    Paint().apply {
                        color = if (isSelected) android.graphics.Color.RED else android.graphics.Color.BLACK
                        textSize = 30f
                        isAntiAlias = true
                    }
                )
            }
        }

        // Kontrolki UI
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(SpaceS),
            horizontalArrangement = Arrangement.spacedBy(SpaceS)
        ) {
            IconButton(
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                )
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset widoku")
            }
        }
    }
}
