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
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val database = com.wordpress.swiateklukasz.gk2.data.local.AppDatabase.getDatabase(androidx.compose.ui.platform.LocalContext.current)
    val viewModel: LinearIntersectionViewModel = viewModel(
        factory = LinearIntersectionViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
    )
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wcięcie Liniowe", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                            text = "Dane wejściowe",
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange
                        )

                        LinearPointDropdown(
                            label = "Punkt A",
                            points = uiState.points,
                            selectedPoint = uiState.selectedPointA,
                            onPointSelected = { viewModel.onPointASelected(it) }
                        )

                        GeodeticInput(
                            value = uiState.distanceA,
                            onValueChange = { viewModel.onDistanceAChanged(it) },
                            label = "Odległość od A [m]",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearPointDropdown(
                            label = "Punkt B",
                            points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                            selectedPoint = uiState.selectedPointB,
                            onPointSelected = { viewModel.onPointBSelected(it) }
                        )

                        GeodeticInput(
                            value = uiState.distanceB,
                            onValueChange = { viewModel.onDistanceBChanged(it) },
                            label = "Odległość od B [m]",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        uiState.errorMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                        }

                        GeodeticButton(
                            text = "OBLICZ",
                            onClick = { viewModel.calculate() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Wyniki
                uiState.possibleResults.forEachIndexed { index, point ->
                    ResultCard(
                        title = "Rozwiązanie ${index + 1}",
                        point = point,
                        onSave = { name ->
                            viewModel.savePoint(point, name)
                            navController.popBackStack()
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ResultCard(
    title: String,
    point: GeoPoint,
    onSave: (String) -> Unit
) {
    var pointName by remember { mutableStateOf("") }

    GeodeticCard(
        elevation = GeodeticElevation.High
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GeodeticOrange
            )

            ResultRow(label = "X [N]", value = String.format("%.3f", point.x))
            ResultRow(label = "Y [E]", value = String.format("%.3f", point.y))

            Spacer(modifier = Modifier.height(8.dp))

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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearPointDropdown(
    label: String,
    points: List<GeoPoint>,
    selectedPoint: GeoPoint?,
    onPointSelected: (GeoPoint) -> Unit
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
                    text = { Text("${point.name} (X:${String.format("%.2f", point.x)}, Y:${String.format("%.2f", point.y)})") },
                    onClick = {
                        onPointSelected(point)
                        expanded = false
                    }
                )
            }
        }
    }
}

