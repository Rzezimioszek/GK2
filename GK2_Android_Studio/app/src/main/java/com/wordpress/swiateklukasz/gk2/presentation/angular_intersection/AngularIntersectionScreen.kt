package com.wordpress.swiateklukasz.gk2.presentation.angular_intersection

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngularIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val context = LocalContext.current
    val historyDao = remember { AppDatabase.getDatabase(context).calculationHistoryDao() }
    val viewModel: AngularIntersectionViewModel = viewModel(
        factory = AngularIntersectionViewModel.Factory(projectId, pointDao, historyDao)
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

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            delay(2000)
            navController.popBackStack()
        }
    }

    CalculationScreenLayout(
        title = "Wcięcie Kątowe",
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Hausbrandt (cotangensy)") {
                GeodeticPointDropdown(
                    label = "Punkt A",
                    points = uiState.points,
                    selectedPoint = uiState.selectedA,
                    onPointSelected = { viewModel.onPointASelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticInput(
                    value = uiState.alpha,
                    onValueChange = { viewModel.onAlphaChanged(it) },
                    label = "Kąt Alpha [grad]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticPointDropdown(
                    label = "Punkt B",
                    points = uiState.points,
                    selectedPoint = uiState.selectedB,
                    onPointSelected = { viewModel.onPointBSelected(it) },
                    onAddPointClicked = { showAddPointDialog = true }
                )

                GeodeticInput(
                    value = uiState.beta,
                    onValueChange = { viewModel.onBetaChanged(it) },
                    label = "Kąt Beta [grad]",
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
                    ResultRow(label = "Numer punktu", value = result.name)
                }
            }
        }
    )
}

// Usuwamy stary AngularPointDropdown


