package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.DesignSurface
import com.wordpress.swiateklukasz.gk2.core.data.calc.EarthworksInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.Point3Snapshot
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.components.MultiPointPickerField
import com.wordpress.swiateklukasz.gk2.ui.components.NumberField
import com.wordpress.swiateklukasz.gk2.ui.components.SectionTitle
import com.wordpress.swiateklukasz.gk2.ui.components.rememberIdSet
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.ui.parseNumber

fun Point.snapshot3(): Point3Snapshot? = h?.let { Point3Snapshot(name, x, y, it) }

/** Wybór punktów z wysokością H (model terenu) — wspólny dla mas ziemnych i warstwic. */
@Composable
private fun terrainPoints(env: CalculatorEnv): List<Point>? {
    val withHeight = env.points.filter { it.h != null }
    // Domyślnie wszystkie punkty z H — najczęstszy przypadek (niwelacja siatkowa, pomiar terenu).
    var selected by rememberIdSet { withHeight.mapTo(HashSet()) { it.id } }
    if (withHeight.size < 3) {
        Text(
            "Model terenu wymaga co najmniej 3 punktów z wysokością H (dodaj H, zaimportuj plik nr X Y H albo zmierz punkty GNSS).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        return null
    }
    MultiPointPickerField("Punkty terenu (z wysokością H)", selected, withHeight, { selected = it })
    val chosen = withHeight.filter { it.id in selected }
    if (chosen.size < 3) {
        Text("Wybierz co najmniej 3 punkty.", style = MaterialTheme.typography.bodySmall)
        return null
    }
    val hs = chosen.mapNotNull { it.h }
    Text(
        "${chosen.size} pkt, H od ${formatFixed(hs.min(), env.precision)} do ${formatFixed(hs.max(), env.precision)} m",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    return chosen
}

@Composable
private fun maxEdgeField(): Pair<Boolean, Double?> {
    var maxEdge by rememberSaveable { mutableStateOf("") }
    NumberField(
        maxEdge, { maxEdge = it }, "Maks. bok trójkąta (opcjonalnie)",
        suffix = "m",
        supportingText = "Odrzuca wydłużone trójkąty na obrzeżach — gdy obszar nie jest wypukły",
    )
    if (maxEdge.isBlank()) return true to null
    val v = parseNumber(maxEdge)
    return if (v != null && v > 0) true to v else false to null
}

@Composable
internal fun earthworksForm(env: CalculatorEnv): CalculationInput? {
    val chosen = terrainPoints(env)
    SectionTitle("Powierzchnia projektowa")
    var surface by rememberSaveable { mutableStateOf(DesignSurface.LEVEL) }
    ChoiceRow(
        listOf(DesignSurface.LEVEL to "Poziom H", DesignSurface.BALANCED to "Zrównoważony", DesignSurface.PLANE to "Płaszczyzna"),
        surface,
        { surface = it },
    )
    var height by rememberSaveable { mutableStateOf("") }
    when (surface) {
        DesignSurface.LEVEL -> NumberField(height, { height = it }, "Wysokość projektowana H", suffix = "m", allowNegative = true)
        DesignSurface.BALANCED -> Text(
            "Poziom, przy którym objętość wykopu równa się objętości nasypu — obliczany z modelu terenu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DesignSurface.PLANE -> Text(
            "Płaszczyzna nachylona dopasowana do terenu metodą najmniejszych kwadratów, ustawiona tak, by masy się bilansowały.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val (edgeOk, maxEdge) = maxEdgeField()
    chosen ?: return null
    if (!edgeOk) return null
    val h = if (surface == DesignSurface.LEVEL) parseNumber(height) ?: return null else null
    return EarthworksInput(chosen.mapNotNull { it.snapshot3() }, surface, h, maxEdge)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun contoursForm(env: CalculatorEnv): CalculationInput? {
    val chosen = terrainPoints(env)
    SectionTitle("Cięcie warstwic")
    var interval by rememberSaveable { mutableStateOf("0.5") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("0.1", "0.25", "0.5", "1", "2", "5").forEach { v ->
            FilterChip(selected = interval == v, onClick = { interval = v }, label = { Text("$v m") })
        }
    }
    Row { NumberField(interval, { interval = it }, "Cięcie (odstęp warstwic)", Modifier, suffix = "m") }
    Text(
        "Co piąta warstwica (zasadnicza) rysowana jest grubiej i opisana wysokością.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val (edgeOk, maxEdge) = maxEdgeField()
    chosen ?: return null
    if (!edgeOk) return null
    val step = parseNumber(interval)?.takeIf { it > 0 } ?: return null
    val hs = chosen.mapNotNull { it.h }
    if ((hs.max() - hs.min()) / step > 500) {
        Text("Za gęste cięcie dla tej różnicy wysokości — zwiększ odstęp.", color = MaterialTheme.colorScheme.error)
        return null
    }
    return ContoursInput(chosen.mapNotNull { it.snapshot3() }, step, maxEdge)
}
