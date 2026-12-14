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

@Composable
fun LinearIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    viewModel: LinearIntersectionViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddPointDialog by remember { mutableStateOf(false) }

    if (showAddPointDialog) {
        com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = { showAddPointDialog = false }
        )
    }

    LinearIntersectionContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointASelected = viewModel::onPointASelected,
        onPointBSelected = viewModel::onPointBSelected,
        onDistanceAChanged = viewModel::onDistanceAChanged,
        onDistanceBChanged = viewModel::onDistanceBChanged,
        onCalculateClick = viewModel::calculate,
        onSavePoint = { point, name ->
            viewModel.savePoint(point, name)
            navController.popBackStack()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearIntersectionContent(
    uiState: LinearIntersectionUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointASelected: (GeoPoint) -> Unit,
    onPointBSelected: (GeoPoint) -> Unit,
    onDistanceAChanged: (String) -> Unit,
    onDistanceBChanged: (String) -> Unit,
    onCalculateClick: () -> Unit,
    onSavePoint: (GeoPoint, String) -> Unit
) {
    CalculationScreenLayout(
        title = "Wcięcie Liniowe",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Dane wejściowe") {
                GeodeticPointDropdown(
                    label = "Punkt A",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = onPointASelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticInput(
                    value = uiState.distanceA,
                    onValueChange = onDistanceAChanged,
                    label = "Odległość od A [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticPointDropdown(
                    label = "Punkt B",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = onPointBSelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticInput(
                    value = uiState.distanceB,
                    onValueChange = onDistanceBChanged,
                    label = "Odległość od B [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ",
                    onClick = onCalculateClick,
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
                            precision = uiState.precision,
                            onSave = { name -> onSavePoint(point, name) }
                        )
                    }
                }
            }
        } else null
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun LinearIntersectionPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        LinearIntersectionContent(
            uiState = LinearIntersectionUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedPointA = GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                distanceA = "10.0",
                distanceB = "15.0",
                possibleResults = listOf(
                    GeoPoint(110.0, 210.0, 0.0, "R1", "Rozwiązanie 1"),
                    GeoPoint(90.0, 190.0, 0.0, "R2", "Rozwiązanie 2")
                )
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointASelected = {},
            onPointBSelected = {},
            onDistanceAChanged = {},
            onDistanceBChanged = {},
            onCalculateClick = {},
            onSavePoint = { _, _ -> }
        )
    }
}

@Composable
fun ResultItem(
    point: GeoPoint,
    precision: Int = 3,
    onSave: (String) -> Unit
) {
    var pointName by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(SpaceM)
    ) {
        ResultRow(
            label = "Współrzędna X [N]", 
            value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(point.x, precision), 
            isHighlighted = true
        )
        ResultRow(
            label = "Współrzędna Y [E]", 
            value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(point.y, precision)
        )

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


