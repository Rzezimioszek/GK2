package com.wordpress.swiateklukasz.gk2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.wordpress.swiateklukasz.gk2.data.ProjectRepository
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase
import com.wordpress.swiateklukasz.gk2.presentation.navigation.AppNavigation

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
                
                AppNavigation(
                    navController = navController,
                    projectRepository = projectRepository,
                    projectDao = database.projectDao(),
                    pointDao = database.pointDao()
                )
            }
        }
    }
}
