package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AreaScreen(
    projectId: Long,
    pointDao: PointDao,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val historyDao = remember { AppDatabase.getDatabase(context).calculationHistoryDao() }
    val viewModel: AreaViewModel = viewModel(
        factory = AreaViewModel.Factory(projectId, pointDao, historyDao)
    )
    val uiState by viewModel.uiState.collectAsState()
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
                            supportingContent = { Text("X: ${point.x}, Y: ${point.y}", style = MaterialTheme.typography.bodySmall) },
                            trailingContent = {
                                IconButton(onClick = { viewModel.removePointFromPolygon(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Usuń", tint = MaterialTheme.colorScheme.error)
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
                    onClick = {
                        viewModel.saveToHistory()
                        viewModel.clearPolygon()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = {
            CalculationResultSection(title = "Obliczona powierzchnia") {
                ResultRow(
                    label = "Powierzchnia [m²]",
                    value = "%.2f".format(uiState.areaM2),
                    isHighlighted = true
                )
                ResultRow(
                    label = "Hektary [ha]",
                    value = "%.4f".format(uiState.areaHa)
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
                viewModel.addPointToPolygon(it)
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
