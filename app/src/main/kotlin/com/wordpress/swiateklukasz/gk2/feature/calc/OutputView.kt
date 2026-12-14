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
            CalculationValue.AREA -> formatArea(v, precision)
            CalculationValue.MISCLOSURE_X, CalculationValue.MISCLOSURE_Y,
            CalculationValue.LINEAR_MISCLOSURE, CalculationValue.LINE_MISCLOSURE,
            -> "${formatFixed(v, precision)} m"
            else -> formatDistance(v, precision)
        }
    }
}

/** Poprawka sformatowana do wyświetlenia. */
fun describeResidual(r: ResidualRow, unit: AngleUnit, precision: Int): String = when (r.kind) {
    ResidualKind.ANGLE -> formatSmallAngle(Angle(r.value), unit)
    ResidualKind.LENGTH -> "${formatFixed(r.value * 1000, 1)} mm"
    ResidualKind.COORDINATES -> "V_X ${formatFixed(r.value, precision)}  V_Y ${formatFixed(r.value2 ?: 0.0, precision)}"
}

@Composable
fun OutputView(output: CalculationOutput, unit: AngleUnit, precision: Int) {
    ResultCard("Wynik") {
        output.points.forEach { p ->
            ResultRow("${p.name}  X", formatFixed(p.x, precision))
            ResultRow("${p.name}  Y", formatFixed(p.y, precision))
        }
        output.heights.forEach { (name, h) ->
            val error = output.heightErrors[name]?.let { "  ±${formatFixed(it * 1000, 1)} mm" } ?: ""
            ResultRow("$name  H", formatFixed(h, precision) + error)
        }
        describeValues(output.values, unit, precision).forEach { (label, value) -> ResultRow(label, value) }
    }
    if (output.accuracies.isNotEmpty()) {
        ResultCard("Dokładność punktów") {
            output.accuracies.forEach { a ->
                ResultRow("${a.name}  m_x / m_y", "${formatFixed(a.mx, precision)} / ${formatFixed(a.my, precision)} m")
                ResultRow("${a.name}  m_P", "${formatFixed(a.mp, precision)} m")
                ResultRow(
                    "${a.name}  elipsa a / b",
                    "${formatFixed(a.semiMajor, precision)} / ${formatFixed(a.semiMinor, precision)} m",
                )
                ResultRow("${a.name}  azymut osi a", formatAngle(Angle(a.azimuthRadians), unit))
            }
        }
    }
    if (output.residuals.isNotEmpty()) {
        ResultCard("Poprawki") {
            output.residuals.forEach { r -> ResultRow(r.label, describeResidual(r, unit, precision)) }
        }
    }
    if (output.stakeout.isNotEmpty()) {
        ResultCard("Miary do tyczenia (biegunowo)") {
            output.stakeout.groupBy { it.station to it.reference }.forEach { (key, rows) ->
                Text(
                    "Stanowisko ${key.first}, nawiązanie na ${key.second}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 4.dp),
                )
                rows.forEach { r ->
                    ResultRow(r.name, "${formatAngle(Angle(r.angleRadians), unit)}  ${formatFixed(r.distance, precision)} m")
                }
            }
        }
    }
}
