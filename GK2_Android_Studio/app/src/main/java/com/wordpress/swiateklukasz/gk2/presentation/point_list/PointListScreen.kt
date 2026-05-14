package com.wordpress.swiateklukasz.gk2.presentation.point_list

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticElevation
import com.wordpress.swiateklukasz.gk2.presentation.map.MapViewContainer
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun PointListScreen(
    projectId: Long,
    navController: NavController,
    pointDao: PointDao,
    projectDao: ProjectDao
) {
    val context = LocalContext.current
    val fileImportService = remember { FileImportService(pointDao) }
    val viewModel: PointListViewModel = viewModel(
        factory = PointListViewModel.Factory(projectId, pointDao, projectDao, fileImportService)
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

    PointListContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBackClick = { navController.popBackStack() },
        onToggleViewMode = { viewModel.toggleViewMode() },
        onImportClick = { importLauncher.launch("*/*") },
        onExportClick = { exportLauncher.launch("export_${projectId}.txt") },
        onCopyClick = {
            val text = viewModel.getSelectedPointsFormatted()
            clipboardManager.setText(AnnotatedString(text))
            scope.launch { snackbarHostState.showSnackbar("SKOPIOWANO DO SCHOWKA") }
        },
        onPointClick = { viewModel.toggleSelection(it) },
        onClearSelection = { viewModel.clearSelection() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointListContent(
    uiState: PointListUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onToggleViewMode: () -> Unit,
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
    onCopyClick: () -> Unit,
    onPointClick: (String) -> Unit,
    onClearSelection: () -> Unit
) {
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
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleViewMode) {
                        Icon(
                            imageVector = if (uiState.isMapView) Icons.Default.Schema else Icons.Default.Map,
                            contentDescription = "Przełącz widok",
                            tint = GeodeticOrange
                        )
                    }
                    IconButton(onClick = onImportClick) {
                        Icon(Icons.Default.FileUpload, contentDescription = "Importuj", tint = GeodeticOrange)
                    }
                    IconButton(onClick = onExportClick) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Eksportuj", tint = GeodeticOrange)
                    }
                    if (uiState.selectedPointIds.isNotEmpty()) {
                        IconButton(onClick = onCopyClick) {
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
                    TextButton(onClick = onClearSelection) {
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
                itemsIndexed(uiState.points) { _, point ->
                    val isSelected = uiState.selectedPointIds.contains(point.id)
                    
                    GeodeticCard(
                        elevation = if (isSelected) GeodeticElevation.High else GeodeticElevation.Low,
                        onClick = { onPointClick(point.id) },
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
                                text = PrecisionFormatter.format(point.x, uiState.precision),
                                modifier = Modifier.weight(1.2f),
                                textAlign = TextAlign.End,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                            Text(
                                text = PrecisionFormatter.format(point.y, uiState.precision),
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

@Preview(showBackground = true)
@Composable
fun PointListPreview() {
    GK2Theme {
        PointListContent(
            uiState = PointListUiState(
                points = listOf(
                    GeoPoint(x = 100.0, y = 200.0, id = "1", name = "P1"),
                    GeoPoint(x = 150.0, y = 250.0, id = "2", name = "P2")
                ),
                precision = 3
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onToggleViewMode = {},
            onImportClick = {},
            onExportClick = {},
            onCopyClick = {},
            onPointClick = {},
            onClearSelection = {}
        )
    }
}
