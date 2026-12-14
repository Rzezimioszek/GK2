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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.ui.formatFixed

/** Zbiór identyfikatorów punktów zachowywany przy obrocie ekranu. */
@Composable
fun rememberIdSet(initial: () -> Set<Long> = { emptySet() }): MutableState<Set<Long>> =
    rememberSaveable(
        saver = Saver(save = { ArrayList(it.value) }, restore = { mutableStateOf(it.toSet()) }),
    ) { mutableStateOf(initial()) }

/** Pole wyboru wielu punktów (np. punkty stałe sieci, punkty do transformacji). */
@Composable
fun MultiPointPickerField(
    label: String,
    selected: Set<Long>,
    points: List<Point>,
    onChange: (Set<Long>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val chosen = points.filter { it.id in selected }
    OutlinedCard(modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Wybierz: $label") { open = true }) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    if (chosen.isEmpty()) "Wybierz punkty…" else "${chosen.size}: ${chosen.joinToString { it.name }}",
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
    }
    if (open) {
        MultiPointPickerSheet(label, points, selected, onDismiss = { open = false }) {
            onChange(it)
            open = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MultiPointPickerSheet(
    title: String,
    points: List<Point>,
    initial: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selection by rememberIdSet { initial }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selection = selection + filtered.map { it.id } }) { Text("Zaznacz widoczne") }
                TextButton(onClick = { selection = selection - filtered.map { it.id }.toSet() }) { Text("Odznacz") }
                Text("Wybrano: ${selection.size}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                Button(onClick = { onConfirm(selection) }) { Text("Gotowe") }
            }
        }
        LazyColumn(Modifier.heightIn(max = 460.dp).padding(bottom = 24.dp)) {
            items(filtered, key = { it.id }) { p ->
                val checked = p.id in selection
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(role = Role.Checkbox) { selection = if (checked) selection - p.id else selection + p.id }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name + (p.code?.let { "  $it" } ?: ""), style = MaterialTheme.typography.titleSmall)
                        Text(
                            "X ${formatFixed(p.x, 3)}  Y ${formatFixed(p.y, 3)}" + (p.h?.let { "  H ${formatFixed(it, 3)}" } ?: ""),
                            style = CoordinateTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        )
                    }
                }
            }
        }
    }
}

/** Pole numeru punktu wpisywanego ręcznie (obserwacje) — błąd, gdy nie ma go w [allowed]. */
@Composable
fun PointNameField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    allowed: Set<String>?,
    modifier: Modifier = Modifier,
) {
    val trimmed = value.trim()
    val unknown = allowed != null && trimmed.isNotEmpty() && trimmed !in allowed
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.replace(" ", "")) },
        label = { Text(label) },
        singleLine = true,
        isError = unknown,
        supportingText = if (unknown) { { Text("Nie ma go wśród wybranych punktów") } } else null,
        modifier = modifier,
    )
}
