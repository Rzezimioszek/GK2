package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResidualKind
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResidualRow
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationOutput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.ui.components.ResultCard
import com.wordpress.swiateklukasz.gk2.ui.components.ResultRow
import com.wordpress.swiateklukasz.gk2.ui.formatAngle
import com.wordpress.swiateklukasz.gk2.ui.formatArea
import com.wordpress.swiateklukasz.gk2.ui.formatDistance
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.ui.formatSmallAngle

/** Etykieta i sformatowana wartość wyniku (kolejność jak w [CalculationValue]). */
fun describeValues(values: Map<String, Double>, unit: AngleUnit, precision: Int): List<Pair<String, String>> {
    fun angle(v: Double) = formatAngle(Angle(v).normalized(), unit)
    val order = listOf(
        CalculationValue.AZIMUTH to "Azymut",
        CalculationValue.DISTANCE to "Odległość",
        CalculationValue.AREA to "Pole",
        CalculationValue.PERIMETER to "Obwód",
        CalculationValue.LENGTH to "Długość ciągu",
        CalculationValue.ANGULAR_MISCLOSURE to "Odchyłka kątowa",
        CalculationValue.MISCLOSURE_X to "Odchyłka fx",
        CalculationValue.MISCLOSURE_Y to "Odchyłka fy",
        CalculationValue.LINEAR_MISCLOSURE to "Odchyłka liniowa fL",
        CalculationValue.LINE_MISCLOSURE to "Odchyłka miary końcowej fd",
        CalculationValue.DANGER_CIRCLE_MARGIN to "Odległość od koła niebezpiecznego",
        CalculationValue.UNIT_ERROR to "Błąd średni jednostkowy m₀",
        CalculationValue.UNIT_ERROR_LEVELING to "Błąd średni m₀",
        CalculationValue.DEGREES_OF_FREEDOM to "Obserwacje nadliczbowe",
        CalculationValue.SCALE to "Skala k",
        CalculationValue.ROTATION to "Kąt obrotu α",
        CalculationValue.MEAN_ERROR_X to "Błąd średni M_X",
        CalculationValue.MEAN_ERROR_Y to "Błąd średni M_Y",
        CalculationValue.MEAN_ERROR to "Błąd transformacji M_t",
        CalculationValue.TURN_ANGLE to "Kąt zwrotu trasy",
        CalculationValue.ARC_ANGLE to "Kąt środkowy łuku kołowego",
        CalculationValue.CLOTHOID_PARAMETER to "Parametr klotoidy A",
        CalculationValue.CLOTHOID_TAU to "Kąt zwrotu stycznej τ",
        CalculationValue.CLOTHOID_SHIFT to "Odsunięcie łuku H",
        CalculationValue.TANGENT_LENGTH to "Styczna",
        CalculationValue.EXTERNAL_DISTANCE to "Odległość wierzchołka od łuku Z",
        CalculationValue.ARC_LENGTH to "Długość łuku kołowego",
        CalculationValue.TOTAL_LENGTH to "Długość całej krzywej",
        CalculationValue.VOLUME_CUT to "Wykop",
        CalculationValue.VOLUME_FILL to "Nasyp",
        CalculationValue.VOLUME_BALANCE to "Bilans (nasyp − wykop)",
        CalculationValue.AREA_CUT to "Pole wykopu",
        CalculationValue.AREA_FILL to "Pole nasypu",
        CalculationValue.DESIGN_HEIGHT to "Wysokość projektowana",
        CalculationValue.SLOPE_X to "Spadek płaszczyzny wzdłuż X",
        CalculationValue.SLOPE_Y to "Spadek płaszczyzny wzdłuż Y",
        CalculationValue.CONTOUR_INTERVAL to "Cięcie warstwic",
        CalculationValue.CONTOUR_LINES to "Liczba warstwic",
        CalculationValue.MIN_HEIGHT to "Najniższy punkt",
        CalculationValue.MAX_HEIGHT to "Najwyższy punkt",
        CalculationValue.TRIANGLES to "Trójkąty modelu terenu",
        CalculationValue.SUM_BACK to "Suma odczytów wstecz",
        CalculationValue.SUM_FORE to "Suma odczytów w przód",
        CalculationValue.HEIGHT_DIFFERENCE to "Przewyższenie ciągu ΣΔh",
        CalculationValue.LEVELING_MISCLOSURE to "Odchyłka ciągu f",
        CalculationValue.SETUP_DISCREPANCY to "Różnica pomiarów maks.",
    )
    return order.mapNotNull { (key, label) ->
        val v = values[key] ?: return@mapNotNull null
        label to when (key) {
            CalculationValue.AZIMUTH, CalculationValue.DANGER_CIRCLE_MARGIN, CalculationValue.ROTATION,
            CalculationValue.TURN_ANGLE, CalculationValue.ARC_ANGLE, CalculationValue.CLOTHOID_TAU,
            -> angle(v)
            CalculationValue.UNIT_ERROR -> "${formatFixed(v, 3)} (względem założonych σ)"
            CalculationValue.UNIT_ERROR_LEVELING -> "${formatFixed(v * 1000, 1)} mm/√km"
            CalculationValue.DEGREES_OF_FREEDOM -> formatFixed(v, 0)
            CalculationValue.SCALE -> formatFixed(v, 6)
            CalculationValue.MEAN_ERROR_X, CalculationValue.MEAN_ERROR_Y, CalculationValue.MEAN_ERROR,
            CalculationValue.CLOTHOID_SHIFT,
            -> "${formatFixed(v, precision)} m"
            CalculationValue.CLOTHOID_PARAMETER -> "${formatFixed(v, 2)} m"
            CalculationValue.ANGULAR_MISCLOSURE -> formatSmallAngle(Angle(v), unit)
            CalculationValue.AREA, CalculationValue.AREA_CUT, CalculationValue.AREA_FILL -> formatArea(v, precision)
            CalculationValue.VOLUME_CUT, CalculationValue.VOLUME_FILL -> "${formatFixed(v, 2)} m³"
            CalculationValue.VOLUME_BALANCE -> "${if (v > 0) "+" else ""}${formatFixed(v, 2)} m³ " +
                when {
                    kotlin.math.abs(v) < 0.005 -> "(zrównoważone)"
                    v > 0 -> "(brakuje ziemi)"
                    else -> "(nadmiar ziemi)"
                }
            CalculationValue.DESIGN_HEIGHT, CalculationValue.MIN_HEIGHT, CalculationValue.MAX_HEIGHT,
            CalculationValue.CONTOUR_INTERVAL,
            -> "${formatFixed(v, precision)} m"
            CalculationValue.SLOPE_X, CalculationValue.SLOPE_Y -> "${formatFixed(v * 100, 3)} %"
            CalculationValue.TRIANGLES, CalculationValue.CONTOUR_LINES -> formatFixed(v, 0)
            CalculationValue.SUM_BACK, CalculationValue.SUM_FORE, CalculationValue.HEIGHT_DIFFERENCE,
            -> "${formatFixed(v, maxOf(precision, 3))} m"
            CalculationValue.LEVELING_MISCLOSURE -> withLimit(v, values[CalculationValue.LEVELING_TOLERANCE])
            CalculationValue.SETUP_DISCREPANCY -> withLimit(v, values[CalculationValue.SETUP_TOLERANCE])
            CalculationValue.MISCLOSURE_X, CalculationValue.MISCLOSURE_Y,
            CalculationValue.LINEAR_MISCLOSURE, CalculationValue.LINE_MISCLOSURE,
            -> "${formatFixed(v, precision)} m"
            else -> formatDistance(v, precision)
        }
    }
}

