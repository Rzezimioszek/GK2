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
import com.wordpress.swiateklukasz.gk2.ui.theme.*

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

    CalculationScreenLayout(
        title = "Kalkulator Azymutu",
        onBackClick = { /* navController.popBackStack() obsłużone w głównym nawigatorze */ },
        onAddPointClick = { showAddPointDialog = true },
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
                            onPointSelected = { viewModel.onPointASelected(it) },
                            onAddPointClicked = { showAddPointDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        GeodeticPointDropdown(
                            label = "Punkt B",
                            points = uiState.availablePoints,
                            selectedPoint = uiState.selectedPointB,
                            onPointSelected = { viewModel.onPointBSelected(it) },
                            onAddPointClicked = { showAddPointDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    GeodeticPointDropdown(
                        label = "Punkt A",
                        points = uiState.availablePoints,
                        selectedPoint = uiState.selectedPointA,
                        onPointSelected = { viewModel.onPointASelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )
                    GeodeticPointDropdown(
                        label = "Punkt B",
                        points = uiState.availablePoints,
                        selectedPoint = uiState.selectedPointB,
                        onPointSelected = { viewModel.onPointBSelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )
                }

                GeodeticButton(
                    text = "OBLICZ",
                    onClick = { viewModel.calculate() },
                    enabled = uiState.selectedPointA != null && uiState.selectedPointB != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = if (uiState.resultText.isNotEmpty() || uiState.errorMessage != null) {
            {
                if (uiState.errorMessage != null) {
                    CalculationFormSection(title = "Błąd") {
                        Text(uiState.errorMessage!!, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    CalculationResultSection(title = "Wyniki obliczeń") {
                        // Parsowanie prostego tekstu na wiersze (zakładając format klucz: wartość)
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

// Usuwamy stary PointDropdownCardContent

