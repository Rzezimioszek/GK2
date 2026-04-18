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
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.presentation.polar.PointDropdown
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: ResectionViewModel = viewModel(
        factory = ResectionViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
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
        title = "Wcięcie wstecz",
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            Text(
                text = "Punkty bazy (L - M - R)",
                style = MaterialTheme.typography.titleMedium,
                color = GeodeticOrange
            )

            PointDropdown(
                label = "Punkt Lewy (L)",
                points = uiState.points,
                selectedPoint = uiState.selectedPointL,
                onPointSelected = { viewModel.onPointLSelected(it) },
                onAddPointClicked = { showAddPointDialog = true }
            )

            PointDropdown(
                label = "Punkt Środkowy (M)",
                points = uiState.points,
                selectedPoint = uiState.selectedPointM,
                onPointSelected = { viewModel.onPointMSelected(it) },
                onAddPointClicked = { showAddPointDialog = true }
            )

            PointDropdown(
                label = "Punkt Prawy (R)",
                points = uiState.points,
                selectedPoint = uiState.selectedPointR,
                onPointSelected = { viewModel.onPointRSelected(it) },
                onAddPointClicked = { showAddPointDialog = true }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Kąty obserwowane [grad]",
                style = MaterialTheme.typography.titleMedium,
                color = GeodeticOrange
            )

            GeodeticInput(
                value = uiState.angleAlpha,
                onValueChange = { viewModel.onAngleAlphaChanged(it) },
                label = "Kąt L-P-M [g]",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            GeodeticInput(
                value = uiState.angleBeta,
                onValueChange = { viewModel.onAngleBetaChanged(it) },
                label = "Kąt M-P-R [g]",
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
        },
        resultContent = if (uiState.resultPoint != null) {
            {
                uiState.resultPoint?.let { result ->
                    Text(
                        text = "Wynik: ${result.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GeodeticOrange
                    )
                    ResultRow(label = "X [N]", value = String.format("%.3f", result.x))
                    ResultRow(label = "Y [E]", value = String.format("%.3f", result.y))
                }
            }
        } else null
    )
}
