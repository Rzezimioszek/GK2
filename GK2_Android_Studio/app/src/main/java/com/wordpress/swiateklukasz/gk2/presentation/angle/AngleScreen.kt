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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kąt z trzech punktów", fontWeight = FontWeight.Bold) },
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
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                            text = "Wybierz punkty",
                            style = MaterialTheme.typography.titleMedium,
                            color = GeodeticOrange
                        )

                        AnglePointDropdown(
                            label = "Lewe ramię (L)",
                            points = uiState.points,
                            selectedPoint = uiState.selectedLeft,
                            onPointSelected = { viewModel.onLeftSelected(it) }
                        )

                        AnglePointDropdown(
                            label = "Wierzchołek (S)",
                            points = uiState.points,
                            selectedPoint = uiState.selectedVertex,
                            onPointSelected = { viewModel.onVertexSelected(it) }
                        )

                        AnglePointDropdown(
                            label = "Prawe ramię (P)",
                            points = uiState.points,
                            selectedPoint = uiState.selectedRight,
                            onPointSelected = { viewModel.onRightSelected(it) }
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
                }

                if (uiState.angleGrads != null) {
                    GeodeticCard(
                        elevation = GeodeticElevation.High
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Wynik obliczeń",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = GeodeticOrange
                            )

                            ResultRow(label = "Kąt [grad]", value = String.format(Locale.US, "%.4f g", uiState.angleGrads))
                            ResultRow(label = "Kąt [stopnie]", value = String.format(Locale.US, "%.4f °", uiState.angleDegrees))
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
fun AnglePointDropdown(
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
                    text = { Text(point.name) },
                    onClick = {
                        onPointSelected(point)
                        expanded = false
                    }
                )
            }
        }
    }
}
