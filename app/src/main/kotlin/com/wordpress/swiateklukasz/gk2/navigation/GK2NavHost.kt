package com.wordpress.swiateklukasz.gk2.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.wordpress.swiateklukasz.gk2.feature.project.ProjectHomeScreen
import com.wordpress.swiateklukasz.gk2.feature.projects.ProjectListScreen

@Composable
fun GK2NavHost() {
    val backStack = rememberNavBackStack(ProjectListRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // ViewModel żyje tyle, ile wpis na back stacku — nie dłużej, nie krócej.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<ProjectListRoute> {
                ProjectListScreen(
                    onOpenProject = { project ->
                        backStack.add(ProjectRoute(project.id, project.name))
                    },
                )
            }
            entry<ProjectRoute> { route ->
                ProjectHomeScreen(
                    projectName = route.projectName,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
