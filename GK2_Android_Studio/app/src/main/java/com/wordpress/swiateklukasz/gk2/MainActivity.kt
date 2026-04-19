package com.wordpress.swiateklukasz.gk2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wordpress.swiateklukasz.gk2.data.ProjectRepository
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.presentation.navigation.AppNavigation
import com.wordpress.swiateklukasz.gk2.presentation.point.AddPointDialog
import com.wordpress.swiateklukasz.gk2.ui.theme.*

// Pomarańczowy schemat kolorów (Orange Accent)
private val OrangePrimary = Color(0xFFFF9800)
private val OrangeSecondary = Color(0xFFFFB74D)
private val OrangeTertiary = Color(0xFFFFE0B2)

@Composable
fun GeokalkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = OrangePrimary,
            secondary = OrangeSecondary,
            tertiary = OrangeTertiary
        )
    } else {
        lightColorScheme(
            primary = OrangePrimary,
            secondary = OrangeSecondary,
            tertiary = OrangeTertiary
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeokalkTheme {
                val navController = rememberNavController()
                val database = AppDatabase.getDatabase(this)
                val projectRepository = ProjectRepository(database.projectDao(), database.pointDao())
                
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                
                // Wyciąganie projectId z argumentów trasy (np. "polar/{projectId}")
                val projectId = navBackStackEntry?.arguments?.getLong("projectId") ?: 0L
                
                // FAB powinien być widoczny tylko gdy jesteśmy wewnątrz projektu (mamy projectId > 0)
                val isProjectContext = projectId > 0L && currentRoute != null && currentRoute != "project_list"

                var showAddPointDialog by remember { mutableStateOf(false) }

                Scaffold(
                    floatingActionButton = {
                        if (isProjectContext) {
                            FloatingActionButton(
                                onClick = { showAddPointDialog = true },
                                containerColor = GeodeticOrange,
                                contentColor = Color.White
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
                            }
                        }
                    }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        projectRepository = projectRepository,
                        projectDao = database.projectDao(),
                        pointDao = database.pointDao(),
                        modifier = Modifier.padding(innerPadding)
                    )

                    if (showAddPointDialog) {
                        AddPointDialog(
                            projectId = projectId,
                            pointDao = database.pointDao(),
                            onDismiss = { showAddPointDialog = false },
                            onSuccess = { showAddPointDialog = false }
                        )
                    }
                }
            }
        }
    }
}
