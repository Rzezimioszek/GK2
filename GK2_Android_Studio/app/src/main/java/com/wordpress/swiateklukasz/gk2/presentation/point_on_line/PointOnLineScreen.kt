package com.wordpress.swiateklukasz.gk2.presentation.point_on_line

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
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.presentation.polar.PointDropdown
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointOnLineScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val context = LocalContext.current
    val historyDao = remember { AppDatabase.getDatabase(context).calculationHistoryDao() }
    val viewModel: PointOnLineViewModel = viewModel(
        factory = PointOnLineViewModel.Factory(projectId, pointDao, historyDao)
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
                title = { Text("Punkt na prostej", fontWeight = FontWeight.Bold) },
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
                        Icon(Icons.Default.Add, contentDescription = "Dodaj punkt", tint = GeodeticOrange)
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
                GeodeticCard(
                    elevation = GeodeticElevation.High
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Dane wejściowe",
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange
                        )

                        PointDropdown(
                            label = "Punkt A (początek)",
                            points = uiState.points,
                            selectedPoint = uiState.selectedPointA,
                            onPointSelected = { viewModel.onPointASelected(it) },
                            onAddPointClicked = { showAddPointDialog = true }
                        )

                        PointDropdown(
                            label = "Punkt B (kierunek)",
                            points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                            selectedPoint = uiState.selectedPointB,
                            onPointSelected = { viewModel.onPointBSelected(it) },
                            onAddPointClicked = { showAddPointDialog = true }
                        )

                        GeodeticInput(
                            value = uiState.distance,
                            onValueChange = { viewModel.onDistanceChanged(it) },
                            label = "Odległość od A [m]",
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
