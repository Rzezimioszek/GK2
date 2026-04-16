package com.wordpress.swiateklukasz.gk2.presentation.angular_intersection

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalBase
import com.wordpress.swiateklukasz.gk2.ui.theme.CharcoalSurfaceLow
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngularIntersectionScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val viewModel: AngularIntersectionViewModel = viewModel(
        factory = AngularIntersectionViewModel.Factory(projectId, pointDao)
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
            delay(2000) // Daj czas na zobaczenie wizualizacji
            navController.popBackStack()
        }
    }

    Scaffold(
        containerColor = CharcoalBase,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wcięcie Kątowe", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPointDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Dodaj punkt", tint = Color(0xFFFF9800))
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
            GlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Hausbrandt (cotangensy)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF9800)
                    )

                    AngularPointDropdown(
                        label = "Punkt A",
                        points = uiState.points,
                        selectedPoint = uiState.selectedA,
                        onPointSelected = { viewModel.onPointASelected(it) }
                    )

                    OutlinedTextField(
                        value = uiState.alpha,
                        onValueChange = { viewModel.onAlphaChanged(it) },
                        label = { Text("Kąt Alpha [grad]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                    AngularPointDropdown(
                        label = "Punkt B",
                        points = uiState.points,
                        selectedPoint = uiState.selectedB,
                        onPointSelected = { viewModel.onPointBSelected(it) }
                    )

                    OutlinedTextField(
                        value = uiState.beta,
                        onValueChange = { viewModel.onBetaChanged(it) },
                        label = { Text("Kąt Beta [grad]") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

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
                }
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
                        resultPoints = uiState.visualization.resultPoints,
                        lines = uiState.visualization.lines,
                        highlightedPoints = uiState.visualization.resultPoints
                    )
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

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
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
