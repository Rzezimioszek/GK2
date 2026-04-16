package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaScreen(
    viewModel: AreaViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showPointDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Obliczanie Pola Powierzchni") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Clear, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearPolygon() }) {
                        Icon(Icons.Default.Clear, contentDescription = "Wyczyść")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showPointDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // CZĘŚĆ 1: Canvas (Wizualizacja)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                PolygonSketch(points = uiState.polygonPoints)
            }

            // CZĘŚĆ 2: Wyniki
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFF9800).copy(alpha = 0.1f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Powierzchnia [m²]", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "%.2f".format(uiState.areaM2),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9800)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Powierzchnia [ha]", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "%.4f".format(uiState.areaHa),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9800)
                        )
                    }
                }
            }

            // CZĘŚĆ 3: Lista punktów wieloboku
            Text(
                "Punkty wieloboku:",
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleSmall
            )
            
            LazyColumn(
                modifier = Modifier
                    .weight(0.8f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                itemsIndexed(uiState.polygonPoints) { index, point ->
                    ListItem(
                        headlineContent = { Text("${index + 1}. ${point.name}") },
                        supportingContent = { Text("X: ${point.x}, Y: ${point.y}") },
                        trailingContent = {
                            IconButton(onClick = { viewModel.removePointFromPolygon(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Usuń", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    if (showPointDialog) {
        PointSelectionDialog(
            points = uiState.availablePoints,
            onPointSelected = {
                viewModel.addPointToPolygon(it)
                showPointDialog = false
            },
            onDismiss = { showPointDialog = false }
        )
    }
}

@Composable
fun PolygonSketch(points: List<GeoPoint>) {
    if (points.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Dodaj min. 3 punkty, aby zobaczyć wielobok", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val minX = points.minOf { it.x }
    val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }
    val maxY = points.maxOf { it.y }

    val rangeX = (maxX - minX).takeIf { it != 0.0 } ?: 1.0
    val rangeY = (maxY - minY).takeIf { it != 0.0 } ?: 1.0

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val padding = 60f

        val scaleX = (width - 2 * padding) / rangeY
        val scaleY = (height - 2 * padding) / rangeX
        val scale = min(scaleX, scaleY).toFloat()

        val offsetX = (width - (rangeY * scale).toFloat()) / 2f
        val offsetY = (height - (rangeX * scale).toFloat()) / 2f

        val projectedPoints = points.map { point ->
            val px = offsetX + ((point.y - minY) * scale).toFloat()
            val py = (height - offsetY) - ((point.x - minX) * scale).toFloat()
            Offset(px, py)
        }

        // Rysowanie obszaru wypełnionego (jeśli >= 3 punkty)
        if (projectedPoints.size >= 3) {
            val path = Path().apply {
                moveTo(projectedPoints[0].x, projectedPoints[0].y)
                for (i in 1 until projectedPoints.size) {
                    lineTo(projectedPoints[i].x, projectedPoints[i].y)
                }
                close()
            }
            drawPath(
                path = path,
                color = Color(0xFFFF9800).copy(alpha = 0.2f)
            )
            drawPath(
                path = path,
                color = Color(0xFFFF9800),
                style = Stroke(width = 4f)
            )
        } else if (projectedPoints.size == 2) {
            drawLine(
                color = Color(0xFFFF9800),
                start = projectedPoints[0],
                end = projectedPoints[1],
                strokeWidth = 4f
            )
        }

        // Rysowanie punktów i nazw
        projectedPoints.forEachIndexed { index, offset ->
            drawCircle(
                color = Color(0xFFFF9800),
                radius = 8f,
                center = offset
            )
            
            drawContext.canvas.nativeCanvas.drawText(
                points[index].name,
                offset.x + 15f,
                offset.y - 15f,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.BLACK
                    textSize = 34f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
            )
        }
    }
}

@Composable
fun PointSelectionDialog(
    points: List<GeoPoint>,
    onPointSelected: (GeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wybierz punkt") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                itemsIndexed(points) { _, point ->
                    TextButton(
                        onClick = { onPointSelected(point) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${point.name} (X: ${point.x}, Y: ${point.y})", modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}
