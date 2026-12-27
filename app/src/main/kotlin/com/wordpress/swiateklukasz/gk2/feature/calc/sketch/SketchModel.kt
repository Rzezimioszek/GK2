package com.wordpress.swiateklukasz.gk2.feature.calc.sketch

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.EarthworksInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.SpatialPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.Tin
import com.wordpress.swiateklukasz.gk2.core.geodesy.contours
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationOutput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.LineOffsets
import com.wordpress.swiateklukasz.gk2.core.geodesy.azimuthAndDistance
import com.wordpress.swiateklukasz.gk2.core.geodesy.orthogonalPoint
import com.wordpress.swiateklukasz.gk2.ui.formatAngle
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.ui.formatSmallAngle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Rodzaj punktu na szkicu: dany (stały), wyznaczony, pomocniczy (spodek domiaru, środek łuku…). */
enum class SketchPointKind { KNOWN, NEW, AUX }

enum class SketchLineStyle { SOLID, DASHED, THIN, ARROW, BOLD, CONTOUR, CONTOUR_INDEX }

/** Wypełnienie wieloboku: zwykłe (pole), wykop, nasyp. */
enum class SketchTone { DEFAULT, CUT, FILL }

/**
 * Element szkicu we współrzędnych geodezyjnych (X — północ, Y — wschód).
 * Łuki kątów mają promień w dp ekranu (stała wielkość niezależnie od skali), kierunki jako azymuty.
 */
sealed interface SketchElement {
    data class Point(val at: Coordinates, val label: String, val kind: SketchPointKind) : SketchElement
    data class Line(val a: Coordinates, val b: Coordinates, val style: SketchLineStyle, val label: String? = null) : SketchElement
    /** Łamana; [label] (np. wysokość warstwicy) opisany przy środkowym wierzchołku. */
    data class Polyline(val points: List<Coordinates>, val style: SketchLineStyle, val closed: Boolean = false, val label: String? = null) : SketchElement
    data class Polygon(val points: List<Coordinates>, val label: String? = null, val tone: SketchTone = SketchTone.DEFAULT) : SketchElement

    /** Łuk kąta w [at] od azymutu [from] w prawo o [sweep] (radiany), z etykietą. */
    data class AngleArc(val at: Coordinates, val from: Double, val sweep: Double, val label: String, val radiusDp: Float = 28f) : SketchElement

    /** Elipsa błędu w terenie, powiększona [scale] razy (półosie już przemnożone). */
    data class Ellipse(val center: Coordinates, val semiMajor: Double, val semiMinor: Double, val azimuth: Double) : SketchElement

    /** Strzałka północy przy punkcie z łukiem azymutu. */
    data class NorthArrow(val at: Coordinates) : SketchElement
}

/** Szkic: elementy, krótka legenda (np. skala powiększenia elips) i opis schematu. */
data class SketchModel(val elements: List<SketchElement>, val notes: List<String> = emptyList()) {
    val isEmpty: Boolean get() = elements.isEmpty()
}

private fun az(a: Coordinates, b: Coordinates) = azimuthAndDistance(a, b).getOrNull()?.azimuth?.radians ?: 0.0
private fun dist(a: Coordinates, b: Coordinates) = a.distanceTo(b)
private fun PointSnapshot.c() = coordinates

/**
 * Szkic do wykonanego obliczenia: dane (punkty stałe), konstrukcja (promienie, domiary, styczne)
 * i wynik (punkty wyznaczone, wartości). Dla niwelacji — schemat sieci (punkty bez położenia).
 */
