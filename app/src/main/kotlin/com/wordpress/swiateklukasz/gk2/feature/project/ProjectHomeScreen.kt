package com.wordpress.swiateklukasz.gk2.feature.project

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfOptions
import com.wordpress.swiateklukasz.gk2.core.data.io.PointExportFormat
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportReport
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorsTab
import com.wordpress.swiateklukasz.gk2.feature.calc.nextName
import com.wordpress.swiateklukasz.gk2.feature.history.HistoryDetailSheet
import com.wordpress.swiateklukasz.gk2.feature.history.HistoryTab
import com.wordpress.swiateklukasz.gk2.feature.points.ExportDialog
import com.wordpress.swiateklukasz.gk2.feature.points.ImportOptionsDialog
import com.wordpress.swiateklukasz.gk2.feature.points.ImportReportDialog
import com.wordpress.swiateklukasz.gk2.feature.points.PointEditorSheet
import com.wordpress.swiateklukasz.gk2.feature.points.PointsTab
import com.wordpress.swiateklukasz.gk2.feature.map.MapTab
import com.wordpress.swiateklukasz.gk2.feature.sketch.SketchTab
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.displayName
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultExportDialog
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultExportFormat

enum class ProjectTab(val label: String, val icon: ImageVector) {
    Points("Punkty", Icons.Default.Place),
    Calculations("Obliczenia", Icons.Default.Build),
    Map("Mapa", Icons.Default.LocationOn),
    Sketch("Szkic", Icons.AutoMirrored.Filled.List),
    History("Historia", Icons.Default.DateRange),
}

