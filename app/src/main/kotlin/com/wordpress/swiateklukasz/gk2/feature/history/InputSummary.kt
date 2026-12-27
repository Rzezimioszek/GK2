package com.wordpress.swiateklukasz.gk2.feature.history

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.DesignSurface
import com.wordpress.swiateklukasz.gk2.core.data.calc.EarthworksInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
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
        is NetworkInput -> buildList {
            add("Punkty stałe" to input.fixed.joinToString { it.name })
            add("Wyznaczane (przybliżone)" to input.unknown.joinToString { it.name })
            input.observations.forEach { o ->
                val value = if (o.type == ObservationType.DISTANCE) d(o.value) else a(o.value)
                add(o.label to value)
            }
        }
        is LevelingLogInput -> buildList {
            fun r(v: Double) = formatFixed(v, maxOf(precision, 3))
            add("Reper początkowy ${input.start.name}" to "H = ${formatFixed(input.start.h, precision)} m")
            input.end?.let { add("Reper końcowy ${it.name}" to "H = ${formatFixed(it.h, precision)} m") }
            input.lengthKm?.let { add("Długość ciągu" to "${formatFixed(it, 2)} km") }
            input.stations.forEachIndexed { i, s ->
                val label = "St. ${i + 1}: ${input.backName(i)}→${s.foreName}"
                add(label to "wstecz ${r(s.back)}, w przód ${r(s.fore)}")
                val b2 = s.back2
                val f2 = s.fore2
                if (b2 != null && f2 != null) add("$label (II)" to "wstecz ${r(b2)}, w przód ${r(f2)}")
                s.intermediates.forEach { add("St. ${i + 1}: pośredni ${it.name}" to r(it.reading)) }
            }
        }
        is LevelingNetworkInput -> buildList {
            input.benchmarks.forEach { add("Reper ${it.name}" to "H = ${formatFixed(it.h, precision)} m") }
            input.observations.forEach {
                add("Δh ${it.from}→${it.to}" to "${formatFixed(it.heightDifference, precision)} m, ${formatFixed(it.lengthKm, 2)} km")
            }
        }
        is HelmertInput -> buildList {
            input.control.forEach {
                add(
                    "Dostosowania ${it.name}" to
                        "(${formatFixed(it.x, precision)}; ${formatFixed(it.y, precision)}) → " +
                        "(${formatFixed(it.targetX, precision)}; ${formatFixed(it.targetY, precision)})",
                )
            }
            add("Transformowane" to input.points.joinToString { it.name })
            add("Przyrostek nazw" to input.suffix.ifEmpty { "(brak)" })
        }
        is CircularCurveInput -> listOfNotNull(
            p("Na stycznej", input.start), p("Wierzchołek", input.vertex), p("Na stycznej", input.end),
            "R" to d(input.radius), input.step?.let { "Krok" to d(it) },
        )
        is EarthworksInput -> listOfNotNull(
            "Punkty terenu" to "${input.points.size}: ${input.points.take(12).joinToString { it.name }}${if (input.points.size > 12) " …" else ""}",
            "Powierzchnia projektowa" to when (input.surface) {
                DesignSurface.LEVEL -> "poziom H = ${formatFixed(input.designHeight ?: 0.0, precision)} m"
                DesignSurface.BALANCED -> "poziom zrównoważony (wykop = nasyp)"
                DesignSurface.PLANE -> "płaszczyzna MNK (zrównoważona)"
            },
            input.maxEdge?.let { "Maks. bok trójkąta" to d(it) },
        )
        is ContoursInput -> listOfNotNull(
            "Punkty terenu" to "${input.points.size}: ${input.points.take(12).joinToString { it.name }}${if (input.points.size > 12) " …" else ""}",
            "Cięcie warstwic" to d(input.interval),
            input.maxEdge?.let { "Maks. bok trójkąta" to d(it) },
        )
        is TransitionCurveInput -> listOfNotNull(
            p("Na stycznej", input.start), p("Wierzchołek", input.vertex), p("Na stycznej", input.end),
            "R" to d(input.radius), "L klotoidy" to d(input.clothoidLength), input.step?.let { "Krok" to d(it) },
        )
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
