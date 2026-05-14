package com.wordpress.swiateklukasz.gk2.presentation.project_settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
import com.wordpress.swiateklukasz.gk2.domain.model.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticButton
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticElevation
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticInput
import com.wordpress.swiateklukasz.gk2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSettingsScreen(
    projectId: Long,
    navController: NavController,
    projectDao: ProjectDao
) {
    val viewModel: ProjectSettingsViewModel = viewModel(
        factory = ProjectSettingsViewModel.Factory(projectId, projectDao)
    )
    val uiState by viewModel.uiState.collectAsState()

    ProjectSettingsContent(
        uiState = uiState,
        onBackClick = { navController.popBackStack() },
        onCoordinateSystemChange = viewModel::updateCoordinateSystem,
        onAngleUnitChange = viewModel::updateAngleUnit,
        onPrecisionChange = viewModel::updatePrecision,
        onSaveClick = viewModel::saveSettings,
        onResetSavedStatus = viewModel::resetSavedStatus
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSettingsContent(
    uiState: ProjectSettingsUiState,
    onBackClick: () -> Unit,
    onCoordinateSystemChange: (CoordinateSystem) -> Unit,
    onAngleUnitChange: (AngleUnit) -> Unit,
    onPrecisionChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onResetSavedStatus: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            snackbarHostState.showSnackbar("USTAWIENIA ZAPISANE")
            onResetSavedStatus()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        "USTAWIENIA PROJEKTU", 
                        style = MaterialTheme.typography.labelLarge, 
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator(color = GeodeticOrange)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(SpaceL)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SpaceL)
            ) {
                GeodeticCard(
                    elevation = GeodeticElevation.High,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(SpaceL)
                    ) {
                        // 1. UKŁAD WSPÓŁRZĘDNYCH
                        SettingsDropdown(
                            label = "Układ współrzędnych",
                            currentValue = uiState.coordinateSystem.name,
                            options = CoordinateSystem.entries.map { it.name },
                            onOptionSelected = { onCoordinateSystemChange(CoordinateSystem.valueOf(it)) }
                        )

                        // 2. JEDNOSTKA KĄTA
                        SettingsDropdown(
                            label = "Jednostka kąta",
                            currentValue = when(uiState.angleUnit) {
                                AngleUnit.GRAD -> "GRADY"
                                AngleUnit.DEG -> "STOPNIE"
                                AngleUnit.RAD -> "RADIANY"
                            },
                            options = listOf("GRADY", "STOPNIE", "RADIANY"),
                            onOptionSelected = { 
                                val unit = when(it) {
                                    "GRADY" -> AngleUnit.GRAD
                                    "STOPNIE" -> AngleUnit.DEG
                                    "RADIANY" -> AngleUnit.RAD
                                    else -> AngleUnit.GRAD
                                }
                                onAngleUnitChange(unit)
                            }
                        )

                        // 3. PRECYZJA
                        GeodeticInput(
                            value = uiState.precision,
                            onValueChange = onPrecisionChange,
                            label = "Miejsca po przecinku (0-6)",
                            placeholder = "3"
                        )
                    }
                }

                // 4. PODGLĄD
                Text(
                    text = "PODGLĄD",
                    style = MaterialTheme.typography.labelSmall,
                    color = GeodeticOrange,
                    modifier = Modifier.padding(top = SpaceM)
                )

                GeodeticCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(SpaceM)
                    ) {
                        val currentPrecision = uiState.precision.toIntOrNull() ?: 3
                        val sampleX = 1234.56789
                        val sampleY = 9876.54321
                        val sampleAngle = 123.456789

                        PreviewItem(
                            label = "Współrzędna X",
                            value = "${PrecisionFormatter.format(sampleX, currentPrecision)} m"
                        )
                        PreviewItem(
                            label = "Współrzędna Y",
                            value = "${PrecisionFormatter.format(sampleY, currentPrecision)} m"
                        )
                        PreviewItem(
                            label = "Przykładowy kąt",
                            value = "${PrecisionFormatter.format(sampleAngle, currentPrecision)} ${uiState.angleUnit.label}"
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                GeodeticButton(
                    text = "ZAPISZ USTAWIENIA",
                    onClick = onSaveClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProjectSettingsPreview() {
    GK2Theme {
        ProjectSettingsContent(
            uiState = ProjectSettingsUiState(
                coordinateSystem = CoordinateSystem.PL2000,
                angleUnit = AngleUnit.GRAD,
                precision = "3",
                isLoading = false
            ),
            onBackClick = {},
            onCoordinateSystemChange = {},
            onAngleUnitChange = {},
            onPrecisionChange = {},
            onSaveClick = {},
            onResetSavedStatus = {}
        )
    }
}

@Composable
private fun PreviewItem(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDropdown(
    label: String,
    currentValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        GeodeticInput(
            value = currentValue,
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
