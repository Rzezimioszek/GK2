package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import com.wordpress.swiateklukasz.gk2.ui.components.AngleField
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.components.NewPointNameField
import com.wordpress.swiateklukasz.gk2.ui.components.NumberField
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerField
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerSheet
import com.wordpress.swiateklukasz.gk2.ui.components.SectionTitle
import com.wordpress.swiateklukasz.gk2.ui.parseAngle
import com.wordpress.swiateklukasz.gk2.ui.parseNumber

/** Formularz wybranego kalkulatora; zwraca kompletne wejście albo null. */
@Composable
fun ColumnScope.CalculatorForm(type: CalculatorType, env: CalculatorEnv): CalculationInput? = when (type) {
    CalculatorType.INVERSE -> inverseForm(env)
    CalculatorType.POLAR -> polarForm(env)
    CalculatorType.ORTHOGONAL -> orthogonalForm(env)
    CalculatorType.LINEAR_INTERSECTION -> linearIntersectionForm(env)
    CalculatorType.ANGULAR_INTERSECTION -> angularIntersectionForm(env)
    CalculatorType.RESECTION -> resectionForm(env)
    CalculatorType.AREA -> areaForm(env)
    CalculatorType.TRAVERSE -> traverseForm(env)
    CalculatorType.NETWORK -> networkForm(env)
    CalculatorType.LEVELING_LOG -> levelingLogForm(env)
    CalculatorType.LEVELING -> levelingForm(env)
    CalculatorType.TRANSFORMATION -> transformationForm(env)
    CalculatorType.CIRCULAR_CURVE -> circularCurveForm(env)
    CalculatorType.TRANSITION_CURVE -> transitionCurveForm(env)
    CalculatorType.EARTHWORKS -> earthworksForm(env)
    CalculatorType.CONTOURS -> contoursForm(env)
}

/** Wybór punktu zapamiętywany jako id (przetrwa obrót ekranu). */
@Composable
private fun pickPoint(label: String, env: CalculatorEnv): com.wordpress.swiateklukasz.gk2.core.data.model.Point? {
    var id by rememberSaveable { mutableStateOf<Long?>(null) }
    val point = env.point(id)
    PointPickerField(label, point, env.points, env.precision, onSelect = { id = it.id })
    return point
}

@Composable
private fun text(initial: String = ""): androidx.compose.runtime.MutableState<String> =
    rememberSaveable { mutableStateOf(initial) }

private val sides = listOf(Side.LEFT to "Po lewej", Side.RIGHT to "Po prawej")

@Composable
private fun inverseForm(env: CalculatorEnv): CalculationInput? {
    val from = pickPoint("Od punktu", env)
    val to = pickPoint("Do punktu", env)
    return if (from != null && to != null) InverseInput(from.snapshot(), to.snapshot()) else null
}

@Composable
private fun polarForm(env: CalculatorEnv): CalculationInput? {
    val station = pickPoint("Stanowisko", env)
    val reference = pickPoint("Nawiązanie (kierunek zerowy)", env)
    SectionTitle("Punkty wyznaczane — kąt w prawo od nawiązania")
    var rows by rememberRows(3) { listOf(listOf(env.suggestName(), "", "")) }
    rows.forEachIndexed { i, row ->
        RowCard(title = "Punkt ${i + 1}", onRemove = if (rows.size > 1) ({ rows = rows.removeRow(i) }) else null) {
            NewPointNameField(row[0], { rows = rows.update(i, 0, it) }, env.names)
            AngleField(row[1], { rows = rows.update(i, 1, it) }, "Kąt", env.unit)
            NumberField(row[2], { rows = rows.update(i, 2, it) }, "Odległość pozioma", suffix = "m")
        }
    }
    AddRowButton("Dodaj punkt") { rows = rows + listOf(listOf(env.suggestName(rows.map { it[0] }), "", "")) }
    if (station == null || reference == null) return null
    val targets = rows.map { r ->
        val angle = parseAngle(r[1], env.unit) ?: return null
        val distance = parseNumber(r[2]) ?: return null
        if (r[0].isBlank()) return null
        PolarInput.PolarTarget(r[0].trim(), angle.radians, distance)
    }
    return PolarInput(station.snapshot(), reference.snapshot(), targets)
}

