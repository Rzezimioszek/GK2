package com.wordpress.swiateklukasz.gk2.feature.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.feature.scicalc.CalculatorIcon
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.GK2Theme
import com.wordpress.swiateklukasz.gk2.ui.displayName
import com.wordpress.swiateklukasz.gk2.ui.formatDate
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit

@Composable
fun ProjectListScreen(
    onOpenProject: (Project) -> Unit,
    onOpenScientific: () -> Unit = {},
    onOpenLocator: () -> Unit = {},
    viewModel: ProjectListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preparingDemo by viewModel.preparingDemo.collectAsStateWithLifecycle()
    ProjectListContent(
        uiState = uiState,
        onOpenProject = onOpenProject,
        onCreateProject = viewModel::createProject,
        onDeleteProject = { viewModel.deleteProject(it.id) },
        onOpenDemo = { viewModel.openDemo(onOpenProject) },
        preparingDemo = preparingDemo,
        onOpenScientific = onOpenScientific,
        onOpenLocator = onOpenLocator,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProjectListContent(
    uiState: ProjectListUiState,
    onOpenProject: (Project) -> Unit,
    onCreateProject: (String) -> Unit,
    onDeleteProject: (Project) -> Unit,
    onOpenDemo: () -> Unit = {},
    preparingDemo: Boolean = false,
    onOpenScientific: () -> Unit = {},
    onOpenLocator: () -> Unit = {},
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var projectToDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Projekty") },
                actions = {
                    IconButton(onClick = onOpenLocator) {
                        Icon(Icons.Default.Search, contentDescription = "Lokalizator adresów i działek")
                    }
                    IconButton(onClick = onOpenScientific) {
                        Icon(CalculatorIcon, contentDescription = "Kalkulator naukowy")
                    }
                    TextButton(onClick = onOpenDemo, enabled = !preparingDemo) {
                        Text(if (preparingDemo) "Przygotowuję…" else "Projekt przykładowy")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nowy projekt") },
            )
        },
    ) { padding ->
        when (uiState) {
            ProjectListUiState.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is ProjectListUiState.Ready -> if (uiState.projects.isEmpty()) {
                EmptyState(Modifier.fillMaxSize().padding(padding), onOpenDemo, preparingDemo)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 88.dp, // miejsce na FAB
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.projects, key = { it.id }) { project ->
                        ProjectCard(
                            project = project,
                            onClick = { onOpenProject(project) },
                            onDelete = { projectToDelete = project.id },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateProject(name)
                showCreateDialog = false
            },
        )
    }

    val deleting = (uiState as? ProjectListUiState.Ready)?.projects?.firstOrNull { it.id == projectToDelete }
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("Usunąć projekt?") },
            text = { Text("Projekt „${deleting.name}” zostanie trwale usunięty razem z punktami i historią obliczeń.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProject(deleting)
                    projectToDelete = null
                }) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { projectToDelete = null }) { Text("Anuluj") } },
        )
    }
}

@Composable
private fun ProjectCard(project: Project, onClick: () -> Unit, onDelete: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Kąty: ${project.angleUnit.displayName} · zmieniony " +
                        formatDate(project.updatedAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Usuń projekt ${project.name}")
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, onOpenDemo: () -> Unit = {}, preparingDemo: Boolean = false) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Brak projektów", style = MaterialTheme.typography.titleLarge)
        Text(
            "Projekt grupuje punkty, obliczenia i ustawienia jednostek. Utwórz pierwszy, żeby zacząć.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(onClick = onOpenDemo, enabled = !preparingDemo, modifier = Modifier.padding(top = 24.dp)) {
            Text(if (preparingDemo) "Przygotowuję…" else "Otwórz projekt przykładowy")
        }
        Text(
            "Ryczów (PL-2000): osnowa, działka 844/34 z ULDK i przykłady obliczeń w historii.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun CreateProjectDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nowy projekt") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nazwa") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text("Utwórz") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

@Preview(showBackground = true)
@Composable
private fun ProjectListPreview() {
    GK2Theme {
        ProjectListContent(
            uiState = ProjectListUiState.Ready(
                listOf(
                    Project(1, "Działka 123/4 Wólka", AngleUnit.GRAD, 3, 0, 1_765_000_000_000),
                    Project(2, "Tyczenie budynku", AngleUnit.DEG, 2, 0, 1_765_500_000_000),
                ),
            ),
            onOpenProject = {}, onCreateProject = {}, onDeleteProject = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProjectListEmptyPreview() {
    GK2Theme {
        ProjectListContent(ProjectListUiState.Ready(emptyList()), {}, {}, {})
    }
}
