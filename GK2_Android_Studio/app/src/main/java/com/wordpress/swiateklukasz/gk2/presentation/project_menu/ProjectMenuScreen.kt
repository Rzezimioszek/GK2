package com.wordpress.swiateklukasz.gk2.presentation.project_menu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.TechnicalBadge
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
        projectDao.getAllProjects()
            .map { projects -> 
                projects.find { it.id == projectId }?.name ?: "Nieznany projekt" 
            }
            .onEach { _projectName.value = it }
            .launchIn(viewModelScope)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectMenuScreen(
    projectId: Long,
    navController: NavController,
    projectDao: ProjectDao
) {
    val viewModel: ProjectMenuViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProjectMenuViewModel(projectId, projectDao) as T
            }
        }
    )
    
    val projectName by viewModel.projectName.collectAsState()

    Scaffold(
        containerColor = CharcoalBase,
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, 
                            contentDescription = "Wstecz",
                            tint = InverseSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CharcoalBase
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
        ) {
            // HERO SECTION
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = projectName.uppercase(),
                style = MaterialTheme.typography.displayLarge,
                color = InverseSurface,
                lineHeight = 62.sp
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Box(modifier = Modifier.fillMaxWidth()) {
                TechnicalBadge(
                    text = "ENGINEERING MODE ACTIVE",
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // TOOLS GRID (Asymetryczny wygląd przez różną wysokość kafelków)
            ToolGrid(projectId = projectId, navController = navController)
        }
    }
}

@Composable
fun ToolGrid(projectId: Long, navController: NavController) {
    val tools = listOf(
        ToolItem("Azymut i Odległość", Icons.Default.Explore, "azimuth/$projectId"),
        ToolItem("Metoda Biegunowa", Icons.Default.AdsClick, "polar/$projectId"),
        ToolItem("Domiar Ortogonalny", Icons.Default.Straighten, "orthogonal/$projectId"),
        ToolItem("Baza Punktów i Szkic", Icons.Default.Map, "points/$projectId"),
        ToolItem("Kąt z 3 punktów", Icons.Default.ChangeHistory, "angle/$projectId"),
        ToolItem("Wcięcie liniowe", Icons.Default.FilterCenterFocus, "linear/$projectId"),
        ToolItem("Wcięcie kątowe", Icons.Default.Architecture, "angular/$projectId"),
        ToolItem("Pole powierzchni", Icons.Default.SquareFoot, "area/$projectId"),
        ToolItem("Punkt na prostej", Icons.Default.LineAxis, "point_on_line/$projectId"),
        ToolItem("Wcięcie wstecz", Icons.Default.LocationSearching, "resection/$projectId"),
        ToolItem("Historia obliczeń", Icons.Default.History, "history/$projectId")
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        itemsIndexed(tools) { index, tool ->
            // Asymetria wysokości kafelków
            val itemHeight = if (index % 3 == 0) 200.dp else 160.dp
            
            GeodeticCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight),
                onClick = { navController.navigate(tool.route) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = if (index == 0) GeodeticOrange else InverseSurface.copy(alpha = 0.6f)
                    )
                    
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InverseSurface,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 22.sp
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
