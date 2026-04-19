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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrthogonalScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: OrthogonalViewModel = viewModel(
        factory = OrthogonalViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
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

    CalculationScreenLayout(
        title = "Domiar Ortogonalny",
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Linia osnowy (A -> B)") {
                GeodeticPointDropdown(
                    label = "Punkt A (Początek)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = { viewModel.onPointASelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticPointDropdown(
                    label = "Punkt B (Kierunek)",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = { viewModel.onPointBSelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )
            }

            CalculationFormSection(title = "Miary") {
                GeodeticInput(
                    value = uiState.chainage,
                    onValueChange = { viewModel.onChainageChanged(it) },
                    label = "Bieżąca [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.offset,
                    onValueChange = { viewModel.onOffsetChanged(it) },
                    label = "Domiar [m] (+ prawo, - lewo)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.newPointName,
                    onValueChange = { viewModel.onNewPointNameChanged(it) },
                    label = "Nazwa nowego punktu"
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ I ZAPISZ",
                    onClick = { viewModel.calculateAndSave() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = uiState.resultPoint?.let { result ->
            {
                CalculationResultSection(title = "Wynik: ${result.name}") {
                    ResultRow(label = "Współrzędna X [N]", value = String.format("%.3f", result.x), isHighlighted = true)
                    ResultRow(label = "Współrzędna Y [E]", value = String.format("%.3f", result.y))
                    ResultRow(label = "Nazwa punktu", value = result.name)
                }
            }
        }
    )
}

// Usuwamy stary OrthogonalPointDropdown