/**
 * Ekran projektu: Punkty / Obliczenia / Szkic / Historia.
 * Telefon — dolny pasek nawigacji, ekran ≥ 600 dp (tablet, poziomo) — pasek boczny.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectHomeScreen(
    projectId: Long,
    initialName: String,
    onBack: () -> Unit,
    onOpenCalculator: (CalculatorType) -> Unit,
    onOpenScientific: () -> Unit = {},
    onOpenGnss: () -> Unit = {},
    onOpenLocator: () -> Unit = {},
    onOpenGuide: (pointId: Long?) -> Unit = {},
) {
    val viewModel = hiltViewModel<ProjectViewModel, ProjectViewModel.Factory>(
        key = "project-$projectId",
        creationCallback = { it.create(projectId) },
    )
    val project by viewModel.project.collectAsStateWithLifecycle()
    val allPoints by viewModel.allPoints.collectAsStateWithLifecycle()
    val visiblePoints by viewModel.visiblePoints.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tab by rememberSaveable { mutableStateOf(ProjectTab.Points) }
    var editingPointId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creatingPoint by rememberSaveable { mutableStateOf(false) }
    var gpsPrefill by rememberSaveable { mutableStateOf<List<Double>?>(null) }
    var prefillCode by rememberSaveable { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var exportOpen by rememberSaveable { mutableStateOf(false) }
    var pendingImport by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportFormat by rememberSaveable { mutableStateOf<PointExportFormat?>(null) }
    // Opcje DXF czekające na wybór pliku: skala i przełączniki (lista prostych wartości przetrwa zamknięcie procesu).
    var pendingDxf by rememberSaveable { mutableStateOf(DxfOptions().toSaved()) }
    var importResult by remember { mutableStateOf<Pair<String?, ImportReport>?>(null) }
    var openedCalculationId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Eksport wyników: otwarte okno (−1 = cała historia, inaczej id obliczenia) i wybór czekający na plik.
    var resultExportFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingResultFormat by rememberSaveable { mutableStateOf<ResultExportFormat?>(null) }
    var pendingResultFor by rememberSaveable { mutableStateOf<Long?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri.toString()
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val format = pendingExportFormat
        if (uri != null && format != null) viewModel.exportTo(uri, format, pendingDxf.toDxfOptions())
        pendingExportFormat = null
    }

    val resultExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val format = pendingResultFormat
        if (uri != null && format != null) viewModel.exportResultsTo(uri, format, pendingResultFor?.takeIf { it >= 0 })
        pendingResultFormat = null
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProjectEvent.Message -> snackbar.showSnackbar(event.text)
                is ProjectEvent.ImportFinished -> importResult = event.fileName to event.report
                is ProjectEvent.Share -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, event.title))
                }
            }
        }
    }

    val unit = project?.angleUnit ?: AngleUnit.GRAD
    val precision = project?.precision ?: 3

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(project?.name ?: initialName, maxLines = 1)
                            Text(
                                (project?.coordinateSystem?.label ?: "układ lokalny") + " · kąty: ${unit.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
                    },
                    actions = {
                        IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Default.Settings, contentDescription = "Ustawienia projektu") }
                        if (tab == ProjectTab.History && !history.isNullOrEmpty()) {
                            IconButton(onClick = { resultExportFor = -1L }) {
                                Icon(Icons.Default.Share, contentDescription = "Eksport wyników (CSV, PDF)")
                            }
                        }
                        if (tab == ProjectTab.Points) {
                            Box {
                                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Więcej") }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(text = { Text("Import z pliku…") }, onClick = {
                                        menuOpen = false
                                        importLauncher.launch(arrayOf("text/*", "application/octet-stream", "application/vnd.ms-excel", "*/*"))
                                    })
                                    DropdownMenuItem(
                                        text = { Text("Eksport…") },
                                        enabled = !allPoints.isNullOrEmpty(),
                                        onClick = {
                                            menuOpen = false
                                            exportOpen = true
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!wide) {
                    NavigationBar {
                        ProjectTab.entries.forEach { item ->
                            NavigationBarItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (tab == ProjectTab.Points && project != null) {
                    FloatingActionButton(onClick = { creatingPoint = true }) { Icon(Icons.Default.Add, contentDescription = "Dodaj punkt") }
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                if (wide) {
                    NavigationRail {
                        ProjectTab.entries.forEach { item ->
                            NavigationRailItem(
                                selected = tab == item,
                                onClick = { tab = item },
                                icon = { Icon(item.icon, contentDescription = null) },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
                val inner = PaddingValues(bottom = padding.calculateBottomPadding() + if (tab == ProjectTab.Points) 80.dp else 0.dp)
                Box(Modifier.weight(1f).fillMaxSize()) {
                    if (project == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        when (tab) {
                            ProjectTab.Points -> PointsTab(
                                points = visiblePoints,
                                totalCount = allPoints?.size ?: 0,
                                query = query,
                                onQueryChange = viewModel::setQuery,
                                precision = precision,
                                onOpen = { editingPointId = it.id },
                                contentPadding = inner,
                            )
                            ProjectTab.Calculations -> CalculatorsTab(onOpenCalculator, inner, onOpenScientific, onOpenGnss, onOpenLocator, onOpenGuide = { onOpenGuide(null) })
                            ProjectTab.Map -> Box(Modifier.padding(inner)) {
                                MapTab(
                                    projectId, allPoints.orEmpty(), project?.coordinateSystem, precision,
                                    onOpenSettings = { settingsOpen = true },
                                    onAddPoint = { c, code ->
                                        gpsPrefill = listOf(c.x, c.y)
                                        prefillCode = code
                                        creatingPoint = true
                                    },
                                    onGuide = { onOpenGuide(it) },
                                )
                            }
                            ProjectTab.Sketch -> Box(Modifier.padding(inner)) { SketchTab(allPoints.orEmpty()) }
                            ProjectTab.History -> HistoryTab(history, { openedCalculationId = it.id }, inner)
                        }
                    }
                }
            }
        }
    }

    val editing = allPoints?.firstOrNull { it.id == editingPointId }
    if (creatingPoint || editing != null) {
        PointEditorSheet(
            point = editing,
            suggestedName = nextName(allPoints.orEmpty().mapTo(HashSet()) { it.name }),
            precision = precision,
            prefill = gpsPrefill?.let { (x, y) -> PointDraft(name = "", x = x, y = y, code = prefillCode) },
            onDismiss = {
                creatingPoint = false
                editingPointId = null
                gpsPrefill = null
                prefillCode = null
            },
            onSave = { draft, onResult -> viewModel.savePoint(editing?.id, draft, onResult) },
            onDelete = viewModel::deletePoint,
            onGuide = { point ->
                editingPointId = null
                onOpenGuide(point.id)
            },
        )
    }

    pendingImport?.let { uriText ->
        val uri = android.net.Uri.parse(uriText)
        val fileName = remember(uriText) { runCatching { context.contentResolver.query(uri, null, null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(c.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)) else null } }.getOrNull() }
        var text by remember(uriText) { mutableStateOf<String?>(null) }
        LaunchedEffect(uriText) {
            text = viewModel.readImportFile(uri)
            if (text == null) pendingImport = null
        }
        ImportOptionsDialog(
            fileName = fileName,
            text = text,
            precision = precision,
            onDismiss = { pendingImport = null },
            onConfirm = { order, policy ->
                pendingImport = null
                text?.let { viewModel.importText(it, fileName, order, policy) }
            },
        )
    }
    importResult?.let { (name, report) -> ImportReportDialog(name, report) { importResult = null } }

    if (exportOpen) {
        ExportDialog(
            pointCount = allPoints?.size ?: 0,
            onDismiss = { exportOpen = false },
            polygonCount = remember(history) { viewModel.dxfPolygonCount() },
            contourInterval = remember(history) { viewModel.lastContours()?.interval },
            onSaveAs = { format, dxf ->
                exportOpen = false
                pendingExportFormat = format
                pendingDxf = dxf.toSaved()
                exportLauncher.launch(viewModel.exportFileName(format))
            },
            onShare = { format, dxf ->
                exportOpen = false
                viewModel.share(format, dxf)
            },
        )
    }

    val current = project
    if (settingsOpen && current != null) {
        ProjectSettingsDialog(
            current,
            suggestedSystem = remember(allPoints) {
                CoordinateSystem.guess(allPoints.orEmpty().map { Coordinates(it.x, it.y) })
            },
            onDismiss = { settingsOpen = false },
        ) { name, newUnit, newPrecision, system ->
            viewModel.updateSettings(name, newUnit, newPrecision, system)
            settingsOpen = false
        }
    }

    val opened: Calculation? = history?.firstOrNull { it.id == openedCalculationId }
    if (opened != null) {
        HistoryDetailSheet(
            calculation = opened,
            unit = unit,
            precision = precision,
            onDismiss = { openedCalculationId = null },
            onVerify = { onResult -> viewModel.verifyCalculation(opened, onResult) },
            onDelete = {
                openedCalculationId = null
                viewModel.deleteCalculation(opened)
            },
            onExport = { resultExportFor = opened.id },
        )
    }

    resultExportFor?.let { target ->
        val single = target.takeIf { it >= 0 }
        ResultExportDialog(
            title = if (single != null) "Eksport obliczenia" else "Eksport wyników (${history?.size ?: 0})",
            onDismiss = { resultExportFor = null },
            onSaveAs = { format ->
                resultExportFor = null
                pendingResultFormat = format
                pendingResultFor = target
                resultExportLauncher.launch(viewModel.resultsFileName(format, single))
            },
            onShare = { format ->
                resultExportFor = null
                viewModel.shareResults(format, single)
            },
        )
    }
}

private fun DxfOptions.toSaved(): List<Int> =
    listOf(scale) + listOf(heights, codes, polygons, contours).map { if (it) 1 else 0 }

private fun List<Int>.toDxfOptions() = DxfOptions(this[0], this[1] == 1, this[2] == 1, this[3] == 1, this[4] == 1)

@Composable
fun ProjectSettingsDialog(
    project: Project,
    suggestedSystem: CoordinateSystem?,
    onDismiss: () -> Unit,
    onSave: (String, AngleUnit, Int, CoordinateSystem?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(project.name) }
    var unit by rememberSaveable { mutableStateOf(project.angleUnit) }
    var precision by rememberSaveable { mutableIntStateOf(project.precision) }
    var system by rememberSaveable { mutableStateOf(project.coordinateSystem) }
    var systemMenu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ustawienia projektu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nazwa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Jednostka kątów", style = MaterialTheme.typography.labelLarge)
                ChoiceRow(AngleUnit.entries.map { it to it.displayName }, unit, { unit = it })
                Text("Miejsca po przecinku (współrzędne, długości)", style = MaterialTheme.typography.labelLarge)
                ChoiceRow((0..4).map { it to it.toString() }, precision.coerceIn(0, 4), { precision = it })
                Text("Układ współrzędnych", style = MaterialTheme.typography.labelLarge)
                Box {
                    OutlinedButton(onClick = { systemMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(system?.label ?: "Lokalny (bez mapy)", Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = systemMenu, onDismissRequest = { systemMenu = false }) {
                        (listOf<CoordinateSystem?>(null) + CoordinateSystem.entries).forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option?.label ?: "Lokalny (bez mapy)") },
                                onClick = {
                                    system = option
                                    systemMenu = false
                                },
                            )
                        }
                    }
                }
                if (suggestedSystem != null && suggestedSystem != system) {
                    TextButton(onClick = { system = suggestedSystem }) {
                        Text("Współrzędne punktów pasują do: ${suggestedSystem.label} — ustaw")
                    }
                }
                Text(
                    "Układ służy do mapy i eksportu GeoJSON (WGS84). Nie zmienia współrzędnych punktów.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, unit, precision, system) }, enabled = name.isNotBlank()) { Text("Zapisz") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}