@Composable
private fun orthogonalForm(env: CalculatorEnv): CalculationInput? {
    val start = pickPoint("Początek linii (A)", env)
    val end = pickPoint("Koniec linii (B)", env)
    var measured by text()
    NumberField(
        measured, { measured = it }, "Pomierzona miara końcowa (opcjonalnie)", suffix = "m",
        supportingText = "Odchyłka zostanie rozrzucona na bieżące",
    )
    SectionTitle("Punkty — domiar w prawo dodatni (patrząc z A na B)")
    var rows by rememberRows(3) { listOf(listOf(env.suggestName(), "", "")) }
    rows.forEachIndexed { i, row ->
        RowCard(title = "Punkt ${i + 1}", onRemove = if (rows.size > 1) ({ rows = rows.removeRow(i) }) else null) {
            NewPointNameField(row[0], { rows = rows.update(i, 0, it) }, env.names)
            NumberField(row[1], { rows = rows.update(i, 1, it) }, "Bieżąca (odcięta)", suffix = "m", allowNegative = true)
            NumberField(row[2], { rows = rows.update(i, 2, it) }, "Domiar (rzędna)", suffix = "m", allowNegative = true)
        }
    }
    AddRowButton("Dodaj punkt") { rows = rows + listOf(listOf(env.suggestName(rows.map { it[0] }), "", "")) }
    if (start == null || end == null) return null
    val measuredLength = if (measured.isBlank()) null else parseNumber(measured) ?: return null
    val targets = rows.map { r ->
        if (r[0].isBlank()) return null
        OrthogonalInput.OrthogonalTarget(r[0].trim(), parseNumber(r[1]) ?: return null, parseNumber(r[2]) ?: return null)
    }
    return OrthogonalInput(start.snapshot(), end.snapshot(), measuredLength, targets)
}

@Composable
private fun linearIntersectionForm(env: CalculatorEnv): CalculationInput? {
    val a = pickPoint("Punkt A", env)
    val b = pickPoint("Punkt B", env)
    var da by text()
    var db by text()
    var side by rememberSaveable { mutableStateOf(Side.RIGHT) }
    var name by text(env.suggestName())
    NumberField(da, { da = it }, "Odległość A–P", suffix = "m")
    NumberField(db, { db = it }, "Odległość B–P", suffix = "m")
    Text("Punkt P leży (patrząc z A na B):", style = MaterialTheme.typography.bodyMedium)
    ChoiceRow(sides, side, { side = it })
    NewPointNameField(name, { name = it }, env.names)
    if (a == null || b == null || name.isBlank()) return null
    return LinearIntersectionInput(
        a.snapshot(), b.snapshot(), parseNumber(da) ?: return null, parseNumber(db) ?: return null, side, name.trim(),
    )
}

@Composable
private fun angularIntersectionForm(env: CalculatorEnv): CalculationInput? {
    val a = pickPoint("Punkt A", env)
    val b = pickPoint("Punkt B", env)
    var alpha by text()
    var beta by text()
    var side by rememberSaveable { mutableStateOf(Side.RIGHT) }
    var name by text(env.suggestName())
    AngleField(alpha, { alpha = it }, "Kąt α przy A (między AB a AP)", env.unit)
    AngleField(beta, { beta = it }, "Kąt β przy B (między BA a BP)", env.unit)
    Text("Punkt P leży (patrząc z A na B):", style = MaterialTheme.typography.bodyMedium)
    ChoiceRow(sides, side, { side = it })
    NewPointNameField(name, { name = it }, env.names)
    if (a == null || b == null || name.isBlank()) return null
    return AngularIntersectionInput(
        a.snapshot(), b.snapshot(),
        (parseAngle(alpha, env.unit) ?: return null).radians,
        (parseAngle(beta, env.unit) ?: return null).radians,
        side, name.trim(),
    )
}

