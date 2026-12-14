package com.wordpress.swiateklukasz.gk2.presentation.project_menu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import kotlinx.coroutines.flow.*


class ProjectMenuViewModel(
    private val projectId: Long,
    private val projectDao: ProjectDao
) : ViewModel() {

    private val _projectName = MutableStateFlow("Ładowanie...")
    val projectName: StateFlow<String> = _projectName.asStateFlow()

    init {
        fetchProjectName()
    }

    private fun fetchProjectName() {
        projectDao.getProjects()
            .map { projects -> 
                projects.find { it.id == projectId }?.name ?: "Nieznany projekt" 
            }
            .onEach { _projectName.value = it }
            .launchIn(viewModelScope)
    }
}

@Composable
fun ProjectMenuScreen(
    projectId: Long,
    navController: NavController,
    projectDao: ProjectDao
) {
    val viewModel: ProjectMenuViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return ProjectMenuViewModel(projectId, projectDao) as T
            }
        }
    )
    
    val projectName by viewModel.projectName.collectAsState()

    ProjectMenuContent(
        projectName = projectName,
        projectId = projectId,
        onBackClick = { navController.popBackStack() },
        onToolClick = { route -> navController.navigate(route) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectMenuContent(
    projectName: String,
    projectId: Long,
    onBackClick: () -> Unit,
    onToolClick: (String) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Wstecz"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = SpaceL)
        ) {
            // HERO SECTION
            Spacer(modifier = Modifier.height(SpaceL))
            
            Text(
                text = projectName.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 8.sp
            )
            
            Spacer(modifier = Modifier.height(SpaceM))

            // TOOLS LIST
            ToolList(projectId = projectId, onToolClick = onToolClick)
        }
    }
}

@Composable
fun ToolList(projectId: Long, onToolClick: (String) -> Unit) {
    val tools = listOf(
        ToolItem("Baza Punktów i Szkic", Icons.Default.Map, "points/$projectId"),
        ToolItem("Azymut i Odległość", Icons.Default.Explore, "azimuth/$projectId"),
        ToolItem("Metoda Biegunowa", Icons.Default.AdsClick, "polar/$projectId"),
        ToolItem("Domiar Ortogonalny", Icons.Default.Straighten, "orthogonal/$projectId"),
        ToolItem("Kąt z 3 punktów", Icons.Default.ChangeHistory, "angle/$projectId"),
        ToolItem("Wcięcie liniowe", Icons.Default.FilterCenterFocus, "linear/$projectId"),
        ToolItem("Wcięcie kątowe", Icons.Default.Architecture, "angular/$projectId"),
        ToolItem("Pole powierzchni", Icons.Default.SquareFoot, "area/$projectId"),
        ToolItem("Punkt na prostej", Icons.Default.LineAxis, "point_on_line/$projectId"),
        ToolItem("Wcięcie wstecz", Icons.Default.LocationSearching, "resection/$projectId"),
        ToolItem("Historia obliczeń", Icons.Default.History, "history/$projectId"),
        ToolItem("Ustawienia Projektu", Icons.Default.Settings, "settings/$projectId")
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(SpaceS),
        contentPadding = PaddingValues(bottom = SpaceXL)
    ) {
        itemsIndexed(tools) { index, tool ->
            val isSystemItem = tool.icon == Icons.Default.Settings || tool.icon == Icons.Default.History
            
            GeodeticCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onToolClick(tool.route) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpaceM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = if (index == 0) GeodeticOrange 
                               else if (isSystemItem) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                               else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    
                    Spacer(modifier = Modifier.width(SpaceM))
                    
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSystemItem) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f) 
                                else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (isSystemItem) FontWeight.Normal else FontWeight.Bold
                    )
                }
            }
        }
    }
}

data class ToolItem(
    val title: String,
    val icon: ImageVector,
    val route: String
)

@Preview(showBackground = true)
@Composable
fun ProjectMenuContentPreview() {
    GK2Theme {
        ProjectMenuContent(
            projectName = "PROJEKT TESTOWY",
            projectId = 1L,
            onBackClick = {},
            onToolClick = {}
        )
    }
}
