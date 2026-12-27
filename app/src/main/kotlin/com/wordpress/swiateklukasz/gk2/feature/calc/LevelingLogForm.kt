package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.components.NumberField
import com.wordpress.swiateklukasz.gk2.ui.components.PointNameField
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerField
import com.wordpress.swiateklukasz.gk2.ui.components.SectionTitle
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.ui.parseNumber
import kotlin.math.abs

@Composable
internal fun levelingLogForm(env: CalculatorEnv): CalculationInput? {
    val context = LocalContext.current
    val store = remember { LevelingDraftStore(context.applicationContext) }
    var draft by remember(env.projectId) { mutableStateOf(store.load(env.projectId)) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    fun set(new: LevelingDraft) {
        draft = new
        store.save(env.projectId, new)
    }

    val withHeight = env.points.filter { it.h != null }
    if (withHeight.isEmpty()) {
        Text(
            "Reper to punkt projektu z wysokością H. Dodaj H do punktu na karcie Punkty.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    val start = withHeight.firstOrNull { it.id == draft.startId }
    val end = withHeight.firstOrNull { it.id == draft.endId }
    PointPickerField("Reper początkowy" + height(start?.h, env), start, withHeight, env.precision, onSelect = { set(draft.copy(startId = it.id)) })
    Row(verticalAlignment = Alignment.CenterVertically) {
        PointPickerField(
            "Reper końcowy (opcjonalnie)" + height(end?.h, env), end, withHeight, env.precision,
            onSelect = { set(draft.copy(endId = it.id)) }, modifier = Modifier.weight(1f),
        )
        if (end != null) {
            IconButton(onClick = { set(draft.copy(endId = null)) }) { Icon(Icons.Default.Close, contentDescription = "Usuń reper końcowy") }
        }
    }
    ChoiceRow(listOf(true to "Odczyty w mm", false to "Odczyty w m"), draft.millimetres, { set(draft.withUnit(it)) })
    Row(
        Modifier.fillMaxWidth().toggleable(draft.twoSetups, role = Role.Switch, onValueChange = { set(draft.copy(twoSetups = it)) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Dwa pomiary na stanowisku", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Kontrola po zmianie wysokości instrumentu",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = draft.twoSetups, onCheckedChange = null)
    }
    if (draft.twoSetups) {
        NumberField(draft.setupTolerance, { set(draft.copy(setupTolerance = it)) }, "Dopuszczalna różnica przewyższeń", suffix = "mm")
    }

    SectionTitle("Stanowiska")
    draft.stations.forEachIndexed { i, station ->
        val backName = if (i == 0) start?.name ?: "reper" else draft.stations[i - 1].fore.ifBlank { "?" }
        StationCard(
            number = i + 1, backName = backName, station = station, draft = draft, precision = env.precision,
            onChange = { changed -> set(draft.updateStation(i) { changed }) },
            onRemove = if (draft.stations.size > 1) ({ set(draft.copy(stations = draft.stations.filterIndexed { j, _ -> j != i })) }) else null,
        )
    }
    Row {
        TextButton(onClick = { set(draft.addStation()) }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text("  Dodaj stanowisko")
        }
        if (end != null && draft.stations.last().fore != end.name) {
            TextButton(onClick = { set(draft.updateStation(draft.stations.lastIndex) { it.copy(fore = end.name) }) }) { Text("Zamknij na ${end.name}") }
        }
    }

    if (end != null || (start != null && draft.stations.last().fore.trim() == start.name)) {
        SectionTitle("Odchyłka dopuszczalna k·√L")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(draft.length, { set(draft.copy(length = it)) }, "Długość ciągu L", Modifier.weight(1f), suffix = "km")
            NumberField(draft.tolerance, { set(draft.copy(tolerance = it)) }, "k", Modifier.weight(1f), suffix = "mm")
        }
    }

    val result = remember(draft, env.points) { draft.evaluate(env.points) }
    result.errors.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
    result.hints.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    if (!draft.isBlank) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Dziennik zapisuje się sam w trakcie wpisywania.",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { confirmClear = true }) { Text("Nowy dziennik") }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Rozpocząć nowy dziennik?") },
            text = { Text("Wpisane odczyty zostaną usunięte. Obliczenia zapisane w historii pozostaną.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    set(
                        LevelingDraft(
                            millimetres = draft.millimetres, twoSetups = draft.twoSetups,
                            tolerance = draft.tolerance, setupTolerance = draft.setupTolerance,
                        ),
                    )
                }) { Text("Usuń odczyty") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Anuluj") } },
        )
    }
    return result.input
}

