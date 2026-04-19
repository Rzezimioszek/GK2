package com.wordpress.swiateklukasz.gk2.presentation.linear_intersection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: LinearIntersectionViewModel = viewModel(
        factory = LinearIntersectionViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
    )
    val uiState by viewModel.uiState.collectAsState()
    var showAddPointDialog by remember { mutableStateOf(false) }

    CalculationScreenLayout(
        title = "Wcięcie Liniowe",
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Dane wejściowe") {
                GeodeticPointDropdown(
                    label = "Punkt A",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = { viewModel.onPointASelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticInput(
                    value = uiState.distanceA,
                    onValueChange = { viewModel.onDistanceAChanged(it) },
                    label = "Odległość od A [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticPointDropdown(
                    label = "Punkt B",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = { viewModel.onPointBSelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticInput(
                    value = uiState.distanceB,
                    onValueChange = { viewModel.onDistanceBChanged(it) },
                    label = "Odległość od B [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ",
                    onClick = { viewModel.calculate() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = if (uiState.possibleResults.isNotEmpty()) {
            {
                uiState.possibleResults.forEachIndexed { index, point ->
                    CalculationResultSection(
                        title = "Rozwiązanie ${index + 1}",
                        onSaveClicked = null // Obsłużone wewnątrz ResultItem
                    ) {
                        ResultItem(
                            point = point,
                            onSave = { name ->
                                viewModel.savePoint(point, name)
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        } else null
    )

    if (showAddPointDialog) {
        com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = {
                showAddPointDialog = false
                viewModel.loadPoints()
            }
        )
    }
}

@Composable
fun ResultItem(
    point: GeoPoint,
    onSave: (String) -> Unit
) {
    var pointName by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(SpaceM)
    ) {
        ResultRow(label = "Współrzędna X [N]", value = String.format("%.3f", point.x), isHighlighted = true)
        ResultRow(label = "Współrzędna Y [E]", value = String.format("%.3f", point.y))

        GeodeticInput(
            value = pointName,
            onValueChange = { pointName = it },
            label = "Nazwa punktu"
        )

        GeodeticButton(
            text = "ZAPISZ TEN PUNKT",
            onClick = { if (pointName.isNotBlank()) onSave(pointName) },
            enabled = pointName.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// Usuwamy stary LinearPointDropdown


