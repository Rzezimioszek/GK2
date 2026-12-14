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

@Composable
fun ResectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    viewModel: ResectionViewModel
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

    ResectionContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointLSelected = viewModel::onPointLSelected,
        onPointMSelected = viewModel::onPointMSelected,
        onPointRSelected = viewModel::onPointRSelected,
        onAngleAlphaChanged = viewModel::onAngleAlphaChanged,
        onAngleBetaChanged = viewModel::onAngleBetaChanged,
        onNewPointNameChanged = viewModel::onNewPointNameChanged,
        onCalculateAndSave = viewModel::calculateAndSave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResectionContent(
    uiState: ResectionUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointLSelected: (GeoPoint) -> Unit,
    onPointMSelected: (GeoPoint) -> Unit,
    onPointRSelected: (GeoPoint) -> Unit,
    onAngleAlphaChanged: (String) -> Unit,
    onAngleBetaChanged: (String) -> Unit,
    onNewPointNameChanged: (String) -> Unit,
    onCalculateAndSave: () -> Unit
) {
    CalculationScreenLayout(
        title = "Wcięcie wstecz",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Punkty bazy (L - M - R)") {
                GeodeticPointDropdown(
                    label = "Punkt Lewy (L)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointL,
                    onPointSelected = onPointLSelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticPointDropdown(
                    label = "Punkt Środkowy (M)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointM,
                    onPointSelected = onPointMSelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticPointDropdown(
                    label = "Punkt Prawy (R)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointR,
                    onPointSelected = onPointRSelected,
                    onAddPointClicked = onAddPointClick
                )
            }

            CalculationFormSection(title = "Kąty obserwowane [${uiState.angleUnit.label}]") {
                GeodeticInput(
                    value = uiState.angleAlpha,
                    onValueChange = onAngleAlphaChanged,
                    label = "Kąt L-P-M [${uiState.angleUnit.label}]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.angleBeta,
                    onValueChange = onAngleBetaChanged,
                    label = "Kąt M-P-R [${uiState.angleUnit.label}]",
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
fun ResectionPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        ResectionContent(
            uiState = ResectionUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "L"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "M"),
                    GeoPoint(200.0, 300.0, 0.0, "3", "R")
                ),
                selectedPointL = GeoPoint(100.0, 200.0, 0.0, "1", "L"),
                angleAlpha = "50.0",
                angleBeta = "60.0"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointLSelected = {},
            onPointMSelected = {},
            onPointRSelected = {},
            onAngleAlphaChanged = {},
            onAngleBetaChanged = {},
            onNewPointNameChanged = {},
            onCalculateAndSave = {}
        )
    }
}

