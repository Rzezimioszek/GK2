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
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@Composable
fun AzimuthScreen(
    projectId: Long,
    pointDao: PointDao,
    viewModel: AzimuthViewModel,
    navController: NavController,
    modifier: Modifier = Modifier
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

    AzimuthContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointASelected = viewModel::onPointASelected,
        onPointBSelected = viewModel::onPointBSelected,
        onCalculateClick = viewModel::calculate
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzimuthContent(
    uiState: AzimuthUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointASelected: (GeoPoint) -> Unit,
    onPointBSelected: (GeoPoint) -> Unit,
    onCalculateClick: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    CalculationScreenLayout(
        title = "Kalkulator Azymutu",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Punkty obliczeniowe") {
                if (isWideScreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SpaceM)
                    ) {
                        GeodeticPointDropdown(
                            label = "Punkt A",
                            points = uiState.availablePoints,
                            selectedPoint = uiState.selectedPointA,
                            onPointSelected = onPointASelected,
                            onAddPointClicked = onAddPointClick,
                            modifier = Modifier.weight(1f)
                        )
                        GeodeticPointDropdown(
                            label = "Punkt B",
                            points = uiState.availablePoints,
                            selectedPoint = uiState.selectedPointB,
                            onPointSelected = onPointBSelected,
                            onAddPointClicked = onAddPointClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    GeodeticPointDropdown(
                        label = "Punkt A",
                        points = uiState.availablePoints,
                        selectedPoint = uiState.selectedPointA,
                        onPointSelected = onPointASelected,
                        onAddPointClicked = onAddPointClick
                    )
                    GeodeticPointDropdown(
                        label = "Punkt B",
                        points = uiState.availablePoints,
                        selectedPoint = uiState.selectedPointB,
                        onPointSelected = onPointBSelected,
                        onAddPointClicked = onAddPointClick
                    )
                }

                GeodeticButton(
                    text = "OBLICZ",
                    onClick = onCalculateClick,
                    enabled = uiState.selectedPointA != null && uiState.selectedPointB != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = if (uiState.resultText.isNotEmpty() || uiState.errorMessage != null) {
            {
                if (uiState.errorMessage != null) {
                    CalculationFormSection(title = "Błąd") {
                        Text(uiState.errorMessage, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    CalculationResultSection(title = "Wyniki obliczeń") {
                        uiState.resultText.split("\n").filter { it.isNotBlank() }.forEach { line ->
                            val parts = line.split(":")
                            if (parts.size == 2) {
                                ResultRow(
                                    label = parts[0].trim(),
                                    value = parts[1].trim(),
                                    isHighlighted = parts[0].contains("Azymut", ignoreCase = true)
                                )
                            } else {
                                Text(line, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        } else null
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun AzimuthPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        AzimuthContent(
            uiState = AzimuthUiState(
                availablePoints = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedPointA = GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                resultText = "Azymut: 50.0000 grad\nOdległość: 70.711 m"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointASelected = {},
            onPointBSelected = {},
            onCalculateClick = {}
        )
    }
}

// Usuwamy stary PointDropdownCardContent

