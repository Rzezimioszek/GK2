package com.wordpress.swiateklukasz.gk2.presentation.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.data.local.ProjectEntity
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticButton
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticInput
import com.wordpress.swiateklukasz.gk2.presentation.components.TechnicalBadge
import com.wordpress.swiateklukasz.gk2.presentation.viewmodel.ProjectViewModel
import com.wordpress.swiateklukasz.gk2.ui.theme.GK2Theme
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange
import com.wordpress.swiateklukasz.gk2.ui.theme.SpaceM
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ProjectListScreen(
    viewModel: ProjectViewModel,
    fileExportService: FileImportService,
    onProjectClick: (ProjectEntity) -> Unit
) {
    val projects by viewModel.projects.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var projectToExport by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectToImport by remember { mutableStateOf<ProjectEntity?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                projectToImport?.let { project ->
                    val count = viewModel.importPoints(project.id, it, context)
                    snackbarHostState.showSnackbar("Zaimportowano $count punktów do projektu ${project.name}")
                    projectToImport = null
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            scope.launch {
                projectToExport?.let { project ->
                    val points = viewModel.getPointsForProject(project.id)
                    fileExportService.exportPointsToText(it, context, points)
                    snackbarHostState.showSnackbar("Eksport zakończony: ${project.name}_points.txt")
                    projectToExport = null
                }
            }
        }
    }

    ProjectListContent(
        projects = projects,
        snackbarHostState = snackbarHostState,
        onProjectClick = onProjectClick,
        onCreateProject = { viewModel.createProject(it) },
        onRenameProject = { id, name -> viewModel.renameProject(id, name) },
        onDeleteProject = { viewModel.deleteProject(it) },
        onExportClick = { project ->
            projectToExport = project
            exportLauncher.launch("${project.name}_points.txt")
        },
        onImportClick = { project ->
            projectToImport = project
            importLauncher.launch("*/*")
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListContent(
    projects: List<ProjectEntity>,
    snackbarHostState: SnackbarHostState,
    onProjectClick: (ProjectEntity) -> Unit,
    onCreateProject: (String) -> Unit,
    onRenameProject: (Long, String) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onExportClick: (ProjectEntity) -> Unit,
    onImportClick: (ProjectEntity) -> Unit
) {
    var showNameDialog by remember { mutableStateOf(false) }
    var projectToEdit by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectToDelete by remember { mutableStateOf<ProjectEntity?>(null) }
    var nameInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "REJESTR PROJEKTÓW", 
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold 
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = GeodeticOrange
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    projectToEdit = null
                    nameInput = ""
                    showNameDialog = true
                },
                containerColor = GeodeticOrange,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj projekt")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(SpaceM),
            verticalArrangement = Arrangement.spacedBy(SpaceM)
        ) {
            items(projects, key = { it.id }) { project ->
                ProjectItem(
                    project = project,
                    onClick = { onProjectClick(project) },
                    onRename = {
                        projectToEdit = project
                        nameInput = project.name
                        showNameDialog = true
                    },
                    onDelete = { projectToDelete = project },
                    onExport = { onExportClick(project) },
                    onImport = { onImportClick(project) }
                )
            }
        }
    }

    if (showNameDialog) {
        ProjectNameDialog(
            initialName = nameInput,
            isEdit = projectToEdit != null,
            onDismiss = { showNameDialog = false },
            onConfirm = { name ->
                if (projectToEdit == null) {
                    onCreateProject(name)
                } else {
                    onRenameProject(projectToEdit!!.id, name)
                }
                showNameDialog = false
            }
        )
    }

    projectToDelete?.let { project ->
        DeleteProjectDialog(
            projectName = project.name,
            onDismiss = { projectToDelete = null },
            onConfirm = {
                onDeleteProject(project.id)
                projectToDelete = null
                scope.launch {
                    snackbarHostState.showSnackbar("Projekt usunięty")
                }
            }
        )
    }
}

@Composable
fun ProjectItem(
    project: ProjectEntity,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    GeodeticCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name.uppercase(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                TechnicalBadge(text = dateFormatter.format(Date(project.updatedAt)))
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu projektu",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("OTWÓRZ") },
                        onClick = {
                            showMenu = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("ZMIEŃ NAZWĘ") },
                        onClick = {
                            showMenu = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("IMPORTUJ PUNKTY") },
                        onClick = {
                            showMenu = false
                            onImport()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("EKSPORTUJ PUNKTY") },
                        onClick = {
                            showMenu = false
                            onExport()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text("USUŃ", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectNameDialog(
    initialName: String,
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        title = {
            Text(
                text = if (isEdit) "ZMIEŃ NAZWĘ PROJEKTU" else "NOWY PROJEKT",
                style = MaterialTheme.typography.titleMedium,
                color = GeodeticOrange,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            GeodeticInput(
                value = name,
                onValueChange = { name = it },
                label = "NAZWA PROJEKTU",
                placeholder = "Wpisz nazwę...",
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            GeodeticButton(
                text = "ZAPISZ",
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    )
}

@Composable
fun DeleteProjectDialog(
    projectName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        title = {
            Text(
                "USUWANIE PROJEKTU",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                "Czy na pewno chcesz usunąć projekt \"${projectName.uppercase()}\"? Operacja spowoduje usunięcie wszystkich powiązanych punktów i jest nieodwracalna.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            GeodeticButton(
                text = "USUŃ",
                onClick = onConfirm
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun ProjectListPreview() {
    GK2Theme {
        ProjectListContent(
            projects = listOf(
                ProjectEntity(id = 1, name = "Projekt 1", createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()),
                ProjectEntity(id = 2, name = "Projekt 2", createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onProjectClick = {},
            onCreateProject = {},
            onRenameProject = { _, _ -> },
            onDeleteProject = {},
            onExportClick = {},
            onImportClick = {}
        )
    }
}
