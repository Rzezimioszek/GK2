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
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import androidx.compose.ui.platform.LocalContext

@Composable
fun PointOnLineScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    viewModel: PointOnLineViewModel
) {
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

    PointOnLineContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointASelected = viewModel::onPointASelected,
        onPointBSelected = viewModel::onPointBSelected,
        onDistanceChanged = viewModel::onDistanceChanged,
        onNewPointNameChanged = viewModel::onNewPointNameChanged,
        onCalculateAndSave = viewModel::calculateAndSave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointOnLineContent(
    uiState: PointOnLineUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointASelected: (com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint) -> Unit,
    onPointBSelected: (com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint) -> Unit,
    onDistanceChanged: (String) -> Unit,
    onNewPointNameChanged: (String) -> Unit,
    onCalculateAndSave: () -> Unit
) {
    CalculationScreenLayout(
        title = "Punkt na prostej",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Dane wejściowe") {
                GeodeticPointDropdown(
                    label = "Punkt A (początek)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = onPointASelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticPointDropdown(
                    label = "Punkt B (kierunek)",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = onPointBSelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticInput(
                    value = uiState.distance,
                    onValueChange = onDistanceChanged,
                    label = "Odległość od A [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = "0.000"
                )

                GeodeticInput(
                    value = uiState.newPointName,
                    onValueChange = onNewPointNameChanged,
                    label = "Nazwa nowego punktu",
                    placeholder = "P1"
                )

                uiState.errorMessage?.let {
                    Text(
                        text = it.uppercase(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = SpaceXS)
                    )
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
                CalculationResultSection(title = "Wynik: ${result.name.uppercase()}") {
                    ResultRow(
                        label = "Współrzędna X [N]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.x, uiState.precision),
                        isHighlighted = true
                    )
                    ResultRow(
                        label = "Współrzędna Y [E]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.y, uiState.precision)
                    )
                    ResultRow(label = "Numer punktu", value = result.name.uppercase())
                }
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun PointOnLinePreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        PointOnLineContent(
            uiState = PointOnLineUiState(
                points = listOf(
                    com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedPointA = com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                distance = "10.0"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointASelected = {},
            onPointBSelected = {},
            onDistanceChanged = {},
            onNewPointNameChanged = {},
            onCalculateAndSave = {}
        )
    }
}

