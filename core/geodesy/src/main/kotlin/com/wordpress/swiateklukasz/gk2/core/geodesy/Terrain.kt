package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max

/** Trójkąt numerycznego modelu terenu — indeksy wierzchołków w liście punktów (przeciwnie do ruchu wskazówek w X/Y). */
data class Triangle(val a: Int, val b: Int, val c: Int) {
    val vertices get() = listOf(a, b, c)
}

/** Numeryczny model terenu (TIN): punkty i trójkąty. */
data class Tin(val points: List<SpatialPoint>, val triangles: List<Triangle>) {
    fun area(t: Triangle): Double = triangleArea(points[t.a], points[t.b], points[t.c])

    /** Pole powierzchni modelu w rzucie [m²]. */
    val area: Double get() = triangles.sumOf { area(it) }

    /** Krawędzie na obwodzie modelu (należące do jednego trójkąta). */
    fun boundaryEdges(): List<Pair<Int, Int>> {
        val count = HashMap<Pair<Int, Int>, Int>()
        triangles.forEach { t ->
            listOf(t.a to t.b, t.b to t.c, t.c to t.a).forEach { (i, j) ->
                val k = if (i < j) i to j else j to i
                count[k] = (count[k] ?: 0) + 1
            }
        }
        return count.filterValues { it == 1 }.keys.toList()
    }
}

internal fun triangleArea(p: SpatialPoint, q: SpatialPoint, r: SpatialPoint): Double =
    abs((q.x - p.x) * (r.y - p.y) - (r.x - p.x) * (q.y - p.y)) / 2

/**
 * Triangulacja Delaunaya (Bowyer–Watson) w rzucie X/Y.
 * @param maxEdge opcjonalnie odrzuca trójkąty o boku dłuższym niż podany [m] — przycina wydłużone
 *   trójkąty na obrzeżach (otoczka wypukła łączy odległe punkty brzegowe).
 */
fun triangulate(points: List<SpatialPoint>, maxEdge: Double? = null): GeodesyResult<Tin> {
    if (points.size < 3) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    // Ten sam punkt w rzucie dwukrotnie — model niejednoznaczny.
    val seen = HashSet<Pair<Long, Long>>()
    points.forEach { p ->
        val key = Math.round(p.x * 1000) to Math.round(p.y * 1000)
        if (!seen.add(key)) return failure(GeodesyError.COINCIDENT_POINTS)
    }
    // Współrzędne względem środka — bez utraty dokładności przy 7-cyfrowych X, Y.
    val cx = points.sumOf { it.x } / points.size
    val cy = points.sumOf { it.y } / points.size
    val xs = DoubleArray(points.size + 3)
    val ys = DoubleArray(points.size + 3)
    points.forEachIndexed { i, p -> xs[i] = p.x - cx; ys[i] = p.y - cy }
    val span = max(points.maxOf { abs(it.x - cx) }, points.maxOf { abs(it.y - cy) }).coerceAtLeast(1.0) * 100
    val n = points.size
    // Super-trójkąt obejmujący wszystkie punkty.
    xs[n] = -span; ys[n] = -span
    xs[n + 1] = span * 2; ys[n + 1] = -span
    xs[n + 2] = 0.0; ys[n + 2] = span * 2

    data class T(val a: Int, val b: Int, val c: Int, val ux: Double, val uy: Double, val r2: Double)

    fun make(a: Int, b: Int, c: Int): T? {
        val ax = xs[a]; val ay = ys[a]
        val bx = xs[b]; val by = ys[b]
        val qx = xs[c]; val qy = ys[c]
        val d = 2 * (ax * (by - qy) + bx * (qy - ay) + qx * (ay - by))
        if (abs(d) < 1e-12) return null
        val a2 = ax * ax + ay * ay
        val b2 = bx * bx + by * by
        val c2 = qx * qx + qy * qy
        val ux = (a2 * (by - qy) + b2 * (qy - ay) + c2 * (ay - by)) / d
        val uy = (a2 * (qx - bx) + b2 * (ax - qx) + c2 * (bx - ax)) / d
        // Orientacja przeciwna do ruchu wskazówek zegara (w układzie x — wsch., y — płn. ekranu nie ma znaczenia dla objętości).
        val cross = (bx - ax) * (qy - ay) - (qx - ax) * (by - ay)
        return if (cross > 0) T(a, b, c, ux, uy, (ax - ux) * (ax - ux) + (ay - uy) * (ay - uy))
        else T(a, c, b, ux, uy, (ax - ux) * (ax - ux) + (ay - uy) * (ay - uy))
    }

    var tris = mutableListOf(make(n, n + 1, n + 2)!!)
    for (i in 0 until n) {
        val px = xs[i]; val py = ys[i]
        val bad = tris.filter { (px - it.ux) * (px - it.ux) + (py - it.uy) * (py - it.uy) < it.r2 * (1 + 1e-12) }
        // Krawędzie wnęki: należące do dokładnie jednego „złego” trójkąta.
        val edges = HashMap<Pair<Int, Int>, Int>()
        bad.forEach { t ->
            listOf(t.a to t.b, t.b to t.c, t.c to t.a).forEach { (u, v) ->
                val k = if (u < v) u to v else v to u
                edges[k] = (edges[k] ?: 0) + 1
            }
        }
        tris.removeAll(bad.toSet())
        edges.filterValues { it == 1 }.keys.forEach { (u, v) -> make(u, v, i)?.let { tris.add(it) } }
    }
    tris = tris.filter { it.a < n && it.b < n && it.c < n }.toMutableList()
    var result = tris.map { Triangle(it.a, it.b, it.c) }
    if (maxEdge != null && maxEdge > 0) {
        fun len(i: Int, j: Int) = hypot(points[i].x - points[j].x, points[i].y - points[j].y)
        result = result.filter { t -> len(t.a, t.b) <= maxEdge && len(t.b, t.c) <= maxEdge && len(t.c, t.a) <= maxEdge }
    }
    // Pomijamy trójkąty zdegenerowane (punkty współliniowe).
    result = result.filter { triangleArea(points[it.a], points[it.b], points[it.c]) > 1e-9 }
    if (result.isEmpty()) return failure(GeodesyError.COLLINEAR_POINTS)
    return success(Tin(points, result))
}

