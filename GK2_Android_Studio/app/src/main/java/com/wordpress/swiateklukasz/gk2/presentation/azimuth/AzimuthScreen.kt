package com.wordpress.swiateklukasz.gk2.presentation.azimuth

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MenuAnchorType
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodesyCanvas
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalSurfaceLow

private val OrangeAccent = Color(0xFFFF9800)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzimuthScreen(
    projectId: Long,
    pointDao: PointDao,
    viewModel: AzimuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddPointDialog by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    if (showAddPointDialog) {
        AddPointDialog(
            projectId = projectId,
            pointDao = pointDao,
            onDismiss = { showAddPointDialog = false },
            onSuccess = { showAddPointDialog = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kalkulator Azymutu", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PointDropdownCard(
                        title = "Punkt A",
                        selectedPoint = uiState.selectedPointA,
                        availablePoints = uiState.availablePoints,
                        onPointSelected = { viewModel.onPointASelected(it) },
                        onAddNewPoint = { showAddPointDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    PointDropdownCard(
                        title = "Punkt B",
                        selectedPoint = uiState.selectedPointB,
                        availablePoints = uiState.availablePoints,
                        onPointSelected = { viewModel.onPointBSelected(it) },
                        onAddNewPoint = { showAddPointDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                PointDropdownCard(
                    title = "Punkt A",
                    selectedPoint = uiState.selectedPointA,
                    availablePoints = uiState.availablePoints,
                    onPointSelected = { viewModel.onPointASelected(it) },
                    onAddNewPoint = { showAddPointDialog = true }
                )
                PointDropdownCard(
                    title = "Punkt B",
                    selectedPoint = uiState.selectedPointB,
                    availablePoints = uiState.availablePoints,
                    onPointSelected = { viewModel.onPointBSelected(it) },
                    onAddNewPoint = { showAddPointDialog = false }
                )
            }

            // WIZUALIZACJA
            if (uiState.visualization.basePoints.isNotEmpty()) {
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
                        lines = uiState.visualization.lines
                    )
                }
            }

            ResultCard(
                resultText = uiState.resultText,
                errorMessage = uiState.errorMessage
            )

            ActionButtons(
                onCalculate = { viewModel.calculate() },
                isValid = uiState.selectedPointA != null && uiState.selectedPointB != null
            )
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointDropdownCard(
    title: String,
    selectedPoint: GeoPoint?,
    availablePoints: List<GeoPoint>,
    onPointSelected: (GeoPoint) -> Unit,
    onAddNewPoint: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(15f, 15f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    } else {
        Modifier.blur(10.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .then(glassModifier)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OrangeAccent)
                
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedPoint?.let { "${it.name} (${it.x}, ${it.y})" } ?: "Wybierz punkt",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        availablePoints.forEach { point ->
                            DropdownMenuItem(
                                text = { Text("${point.name} (X: ${point.x}, Y: ${point.y})") },
                                onClick = {
                                    onPointSelected(point)
                                    expanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("➕ Dodaj nowy punkt", color = OrangeAccent, fontWeight = FontWeight.Bold) },
                            onClick = {
                                onAddNewPoint()
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultCard(resultText: String, errorMessage: String?) {
    if (resultText.isNotEmpty() || errorMessage != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                } else {
                    Text(resultText, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
fun ActionButtons(onCalculate: () -> Unit, isValid: Boolean) {
    Button(
        onClick = onCalculate,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        enabled = isValid,
        colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("OBLICZ", fontWeight = FontWeight.Bold)
    }
}
