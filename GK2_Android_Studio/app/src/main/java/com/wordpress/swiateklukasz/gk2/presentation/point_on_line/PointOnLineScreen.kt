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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointOnLineScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val context = LocalContext.current
    val historyDao = remember { AppDatabase.getDatabase(context).calculationHistoryDao() }
    val viewModel: PointOnLineViewModel = viewModel(
        factory = PointOnLineViewModel.Factory(projectId, pointDao, historyDao)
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
        title = "Punkt na prostej",
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Dane wejściowe") {
                GeodeticPointDropdown(
                    label = "Punkt A (początek)",
                    points = uiState.points,
                    selectedPoint = uiState.selectedPointA,
                    onPointSelected = { viewModel.onPointASelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticPointDropdown(
                    label = "Punkt B (kierunek)",
                    points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                    selectedPoint = uiState.selectedPointB,
                    onPointSelected = { viewModel.onPointBSelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticInput(
                    value = uiState.distance,
                    onValueChange = { viewModel.onDistanceChanged(it) },
                    label = "Odległość od A [m]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = "0.000"
                )

                GeodeticInput(
                    value = uiState.newPointName,
                    onValueChange = { viewModel.onNewPointNameChanged(it) },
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
                    onClick = { viewModel.calculateAndSave() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = uiState.resultPoint?.let { result ->
            {
                CalculationResultSection(title = "Wynik: ${result.name.uppercase()}") {
                    ResultRow(label = "Współrzędna X [N]", value = String.format("%.3f", result.x), isHighlighted = true)
                    ResultRow(label = "Współrzędna Y [E]", value = String.format("%.3f", result.y))
                    ResultRow(label = "Numer punktu", value = result.name.uppercase())
                }
            }
        }
    )
}

