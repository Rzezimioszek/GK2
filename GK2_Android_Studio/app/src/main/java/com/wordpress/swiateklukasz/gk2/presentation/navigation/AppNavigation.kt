package com.wordpress.swiateklukasz.gk2.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.runtime.remember
import com.wordpress.swiateklukasz.gk2.data.ProjectRepository
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import com.wordpress.swiateklukasz.gk2.presentation.azimuth.AzimuthScreen
import com.wordpress.swiateklukasz.gk2.presentation.azimuth.AzimuthViewModel
import com.wordpress.swiateklukasz.gk2.presentation.angle.AngleScreen
import com.wordpress.swiateklukasz.gk2.presentation.angular_intersection.AngularIntersectionScreen
import com.wordpress.swiateklukasz.gk2.presentation.area.AreaScreen
import com.wordpress.swiateklukasz.gk2.presentation.area.AreaViewModel
import com.wordpress.swiateklukasz.gk2.presentation.dashboard.ProjectListScreen
import com.wordpress.swiateklukasz.gk2.presentation.viewmodel.ProjectViewModel
import com.wordpress.swiateklukasz.gk2.presentation.linear_intersection.LinearIntersectionScreen
import com.wordpress.swiateklukasz.gk2.presentation.orthogonal.OrthogonalScreen
import com.wordpress.swiateklukasz.gk2.presentation.point_list.PointListScreen
import com.wordpress.swiateklukasz.gk2.presentation.point_on_line.PointOnLineScreen
import com.wordpress.swiateklukasz.gk2.presentation.resection.ResectionScreen
import com.wordpress.swiateklukasz.gk2.presentation.polar.PolarScreen
import com.wordpress.swiateklukasz.gk2.presentation.history.HistoryScreen
import com.wordpress.swiateklukasz.gk2.presentation.history.HistoryViewModel
import com.wordpress.swiateklukasz.gk2.presentation.project_menu.ProjectMenuScreen
import com.wordpress.swiateklukasz.gk2.data.local.AppDatabase

/**
 * Definicja tras ekranów w aplikacji.
 */
sealed class Screen(val route: String) {
    object ProjectList : Screen("project_list")
    
    object ProjectMenu : Screen("project_menu/{projectId}") {
        fun createRoute(projectId: Long) = "project_menu/$projectId"
    }
    
    object Azimuth : Screen("azimuth/{projectId}") {
        fun createRoute(projectId: Long) = "azimuth/$projectId"
    }

    object Polar : Screen("polar/{projectId}") {
        fun createRoute(projectId: Long) = "polar/$projectId"
    }

    object Orthogonal : Screen("orthogonal/{projectId}") {
        fun createRoute(projectId: Long) = "orthogonal/$projectId"
    }

    object LinearIntersection : Screen("linear/{projectId}") {
        fun createRoute(projectId: Long) = "linear/$projectId"
    }

    object PointList : Screen("points/{projectId}") {
        fun createRoute(projectId: Long) = "points/$projectId"
    }

    object Angle : Screen("angle/{projectId}") {
        fun createRoute(projectId: Long) = "angle/$projectId"
    }

    object AngularIntersection : Screen("angular/{projectId}") {
        fun createRoute(projectId: Long) = "angular/$projectId"
    }

    object Area : Screen("area/{projectId}") {
        fun createRoute(projectId: Long) = "area/$projectId"
    }

    object PointOnLine : Screen("point_on_line/{projectId}") {
        fun createRoute(projectId: Long) = "point_on_line/$projectId"
    }

    object Resection : Screen("resection/{projectId}") {
        fun createRoute(projectId: Long) = "resection/$projectId"
    }

    object History : Screen("history/{projectId}") {
        fun createRoute(projectId: Long) = "history/$projectId"
    }
}

/**
 * Centralny system nawigacji (NavGraph).
 *
 * @param navController Kontroler nawigacji.
 * @param projectRepository Repozytorium projektów (wymagane przez dashboard).
 */
@Composable
fun AppNavigation(
    navController: NavHostController,
    projectRepository: ProjectRepository,
    projectDao: ProjectDao,
    pointDao: PointDao,
    modifier: Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.ProjectList.route
    ) {
        // Ekran listy projektów (Dashboard)
        composable(Screen.ProjectList.route) {
            val fileImportService = remember { FileImportService(pointDao) }
            val viewModel: ProjectViewModel = viewModel(
                factory = ProjectViewModel.Factory(projectDao, pointDao, fileImportService)
            )
            ProjectListScreen(
                viewModel = viewModel,
                fileExportService = fileImportService,
                onProjectClick = { project ->
                    navController.navigate(Screen.ProjectMenu.createRoute(project.id))
                }
            )
        }

        // Ekran menu konkretnego projektu
        composable(
            route = Screen.ProjectMenu.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            ProjectMenuScreen(
                projectId = projectId,
                navController = navController,
                projectDao = projectDao
            )
        }

        // Ekran obliczeń azymutu
        composable(
            route = Screen.Azimuth.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            val database = AppDatabase.getDatabase(navController.context)
            val viewModel: AzimuthViewModel = viewModel(
                factory = AzimuthViewModel.Factory(projectId, pointDao, database.calculationHistoryDao())
            )
            
            AzimuthScreen(
                projectId = projectId,
                pointDao = pointDao,
                viewModel = viewModel
            )
        }

        // Ekran metody biegunowej
        composable(
            route = Screen.Polar.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            PolarScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran metody ortogonalnej
        composable(
            route = Screen.Orthogonal.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            OrthogonalScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran wcięcia liniowego
        composable(
            route = Screen.LinearIntersection.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            LinearIntersectionScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran bazy punktów i szkicu
        composable(
            route = Screen.PointList.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            PointListScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran kąta z trzech punktów
        composable(
            route = Screen.Angle.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            AngleScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran wcięcia kątowego (Hausbrandt)
        composable(
            route = Screen.AngularIntersection.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            AngularIntersectionScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran pola powierzchni (Gauss)
        composable(
            route = Screen.Area.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            AreaScreen(
                projectId = projectId,
                pointDao = pointDao,
                onBack = { navController.popBackStack() }
            )
        }

        // Ekran punktu na prostej
        composable(
            route = Screen.PointOnLine.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            PointOnLineScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran wcięcia wstecz (Tienstra)
        composable(
            route = Screen.Resection.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            ResectionScreen(
                projectId = projectId,
                navController = navController,
                pointDao = pointDao
            )
        }

        // Ekran historii obliczeń
        composable(
            route = Screen.History.route,
            arguments = listOf(
                navArgument("projectId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getLong("projectId") ?: 0L
            val database = AppDatabase.getDatabase(navController.context)
            val viewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.Factory(projectId, database.calculationHistoryDao())
            )
            HistoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
