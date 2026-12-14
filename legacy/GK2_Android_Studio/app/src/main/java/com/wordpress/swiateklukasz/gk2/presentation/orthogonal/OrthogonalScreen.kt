package com.wordpress.swiateklukasz.gk2.presentation.orthogonal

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
fun OrthogonalScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    viewModel: OrthogonalViewModel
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

    OrthogonalContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointASelected = viewModel::onPointASelected,
        onPointBSelected = viewModel::onPointBSelected,
        onChainageChanged = viewModel::onChainageChanged,
        onOffsetChanged = viewModel::onOffsetChanged,
        onNewPointNameChanged = viewModel::onNewPointNameChanged,
        onCalculateAndSave = viewModel::calculateAndSave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrthogonalContent(
    uiState: OrthogonalUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointASelected: (GeoPoint) -> Unit,
    onPointBSelected: (GeoPoint) -> Unit,
    onChainageChanged: (String) -> Unit,
    onOffsetChanged: (String) -> Unit,
    onNewPointNameChanged: (String) -> Unit,
    onCalculateAndSave: () -> Unit
) {
    CalculationScreenLayout(
        title = "Domiar Ortogonalny",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Linia osnowy (A -> B)") {
                GeodeticPointDropdown(
                    label = "Punkt A (Początek)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = onPointASelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticPointDropdown(
                    label = "Punkt B (Kierunek)",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = onPointBSelected,
                    onAddPointClicked = onAddPointClick
                )
            }

            CalculationFormSection(title = "Miary") {
                GeodeticInput(
                    value = uiState.chainage,
                    onValueChange = onChainageChanged,
                    label = "Bieżąca [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.offset,
                    onValueChange = onOffsetChanged,
                    label = "Domiar [m] (+ prawo, - lewo)",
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
                    ResultRow(label = "Nazwa punktu", value = result.name)
                }
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun OrthogonalPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        OrthogonalContent(
            uiState = OrthogonalUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedPointA = GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                chainage = "10.0",
                offset = "5.0"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointASelected = {},
            onPointBSelected = {},
            onChainageChanged = {},
            onOffsetChanged = {},
            onNewPointNameChanged = {},
            onCalculateAndSave = {}
        )
    }
}

// Usuwamy stary OrthogonalPointDropdown


