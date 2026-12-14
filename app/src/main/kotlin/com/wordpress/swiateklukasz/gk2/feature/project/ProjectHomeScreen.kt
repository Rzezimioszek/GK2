package com.wordpress.swiateklukasz.gk2.feature.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.GK2Theme

private enum class ProjectTab(val label: String, val icon: ImageVector, val plannedIn: String) {
    Points("Punkty", Icons.Default.Place, "faza 3"),
    Calculations("Obliczenia", Icons.Default.Build, "faza 4"),
    Sketch("Szkic", Icons.AutoMirrored.Filled.List, "faza 4"),
    History("Historia", Icons.Default.DateRange, "faza 3"),
}

/**
 * Ekran projektu: dolna nawigacja między głównymi sekcjami.
 * Na razie szkielet — zawartość zakładek powstaje w kolejnych fazach.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectHomeScreen(projectName: String, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(ProjectTab.Points) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(projectName) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                ProjectTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(tab.label, style = MaterialTheme.typography.titleLarge)
            Text(
                "Moduł w przygotowaniu (${tab.plannedIn} przebudowy).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProjectHomePreview() {
    GK2Theme { ProjectHomeScreen(projectName = "Działka 123/4", onBack = {}) }
}