/** Odchyłka [m] w milimetrach z oceną względem dopuszczalnej. */
private fun withLimit(value: Double, limit: Double?): String {
    val text = "${formatFixed(value * 1000, 1)} mm"
    if (limit == null) return text
    val ok = kotlin.math.abs(value) <= limit + 1e-9
    return "$text${if (ok) "" else " ZA DUŻA"} (dop. ±${formatFixed(limit * 1000, 1)})"
}

/** Poprawka sformatowana do wyświetlenia. */
fun describeResidual(r: ResidualRow, unit: AngleUnit, precision: Int): String = when (r.kind) {
    ResidualKind.ANGLE -> formatSmallAngle(Angle(r.value), unit)
    ResidualKind.LENGTH -> "${formatFixed(r.value * 1000, 1)} mm"
    ResidualKind.COORDINATES -> "V_X ${formatFixed(r.value, precision)}  V_Y ${formatFixed(r.value2 ?: 0.0, precision)}"
    ResidualKind.WORK_HEIGHT -> (if (r.value > 0) "+" else "") + formatFixed(r.value, precision) + " m " +
        when {
            r.value > 0 -> "nasyp"
            r.value < 0 -> "wykop"
            else -> ""
        }
}

/** Wiersz raportu: etykieta i wartość albo nagłówek grupy (np. stanowisko tyczenia). */
data class ReportRow(val label: String, val value: String = "", val heading: Boolean = false)