@Composable
private fun resectionForm(env: CalculatorEnv): CalculationInput? {
    Text(
        "Na stanowisku P pomierz kąty w prawo: α od L do M i β od M do R.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val left = pickPoint("Punkt lewy (L)", env)
    val middle = pickPoint("Punkt środkowy (M)", env)
    val right = pickPoint("Punkt prawy (R)", env)
    var alpha by text()
    var beta by text()
    var name by text(env.suggestName())
    AngleField(alpha, { alpha = it }, "Kąt α (L → M)", env.unit)
    AngleField(beta, { beta = it }, "Kąt β (M → R)", env.unit)
    NewPointNameField(name, { name = it }, env.names, label = "Numer stanowiska")
    if (left == null || middle == null || right == null || name.isBlank()) return null
    return ResectionInput(
        left.snapshot(), middle.snapshot(), right.snapshot(),
        (parseAngle(alpha, env.unit) ?: return null).radians,
        (parseAngle(beta, env.unit) ?: return null).radians,
        name.trim(),
    )
}

@Composable
private fun areaForm(env: CalculatorEnv): CalculationInput? {
    var ids by rememberRows(1) { emptyList() }
    var picking by rememberSaveable { mutableStateOf(false) }
    SectionTitle("Wierzchołki w kolejności obwodu")
    val vertices = ids.mapNotNull { env.point(it[0].toLongOrNull()) }
    vertices.forEachIndexed { i, p ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${i + 1}.  ${p.name}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            IconButton(onClick = { ids = ids.removeRow(i) }) { Icon(Icons.Default.Close, contentDescription = "Usuń wierzchołek ${p.name}") }
        }
    }
    AddRowButton("Dodaj wierzchołek") { picking = true }
    if (picking) {
        PointPickerSheet("Wierzchołek ${vertices.size + 1}", env.points, env.precision, onDismiss = { picking = false }) {
            ids = ids + listOf(listOf(it.id.toString()))
            picking = false
        }
    }
    if (vertices.size < 3) {
        Text("Potrzebne co najmniej 3 wierzchołki.", style = MaterialTheme.typography.bodySmall)
        return null
    }
    return AreaInput(vertices.map { it.snapshot() })
}

@Composable
private fun traverseForm(env: CalculatorEnv): CalculationInput? {
    val startRef = pickPoint("Nawiązanie początkowe (A)", env)
    val start = pickPoint("Początek ciągu (B)", env)
    val end = pickPoint("Koniec ciągu (C)", env)
    val endRef = pickPoint("Nawiązanie końcowe (D)", env)
    var angleType by rememberSaveable { mutableStateOf(TraverseAngles.LEFT) }
    ChoiceRow(listOf(TraverseAngles.LEFT to "Kąty lewe", TraverseAngles.RIGHT to "Kąty prawe"), angleType, { angleType = it })

    var startAngle by text()
    var startDistance by text()
    var endAngle by text()
    // Wiersz punktu wyznaczanego: numer, kąt na nim, bok do następnego punktu.
    var rows by rememberRows(3) { listOf(listOf(env.suggestName(), "", "")) }

    RowCard(title = "Stanowisko ${start?.name ?: "B"}") {
        AngleField(startAngle, { startAngle = it }, "Kąt na B", env.unit)
        NumberField(startDistance, { startDistance = it }, "Bok do pierwszego punktu", suffix = "m")
    }
    rows.forEachIndexed { i, row ->
        RowCard(title = "Punkt ${i + 1}", onRemove = { rows = rows.removeRow(i) }) {
            NewPointNameField(row[0], { rows = rows.update(i, 0, it) }, env.names)
            AngleField(row[1], { rows = rows.update(i, 1, it) }, "Kąt", env.unit)
            NumberField(row[2], { rows = rows.update(i, 2, it) }, "Bok do następnego", suffix = "m")
        }
    }
    AddRowButton("Dodaj punkt ciągu") { rows = rows + listOf(listOf(env.suggestName(rows.map { it[0] }), "", "")) }
    RowCard(title = "Stanowisko ${end?.name ?: "C"}") {
        AngleField(endAngle, { endAngle = it }, "Kąt na C", env.unit, imeAction = androidx.compose.ui.text.input.ImeAction.Done)
    }
    if (startRef == null || start == null || end == null || endRef == null) return null
    val angles = buildList {
        add(parseAngle(startAngle, env.unit) ?: return null)
        rows.forEach { add(parseAngle(it[1], env.unit) ?: return null) }
        add(parseAngle(endAngle, env.unit) ?: return null)
    }
    val distances = buildList {
        add(parseNumber(startDistance) ?: return null)
        rows.forEach { add(parseNumber(it[2]) ?: return null) }
    }
    if (rows.any { it[0].isBlank() }) return null
    return OpenTraverseInput(
        startRef.snapshot(), start.snapshot(), end.snapshot(), endRef.snapshot(),
        angles.map { it.radians }, distances, angleType, rows.map { it[0].trim() },
    )
}

@Composable
private fun RowCard(title: String, onRemove: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (onRemove != null) {
                    IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = "Usuń: $title") }
                }
            }
            Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
        }
    }
}

@Composable
private fun AddRowButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text("  $label")
    }
}
