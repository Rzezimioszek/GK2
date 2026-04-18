package com.wordpress.swiateklukasz.gk2.presentation.polar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolarScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: PolarViewModel = viewModel(
        factory = PolarViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
    )
    val uiState by viewModel.uiState.collectAsState()
    var showAddPointDialog by remember { mutableStateOf(false) }

    if (showAddPointDialog) {
        AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = { showAddPointDialog = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Metoda Biegunowa", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPointDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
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
                // Przełącznik trybu
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.mode == PolarMode.CLASSIC,
                        onClick = { viewModel.onModeChanged(PolarMode.CLASSIC) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Klasyczna")
                    }
                    SegmentedButton(
                        selected = uiState.mode == PolarMode.WITH_REFERENCE,
                        onClick = { viewModel.onModeChanged(PolarMode.WITH_REFERENCE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Z nawiązaniem")
                    }
                }

                GeodeticCard(
                    elevation = GeodeticElevation.High
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (uiState.mode == PolarMode.CLASSIC) "Dane: Tryb klasyczny" else "Dane: Z nawiązaniem",
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange
                        )

                        PointDropdown(
                            label = "Punkt stanowiska",
                            points = uiState.points,
                            selectedPoint = uiState.selectedPoint,
                            onPointSelected = { viewModel.onPointSelected(it) },
                            onAddPointClicked = { showAddPointDialog = true }
                        )

                        if (uiState.mode == PolarMode.WITH_REFERENCE) {
                            PointDropdown(
                                label = "Punkt nawiązania",
                                points = uiState.points.filter { it.id != uiState.selectedPoint?.id },
                                selectedPoint = uiState.referencePoint,
                                onPointSelected = { viewModel.onReferencePointSelected(it) },
                                onAddPointClicked = { showAddPointDialog = true }
                            )

                            GeodeticInput(
                                value = uiState.angle,
                                onValueChange = { viewModel.onAngleChanged(it) },
                                label = "Kąt [g]",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        } else {
                            GeodeticInput(
                                value = uiState.azimuth,
                                onValueChange = { viewModel.onAzimuthChanged(it) },
                                label = "Azymut [g]",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }

                        GeodeticInput(
                            value = uiState.distance,
                            onValueChange = { viewModel.onDistanceChanged(it) },
                            label = "Odległość [m]",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        GeodeticInput(
                            value = uiState.newPointName,
                            onValueChange = { viewModel.onNewPointNameChanged(it) },
                            label = "Nazwa nowego punktu"
                        )

                        uiState.errorMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                        }

                        GeodeticButton(
                            text = "OBLICZ I ZAPISZ",
                            onClick = { viewModel.calculateAndSave() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Wynik
                uiState.resultPoint?.let { result ->
                    GeodeticCard(
                        elevation = GeodeticElevation.High
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Wynik: ${result.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = GeodeticOrange
                            )
                            ResultRow(label = "X [N]", value = String.format("%.3f", result.x))
                            ResultRow(label = "Y [E]", value = String.format("%.3f", result.y))
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointDropdown(
    label: String,
    points: List<GeoPoint>,
    selectedPoint: GeoPoint?,
    onPointSelected: (GeoPoint) -> Unit,
    onAddPointClicked: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        GeodeticInput(
            value = selectedPoint?.name ?: "Wybierz punkt",
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            points.forEach { point ->
                DropdownMenuItem(
                    text = { Text("${point.name} (X:${String.format("%.2f", point.x)}, Y:${String.format("%.2f", point.y)})") },
                    onClick = {
                        onPointSelected(point)
                        expanded = false
                    }
                )
            }
            if (points.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            DropdownMenuItem(
                text = { Text("➕ Dodaj nowy punkt", color = GeodeticOrange, fontWeight = FontWeight.Bold) },
                onClick = {
                    expanded = false
                    onAddPointClicked()
                }
            )
        }
    }
}


