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
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Pole Powierzchni", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { 
                        viewModel.saveToHistory()
                        viewModel.clearPolygon() 
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Zapisz i wyczyść", tint = GeodeticOrange)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPointDialog = true },
                containerColor = GeodeticOrange,
                contentColor = MaterialTheme.colorScheme.onPrimary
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
            CalculationVisualizationCard(
                visualization = uiState.visualization,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )

            // CZĘŚĆ 2: Wyniki
            GeodeticCard(
                elevation = GeodeticElevation.High,
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "POWIERZCHNIA [M²]", 
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "%.2f".format(uiState.areaM2),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = GeodeticOrange
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "HEKTARY [HA]", 
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "%.4f".format(uiState.areaHa),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = GeodeticOrange
                        )
                    }
                }
            }

            // CZĘŚĆ 3: Lista punktów wieloboku
            Text(
                "PUNKTY WIELOBOKU",
                modifier = Modifier.padding(start = 24.dp, top = 8.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(uiState.polygonPoints) { index, point ->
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
            }
            Spacer(modifier = Modifier.height(80.dp))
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
        containerColor = MaterialTheme.colorScheme.surface,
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
