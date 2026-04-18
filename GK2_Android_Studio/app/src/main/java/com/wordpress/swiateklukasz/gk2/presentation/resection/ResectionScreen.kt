package com.wordpress.swiateklukasz.gk2.presentation.resection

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.presentation.components.CalculationVisualizationCard
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.presentation.polar.PointDropdown
import com.wordpress.swiateklukasz.gk2.presentation.polar.ResultRow
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: ResectionViewModel = viewModel(
        factory = ResectionViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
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
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wcięcie wstecz", fontWeight = FontWeight.Bold) },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // WIZUALIZACJA
            CalculationVisualizationCard(visualization = uiState.visualization)

            GeodeticCard {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Punkty bazy (L - M - R)",
                        style = MaterialTheme.typography.titleMedium,
                        color = GeodeticOrange
                    )

                    PointDropdown(
                        label = "Punkt Lewy (L)",
                        points = uiState.points,
                        selectedPoint = uiState.selectedPointL,
                        onPointSelected = { viewModel.onPointLSelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )

                    PointDropdown(
                        label = "Punkt Środkowy (M)",
                        points = uiState.points,
                        selectedPoint = uiState.selectedPointM,
                        onPointSelected = { viewModel.onPointMSelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )

                    PointDropdown(
                        label = "Punkt Prawy (R)",
                        points = uiState.points,
                        selectedPoint = uiState.selectedPointR,
                        onPointSelected = { viewModel.onPointRSelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Kąty obserwowane (w gradach)",
                        style = MaterialTheme.typography.titleMedium,
                        color = GeodeticOrange
                    )

                    OutlinedTextField(
                        value = uiState.angleAlpha,
                        onValueChange = { viewModel.onAngleAlphaChanged(it) },
                        label = { Text("Kąt L-P-M [g]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.angleBeta,
                        onValueChange = { viewModel.onAngleBetaChanged(it) },
                        label = { Text("Kąt M-P-R [g]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.newPointName,
                        onValueChange = { viewModel.onNewPointNameChanged(it) },
                        label = { Text("Nazwa nowego punktu") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                    }

                    Button(
                        onClick = { viewModel.calculateAndSave() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GeodeticOrange),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("OBLICZ I ZAPISZ", fontWeight = FontWeight.Bold, color = CharcoalBase)
                    }
                }
            }

            // Wynik
            uiState.resultPoint?.let { result ->
                GeodeticCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Wynik: ${result.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        ResultRow(label = "X [N]:", value = String.format("%.3f", result.x))
                        ResultRow(label = "Y [E]:", value = String.format("%.3f", result.y))
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