/** Wynik obliczenia mas ziemnych. Różnica d = projekt − teren: dodatnia — nasyp, ujemna — wykop. */
data class EarthworkResult(
    val volumes: EarthworkVolumes,
    val area: Double,
    val fillArea: Double,
    val cutArea: Double,
    /** Różnice d w punktach (kolejność jak w modelu). */
    val differences: List<Double>,
    /** Różnice w trójkątach (średnie) — do szkicu. */
    val triangleMeans: List<Double>,
)

/**
 * Objętości między powierzchnią terenu (TIN) a powierzchnią projektową [design] (np. poziom H lub płaszczyzna).
 * W każdym trójkącie różnica jest liniowa, więc objętość jest ścisła: V = P·(d₁+d₂+d₃)/3,
 * a trójkąty przecięte linią robót zerowych dzielone są na część nasypu i wykopu.
 */
fun earthworkVolumes(tin: Tin, design: (x: Double, y: Double) -> Double): EarthworkResult {
    val d = tin.points.map { design(it.x, it.y) - it.h }
    var fill = 0.0
    var cut = 0.0
    var fillArea = 0.0
    var cutArea = 0.0
    val means = ArrayList<Double>(tin.triangles.size)
    tin.triangles.forEach { t ->
        val a = tin.area(t)
        val v = doubleArrayOf(d[t.a], d[t.b], d[t.c])
        means += v.average()
        val pos = v.count { it > 0 }
        val neg = v.count { it < 0 }
        when {
            neg == 0 -> { fill += a * v.sum() / 3; if (pos > 0) fillArea += a }
            pos == 0 -> { cut += -a * v.sum() / 3; cutArea += a }
            else -> {
                // Wierzchołek o znaku odmiennym od dwóch pozostałych (zero liczy się jak strona większości).
                val loneIsPositive = pos == 1
                val k = v.indices.first { if (loneIsPositive) v[it] > 0 else v[it] < 0 }
                val d1 = v[k]
                val others = v.indices.filter { it != k }.map { v[it] }
                val (d2, d3) = others
                // Część czworościanu przy wierzchołku samotnym: V₁ = P·d₁³ / (3·(d₁−d₂)(d₁−d₃)), pole P·d₁²/((d₁−d₂)(d₁−d₃)).
                val denom = (d1 - d2) * (d1 - d3)
                val lone = a * d1 * d1 * d1 / (3 * denom)
                val loneArea = a * d1 * d1 / denom
                val total = a * v.sum() / 3
                val rest = total - lone
                if (loneIsPositive) {
                    fill += lone; cut += -rest
                    fillArea += loneArea; cutArea += a - loneArea
                } else {
                    cut += -lone; fill += rest
                    cutArea += loneArea; fillArea += a - loneArea
                }
            }
        }
    }
    return EarthworkResult(EarthworkVolumes(fill, cut), tin.area, fillArea, cutArea, d, means)
}

