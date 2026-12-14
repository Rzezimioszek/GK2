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
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolarScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    projectDao: ProjectDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: PolarViewModel = viewModel(
        factory = PolarViewModel.Factory(projectId, pointDao, projectDao, database.calculationHistoryDao())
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

    PolarContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onModeChanged = viewModel::onModeChanged,
        onPointSelected = viewModel::onPointSelected,
        onReferencePointSelected = viewModel::onReferencePointSelected,
        onAngleChanged = viewModel::onAngleChanged,
        onAzimuthChanged = viewModel::onAzimuthChanged,
        onDistanceChanged = viewModel::onDistanceChanged,
        onNewPointNameChanged = viewModel::onNewPointNameChanged,
        onCalculateAndSave = viewModel::calculateAndSave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolarContent(
    uiState: PolarUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onModeChanged: (PolarMode) -> Unit,
    onPointSelected: (GeoPoint) -> Unit,
    onReferencePointSelected: (GeoPoint) -> Unit,
    onAngleChanged: (String) -> Unit,
    onAzimuthChanged: (String) -> Unit,
    onDistanceChanged: (String) -> Unit,
    onNewPointNameChanged: (String) -> Unit,
    onCalculateAndSave: () -> Unit
) {
    CalculationScreenLayout(
        title = "Metoda Biegunowa",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = if (uiState.mode == PolarMode.CLASSIC) "Dane: Tryb klasyczny" else "Dane: Z nawiązaniem") {
                // Przełącznik trybu
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = uiState.mode == PolarMode.CLASSIC,
                        onClick = { onModeChanged(PolarMode.CLASSIC) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Klasyczna")
                    }
                    SegmentedButton(
                        selected = uiState.mode == PolarMode.WITH_REFERENCE,
                        onClick = { onModeChanged(PolarMode.WITH_REFERENCE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Z nawiązaniem")
                    }
                }

                GeodeticPointDropdown(
                    label = "Punkt stanowiska",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPoint,
                    onPointSelected = onPointSelected,
                    onAddPointClicked = onAddPointClick
                )

                if (uiState.mode == PolarMode.WITH_REFERENCE) {
                    GeodeticPointDropdown(
                        label = "Punkt nawiązania",
                        points = uiState.points.filter { it.id != uiState.selectedPoint?.id },
                        selectedPoint = uiState.referencePoint,
                        onPointSelected = onReferencePointSelected,
                        onAddPointClicked = onAddPointClick
                    )

                    GeodeticInput(
                        value = uiState.angle,
                        onValueChange = onAngleChanged,
                        label = "Kąt [g]",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else {
                    GeodeticInput(
                        value = uiState.azimuth,
                        onValueChange = onAzimuthChanged,
                        label = "Azymut [g]",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                GeodeticInput(
                    value = uiState.distance,
                    onValueChange = onDistanceChanged,
                    label = "Odległość [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.newPointName,
                    onValueChange = onNewPointNameChanged,
                    label = "Nazwa nowego punktu"
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ I ZAPISZ",
                    onClick = onCalculateAndSave,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = uiState.resultPoint?.let { result ->
            {
                CalculationResultSection(title = "Wynik: ${result.name}") {
                    ResultRow(
                        label = "Współrzędna X [N]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.x, uiState.precision),
                        isHighlighted = true
                    )
                    ResultRow(
                        label = "Współrzędna Y [E]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.y, uiState.precision)
                    )
                    ResultRow(label = "Numer punktu", value = result.name)
                }
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun PolarPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        PolarContent(
            uiState = PolarUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedPoint = GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                distance = "10.0",
                azimuth = "100.0"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onModeChanged = {},
            onPointSelected = {},
            onReferencePointSelected = {},
            onAngleChanged = {},
            onAzimuthChanged = {},
            onDistanceChanged = {},
            onNewPointNameChanged = {},
            onCalculateAndSave = {}
        )
    }
}

// Usuwamy stary PointDropdown, bo jest GeodeticPointDropdown w GeodeticComponents



