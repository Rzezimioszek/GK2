package com.wordpress.swiateklukasz.gk2.feature.map

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.ui.formatArea
import com.wordpress.swiateklukasz.gk2.ui.formatFixed

/** Okno wyszukiwania w ULDK: rodzaj obiektu i identyfikator (dla działki także „obręb numer”). */
@Composable
fun UldkSearchDialog(onDismiss: () -> Unit, onSearch: (UldkObjectType, String) -> Unit) {
    var type by rememberSaveable { mutableStateOf(UldkObjectType.PARCEL) }
    var query by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Szukaj w ULDK (GUGiK)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UldkObjectType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(if (type == UldkObjectType.PARCEL) "Identyfikator lub obręb i numer" else "Identyfikator") },
                    supportingText = { Text("np. ${type.example}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch(type, query) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSearch(type, query) }, enabled = query.isNotBlank()) { Text("Szukaj") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

/** Wybór jednego z kilku wyników (powtarzające się nazwy obrębów). */
@Composable
fun UldkChoicesDialog(choices: List<UldkObject>, onDismiss: () -> Unit, onChoose: (UldkObject) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Znaleziono: ${choices.size}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(choices) { o ->
                    Column(Modifier.fillMaxWidth().clickable { onChoose(o) }.padding(vertical = 10.dp)) {
                        Text(o.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOf(o.commune, o.county, o.voivodeship).filter { it.isNotBlank() }.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(o.id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

/** Menu po długim przytrzymaniu mapy. */
@Composable
fun MapPointMenu(point: Coordinates, onDismiss: () -> Unit, onIdentify: (UldkObjectType) -> Unit, onSnap: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("W tym miejscu") },
        text = {
            Column {
                Text(
                    "X ${formatFixed(point.x, 2)}  Y ${formatFixed(point.y, 2)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(UldkObjectType.PARCEL, UldkObjectType.BUILDING, UldkObjectType.REGION, UldkObjectType.COMMUNE).forEach { t ->
                    TextButton(onClick = { onIdentify(t) }) { Text("${t.label} (ULDK)") }
                }
                TextButton(onClick = onSnap) { Text("Przyciągnij do punktu załamania granicy…") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Zamknij") } },
    )
}

/** Karta wybranego obiektu ULDK z polem i zapisem punktów załamania. */
@Composable
fun UldkObjectCard(
    obj: UldkObject,
    modifier: Modifier,
    onImport: (prefix: String) -> Unit,
    onClose: () -> Unit,
) {
    var importOpen by rememberSaveable { mutableStateOf(false) }
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text(obj.title, style = MaterialTheme.typography.titleMedium)
                val place = listOf(obj.commune, obj.county, obj.voivodeship).filter { it.isNotBlank() }.joinToString(", ")
                if (place.isNotBlank()) Text(place, style = MaterialTheme.typography.bodySmall)
                if (obj.function.isNotBlank()) Text("Funkcja: ${obj.function}", style = MaterialTheme.typography.bodySmall)
                Text(obj.id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (obj.polygons.isNotEmpty()) {
                    Text(
                        "Pole z geometrii: ${formatArea(obj.area, 2)} · punktów granicy: ${obj.outerVertices.size}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val importable = (obj.type == UldkObjectType.PARCEL || obj.type == UldkObjectType.BUILDING) &&
                    obj.outerVertices.size in 3..500
                if (importable) {
                    TextButton(onClick = { importOpen = true }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text("Dodaj punkty załamania do projektu")
                    }
                }
            }
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Zamknij") }
        }
    }
    if (importOpen) {
        var prefix by rememberSaveable { mutableStateOf(defaultVertexPrefix(obj)) }
        AlertDialog(
            onDismissRequest = { importOpen = false },
            title = { Text("Punkty załamania (${obj.outerVertices.size})") },
            text = {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it.replace(" ", "").replace(";", "") },
                    label = { Text("Przedrostek numerów") },
                    supportingText = { Text("Powstaną: ${prefix}1, ${prefix}2, … Istniejące numery zostaną pominięte.") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    importOpen = false
                    onImport(prefix)
                }) { Text("Dodaj") }
            },
            dismissButton = { TextButton(onClick = { importOpen = false }) { Text("Anuluj") } },
        )
    }
}
