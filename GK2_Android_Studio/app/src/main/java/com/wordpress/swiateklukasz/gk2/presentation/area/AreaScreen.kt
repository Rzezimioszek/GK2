package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.compose.foundation.BorderStroke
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
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodesyCanvas
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalSurfaceLow
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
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
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Pole Powierzchni", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Clear, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearPolygon() }) {
                        Icon(Icons.Default.Clear, contentDescription = "Wyczyść", tint = GeodeticOrange)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPointDialog = true },
                containerColor = GeodeticOrange,
                contentColor = CharcoalBase
            ) {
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
                    .clip(RoundedCornerShape(24.dp))
                    .background(CharcoalSurfaceLow)
                    .padding(16.dp)
            ) {
                if (uiState.polygonPoints.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Dodaj min. 3 punkty, aby zobaczyć wielobok",
                            color = Color.White.copy(alpha = 0.4f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    GeodesyCanvas(
                        points = uiState.visualization.basePoints,
                        lines = uiState.visualization.lines
                    )
                }
            }

            // CZĘŚĆ 2: Wyniki
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CharcoalSurfaceLow
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "POWIERZCHNIA [M²]", 
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "%.2f".format(uiState.areaM2),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = GeodeticOrange
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "HEKTARY [HA]", 
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "%.4f".format(uiState.areaHa),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = GeodeticOrange
                        )
                    }
                }
            }

            // CZĘŚĆ 3: Lista punktów wieloboku
            Text(
                "PUNKTY WIELOBOKU",
                modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.5f)
            )
            
            LazyColumn(
                modifier = Modifier
                    .weight(0.8f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                itemsIndexed(uiState.polygonPoints) { index, point ->
                    ListItem(
                        headlineContent = { Text(point.name, color = Color.White, fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("X: ${point.x}, Y: ${point.y}", color = Color.White.copy(alpha = 0.6f)) },
                        trailingContent = {
                            IconButton(onClick = { viewModel.removePointFromPolygon(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Usuń", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    // Brak standardowych dividerów - używamy tonacji
                    Spacer(modifier = Modifier.height(1.dp).fillMaxWidth().background(Color.White.copy(alpha = 0.05f)))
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
fun PointSelectionDialog(
    points: List<GeoPoint>,
    onPointSelected: (GeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurfaceLow,
        title = { Text("Wybierz punkt", color = GeodeticOrange) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                itemsIndexed(points) { _, point ->
                    TextButton(
                        onClick = { onPointSelected(point) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${point.name} (X: ${point.x}, Y: ${point.y})", 
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { 
                Text("ANULUJ", color = Color.White.copy(alpha = 0.6f)) 
            }
        }
    )
}
