package com.wordpress.swiateklukasz.gk2.presentation.linear_intersection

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
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalSurfaceLow
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinearIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val viewModel: LinearIntersectionViewModel = viewModel(
        factory = LinearIntersectionViewModel.Factory(projectId, pointDao)
    )
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wcięcie Liniowe", fontWeight = FontWeight.Bold) },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Dane wejściowe",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF9800)
                    )

                    PointDropdown(
                        label = "Punkt A",
                        points = uiState.points,
                        selectedPoint = uiState.selectedPointA,
                        onPointSelected = { viewModel.onPointASelected(it) }
                    )

                    OutlinedTextField(
                        value = uiState.distanceA,
                        onValueChange = { viewModel.onDistanceAChanged(it) },
                        label = { Text("Odległość od A [m]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    PointDropdown(
                        label = "Punkt B",
                        points = uiState.points.filter { it.id != uiState.selectedPointA?.id },
                        selectedPoint = uiState.selectedPointB,
                        onPointSelected = { viewModel.onPointBSelected(it) }
                    )

                    OutlinedTextField(
                        value = uiState.distanceB,
                        onValueChange = { viewModel.onDistanceBChanged(it) },
                        label = { Text("Odległość od B [m]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    uiState.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                    }

                    Button(
                        onClick = { viewModel.calculate() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GeodeticOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("OBLICZ", fontWeight = FontWeight.Bold, color = CharcoalBase)
                    }
                }
            }

            // Szkic geometryczny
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
                        resultPoints = uiState.visualization.resultPoints,
                        circles = uiState.visualization.circles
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
    }
}

@Composable
fun ResultCard(
    title: String,
    point: GeoPoint,
    onSave: (String) -> Unit
) {
    var pointName by remember { mutableStateOf("") }

    GlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GeodeticOrange
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("X [N]:", fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.7f))
                Text(String.format("%.3f", point.x), fontWeight = FontWeight.Bold, color = Color.White)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Y [E]:", fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.7f))
                Text(String.format("%.3f", point.y), fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = pointName,
                onValueChange = { pointName = it },
                label = { Text("Nazwa punktu") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = { if (pointName.isNotBlank()) onSave(pointName) },
                enabled = pointName.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GeodeticOrange),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("ZAPISZ TEN PUNKT", fontWeight = FontWeight.Bold, color = CharcoalBase)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointDropdown(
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
