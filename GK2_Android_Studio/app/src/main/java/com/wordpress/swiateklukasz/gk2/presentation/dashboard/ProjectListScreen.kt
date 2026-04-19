package com.wordpress.swiateklukasz.gk2.presentation.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.ProjectRepository
import com.wordpress.swiateklukasz.gk2.data.SessionManager
import com.wordpress.swiateklukasz.gk2.data.local.ProjectEntity
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    repository: ProjectRepository,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val projects by repository.getProjects().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("MOJE PROJEKTY", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = GeodeticOrange,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nowy projekt")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = SpaceM)
        ) {
            Spacer(modifier = Modifier.height(SpaceS))
            
            QuickStartButton(
                onClick = {
                    scope.launch {
                        repository.startQuickProject()
                        val newId = SessionManager.getCurrentProjectIdValue()
                        if (newId != null) {
                            navController.navigate("project_menu/$newId")
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(SpaceM))

            if (projects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Brak projektów. Stwórz nowy lub użyj Szybkiego Startu.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(SpaceS),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(projects, key = { it.id }) { project ->
                        val pointsCount by repository.getPointsCount(project.id).collectAsState(initial = 0)
                        ProjectCard(
                            project = project,
                            pointsCount = pointsCount,
                            onClick = {
                                navController.navigate("project_menu/${project.id}")
                            }
                        )
                    }
                }
            }
        }

        if (showCreateDialog) {
            CreateProjectDialog(
                onDismiss = { showCreateDialog = false },
                onConfirm = { name, desc ->
                    scope.launch {
                        repository.createProject(name, desc)
                        showCreateDialog = false
                    }
                }
            )
        }
    }
}

@Composable
fun QuickStartButton(onClick: () -> Unit) {
    GeodeticCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        onClick = onClick,
        elevation = GeodeticElevation.High
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                "SZYBKI START",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = GeodeticOrange
            )
        }
    }
}

@Composable
fun ProjectCard(
    project: ProjectEntity,
    pointsCount: Int,
    onClick: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val dateString = remember(project.lastModifiedAt) { dateFormat.format(Date(project.lastModifiedAt)) }

    GeodeticCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        elevation = GeodeticElevation.Low
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = project.name.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TechnicalBadge(text = "$pointsCount PKT")
            }
            
            Spacer(modifier = Modifier.height(SpaceXS))
            
            if (!project.description.isNullOrBlank()) {
                Text(
                    text = project.description.uppercase(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(SpaceS))
            }
            
            Text(
                text = "EDYTOWANO: $dateString",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, desc: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("NOWY PROJEKT", color = GeodeticOrange, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpaceM)) {
                GeodeticInput(
                    value = name,
                    onValueChange = { name = it },
                    label = "NAZWA PROJEKTU"
                )
                GeodeticInput(
                    value = desc,
                    onValueChange = { desc = it },
                    label = "OPIS (OPCJONALNIE)"
                )
            }
        },
        confirmButton = {
            GeodeticButton(
                text = "UTWÓRZ",
                onClick = { if (name.isNotBlank()) onConfirm(name, desc.ifBlank { null }) },
                enabled = name.isNotBlank()
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    )
}
