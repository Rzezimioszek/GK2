package com.wordpress.swiateklukasz.gk2.feature.history

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import com.wordpress.swiateklukasz.gk2.ui.formatAngle
import com.wordpress.swiateklukasz.gk2.ui.formatDistance
import com.wordpress.swiateklukasz.gk2.ui.formatFixed

/** Dane wejściowe zapisanego obliczenia jako pary „etykieta — wartość” (w jednostkach projektu). */
fun describeInput(input: CalculationInput, unit: AngleUnit, precision: Int): List<Pair<String, String>> {
    fun p(label: String, s: PointSnapshot) = label to "${s.name}  (${formatFixed(s.x, precision)}; ${formatFixed(s.y, precision)})"
    fun a(rad: Double) = formatAngle(Angle(rad), unit)
    fun d(m: Double) = formatDistance(m, precision)
    fun side(s: Side) = if (s == Side.LEFT) "po lewej A→B" else "po prawej A→B"
    return when (input) {
        is InverseInput -> listOf(p("Od", input.from), p("Do", input.to))
        is PolarInput -> listOf(p("Stanowisko", input.station), p("Nawiązanie", input.reference)) +
            input.targets.map { it.name to "${a(it.angleRadians)}, ${d(it.distance)}" }
        is OrthogonalInput -> listOfNotNull(
            p("Początek linii", input.lineStart),
            p("Koniec linii", input.lineEnd),
            input.measuredLength?.let { "Miara końcowa" to d(it) },
        ) + input.targets.map { it.name to "bieżąca ${d(it.chainage)}, domiar ${d(it.offset)}" }
        is LinearIntersectionInput -> listOf(
            p("A", input.a), p("B", input.b), "A–P" to d(input.distanceFromA), "B–P" to d(input.distanceFromB),
            "Strona" to side(input.side),
        )
        is AngularIntersectionInput -> listOf(
            p("A", input.a), p("B", input.b), "α" to a(input.alphaRadians), "β" to a(input.betaRadians),
            "Strona" to side(input.side),
        )
        is ResectionInput -> listOf(
            p("L", input.left), p("M", input.middle), p("R", input.right),
            "α (L→M)" to a(input.alphaRadians), "β (M→R)" to a(input.betaRadians),
        )
        is AreaInput -> listOf("Wierzchołki" to input.vertices.joinToString(" – ") { it.name })
        is OpenTraverseInput -> buildList {
            add(p("Nawiązanie A", input.startReference))
            add(p("Początek B", input.start))
            add(p("Koniec C", input.end))
            add(p("Nawiązanie D", input.endReference))
            add("Kąty" to if (input.angleType == TraverseAngles.LEFT) "lewe" else "prawe")
            val stations = listOf(input.start.name) + input.newPointNames + input.end.name
            stations.forEachIndexed { i, name ->
                val dist = input.distances.getOrNull(i)?.let { ", bok ${d(it)}" } ?: ""
                add(name to "${a(input.anglesRadians[i])}$dist")
            }
        }
    }
}