fun buildSketch(input: CalculationInput, output: CalculationOutput, unit: AngleUnit, precision: Int): SketchModel {
    val e = mutableListOf<SketchElement>()
    val notes = mutableListOf<String>()
    fun d(m: Double) = "${formatFixed(m, max(1, precision - 1))} m"
    fun a(rad: Double) = formatAngle(Angle(rad).normalized(), unit)
    fun known(p: PointSnapshot) { e += SketchElement.Point(p.c(), p.name, SketchPointKind.KNOWN) }
    fun new(p: PointSnapshot) { e += SketchElement.Point(p.c(), p.name, SketchPointKind.NEW) }

    when (input) {
        is InverseInput -> {
            val aAB = az(input.from.c(), input.to.c())
            e += SketchElement.NorthArrow(input.from.c())
            e += SketchElement.AngleArc(input.from.c(), 0.0, aAB, "A = ${a(aAB)}", 36f)
            e += SketchElement.Line(input.from.c(), input.to.c(), SketchLineStyle.ARROW, "d = ${d(dist(input.from.c(), input.to.c()))}")
            known(input.from); known(input.to)
        }
        is PolarInput -> {
            e += SketchElement.Line(input.station.c(), input.reference.c(), SketchLineStyle.DASHED)
            val ref = az(input.station.c(), input.reference.c())
            input.targets.zip(output.points).forEachIndexed { i, (t, p) ->
                e += SketchElement.Line(input.station.c(), p.c(), SketchLineStyle.SOLID, d(t.distance))
                e += SketchElement.AngleArc(input.station.c(), ref, Angle(t.angleRadians).normalized().radians, a(t.angleRadians), 26f + 18f * i)
            }
            known(input.station); known(input.reference); output.points.forEach(::new)
            notes += "Kąt mierzony w prawo od kierunku nawiązania (linia przerywana)."
        }
        is OrthogonalInput -> {
            val s = input.lineStart.c()
            val t = input.lineEnd.c()
            val scale = input.measuredLength?.let { dist(s, t) / it } ?: 1.0
            e += SketchElement.Line(s, t, SketchLineStyle.ARROW, "linia pomiarowa ${input.lineStart.name}→${input.lineEnd.name}")
            input.targets.zip(output.points).forEach { (o, p) ->
                val foot = orthogonalPoint(s, t, LineOffsets(o.chainage * scale, 0.0)).getOrNull() ?: return@forEach
                e += SketchElement.Point(foot, "", SketchPointKind.AUX)
                e += SketchElement.Line(foot, p.c(), SketchLineStyle.DASHED, "h = ${d(o.offset)}")
                e += SketchElement.Line(s, foot, SketchLineStyle.THIN)
            }
            known(input.lineStart); known(input.lineEnd); output.points.forEach(::new)
            notes += "Rzędne (linie przerywane) dodatnie w prawo, patrząc z ${input.lineStart.name} na ${input.lineEnd.name}."
        }
        is LinearIntersectionInput -> {
            val p = output.points.firstOrNull()
            e += SketchElement.Line(input.a.c(), input.b.c(), SketchLineStyle.DASHED, "baza ${d(dist(input.a.c(), input.b.c()))}")
            if (p != null) {
                e += SketchElement.Line(input.a.c(), p.c(), SketchLineStyle.SOLID, d(input.distanceFromA))
                e += SketchElement.Line(input.b.c(), p.c(), SketchLineStyle.SOLID, d(input.distanceFromB))
            }
            known(input.a); known(input.b); output.points.forEach(::new)
        }
        is AngularIntersectionInput -> {
            val p = output.points.firstOrNull()
            e += SketchElement.Line(input.a.c(), input.b.c(), SketchLineStyle.SOLID, "baza ${d(dist(input.a.c(), input.b.c()))}")
            if (p != null) {
                e += SketchElement.Line(input.a.c(), p.c(), SketchLineStyle.DASHED)
                e += SketchElement.Line(input.b.c(), p.c(), SketchLineStyle.DASHED)
                // Łuk wewnątrz trójkąta: od ramienia leżącego „na lewo” do drugiego, w prawo.
                fun inner(at: Coordinates, r1: Coordinates, r2: Coordinates, label: String) {
                    val a1 = az(at, r1)
                    val a2 = az(at, r2)
                    val sweep = Angle(a2 - a1).normalized().radians
                    e += if (sweep <= PI) SketchElement.AngleArc(at, a1, sweep, label) else SketchElement.AngleArc(at, a2, 2 * PI - sweep, label)
                }
                inner(input.a.c(), input.b.c(), p.c(), "α = ${a(input.alphaRadians)}")
                inner(input.b.c(), input.a.c(), p.c(), "β = ${a(input.betaRadians)}")
            }
            known(input.a); known(input.b); output.points.forEach(::new)
        }
        is ResectionInput -> {
            val p = output.points.firstOrNull()
            if (p != null) {
                listOf(input.left, input.middle, input.right).forEach { e += SketchElement.Line(p.c(), it.c(), SketchLineStyle.DASHED) }
                e += SketchElement.AngleArc(p.c(), az(p.c(), input.left.c()), input.alphaRadians, "α = ${a(input.alphaRadians)}", 30f)
                e += SketchElement.AngleArc(p.c(), az(p.c(), input.middle.c()), input.betaRadians, "β = ${a(input.betaRadians)}", 44f)
            }
            known(input.left); known(input.middle); known(input.right); output.points.forEach(::new)
            output.values[CalculationValue.DANGER_CIRCLE_MARGIN]?.let { notes += "Odległość kątowa od koła niebezpiecznego: ${a(it)}" }
        }
        is AreaInput -> {
            val area = output.values[CalculationValue.AREA]
            e += SketchElement.Polygon(input.vertices.map { it.c() }, area?.let { "P = ${formatFixed(it, max(0, precision - 1))} m²" })
            input.vertices.forEach(::known)
        }
        is OpenTraverseInput -> {
            val route = listOf(input.startReference.c(), input.start.c()) + output.points.map { it.c() } +
                listOf(input.end.c(), input.endReference.c())
            e += SketchElement.Line(route[0], route[1], SketchLineStyle.BOLD)
            e += SketchElement.Line(route[route.size - 2], route.last(), SketchLineStyle.BOLD)
            for (i in 1 until route.size - 2) {
                e += SketchElement.Line(route[i], route[i + 1], SketchLineStyle.SOLID, d(input.distances.getOrElse(i - 1) { dist(route[i], route[i + 1]) }))
            }
            known(input.startReference); known(input.start); known(input.end); known(input.endReference)
            output.points.forEach(::new)
            output.values[CalculationValue.ANGULAR_MISCLOSURE]?.let { notes += "f_α = ${formatSmallAngle(Angle(it), unit)}" }
            output.values[CalculationValue.LINEAR_MISCLOSURE]?.let { notes += "f_L = ${formatFixed(it, precision)} m" }
            notes += "Grube odcinki — boki nawiązania."
        }
        is NetworkInput -> {
            val coords = (input.fixed + output.points).associate { it.name to it.c() }
            input.observations.forEach { o ->
                val s = coords[o.station] ?: return@forEach
                val t = coords[o.target] ?: return@forEach
                e += SketchElement.Line(s, t, if (o.type == ObservationType.DISTANCE) SketchLineStyle.SOLID else SketchLineStyle.DASHED)
                if (o.type == ObservationType.ANGLE) {
                    coords[o.target2]?.let { e += SketchElement.Line(s, it, SketchLineStyle.DASHED) }
                }
            }
            val extent = coords.values.let { all ->
                if (all.size < 2) 1.0 else max(all.maxOf { it.x } - all.minOf { it.x }, all.maxOf { it.y } - all.minOf { it.y })
            }
            val maxAxis = output.accuracies.maxOfOrNull { it.semiMajor } ?: 0.0
            // Elipsy powiększone tak, by największa miała ok. 15% rozmiaru szkicu.
            val factor = if (maxAxis > 0) niceFactor(extent * 0.15 / maxAxis) else 1.0
            output.accuracies.forEach { acc ->
                coords[acc.name]?.let { c -> e += SketchElement.Ellipse(c, acc.semiMajor * factor, acc.semiMinor * factor, acc.azimuthRadians) }
            }
            input.fixed.forEach(::known); output.points.forEach(::new)
            notes += "Linie ciągłe — długości, przerywane — kierunki i kąty."
            if (output.accuracies.isNotEmpty()) notes += "Elipsy błędów powiększone ×${formatFixed(factor, 0)}."
        }
        is LevelingLogInput -> {
            val r = (input.run() as? GeodesyResult.Success)?.value
            if (r != null) {
                // Profil: kolejne punkty w równych odstępach, wysokości przewyższone do 1/3 szerokości.
                val turning = listOf(input.start.h) + r.foreHeights
                val all = turning + r.intermediateHeights.flatten()
                val width = 20.0 * input.stations.size
                val range = all.max() - all.min()
                val factor = if (range > 1e-6) width * 0.35 / range else 0.0
                fun at(position: Double, h: Double) = Coordinates((h - all.min()) * factor, position * 20)
                val dense = input.stations.size > 12
                fun label(name: String, h: Double) = if (dense) name else "$name  ${formatFixed(h, precision)}"
                e += SketchElement.Polyline(turning.mapIndexed { i, h -> at(i.toDouble(), h) }, SketchLineStyle.SOLID)
                // Miejsce na opis ostatniego punktu — sam niczego nie rysuje, tylko poszerza zasięg.
                e += SketchElement.Polyline(listOf(at(input.stations.size * 1.25, input.start.h)), SketchLineStyle.THIN)
                input.stations.forEachIndexed { i, s ->
                    s.intermediates.zip(r.intermediateHeights[i]).forEachIndexed { j, (p, h) ->
                        e += SketchElement.Point(at(i + (j + 1.0) / (s.intermediates.size + 1), h), label(p.name, h), SketchPointKind.AUX)
                    }
                    val fixed = s.foreName == input.end?.name
                    e += SketchElement.Point(at(i + 1.0, r.foreHeights[i]), label(s.foreName, r.foreHeights[i]), if (fixed) SketchPointKind.KNOWN else SketchPointKind.NEW)
                }
                e += SketchElement.Point(at(0.0, input.start.h), label(input.start.name, input.start.h), SketchPointKind.KNOWN)
                notes += "Profil schematyczny: odstępy punktów równe, wysokości przewyższone. Małe kółka — punkty pośrednie."
            }
        }
        is LevelingNetworkInput -> {
            // Schemat: punkty na okręgu (wysokości nie mają położenia), strzałki od → do z Δh.
            val names = (input.benchmarks.map { it.name } + input.observations.flatMap { listOf(it.from, it.to) }).distinct()
            val r = 50.0
            val pos = names.mapIndexed { i, n ->
                val t = 2 * PI * i / names.size
                n to Coordinates(r * cos(t), r * sin(t))
            }.toMap()
            input.observations.forEach { o ->
                e += SketchElement.Line(pos.getValue(o.from), pos.getValue(o.to), SketchLineStyle.ARROW,
                    "Δh ${formatFixed(o.heightDifference, precision)} (${formatFixed(o.lengthKm, 2)} km)")
            }
            names.forEach { n ->
                val bench = input.benchmarks.firstOrNull { it.name == n }
                val h = bench?.h ?: output.heights[n]
                val label = if (h != null) "$n  H=${formatFixed(h, precision)}" else n
                e += SketchElement.Point(pos.getValue(n), label, if (bench != null) SketchPointKind.KNOWN else SketchPointKind.NEW)
            }
            notes += "Schemat sieci (bez skali): trójkąty — repery, kółka — punkty wyznaczane; strzałka od → do."
        }
        is HelmertInput -> {
            // W układzie wtórnym: punkty dostosowania z poprawkami (powiększonymi) i przeliczone punkty.
            val targets = input.control.map { PointSnapshot(it.name, it.targetX, it.targetY) }
            targets.forEach(::known)
            output.points.forEach(::new)
            val extent = (targets + output.points).let { all ->
                if (all.size < 2) 1.0 else max(all.maxOf { it.x } - all.minOf { it.x }, all.maxOf { it.y } - all.minOf { it.y })
            }
            val maxV = output.residuals.maxOfOrNull { kotlin.math.hypot(it.value, it.value2 ?: 0.0) } ?: 0.0
            if (maxV > 1e-9) {
                val factor = niceFactor(extent * 0.08 / maxV)
                output.residuals.zip(targets).forEach { (v, t) ->
                    val end = Coordinates(t.x + v.value * factor, t.y + (v.value2 ?: 0.0) * factor)
                    e += SketchElement.Line(t.c(), end, SketchLineStyle.ARROW)
                }
                notes += "Strzałki — poprawki V punktów dostosowania powiększone ×${formatFixed(factor, 0)}."
            }
            notes += "Szkic w układzie wtórnym."
        }
        is CircularCurveInput -> {
            curveSketch(e, input.start, input.vertex, input.end, output, listOf("PŁ", "SŁ", "KŁ").map { input.prefix + it })
        }
        is TransitionCurveInput -> {
            curveSketch(e, input.start, input.vertex, input.end, output, listOf("O1", "P1", "SŁ", "P2", "O2").map { input.prefix + it })
            notes += "Odcinki O1–P1 i P2–O2 — klotoidy, P1–P2 — łuk kołowy."
        }
        is EarthworksInput -> {
            val model = input.model()
            if (model != null) {
                val (tin, r) = model
                fun c(i: Int) = Coordinates(tin.points[i].x, tin.points[i].y)
                // Trójkąty przecięte linią robót zerowych dzielone na część wykopu i nasypu.
                tin.triangles.forEach { t ->
                    splitByZero(t.vertices.map(::c), t.vertices.map { r.differences[it] }).forEach { (poly, fill) ->
                        e += SketchElement.Polygon(poly, tone = if (fill) SketchTone.FILL else SketchTone.CUT)
                    }
                }
                // Linia robót zerowych: kontur d = 0 na modelu różnic.
                val diffTin = Tin(tin.points.mapIndexed { i, p -> SpatialPoint(p.x, p.y, r.differences[i]) }, tin.triangles)
                (contours(diffTin, 1e9, 0.0) as? GeodesyResult.Success)?.value?.forEach { line ->
                    e += SketchElement.Polyline(line.points, SketchLineStyle.DASHED, closed = line.closed)
                }
                val dense = input.points.size > 40
                input.points.forEachIndexed { i, p ->
                    val d = r.differences[i]
                    val label = if (dense) "" else "${p.name} ${if (d > 0) "+" else ""}${formatFixed(d, 2)}"
                    e += SketchElement.Point(c(i), label, if (dense) SketchPointKind.AUX else SketchPointKind.KNOWN)
                }
                notes += "Czerwone — wykop, niebieskie — nasyp, linia przerywana — linia robót zerowych." +
                    if (!dense) " Przy punktach wysokość robocza (projekt − teren)." else ""
            }
        }
        is ContoursInput -> {
            val model = input.model()
            if (model != null) {
                val (tin, lines) = model
                fun c(i: Int) = Coordinates(tin.points[i].x, tin.points[i].y)
                tin.triangles.forEach { t -> e += SketchElement.Polyline(t.vertices.map(::c), SketchLineStyle.THIN, closed = true) }
                val index = input.interval * 5
                lines.forEach { l ->
                    val major = kotlin.math.abs(l.level / index - kotlin.math.round(l.level / index)) < 1e-6
                    e += SketchElement.Polyline(
                        l.points,
                        if (major) SketchLineStyle.CONTOUR_INDEX else SketchLineStyle.CONTOUR,
                        closed = l.closed,
                        label = if (major || lines.map { it.level }.distinct().size <= 6) formatFixed(l.level, if (input.interval < 1) 2 else 0) else null,
                    )
                }
                val dense = input.points.size > 40
                input.points.forEachIndexed { i, p ->
                    e += SketchElement.Point(c(i), if (dense) "" else formatFixed(p.h, 2), SketchPointKind.AUX)
                }
                fun m(v: Double) = formatFixed(v, 3).trimEnd('0').trimEnd('.')
                notes += "Warstwice co ${m(input.interval)} m; grubsze — zasadnicze (co ${m(index)} m)." +
                    " Cienkie linie — trójkąty modelu terenu."
            }
        }
    }
    return SketchModel(e, notes)
}

