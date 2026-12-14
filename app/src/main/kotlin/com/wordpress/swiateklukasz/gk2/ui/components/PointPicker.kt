package com.wordpress.swiateklukasz.gk2.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.ui.formatFixed

/** Filtr wyszukiwarki punktów: numer od początku, potem fragment numeru lub kodu. */
fun filterPoints(points: List<Point>, query: String): List<Point> {
    val q = query.trim()
    if (q.isEmpty()) return points
    val starts = points.filter { it.name.startsWith(q, ignoreCase = true) }
    val contains = points.filter {
        it !in starts && (it.name.contains(q, ignoreCase = true) || it.code?.contains(q, ignoreCase = true) == true)
    }
    return starts + contains
}

/**
 * Pole wyboru punktu projektu: pokazuje numer i współrzędne, po dotknięciu otwiera
 * arkusz z wyszukiwarką.
 */
@Composable
fun PointPickerField(
    label: String,
    selected: Point?,
    points: List<Point>,
    precision: Int,
    onSelect: (Point) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Wybierz punkt: $label") { open = true },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (selected == null) {
                    Text("Wybierz punkt…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(selected.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "X ${formatFixed(selected.x, precision)}   Y ${formatFixed(selected.y, precision)}",
                        style = CoordinateTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
    if (open) {
        PointPickerSheet(
            title = label,
            points = points,
            precision = precision,
            onDismiss = { open = false },
            onSelect = {
                onSelect(it)
                open = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointPickerSheet(
    title: String,
    points: List<Point>,
    precision: Int,
    onDismiss: () -> Unit,
    onSelect: (Point) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(points, query) { filterPoints(points, query) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Szukaj numeru lub kodu") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (points.isEmpty()) {
                Text(
                    "W projekcie nie ma jeszcze punktów. Dodaj je na karcie Punkty.",
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (filtered.isEmpty()) {
                Text("Brak punktów pasujących do „$query”.", modifier = Modifier.padding(vertical = 24.dp))
            }
        }
        LazyColumn(Modifier.heightIn(max = 480.dp).padding(bottom = 24.dp)) {
            items(filtered, key = { it.id }) { point ->
                PointRow(point, precision, onClick = { onSelect(point) })
                HorizontalDivider()
            }
        }
    }
}

/** Wiersz punktu: numer, kod, X/Y/H stałą szerokością. */
@Composable
fun PointRow(point: Point, precision: Int, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(point.name, style = MaterialTheme.typography.titleMedium)
                if (point.isControl) {
                    Text(
                        "  osnowa",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                point.code?.let {
                    Text("  $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val small = CoordinateTextStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize)
            Text("X ${formatFixed(point.x, precision)}", style = small)
            Text(
                "Y ${formatFixed(point.y, precision)}" + (point.h?.let { "   H ${formatFixed(it, precision)}" } ?: ""),
                style = small,
            )
        }
        trailing?.invoke()
    }
}
