package com.wordpress.swiateklukasz.gk2.presentation.angle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngleScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: AngleViewModel = viewModel(
        factory = AngleViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
    )
    val uiState by viewModel.uiState.collectAsState()

    CalculationScreenLayout(
        title = "Kąt z trzech punktów",
        onBackClick = { navController.popBackStack() },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Wybierz punkty") {
                GeodeticPointDropdown(
                    label = "Lewe ramię (L)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedLeft,
                    onPointSelected = { viewModel.onLeftSelected(it) },
                    onAddPointClicked = { /* Tu by się przydał dialog, ale na razie brak */ }
                )

                GeodeticPointDropdown(
                    label = "Wierzchołek (S)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedVertex,
                    onPointSelected = { viewModel.onVertexSelected(it) },
                    onAddPointClicked = { /* Tu by się przydał dialog, ale na razie brak */ }
                )

                GeodeticPointDropdown(
                    label = "Prawe ramię (P)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedRight,
                    onPointSelected = { viewModel.onRightSelected(it) },
                    onAddPointClicked = { /* Tu by się przydał dialog, ale na razie brak */ }
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ KĄT",
                    onClick = { viewModel.calculate() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = if (uiState.angleGrads != null) {
            {
                CalculationResultSection(title = "Wynik pomiaru kąta") {
                    ResultRow(
                        label = "Kąt [grad]", 
                        value = String.format(Locale.US, "%.4f g", uiState.angleGrads),
                        isHighlighted = true
                    )
                    ResultRow(
                        label = "Kąt [stopnie]", 
                        value = String.format(Locale.US, "%.4f °", uiState.angleDegrees)
                    )
                }
            }
        } else null
    )
}

// Usuwamy stary AnglePointDropdown