private fun curveSketch(
    e: MutableList<SketchElement>,
    start: PointSnapshot,
    vertex: PointSnapshot,
    end: PointSnapshot,
    output: CalculationOutput,
    mainNames: List<String>,
) {
    val byName = output.points.associateBy { it.name }
    val main = mainNames.mapNotNull { byName[it] }
    val first = main.firstOrNull()
    val last = main.lastOrNull()
    // Styczne od wierzchołka do punktów styku i nieco dalej — punkty na stycznych bywają daleko
    // i zmniejszałyby szkic krzywej; pokazujemy je tylko, gdy leżą w tym zasięgu.
    fun tangent(toward: PointSnapshot, touch: PointSnapshot?) {
        val v = vertex.coordinates
        val t = touch?.coordinates ?: toward.coordinates
        val reach = v.distanceTo(t) * 1.3
        val full = v.distanceTo(toward.coordinates)
        val stop = if (full <= reach || full == 0.0) toward.coordinates else Coordinates(
            v.x + (toward.x - v.x) * reach / full,
            v.y + (toward.y - v.y) * reach / full,
        )
        e += SketchElement.Line(v, stop, SketchLineStyle.DASHED)
        if (full <= reach) e += SketchElement.Point(toward.coordinates, toward.name, SketchPointKind.KNOWN)
    }
    tangent(start, first)
    tangent(end, last)
    val ordered = orderAlongCurve(output.points, first, last)
    if (ordered.size >= 2) e += SketchElement.Polyline(ordered.map { it.coordinates }, SketchLineStyle.BOLD)
    e += SketchElement.Point(vertex.coordinates, vertex.name, SketchPointKind.KNOWN)
    output.points.forEach { p ->
        e += SketchElement.Point(p.coordinates, p.name, if (p in main) SketchPointKind.NEW else SketchPointKind.AUX)
    }
}

