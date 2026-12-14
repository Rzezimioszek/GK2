package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ControlPair
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.ui.components.AngleField
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.components.MultiPointPickerField
import com.wordpress.swiateklukasz.gk2.ui.components.NumberField
import com.wordpress.swiateklukasz.gk2.ui.components.PointNameField
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerField
import com.wordpress.swiateklukasz.gk2.ui.components.SectionTitle
import com.wordpress.swiateklukasz.gk2.ui.components.rememberIdSet
import com.wordpress.swiateklukasz.gk2.ui.parseAngle
import com.wordpress.swiateklukasz.gk2.ui.parseNumber

/** Jednostka „małego” kąta dla błędów średnich: cc dla gradów, ″ dla stopni. */
internal fun smallAngleUnitLabel(unit: AngleUnit) = when (unit) {
    AngleUnit.GRAD -> "cc"
    AngleUnit.DEG -> "″"
    AngleUnit.RAD -> "rad"
}

internal fun smallAngleToRadians(value: Double, unit: AngleUnit) = when (unit) {
    AngleUnit.GRAD -> Angle.grad(value / 10_000).radians
    AngleUnit.DEG -> Angle.deg(value / 3600).radians
    AngleUnit.RAD -> value
}

private fun defaultAngleSigma(unit: AngleUnit) = when (unit) {
    AngleUnit.GRAD -> "10"
    AngleUnit.DEG -> "3"
    AngleUnit.RAD -> "0.00005"
}

@Composable
private fun text(initial: String = "") = rememberSaveable { mutableStateOf(initial) }

@Composable
private fun pickPoint(label: String, env: CalculatorEnv): Point? {
    var id by rememberSaveable { mutableStateOf<Long?>(null) }
    val point = env.point(id)
    PointPickerField(label, point, env.points, env.precision, onSelect = { id = it.id })
    return point
}

// --- Sieć pozioma ---

private val observationTypes = listOf(
    ObservationType.ANGLE to "Kąt",
    ObservationType.DIRECTION to "Kier.",
    ObservationType.DISTANCE to "Dług.",
    ObservationType.AZIMUTH to "Azym.",
)

@Composable
internal fun networkForm(env: CalculatorEnv): CalculationInput? {
    var fixed by rememberIdSet { env.points.filter { it.isControl }.mapTo(HashSet()) { it.id } }
    var unknown by rememberIdSet()
    MultiPointPickerField("Punkty stałe (nawiązanie)", fixed, env.points, { fixed = it; unknown = unknown - it })
    MultiPointPickerField("Punkty wyznaczane — ich obecne współrzędne to przybliżenie", unknown, env.points, {
        unknown = it
        fixed = fixed - it
    })
    var sigmaAngle by text(defaultAngleSigma(env.unit))
    var sigmaDistance by text("5")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(sigmaAngle, { sigmaAngle = it }, "σ kąta/kierunku", Modifier.weight(1f), suffix = smallAngleUnitLabel(env.unit))
        NumberField(sigmaDistance, { sigmaDistance = it }, "σ długości", Modifier.weight(1f), suffix = "mm")
    }

    val fixedPoints = env.points.filter { it.id in fixed }
    val unknownPoints = env.points.filter { it.id in unknown }
    val names = (fixedPoints + unknownPoints).mapTo(HashSet()) { it.name }

    SectionTitle("Obserwacje (kąt: w prawo od lewego do prawego celu)")
    // Kolumny: typ, stanowisko, cel/lewy, prawy, wartość
    var rows by rememberRows(5) { listOf(listOf(ObservationType.ANGLE.name, "", "", "", "")) }
    rows.forEachIndexed { i, row ->
        val type = ObservationType.valueOf(row[0])
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Obserwacja ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (rows.size > 1) {
                        IconButton(onClick = { rows = rows.removeRow(i) }) {
                            Icon(Icons.Default.Close, contentDescription = "Usuń obserwację ${i + 1}")
                        }
                    }
                }
                ChoiceRow(observationTypes, type, { rows = rows.update(i, 0, it.name) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PointNameField(row[1], { rows = rows.update(i, 1, it) }, "Stanowisko", names, Modifier.weight(1f))
                    PointNameField(
                        row[2], { rows = rows.update(i, 2, it) },
                        if (type == ObservationType.ANGLE) "Lewy" else "Cel", names, Modifier.weight(1f),
                    )
                    if (type == ObservationType.ANGLE) {
                        PointNameField(row[3], { rows = rows.update(i, 3, it) }, "Prawy", names, Modifier.weight(1f))
                    }
                }
                if (type == ObservationType.DISTANCE) {
                    NumberField(row[4], { rows = rows.update(i, 4, it) }, "Długość pozioma", suffix = "m")
                } else {
                    AngleField(row[4], { rows = rows.update(i, 4, it) }, observationTypes.first { it.first == type }.second, env.unit)
                }
            }
        }
    }
    TextButton(onClick = {
        // Nowa obserwacja kopiuje typ i stanowisko poprzedniej — tak zwykle wygląda dziennik.
        val last = rows.lastOrNull()
        rows = rows + listOf(listOf(last?.get(0) ?: ObservationType.ANGLE.name, last?.get(1) ?: "", "", "", ""))
    }) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("  Dodaj obserwację")
    }

    if (fixedPoints.isEmpty() || unknownPoints.isEmpty()) return null
    val sa = parseNumber(sigmaAngle)?.takeIf { it > 0 } ?: return null
    val sd = parseNumber(sigmaDistance)?.takeIf { it > 0 } ?: return null
    val observations = rows.map { r ->
        val type = ObservationType.valueOf(r[0])
        val station = r[1].trim()
        val target = r[2].trim()
        val target2 = r[3].trim().takeIf { type == ObservationType.ANGLE }
        if (station !in names || target !in names || (type == ObservationType.ANGLE && target2 !in names)) return null
        val value = if (type == ObservationType.DISTANCE) {
            parseNumber(r[4]) ?: return null
        } else {
            (parseAngle(r[4], env.unit) ?: return null).radians
        }
        val sigma = if (type == ObservationType.DISTANCE) sd / 1000 else smallAngleToRadians(sa, env.unit)
        NetworkObservationData(type, station, target, target2, value, sigma)
    }
    return NetworkInput(fixedPoints.map { it.snapshot() }, unknownPoints.map { it.snapshot() }, observations)
}

