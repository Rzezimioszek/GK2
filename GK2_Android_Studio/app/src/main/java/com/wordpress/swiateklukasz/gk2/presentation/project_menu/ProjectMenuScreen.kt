package com.wordpress.swiateklukasz.gk2.presentation.project_menu

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import kotlinx.coroutines.flow.*

private val OrangeAccent = Color(0xFFFF9800)

/**
 * ViewModel dla ekranu menu projektu.
 */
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
    projectDao: ProjectDao // Przekazywane tymczasowo w braku DI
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
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(projectName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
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
        ) {
            Text(
                text = "Narzędzia geodezyjne",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            ToolGrid(projectId = projectId, navController = navController)
        }
    }
}

@Composable
fun ToolGrid(projectId: Long, navController: NavController) {
    val context = LocalContext.current
    val tools = listOf(
        ToolItem(
            title = "Azymut i Odległość",
            icon = Icons.Default.Info,
            enabled = true,
            onClick = { navController.navigate("azimuth/$projectId") }
        ),
        ToolItem(
            title = "Metoda Biegunowa",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("polar/$projectId") }
        ),
        ToolItem(
            title = "Domiar Ortogonalny",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("orthogonal/$projectId") }
        ),
        ToolItem(
            title = "Baza Punktów i Szkic",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("points/$projectId") }
        ),
        ToolItem(
            title = "Kąt z trzech punktów",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("angle/$projectId") }
        ),
        ToolItem(
            title = "Wcięcie liniowe",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("linear/$projectId") }
        ),
        ToolItem(
            title = "Wcięcie kątowe",
            icon = Icons.Default.Settings,
            enabled = true,
            onClick = { navController.navigate("angular/$projectId") }
        ),
        ToolItem(
            title = "Pole powierzchni",
            icon = Icons.Default.Info,
            enabled = true,
            onClick = { navController.navigate("area/$projectId") }
        )
    )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(tools) { tool ->
            ToolCard(tool)
        }
    }
}

@Composable
fun ToolCard(tool: ToolItem) {
    val alpha = if (tool.enabled) 1f else 0.5f
    
    GlassContainer(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(enabled = tool.enabled) { tool.onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = OrangeAccent.copy(alpha = alpha)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tool.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(15f, 15f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    } else {
        Modifier.blur(10.dp)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .then(glassModifier)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
        )

        Surface(
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            content()
        }
    }
}

data class ToolItem(
    val title: String,
    val icon: ImageVector,
    val enabled: Boolean,
    val onClick: () -> Unit
)
