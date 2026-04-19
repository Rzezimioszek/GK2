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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontWeight
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.components.*
import com.wordpress.swiateklukasz.gk2.presentation.viewmodel.GeoPointViewModel
import com.wordpress.swiateklukasz.gk2.ui.theme.*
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
            FloatingActionButton(
                onClick = { showDialog = true },
                containerColor = GeodeticOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj punkt")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(SpaceM),
            verticalArrangement = Arrangement.spacedBy(SpaceS)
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
    GeodeticCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onSelect,
        elevation = if (isSelected) GeodeticElevation.High else GeodeticElevation.Low
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ID: ${point.id}".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = point.name.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) GeodeticOrange else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(SpaceXS))
                ResultRow(label = "X (Północ)", value = String.format("%.3f", point.x))
                ResultRow(label = "Y (Wschód)", value = String.format("%.3f", point.y))
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Usuń punkt",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                )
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
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                "DODAJ NOWY PUNKT",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = GeodeticOrange
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpaceM)) {
                GeodeticInput(value = name, onValueChange = { name = it }, label = "NAZWA")
                GeodeticInput(value = x, onValueChange = { x = it }, label = "X (PÓŁNOC)")
                GeodeticInput(value = y, onValueChange = { y = it }, label = "Y (WSCHÓD)")
            }
        },
        confirmButton = {
            GeodeticButton(
                text = "DODAJ",
                onClick = { onConfirm(name, x, y) },
                enabled = name.isNotBlank() && x.isNotBlank() && y.isNotBlank()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    )
}
