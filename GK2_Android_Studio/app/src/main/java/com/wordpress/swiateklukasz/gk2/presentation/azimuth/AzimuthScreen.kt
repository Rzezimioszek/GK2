package com.wordpress.swiateklukasz.gk2.presentation.azimuth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzimuthScreen(
    projectId: Long,
    pointDao: PointDao,
    viewModel: AzimuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddPointDialog by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    if (showAddPointDialog) {
        AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = { showAddPointDialog = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kalkulator Azymutu", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // WIZUALIZACJA
            CalculationVisualizationCard(
                visualization = uiState.visualization,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PointDropdownCard(
                            title = "Punkt A",
                            selectedPoint = uiState.selectedPointA,
                            availablePoints = uiState.availablePoints,
                            onPointSelected = { viewModel.onPointASelected(it) },
                            onAddNewPoint = { showAddPointDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        PointDropdownCard(
                            title = "Punkt B",
                            selectedPoint = uiState.selectedPointB,
                            availablePoints = uiState.availablePoints,
                            onPointSelected = { viewModel.onPointBSelected(it) },
                            onAddNewPoint = { showAddPointDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    PointDropdownCard(
                        title = "Punkt A",
                        selectedPoint = uiState.selectedPointA,
                        availablePoints = uiState.availablePoints,
                        onPointSelected = { viewModel.onPointASelected(it) },
                        onAddNewPoint = { showAddPointDialog = true }
                    )
                    PointDropdownCard(
                        title = "Punkt B",
                        selectedPoint = uiState.selectedPointB,
                        availablePoints = uiState.availablePoints,
                        onPointSelected = { viewModel.onPointBSelected(it) },
                        onAddNewPoint = { showAddPointDialog = true }
                    )
                }

                if (uiState.resultText.isNotEmpty() || uiState.errorMessage != null) {
                    GeodeticCard(
                        elevation = GeodeticElevation.High
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Wynik",
                                style = MaterialTheme.typography.titleMedium,
                                color = GeodeticOrange
                            )
                            if (uiState.errorMessage != null) {
                                Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error)
                            } else {
                                // Parsowanie wyniku azymutu dla lepszej prezentacji jeśli to możliwe
                                Text(uiState.resultText, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                GeodeticButton(
                    text = "OBLICZ",
                    onClick = { viewModel.calculate() },
                    enabled = uiState.selectedPointA != null && uiState.selectedPointB != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointDropdownCard(
    title: String,
    selectedPoint: GeoPoint?,
    availablePoints: List<GeoPoint>,
    onPointSelected: (GeoPoint) -> Unit,
    onAddNewPoint: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    GeodeticCard(
        modifier = modifier,
        elevation = GeodeticElevation.High
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = GeodeticOrange)

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                GeodeticInput(
                    value = selectedPoint?.name ?: "Wybierz punkt",
                    onValueChange = {},
                    readOnly = true,
                    label = "Punkt",
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    availablePoints.forEach { point ->
                        DropdownMenuItem(
                            text = { Text("${point.name} (X: ${point.x}, Y: ${point.y})") },
                            onClick = {
                                onPointSelected(point)
                                expanded = false
                            }
                        )
                    }
                    if (availablePoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    DropdownMenuItem(
                        text = { Text("➕ Dodaj nowy punkt", color = GeodeticOrange, fontWeight = FontWeight.Bold) },
                        onClick = {
                            onAddNewPoint()
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
