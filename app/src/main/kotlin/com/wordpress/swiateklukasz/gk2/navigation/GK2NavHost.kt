package com.wordpress.swiateklukasz.gk2.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorScreen
import com.wordpress.swiateklukasz.gk2.feature.project.ProjectHomeScreen
import com.wordpress.swiateklukasz.gk2.feature.projects.ProjectListScreen
import com.wordpress.swiateklukasz.gk2.feature.scicalc.SciCalcScreen
import com.wordpress.swiateklukasz.gk2.feature.gnss.GnssScreen
import com.wordpress.swiateklukasz.gk2.feature.guide.GuideScreen
import com.wordpress.swiateklukasz.gk2.feature.locator.LocatorScreen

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
                    onOpenScientific = { backStack.add(ScientificCalculatorRoute()) },
                    onOpenLocator = { backStack.add(LocatorRoute()) },
                )
            }
            entry<ProjectRoute> { route ->
                ProjectHomeScreen(
                    projectId = route.projectId,
                    initialName = route.projectName,
                    onBack = { backStack.removeLastOrNull() },
                    onOpenCalculator = { type -> backStack.add(CalculatorRoute(route.projectId, type)) },
                    onOpenScientific = { backStack.add(ScientificCalculatorRoute(route.projectId)) },
                    onOpenGnss = { backStack.add(GnssRoute(route.projectId)) },
                    onOpenLocator = { backStack.add(LocatorRoute(route.projectId)) },
                    onOpenGuide = { pointId -> backStack.add(GuideRoute(route.projectId, pointId ?: -1)) },
                )
            }
            entry<GnssRoute> { route ->
                GnssScreen(projectId = route.projectId, onBack = { backStack.removeLastOrNull() })
            }
            entry<LocatorRoute> { route ->
                LocatorScreen(
                    projectId = route.projectId,
                    onBack = { backStack.removeLastOrNull() },
                    onGuide = { position, label ->
                        backStack.add(GuideRoute(route.projectId, latitude = position.latitude, longitude = position.longitude, label = label))
                    },
                )
            }
            entry<GuideRoute> { route ->
                GuideScreen(route, onBack = { backStack.removeLastOrNull() })
            }
            entry<ScientificCalculatorRoute> { route ->
                SciCalcScreen(projectId = route.projectId, onBack = { backStack.removeLastOrNull() })
            }
            entry<CalculatorRoute> { route ->
                CalculatorScreen(
                    projectId = route.projectId,
                    type = route.type,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
