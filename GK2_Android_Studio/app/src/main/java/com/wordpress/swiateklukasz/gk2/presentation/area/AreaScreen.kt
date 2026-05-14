package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@Composable
fun AreaScreen(
    projectId: Long,
    pointDao: PointDao,
    viewModel: AreaViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    
    AreaContent(
        uiState = uiState,
        projectId = projectId,
        pointDao = pointDao,
        onBack = onBack,
        onRemovePoint = { viewModel.removePointFromPolygon(it) },
        onSaveAndClear = {
            viewModel.saveToHistory()
            viewModel.clearPolygon()
        },
        onPointSelected = { viewModel.addPointToPolygon(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaContent(
    uiState: AreaUiState,
    projectId: Long,
    pointDao: PointDao,
    onBack: () -> Unit,
    onRemovePoint: (Int) -> Unit,
    onSaveAndClear: () -> Unit,
    onPointSelected: (GeoPoint) -> Unit
) {
    var showPointDialog by remember { mutableStateOf(false) }

    CalculationScreenLayout(
        title = "Pole Powierzchni",
        onBackClick = onBack,
        onAddPointClick = { showPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Punkty wieloboku") {
                uiState.polygonPoints.forEachIndexed { index, point ->
                    GeodeticCard(
                        elevation = GeodeticElevation.Low
                    ) {
                        ListItem(
                            headlineContent = { Text(point.name, fontWeight = FontWeight.Bold) },
                            supportingContent = { 
                                Text(
                                    "X: ${PrecisionFormatter.format(point.x, uiState.precision)}, Y: ${PrecisionFormatter.format(point.y, uiState.precision)}", 
                                    style = MaterialTheme.typography.bodySmall
                                ) 
                            },
                            trailingContent = {
                                IconButton(onClick = { onRemovePoint(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Usuż", tint = MaterialTheme.colorScheme.error)
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }

                GeodeticButton(
                    text = "DODAJ PUNKT",
                    onClick = { showPointDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )

                GeodeticButton(
                    text = "ZAPISZ I WYCZYŚĆ",
                    onClick = onSaveAndClear,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = {
            CalculationResultSection(title = "Obliczona powierzchnia") {
                ResultRow(
                    label = "Powierzchnia [m²]",
                    value = PrecisionFormatter.format(uiState.areaM2, uiState.precision),
                    isHighlighted = true
                )
                ResultRow(
                    label = "Hektary [ha]",
                    value = PrecisionFormatter.format(uiState.areaHa, 4)
                )
                ResultRow(
                    label = "Liczba punktów",
                    value = uiState.polygonPoints.size.toString()
                )
            }
        }
    )

    if (showPointDialog) {
        PointSelectionDialog(
            projectId = projectId,
            pointDao = pointDao,
            points = uiState.availablePoints,
            onPointSelected = {
                onPointSelected(it)
                showPointDialog = false
            },
            onDismiss = { showPointDialog = false }
        )
    }
}

@Composable
fun PointSelectionDialog(
    projectId: Long,
    pointDao: PointDao,
    points: List<GeoPoint>,
    onPointSelected: (GeoPoint) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddPointDialog by remember { mutableStateOf(false) }

    if (showAddPointDialog) {
        com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = { showAddPointDialog = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WYBIERZ PUNKT", color = GeodeticOrange, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showAddPointDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Dodaj nowy", tint = GeodeticOrange)
                }
            }
        },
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
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun AreaPreview() {
    GK2Theme {
        // Mock dependencies for preview
        val mockPointDao = object : PointDao {
            override suspend fun upsert(point: com.wordpress.swiateklukasz.gk2.data.local.PointEntity): Long = 0
            override suspend fun insertPoints(points: List<com.wordpress.swiateklukasz.gk2.data.local.PointEntity>) {}
            override suspend fun delete(point: com.wordpress.swiateklukasz.gk2.data.local.PointEntity): Int = 0
            override fun getPointsForProject(projectId: Long): kotlinx.coroutines.flow.Flow<List<com.wordpress.swiateklukasz.gk2.data.local.PointEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getPointById(id: String): com.wordpress.swiateklukasz.gk2.data.local.PointEntity? = null
            override fun getAllPoints(): kotlinx.coroutines.flow.Flow<List<com.wordpress.swiateklukasz.gk2.data.local.PointEntity>> = kotlinx.coroutines.flow.flowOf(emptyList())
            override suspend fun getPointsForProjectOnce(projectId: Long): List<com.wordpress.swiateklukasz.gk2.data.local.PointEntity> = emptyList()
            override fun getPointsCountForProject(projectId: Long): kotlinx.coroutines.flow.Flow<Int> = kotlinx.coroutines.flow.flowOf(0)
        }

        AreaContent(
            uiState = AreaUiState(
                polygonPoints = listOf(
                    GeoPoint(100.0, 100.0, 0.0, "1", "P1"),
                    GeoPoint(200.0, 100.0, 0.0, "2", "P2"),
                    GeoPoint(200.0, 200.0, 0.0, "3", "P3"),
                    GeoPoint(100.0, 200.0, 0.0, "4", "P4")
                ),
                areaM2 = 10000.0,
                areaHa = 1.0
            ),
            projectId = 1L,
            pointDao = mockPointDao,
            onBack = {},
            onRemovePoint = {},
            onSaveAndClear = {},
            onPointSelected = {}
        )
    }
}