private fun height(h: Double?, env: CalculatorEnv) = h?.let { "  ·  H ${formatFixed(it, env.precision)} m" } ?: ""

@Composable
private fun StationCard(
    number: Int,
    backName: String,
    station: DraftStation,
    draft: LevelingDraft,
    precision: Int,
    onChange: (DraftStation) -> Unit,
    onRemove: (() -> Unit)?,
) {
    val unit = if (draft.millimetres) "mm" else "m"
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stanowisko $number", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                if (onRemove != null) {
                    IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = "Usuń stanowisko $number") }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(station.back, { onChange(station.copy(back = it)) }, "Wstecz na $backName", Modifier.weight(1f), suffix = unit)
                if (draft.twoSetups) {
                    NumberField(station.back2, { onChange(station.copy(back2 = it)) }, "Wstecz II", Modifier.weight(1f), suffix = unit)
                }
            }
            station.intermediates.forEachIndexed { j, p ->
                fun change(new: DraftIntermediate) = onChange(station.copy(intermediates = station.intermediates.mapIndexed { k, o -> if (k == j) new else o }))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PointNameField(p.name, { change(p.copy(name = it)) }, "Pośredni", null, Modifier.weight(1f))
                    NumberField(p.reading, { change(p.copy(reading = it)) }, "Odczyt", Modifier.weight(1f), suffix = unit)
                    IconButton(onClick = { onChange(station.copy(intermediates = station.intermediates.filterIndexed { k, _ -> k != j })) }) {
                        Icon(Icons.Default.Close, contentDescription = "Usuń punkt pośredni ${p.name}")
                    }
                }
            }
            TextButton(onClick = { onChange(station.copy(intermediates = station.intermediates + DraftIntermediate())) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("  Punkt pośredni")
            }
            PointNameField(station.fore, { onChange(station.copy(fore = it)) }, "Punkt w przód", null, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(station.foreReading, { onChange(station.copy(foreReading = it)) }, "W przód", Modifier.weight(1f), suffix = unit)
                if (draft.twoSetups) {
                    NumberField(station.foreReading2, { onChange(station.copy(foreReading2 = it)) }, "W przód II", Modifier.weight(1f), suffix = unit)
                }
            }
            StationSummary(station, draft, precision)
        }
    }
}

/** Przewyższenie stanowiska i kontrola dwóch pomiarów — zanim niwelator ruszy dalej. */
@Composable
private fun StationSummary(station: DraftStation, draft: LevelingDraft, precision: Int) {
    val d1 = (draft.reading(station.back) ?: return) - (draft.reading(station.foreReading) ?: return)
    val b2 = draft.reading(station.back2)
    val f2 = draft.reading(station.foreReading2)
    if (!draft.twoSetups || b2 == null || f2 == null) {
        Text("Δh = ${signed(d1, precision)} m", style = MaterialTheme.typography.bodyMedium)
        return
    }
    val d2 = b2 - f2
    val differenceMm = (d1 - d2) * 1000
    val limit = parseNumber(draft.setupTolerance)?.takeIf { it > 0 }
    val exceeded = limit != null && abs(differenceMm) > limit + 1e-6
    Text(
        "Δh = ${signed((d1 + d2) / 2, maxOf(precision, 4))} m, różnica pomiarów ${formatFixed(differenceMm, 1)} mm" +
            if (exceeded) " — przekracza ${formatFixed(limit, 1)} mm, powtórz odczyty" else "",
        style = MaterialTheme.typography.bodyMedium,
        color = if (exceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

private fun signed(v: Double, decimals: Int) = (if (v > 0) "+" else "") + formatFixed(v, decimals)