/** Sekcja raportu wyniku — wspólna dla ekranu, eksportu CSV i PDF. */
data class ReportSection(val title: String, val rows: List<ReportRow>)

/** Wynik obliczenia jako sekcje: wynik główny, dokładność, poprawki, miary tyczenia. */
fun describeOutput(output: CalculationOutput, unit: AngleUnit, precision: Int): List<ReportSection> {
    val sections = mutableListOf<ReportSection>()
    sections += ReportSection(
        "Wynik",
        buildList {
            output.points.forEach { p ->
                add(ReportRow("${p.name}  X", formatFixed(p.x, precision)))
                add(ReportRow("${p.name}  Y", formatFixed(p.y, precision)))
            }
            output.heights.forEach { (name, h) ->
                val error = output.heightErrors[name]?.let { "  ±${formatFixed(it * 1000, 1)} mm" } ?: ""
                add(ReportRow("$name  H", formatFixed(h, precision) + error))
            }
            describeValues(output.values, unit, precision).forEach { (label, value) -> add(ReportRow(label, value)) }
        },
    )
    if (output.accuracies.isNotEmpty()) {
        sections += ReportSection(
            "Dokładność punktów",
            output.accuracies.flatMap { a ->
                listOf(
                    ReportRow("${a.name}  m_x / m_y", "${formatFixed(a.mx, precision)} / ${formatFixed(a.my, precision)} m"),
                    ReportRow("${a.name}  m_P", "${formatFixed(a.mp, precision)} m"),
                    ReportRow("${a.name}  elipsa a / b", "${formatFixed(a.semiMajor, precision)} / ${formatFixed(a.semiMinor, precision)} m"),
                    ReportRow("${a.name}  azymut osi a", formatAngle(Angle(a.azimuthRadians), unit)),
                )
            },
        )
    }
    if (output.residuals.isNotEmpty()) {
        val title = if (output.residuals.all { it.kind == ResidualKind.WORK_HEIGHT }) "Wysokości robocze (projekt − teren)" else "Poprawki"
        sections += ReportSection(title, output.residuals.map { r -> ReportRow(r.label, describeResidual(r, unit, precision)) })
    }
    if (output.stakeout.isNotEmpty()) {
        sections += ReportSection(
            "Miary do tyczenia (biegunowo)",
            output.stakeout.groupBy { it.station to it.reference }.flatMap { (key, rows) ->
                listOf(ReportRow("Stanowisko ${key.first}, nawiązanie na ${key.second}", heading = true)) +
                    rows.map { r -> ReportRow(r.name, "${formatAngle(Angle(r.angleRadians), unit)}  ${formatFixed(r.distance, precision)} m") }
            },
        )
    }
    return sections
}

@Composable
fun OutputView(output: CalculationOutput, unit: AngleUnit, precision: Int) {
    describeOutput(output, unit, precision).forEach { section ->
        if (section.rows.isEmpty()) return@forEach
        ResultCard(section.title) {
            section.rows.forEach { row ->
                if (row.heading) {
                    Text(row.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                } else {
                    ResultRow(row.label, row.value)
                }
            }
        }
    }
}
