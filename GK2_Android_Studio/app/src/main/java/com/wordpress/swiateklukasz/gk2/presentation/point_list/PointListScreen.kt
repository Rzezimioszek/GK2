package com.wordpress.swiateklukasz.gk2.presentation.point_list

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ContentCopy
import com.wordpress.swiateklukasz.gk2.presentation.map.MapViewContainer
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticElevation
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointListScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao
) {
    val context = LocalContext.current
    val fileImportService = remember { FileImportService(pointDao) }
    val viewModel: PointListViewModel = viewModel(
        factory = PointListViewModel.Factory(projectId, pointDao, fileImportService)
    )
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.importPoints(it, context) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let { viewModel.exportPoints(it, context) }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("BAZA PUNKTÓW", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleViewMode() }) {
                        Icon(
                            imageVector = if (uiState.isMapView) Icons.Default.Schema else Icons.Default.Map,
                            contentDescription = "Przełącz widok",
                            tint = GeodeticOrange
                        )
                    }
                    IconButton(onClick = { importLauncher.launch("*/*") }) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Importuj", tint = GeodeticOrange)
                    }
                    IconButton(onClick = { exportLauncher.launch("export_${projectId}.txt") }) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Eksportuj", tint = GeodeticOrange)
                    }
                    if (uiState.selectedPointIds.isNotEmpty()) {
                        IconButton(onClick = {
                            val text = viewModel.getSelectedPointsFormatted()
                            clipboardManager.setText(AnnotatedString(text))
                            scope.launch {
                                snackbarHostState.showSnackbar("SKOPIOWANO DO SCHOWKA")
                            }
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Kopiuj", tint = GeodeticOrange)
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // GÓRA - Szkic projektu / Mapa
            GeodeticCard(
                elevation = GeodeticElevation.High,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .padding(SpaceM)
            ) {
                if (uiState.isMapView) {
                    MapViewContainer(
                        points = uiState.wgsPoints,
                        visualizationData = VisualizationData(
                            basePoints = uiState.wgsPoints,
                            highlightedPoints = uiState.wgsPoints.filter { it.id in uiState.selectedPointIds }
                        ),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ProjectSketch(
                        points = uiState.points,
                        selectedPointIds = uiState.selectedPointIds,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // DÓŁ - Tabela punktów
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpaceL, vertical = SpaceS),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LISTA WSPÓŁRZĘDNYCH",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                if (uiState.selectedPointIds.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearSelection() }) {
                        Text(
                            "WYCZYŚĆ (${uiState.selectedPointIds.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = GeodeticOrange
                        )
                    }
                }
            }

            TableHeader()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = SpaceM),
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(SpaceXS)
            ) {
                itemsIndexed(uiState.points) { index, point ->
                    val isSelected = uiState.selectedPointIds.contains(point.id)
                    
                    GeodeticCard(
                        elevation = if (isSelected) GeodeticElevation.High else GeodeticElevation.Low,
                        onClick = { viewModel.toggleSelection(point.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = SpaceXS),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = point.name,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isSelected) GeodeticOrange else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "%.3f", point.x),
                                modifier = Modifier.weight(1.2f),
                                textAlign = TextAlign.End,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                            Text(
                                text = String.format(Locale.US, "%.3f", point.y),
                                modifier = Modifier.weight(1.2f),
                                textAlign = TextAlign.End,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SpaceXL, vertical = SpaceS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "NAZWA",
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = GeodeticOrange.copy(alpha = 0.8f)
        )
        Text(
            text = "X [N]",
            modifier = Modifier.weight(1.2f),
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = GeodeticOrange.copy(alpha = 0.8f)
        )
        Text(
            text = "Y [E]",
            modifier = Modifier.weight(1.2f),
            textAlign = TextAlign.End,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = GeodeticOrange.copy(alpha = 0.8f)
        )
    }
}