/** Najbliższy sąsiad od pierwszego punktu głównego — wystarcza dla gęsto tyczonych krzywych. */
private fun orderAlongCurve(points: List<PointSnapshot>, first: PointSnapshot?, last: PointSnapshot?): List<PointSnapshot> {
    if (first == null) return points
    val rest = points.toMutableList().apply { remove(first) }
    val out = mutableListOf(first)
    while (rest.isNotEmpty()) {
        val cur = out.last()
        val next = rest.minBy { it.coordinates.distanceTo(cur.coordinates) }
        // Koniec krzywej zostawiamy na sam koniec, żeby nie „przeskoczyć” po drugiej stronie.
        if (next == last && rest.size > 1) {
            val alt = rest.filter { it != last }.minBy { it.coordinates.distanceTo(cur.coordinates) }
            out += alt; rest.remove(alt)
        } else {
            out += next; rest.remove(next)
        }
    }
    return out
}

/**
 * Podział trójkąta (wierzchołki [p], różnice projekt − teren [d]) linią d = 0 na wieloboki nasypu (true) i wykopu (false).
 */
internal fun splitByZero(p: List<Coordinates>, d: List<Double>): List<Pair<List<Coordinates>, Boolean>> {
    if (d.all { it >= 0 }) return listOf(p to true)
    if (d.all { it <= 0 }) return listOf(p to false)
    val fill = mutableListOf<Coordinates>()
    val cut = mutableListOf<Coordinates>()
    for (i in 0..2) {
        val j = (i + 1) % 3
        if (d[i] >= 0) fill += p[i] else cut += p[i]
        if ((d[i] > 0 && d[j] < 0) || (d[i] < 0 && d[j] > 0)) {
            val t = d[i] / (d[i] - d[j])
            val z = Coordinates(p[i].x + t * (p[j].x - p[i].x), p[i].y + t * (p[j].y - p[i].y))
            fill += z
            cut += z
        }
    }
    return listOf(fill to true, cut to false).filter { it.first.size >= 3 }
}

/** Zaokrąglenie współczynnika powiększenia do 1, 2, 5 × 10ⁿ. */
internal fun niceFactor(raw: Double): Double {
    if (raw <= 1.0) return 1.0
    val magnitude = Math.pow(10.0, kotlin.math.floor(kotlin.math.log10(raw)))
    return listOf(1.0, 2.0, 5.0, 10.0).map { it * magnitude }.last { it <= raw }
}
