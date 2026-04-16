package com.wordpress.swiateklukasz.gk2.presentation.polar

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodesyCanvas
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalSurfaceLow
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolarScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val viewModel: PolarViewModel = viewModel(
        factory = PolarViewModel.Factory(projectId, pointDao)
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

    Scaffold(
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Metoda Biegunowa", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPointDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Przełącznik trybu
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.mode == PolarMode.CLASSIC,
                    onClick = { viewModel.onModeChanged(PolarMode.CLASSIC) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Klasyczna")
                }
                SegmentedButton(
                    selected = uiState.mode == PolarMode.WITH_REFERENCE,
                    onClick = { viewModel.onModeChanged(PolarMode.WITH_REFERENCE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Z nawiązaniem")
                }
            }

            GlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (uiState.mode == PolarMode.CLASSIC) "Dane: Tryb klasyczny" else "Dane: Z nawiązaniem",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF9800)
                    )

                    PointDropdown(
                        label = "Punkt stanowiska",
                        points = uiState.points,
                        selectedPoint = uiState.selectedPoint,
                        onPointSelected = { viewModel.onPointSelected(it) },
                        onAddPointClicked = { showAddPointDialog = true }
                    )

                    if (uiState.mode == PolarMode.WITH_REFERENCE) {
                        PointDropdown(
                            label = "Punkt nawiązania",
                            points = uiState.points.filter { it.id != uiState.selectedPoint?.id },
                            selectedPoint = uiState.referencePoint,
                            onPointSelected = { viewModel.onReferencePointSelected(it) },
                            onAddPointClicked = { showAddPointDialog = true }
                        )

                        OutlinedTextField(
                            value = uiState.angle,
                            onValueChange = { viewModel.onAngleChanged(it) },
                            label = { Text("Kąt [g]") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    } else {
                        OutlinedTextField(
                            value = uiState.azimuth,
                            onValueChange = { viewModel.onAzimuthChanged(it) },
                            label = { Text("Azymut [g]") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = uiState.distance,
                        onValueChange = { viewModel.onDistanceChanged(it) },
                        label = { Text("Odległość [m]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.newPointName,
                        onValueChange = { viewModel.onNewPointNameChanged(it) },
                        label = { Text("Nazwa nowego punktu") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                    }

                    Button(
                        onClick = { viewModel.calculateAndSave() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GeodeticOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("OBLICZ I ZAPISZ", fontWeight = FontWeight.Bold, color = CharcoalBase)
                    }

                    // Przycisk szybkiego dodawania punktu
                    TextButton(
                        onClick = { showAddPointDialog = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("DODAJ NOWY PUNKT OSNOWY", color = GeodeticOrange)
                    }
                }
            }

            // WIZUALIZACJA
            if (uiState.visualization.basePoints.isNotEmpty() || uiState.visualization.resultPoints.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CharcoalSurfaceLow)
                        .padding(16.dp)
                ) {
                    GeodesyCanvas(
                        points = uiState.visualization.basePoints,
                        resultPoints = uiState.visualization.resultPoints,
                        lines = uiState.visualization.lines,
                        highlightedPoints = uiState.visualization.resultPoints
                    )
                }
            }

            // Wynik
            uiState.resultPoint?.let { result ->
                GlassCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Wynik: ${result.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        )
                        ResultRow(label = "X [N]:", value = String.format("%.3f", result.x))
                        ResultRow(label = "Y [E]:", value = String.format("%.3f", result.y))
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointDropdown(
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
        OutlinedTextField(
            value = selectedPoint?.name ?: "Wybierz punkt",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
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
            if (points.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            DropdownMenuItem(
                text = { Text("➕ Dodaj nowy punkt", color = Color(0xFFFF9800), fontWeight = FontWeight.Bold) },
                onClick = {
                    expanded = false
                    onAddPointClicked()
                }
            )
        }
    }
}

@Composable
fun GlassCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = android.graphics.RenderEffect.createBlurEffect(
                    20f, 20f, android.graphics.Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } else {
            Modifier.blur(10.dp)
        }

        Spacer(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
        )

        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            content()
        }
    }
}

@Composable
fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}
