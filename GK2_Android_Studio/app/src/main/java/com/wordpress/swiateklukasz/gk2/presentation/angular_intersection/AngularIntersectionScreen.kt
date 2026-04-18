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
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wcięcie Kątowe", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPointDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Dodaj punkt", tint = GeodeticOrange)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // WIZUALIZACJA
            CalculationVisualizationCard(
                visualization = uiState.visualization,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            )

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GeodeticCard(
                    elevation = GeodeticElevation.High
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Hausbrandt (cotangensy)",
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange
                        )

                        AngularPointDropdown(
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

                        AngularPointDropdown(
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
                }

                // Wynik
                uiState.resultPoint?.let { result ->
                    GeodeticCard(
                        elevation = GeodeticElevation.High
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngularPointDropdown(
    label: String,
    points: List<GeoPoint>,
    selectedPoint: GeoPoint?,
    onPointSelected: (GeoPoint) -> Unit,
    onAddPointClicked: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        GeodeticInput(
            value = selectedPoint?.name ?: "Wybierz punkt",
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
            points.forEach { point ->
                DropdownMenuItem(
                    text = { Text(point.name) },
                    onClick = {
                        onPointSelected(point)
                        expanded = false
                    }
                )
            }
            if (points.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            DropdownMenuItem(
                text = { Text("➕ Dodaj nowy punkt", color = GeodeticOrange, fontWeight = FontWeight.Bold) },
                onClick = {
                    expanded = false
                    onAddPointClicked()
                }
            )
        }
    }
}