/**
 * Wysokość poziomu zrównoważonego (nasyp = wykop): średnia wysokość terenu ważona objętością,
 * H = Σ Pₜ·h̄ₜ / Σ Pₜ (h̄ₜ — średnia wysokość wierzchołków trójkąta).
 */
fun balancedLevel(tin: Tin): Double {
    val total = tin.area
    return tin.triangles.sumOf { t -> tin.area(t) * (tin.points[t.a].h + tin.points[t.b].h + tin.points[t.c].h) / 3 } / total
}

/** Warstwica: wysokość i łamana w rzucie (zamknięta, gdy pierwszy punkt = ostatni). */
data class ContourLine(val level: Double, val points: List<Coordinates>, val closed: Boolean)

/**
 * Warstwice z modelu TIN co [interval] m (poziomy będące wielokrotnością [interval] względem [base]).
 * Odcinki z trójkątów łączone są w łamane przez wspólne krawędzie.
 */
fun contours(tin: Tin, interval: Double, base: Double = 0.0): GeodesyResult<List<ContourLine>> {
    if (!(interval > 0)) return failure(GeodesyError.INVALID_DISTANCE)
    val hs = tin.points.map { it.h }
    val minH = hs.min()
    val maxH = hs.max()
    if ((maxH - minH) / interval > 2000) return failure(GeodesyError.INVALID_DISTANCE)
    val first = ceil((minH - base) / interval).toLong()
    val last = floor((maxH - base) / interval).toLong()
    val lines = mutableListOf<ContourLine>()
    for (k in first..last) {
        val level = base + k * interval
        // Poziom równy skrajnej wysokości dałby zdegenerowaną linię po brzegu modelu.
        if (level <= minH + 1e-9 || level >= maxH - 1e-9) continue
        // Wysokość dokładnie na poziomie warstwicy przesuwamy minimalnie w górę (unikamy odcinków zerowej długości).
        fun h(i: Int): Double = tin.points[i].h.let { if (abs(it - level) < 1e-9) it + 1e-9 else it }
        fun cross(i: Int, j: Int): Coordinates {
            val pi = tin.points[i]
            val pj = tin.points[j]
            val t = (level - h(i)) / (h(j) - h(i))
            return Coordinates(pi.x + t * (pj.x - pi.x), pi.y + t * (pj.y - pi.y))
        }
        // Odcinek łączy dwa punkty na krawędziach; klucz krawędzi = para indeksów.
        val segments = ArrayList<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
        tin.triangles.forEach { t ->
            val edges = listOf(t.a to t.b, t.b to t.c, t.c to t.a).filter { (i, j) -> (h(i) - level) * (h(j) - level) < 0 }
            if (edges.size == 2) {
                val (e1, e2) = edges.map { (i, j) -> if (i < j) i to j else j to i }
                segments += e1 to e2
            }
        }
        if (segments.isEmpty()) continue
        val adjacency = HashMap<Pair<Int, Int>, MutableList<Int>>()
        segments.forEachIndexed { s, (e1, e2) ->
            adjacency.getOrPut(e1) { mutableListOf() }.add(s)
            adjacency.getOrPut(e2) { mutableListOf() }.add(s)
        }
        val used = BooleanArray(segments.size)
        fun walk(startSeg: Int, startEdge: Pair<Int, Int>): List<Pair<Int, Int>> {
            val chain = mutableListOf(startEdge)
            var seg = startSeg
            var edge = startEdge
            while (true) {
                used[seg] = true
                val (e1, e2) = segments[seg]
                edge = if (e1 == edge) e2 else e1
                chain += edge
                seg = adjacency[edge]?.firstOrNull { !used[it] } ?: break
            }
            return chain
        }
        // Najpierw łamane otwarte (zaczynające się na krawędzi brzegowej), potem zamknięte.
        val starts = adjacency.filterValues { it.size == 1 }.keys
        starts.forEach { e ->
            val s = adjacency.getValue(e).first()
            if (!used[s]) {
                val chain = walk(s, e)
                lines += ContourLine(level, chain.map { (i, j) -> cross(i, j) }, closed = false)
            }
        }
        segments.indices.forEach { s ->
            if (!used[s]) {
                val chain = walk(s, segments[s].first)
                lines += ContourLine(level, chain.map { (i, j) -> cross(i, j) }, closed = chain.first() == chain.last())
            }
        }
    }
    return success(lines)
}
