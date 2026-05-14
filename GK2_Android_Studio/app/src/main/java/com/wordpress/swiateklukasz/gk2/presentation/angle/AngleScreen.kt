package com.wordpress.swiateklukasz.gk2.presentation.angle

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter

@Composable
fun AngleScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    projectDao: ProjectDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: AngleViewModel = viewModel(
        factory = AngleViewModel.Factory(projectId, pointDao, projectDao, database.calculationHistoryDao())
    )
    val uiState by viewModel.uiState.collectAsState()

    AngleContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onLeftSelected = { viewModel.onLeftSelected(it) },
        onVertexSelected = { viewModel.onVertexSelected(it) },
        onRightSelected = { viewModel.onRightSelected(it) },
        onCalculate = { viewModel.calculate() }
    )
}

@Composable
fun AngleContent(
    uiState: AngleUiState,
    onBackClick: () -> Unit,
    onLeftSelected: (GeoPoint) -> Unit,
    onVertexSelected: (GeoPoint) -> Unit,
    onRightSelected: (GeoPoint) -> Unit,
    onCalculate: () -> Unit
) {
    CalculationScreenLayout(
        title = "Kąt z trzech punktów",
        onBackClick = onBackClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Wybierz punkty") {
                GeodeticPointDropdown(
                    label = "Lewe ramię (L)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedLeft,
                    onPointSelected = onLeftSelected,
                    onAddPointClicked = { /* Tu by się przydał dialog */ }
                )

                GeodeticPointDropdown(
                    label = "Wierzchołek (S)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedVertex,
                    onPointSelected = onVertexSelected,
                    onAddPointClicked = { /* Tu by się przydał dialog */ }
                )

                GeodeticPointDropdown(
                    label = "Prawe ramię (P)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedRight,
                    onPointSelected = onRightSelected,
                    onAddPointClicked = { /* Tu by się przydał dialog */ }
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ KĄT",
                    onClick = onCalculate,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = if (uiState.angleResult != null) {
            {
                CalculationResultSection(title = "Wynik pomiaru kąta") {
                    ResultRow(
                        label = "Kąt [${uiState.angleUnit.label}]", 
                        value = PrecisionFormatter.format(uiState.angleResult!!, uiState.precision + 1),
                        isHighlighted = true
                    )
                }
            }
        } else null
    )
}

@Preview(showBackground = true)
@Composable
fun AnglePreview() {
    GK2Theme {
        AngleContent(
            uiState = AngleUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2"),
                    GeoPoint(200.0, 300.0, 0.0, "3", "P3")
                ),
                angleResult = 123.4567
            ),
            onBackClick = {},
            onLeftSelected = {},
            onVertexSelected = {},
            onRightSelected = {},
            onCalculate = {}
        )
    }
}
