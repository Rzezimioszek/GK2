package com.wordpress.swiateklukasz.gk2.presentation.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.viewmodel.GeoPointViewModel
import java.util.Locale
import java.util.UUID

@Composable
fun GeoPointListScreen(
    viewModel: GeoPointViewModel,
    modifier: Modifier = Modifier
) {
    val geoPoints by viewModel.geoPoints.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedPointIds.collectAsStateWithLifecycle()
    val distanceResult by viewModel.distanceResult.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(distanceResult) {
        distanceResult?.let { result ->
            val text2d = "Odległość 2D: ${String.format(Locale.US, "%.3f", result.distance2d)} m"
            val text3d = result.distance3d?.let {
                "\nOdległość 3D: ${String.format(Locale.US, "%.3f", it)} m"
            } ?: ""
            snackbarHostState.showSnackbar(
                message = text2d + text3d,
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(geoPoints, key = { it.id }) { point ->
                GeoPointCard(
                    point = point,
                    isSelected = point.id in selectedIds,
                    onSelect = { viewModel.toggleSelection(point.id) },
                    onDelete = { viewModel.deletePoint(point.id) }
                )
            }
        }

        if (showDialog) {
            AddPointDialog(
                onDismiss = { showDialog = false },
                onConfirm = { name, x, y ->
                    viewModel.addPoint(
                        GeoPoint(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            x = x.toDoubleOrNull() ?: 0.0,
                            y = y.toDoubleOrNull() ?: 0.0
                        )
                    )
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun GeoPointCard(
    point: GeoPoint,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = if (isSelected) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "ID: ${point.id}", style = MaterialTheme.typography.labelSmall)
                Text(text = "Nazwa: ${point.name}", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "X (Północ): ${point.x}", style = MaterialTheme.typography.bodyMedium)
                Text(text = "Y (Wschód): ${point.y}", style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Usuń punkt")
            }
        }
    }
}

@Composable
fun AddPointDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, x: String, y: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var x by remember { mutableStateOf("") }
    var y by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dodaj nowy punkt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(value = name, onValueChange = { name = it }, label = { Text("Nazwa") })
                TextField(value = x, onValueChange = { x = it }, label = { Text("X (Północ)") })
                TextField(value = y, onValueChange = { y = it }, label = { Text("Y (Wschód)") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, x, y) }) {
                Text("Dodaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
