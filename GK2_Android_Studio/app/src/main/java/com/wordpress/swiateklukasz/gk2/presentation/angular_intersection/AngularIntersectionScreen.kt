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

@Composable
fun AngularIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    viewModel: AngularIntersectionViewModel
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

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            delay(2000)
            navController.popBackStack()
        }
    }

    AngularIntersectionContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onAddPointClick = { showAddPointDialog = true },
        onPointASelected = viewModel::onPointASelected,
        onPointBSelected = viewModel::onPointBSelected,
        onAlphaChanged = viewModel::onAlphaChanged,
        onBetaChanged = viewModel::onBetaChanged,
        onNewPointNameChanged = viewModel::onNewPointNameChanged,
        onCalculateAndSave = viewModel::calculateAndSave
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngularIntersectionContent(
    uiState: AngularIntersectionUiState,
    onBackClick: () -> Unit,
    onAddPointClick: () -> Unit,
    onPointASelected: (GeoPoint) -> Unit,
    onPointBSelected: (GeoPoint) -> Unit,
    onAlphaChanged: (String) -> Unit,
    onBetaChanged: (String) -> Unit,
    onNewPointNameChanged: (String) -> Unit,
    onCalculateAndSave: () -> Unit
) {
    CalculationScreenLayout(
        title = "Wcięcie Kątowe",
        onBackClick = onBackClick,
        onAddPointClick = onAddPointClick,
        visualization = uiState.visualization,
        formContent = {
            CalculationFormSection(title = "Hausbrandt (cotangensy)") {
                GeodeticPointDropdown(
                    label = "Punkt A",
                    points = uiState.points,
                    selectedPoint = uiState.selectedA,
                    onPointSelected = onPointASelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticInput(
                    value = uiState.alpha,
                    onValueChange = onAlphaChanged,
                    label = "Kąt Alpha [${uiState.angleUnit.label}]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticPointDropdown(
                    label = "Punkt B",
                    points = uiState.points,
                    selectedPoint = uiState.selectedB,
                    onPointSelected = onPointBSelected,
                    onAddPointClicked = onAddPointClick
                )

                GeodeticInput(
                    value = uiState.beta,
                    onValueChange = onBetaChanged,
                    label = "Kąt Beta [${uiState.angleUnit.label}]",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.newPointName,
                    onValueChange = onNewPointNameChanged,
                    label = "Nazwa nowego punktu"
                )

                uiState.errorMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                }

                GeodeticButton(
                    text = "OBLICZ I ZAPISZ",
                    onClick = onCalculateAndSave,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        resultContent = uiState.resultPoint?.let { result ->
            {
                CalculationResultSection(title = "Wynik: ${result.name}") {
                    ResultRow(
                        label = "Współrzędna X [N]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.x, uiState.precision),
                        isHighlighted = true
                    )
                    ResultRow(
                        label = "Współrzędna Y [E]",
                        value = com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter.format(result.y, uiState.precision)
                    )
                    ResultRow(label = "Numer punktu", value = result.name)
                }
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
fun AngularIntersectionPreview() {
    com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme {
        AngularIntersectionContent(
            uiState = AngularIntersectionUiState(
                points = listOf(
                    GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                    GeoPoint(150.0, 250.0, 0.0, "2", "P2")
                ),
                selectedA = GeoPoint(100.0, 200.0, 0.0, "1", "P1"),
                alpha = "50.0",
                beta = "45.0"
            ),
            onBackClick = {},
            onAddPointClick = {},
            onPointASelected = {},
            onPointBSelected = {},
            onAlphaChanged = {},
            onBetaChanged = {},
            onNewPointNameChanged = {},
            onCalculateAndSave = {}
        )
    }
}

// Usuwamy stary AngularPointDropdown


