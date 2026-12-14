package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.runtime.Composable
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
    )
    return order.mapNotNull { (key, label) ->
        val v = values[key] ?: return@mapNotNull null
        label to when (key) {
            CalculationValue.AZIMUTH, CalculationValue.DANGER_CIRCLE_MARGIN -> angle(v)
            CalculationValue.ANGULAR_MISCLOSURE -> formatSmallAngle(Angle(v), unit)
            CalculationValue.AREA -> formatArea(v, precision)
            CalculationValue.MISCLOSURE_X, CalculationValue.MISCLOSURE_Y,
            CalculationValue.LINEAR_MISCLOSURE, CalculationValue.LINE_MISCLOSURE,
            -> "${formatFixed(v, precision)} m"
            else -> formatDistance(v, precision)
        }
    }
}

@Composable
fun OutputView(output: CalculationOutput, unit: AngleUnit, precision: Int) {
    ResultCard("Wynik") {
        output.points.forEach { p ->
            ResultRow("${p.name}  X", formatFixed(p.x, precision))
            ResultRow("${p.name}  Y", formatFixed(p.y, precision))
        }
        describeValues(output.values, unit, precision).forEach { (label, value) -> ResultRow(label, value) }
    }
}