// --- Sieć niwelacyjna ---

@Composable
internal fun levelingForm(env: CalculatorEnv): CalculationInput? {
    val withHeight = env.points.filter { it.h != null }
    var benchmarks by rememberIdSet()
    if (withHeight.isEmpty()) {
        Text(
            "Repery to punkty projektu z wysokością H. Dodaj H do punktów (lub zaimportuj plik nr X Y H).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    MultiPointPickerField("Repery (wysokości stałe)", benchmarks, withHeight, { benchmarks = it })
    Text(
        "Δh = H(do) − H(od). Waga ciągu 1/L. Wyznaczone wysokości zapiszą się jako H punktów o tych numerach, " +
            "jeśli istnieją w projekcie.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SectionTitle("Ciągi niwelacyjne")
    var rows by rememberRows(4) { listOf(listOf("", "", "", "")) }
    rows.forEachIndexed { i, row ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ciąg ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (rows.size > 1) {
                        IconButton(onClick = { rows = rows.removeRow(i) }) { Icon(Icons.Default.Close, contentDescription = "Usuń ciąg ${i + 1}") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PointNameField(row[0], { rows = rows.update(i, 0, it) }, "Od", null, Modifier.weight(1f))
                    PointNameField(row[1], { rows = rows.update(i, 1, it) }, "Do", null, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(row[2], { rows = rows.update(i, 2, it) }, "Δh", Modifier.weight(1f), suffix = "m", allowNegative = true)
                    NumberField(row[3], { rows = rows.update(i, 3, it) }, "Długość", Modifier.weight(1f), suffix = "km")
                }
            }
        }
    }
    TextButton(onClick = { rows = rows + listOf(listOf("", "", "", "")) }) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("  Dodaj ciąg")
    }
    val marks = withHeight.filter { it.id in benchmarks }
    if (marks.isEmpty()) return null
    val observations = rows.map { r ->
        val from = r[0].trim().ifEmpty { return null }
        val to = r[1].trim().ifEmpty { return null }
        LevelingObservationData(from, to, parseNumber(r[2]) ?: return null, parseNumber(r[3])?.takeIf { it > 0 } ?: return null)
    }
    return LevelingNetworkInput(marks.map { HeightSnapshot(it.name, it.h!!) }, observations)
}

// --- Transformacja ---

@Composable
internal fun transformationForm(env: CalculatorEnv): CalculationInput? {
    Text(
        "Punkty dostosowania: wybierz punkt projektu (układ pierwotny) i wpisz jego współrzędne w układzie wtórnym.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // Kolumny: id punktu, X, Y (układ wtórny)
    var rows by rememberRows(3) { listOf(listOf("", "", ""), listOf("", "", "")) }
    rows.forEachIndexed { i, row ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Punkt dostosowania ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (rows.size > 2) {
                        IconButton(onClick = { rows = rows.removeRow(i) }) { Icon(Icons.Default.Close, contentDescription = "Usuń punkt dostosowania ${i + 1}") }
                    }
                }
                PointPickerField("Układ pierwotny", env.point(row[0].toLongOrNull()), env.points, env.precision, onSelect = {
                    rows = rows.update(i, 0, it.id.toString())
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(row[1], { rows = rows.update(i, 1, it) }, "X wtórne", Modifier.weight(1f), allowNegative = true)
                    NumberField(row[2], { rows = rows.update(i, 2, it) }, "Y wtórne", Modifier.weight(1f), allowNegative = true)
                }
            }
        }
    }
    TextButton(onClick = { rows = rows + listOf(listOf("", "", "")) }) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("  Dodaj punkt dostosowania")
    }
    var targets by rememberIdSet()
    MultiPointPickerField("Punkty do przeliczenia", targets, env.points, { targets = it })
    var suffix by text("_T")
    OutlinedTextField(
        value = suffix,
        onValueChange = { suffix = it.replace(" ", "").replace(";", "") },
        label = { Text("Przyrostek nazw nowych punktów") },
        supportingText = { Text("Np. 12 → 12_T. Pusty: te same numery (zapis wymaga nadpisania).") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    val chosenNames = rows.mapNotNull { env.point(it[0].toLongOrNull())?.name }
    if (chosenNames.size != chosenNames.toSet().size) {
        Text(
            "Ten sam punkt wybrano jako dostosowania więcej niż raz.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        return null
    }
    val control = rows.map { r ->
        val p = env.point(r[0].toLongOrNull()) ?: return null
        ControlPair(p.name, p.x, p.y, parseNumber(r[1]) ?: return null, parseNumber(r[2]) ?: return null)
    }
    return HelmertInput(control, env.points.filter { it.id in targets }.map { it.snapshot() }, suffix)
}

// --- Trasy ---

@Composable
private fun routePoints(env: CalculatorEnv): Triple<Point?, Point?, Point?> {
    val start = pickPoint("Punkt na stycznej początkowej", env)
    val vertex = pickPoint("Wierzchołek załamania (W)", env)
    val end = pickPoint("Punkt na stycznej końcowej", env)
    return Triple(start, vertex, end)
}

@Composable
internal fun circularCurveForm(env: CalculatorEnv): CalculationInput? {
    val (start, vertex, end) = routePoints(env)
    var radius by text()
    var step by text("10")
    var prefix by text("")
    NumberField(radius, { radius = it }, "Promień R", suffix = "m")
    NumberField(step, { step = it }, "Punkty pośrednie co", suffix = "m", supportingText = "Puste lub 0 — tylko punkty główne")
    PrefixField(prefix) { prefix = it }
    if (start == null || vertex == null || end == null) return null
    val r = parseNumber(radius)?.takeIf { it > 0 } ?: return null
    return CircularCurveInput(start.snapshot(), vertex.snapshot(), end.snapshot(), r, parseNumber(step), prefix)
}

@Composable
internal fun transitionCurveForm(env: CalculatorEnv): CalculationInput? {
    val (start, vertex, end) = routePoints(env)
    var radius by text()
    var length by text()
    var step by text("10")
    var prefix by text("")
    NumberField(radius, { radius = it }, "Promień łuku R", suffix = "m")
    NumberField(length, { length = it }, "Długość klotoidy L", suffix = "m")
    NumberField(step, { step = it }, "Punkty pośrednie co (od O1)", suffix = "m", supportingText = "Puste lub 0 — tylko punkty główne")
    PrefixField(prefix) { prefix = it }
    if (start == null || vertex == null || end == null) return null
    val r = parseNumber(radius)?.takeIf { it > 0 } ?: return null
    val l = parseNumber(length)?.takeIf { it > 0 } ?: return null
    return TransitionCurveInput(start.snapshot(), vertex.snapshot(), end.snapshot(), r, l, parseNumber(step), prefix)
}

@Composable
private fun PrefixField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.replace(" ", "").replace(";", "")) },
        label = { Text("Przedrostek nazw punktów (opcjonalnie)") },
        supportingText = { Text("Np. „Ł1-” → Ł1-PŁ, Ł1-SŁ, Ł1-1…") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

