package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Punkt sieci poziomej.
 *
 * @property approximate współrzędne stałe albo przybliżone (dla punktów wyznaczanych).
 * @property fixedX współrzędna X nie podlega wyrównaniu.
 * @property fixedY współrzędna Y nie podlega wyrównaniu (np. warunek azymutu boku ramy).
 */
data class NetworkPoint(
    val id: String,
    val approximate: Coordinates,
    val fixedX: Boolean = false,
    val fixedY: Boolean = false,
) {
    companion object {
        fun fixed(id: String, coordinates: Coordinates) = NetworkPoint(id, coordinates, fixedX = true, fixedY = true)
        fun unknown(id: String, approximate: Coordinates) = NetworkPoint(id, approximate)
    }
}

/** Obserwacja w sieci poziomej; [sigma] — błąd średni (radiany dla kątów, metry dla długości). */
sealed interface NetworkObservation {
    val sigma: Double

    /** Długość pozioma między punktami. */
    data class Distance(val from: String, val to: String, val value: Double, override val sigma: Double) : NetworkObservation

    /** Kąt na [station] mierzony w prawo od kierunku na [left] do kierunku na [right]. */
    data class HorizontalAngle(
        val station: String,
        val left: String,
        val right: String,
        val value: Angle,
        override val sigma: Double,
    ) : NetworkObservation

    /** Kierunek (odczyt limbusa) — każde stanowisko ma własną niewiadomą orientacyjną z. */
    data class Direction(val station: String, val target: String, val value: Angle, override val sigma: Double) :
        NetworkObservation

    /** Azymut (kierunek zorientowany). */
    data class Azimuth(val from: String, val to: String, val value: Angle, override val sigma: Double) :
        NetworkObservation
}

/** Błędy średnie punktu po wyrównaniu oraz elipsa błędu średniego. */
data class PointAccuracy(val mx: Double, val my: Double, val ellipse: ErrorEllipse) {
    /** Błąd położenia punktu m_P = √(m_x² + m_y²). */
    val mp: Double get() = hypot(mx, my)
}

/**
 * Wynik ścisłego wyrównania sieci metodą pośredniczącą.
 *
 * @property coordinates współrzędne wyrównane wszystkich punktów (także stałych).
 * @property orientations wyrównane stałe orientacji stanowisk z kierunkami.
 * @property residuals poprawki obserwacji w kolejności wejścia (radiany dla kątowych, metry dla długości).
 * @property unitError m₀ — błąd średni jednostkowy (bezwymiarowy względem przyjętych [NetworkObservation.sigma]);
 *   null, gdy brak obserwacji nadliczbowych.
 */
data class NetworkAdjustment(
    val coordinates: Map<String, Coordinates>,
    val orientations: Map<String, Angle>,
    val residuals: List<Double>,
    val weightedSquareSum: Double,
    val degreesOfFreedom: Int,
    val unitError: Double?,
    val iterations: Int,
    private val pointCofactors: Map<String, Triple<Double, Double, Double>>,
) {
    /**
     * Dokładność punktu wyznaczanego. Przy braku obserwacji nadliczbowych używa m₀ = 1
     * (ocena a priori z założonych błędów średnich obserwacji — prawo przenoszenia błędów).
     */
    fun accuracy(pointId: String): PointAccuracy? {
        val (qxx, qyy, qxy) = pointCofactors[pointId] ?: return null
        val m0 = unitError ?: 1.0
        return PointAccuracy(m0 * sqrt(qxx), m0 * sqrt(qyy), errorEllipse(qxx, qyy, qxy, m0))
    }

    /** Obserwacja wyrównana (wartość pomierzona + poprawka). */
    fun adjustedAngle(observed: Angle, index: Int): Angle = observed + Angle(residuals[index])
}

/**
 * Wyrównanie sieci poziomej (kąty, kierunki, azymuty, długości) metodą pośredniczącą
 * z iteracjami Gaussa-Newtona. Datum wyznaczają punkty (współrzędne) stałe.
 * Wagi pᵢ = 1/σᵢ² — m₀ wychodzi bezwymiarowe; przy jednakowych σ = 1″ (lub 1 m) m₀ jest w sekundach (metrach).
 */
fun adjustNetwork(
    points: List<NetworkPoint>,
    observations: List<NetworkObservation>,
    maxIterations: Int = 20,
): GeodesyResult<NetworkAdjustment> {
    val byId = points.associateBy { it.id }
    if (byId.size != points.size) return failure(GeodesyError.UNKNOWN_POINT)
    if (observations.any { !(it.sigma > 0.0) }) return failure(GeodesyError.INVALID_WEIGHT)
    observations.forEach { o ->
        val ids = when (o) {
            is NetworkObservation.Distance -> listOf(o.from, o.to)
            is NetworkObservation.HorizontalAngle -> listOf(o.station, o.left, o.right)
            is NetworkObservation.Direction -> listOf(o.station, o.target)
            is NetworkObservation.Azimuth -> listOf(o.from, o.to)
        }
        if (ids.any { it !in byId }) return failure(GeodesyError.UNKNOWN_POINT)
    }

    // Indeksy niewiadomych: wolne współrzędne, potem orientacje stanowisk.
    val xIndex = HashMap<String, Int>()
    val yIndex = HashMap<String, Int>()
    var count = 0
    points.forEach { p ->
        if (!p.fixedX) xIndex[p.id] = count++
        if (!p.fixedY) yIndex[p.id] = count++
    }
    val stations = observations.filterIsInstance<NetworkObservation.Direction>().map { it.station }.distinct()
    val zIndex = stations.associateWith { count++ }
    if (observations.size < count) return failure(GeodesyError.NOT_ENOUGH_POINTS)

    val coords = HashMap(points.associate { it.id to it.approximate })
    for (o in observations) {
        val pts = when (o) {
            is NetworkObservation.Distance -> o.from to o.to
            is NetworkObservation.HorizontalAngle -> null
            is NetworkObservation.Direction -> o.station to o.target
            is NetworkObservation.Azimuth -> o.from to o.to
        }
        if (pts != null && coords.getValue(pts.first).distanceTo(coords.getValue(pts.second)) < COINCIDENCE_TOLERANCE_M) {
            return failure(GeodesyError.COINCIDENT_POINTS)
        }
    }

    // Orientacje przybliżone: średnia kołowa z (A₀ − K).
    val orientation = HashMap<String, Double>()
    stations.forEach { st ->
        var s = 0.0
        var c = 0.0
        observations.filterIsInstance<NetworkObservation.Direction>().filter { it.station == st }.forEach {
            val z = azimuthRad(coords.getValue(st), coords.getValue(it.target)) - it.value.radians
            s += sin(z)
            c += cos(z)
        }
        orientation[st] = atan2(s, c)
    }

    val weights = observations.map { 1.0 / (it.sigma * it.sigma) }
    var lastSolution: LeastSquaresResult? = null
    var iterations = 0
    while (iterations < maxIterations) {
        iterations++
        val design = ArrayList<List<Double>>(observations.size)
        val misclosures = ArrayList<Double>(observations.size)
        for (o in observations) {
            val row = DoubleArray(count)
            val l: Double
            when (o) {
                is NetworkObservation.Distance -> {
                    val a = coords.getValue(o.from)
                    val b = coords.getValue(o.to)
                    val d = a.distanceTo(b)
                    val cx = (b.x - a.x) / d
                    val cy = (b.y - a.y) / d
                    xIndex[o.from]?.let { row[it] -= cx }
                    yIndex[o.from]?.let { row[it] -= cy }
                    xIndex[o.to]?.let { row[it] += cx }
                    yIndex[o.to]?.let { row[it] += cy }
                    l = o.value - d
                }
                is NetworkObservation.Azimuth -> {
                    addAzimuthPartials(row, o.from, o.to, coords, xIndex, yIndex, 1.0)
                    l = signedRad(o.value.radians - azimuthRad(coords.getValue(o.from), coords.getValue(o.to)))
                }
                is NetworkObservation.Direction -> {
                    addAzimuthPartials(row, o.station, o.target, coords, xIndex, yIndex, 1.0)
                    row[zIndex.getValue(o.station)] -= 1.0
                    val computed = azimuthRad(coords.getValue(o.station), coords.getValue(o.target)) -
                        orientation.getValue(o.station)
                    l = signedRad(o.value.radians - computed)
                }
                is NetworkObservation.HorizontalAngle -> {
                    addAzimuthPartials(row, o.station, o.right, coords, xIndex, yIndex, 1.0)
                    addAzimuthPartials(row, o.station, o.left, coords, xIndex, yIndex, -1.0)
                    val st = coords.getValue(o.station)
                    val computed = azimuthRad(st, coords.getValue(o.right)) - azimuthRad(st, coords.getValue(o.left))
                    l = signedRad(o.value.radians - computed)
                }
            }
            design += row.toList()
            misclosures += l
        }
        val solution = when (val r = linearLeastSquares(design, misclosures, weights)) {
            is GeodesyResult.Success -> r.value
            is GeodesyResult.Failure -> return r
        }
        val dx = solution.unknowns
        xIndex.forEach { (id, i) -> coords[id] = coords.getValue(id).let { it.copy(x = it.x + dx[i]) } }
        yIndex.forEach { (id, i) -> coords[id] = coords.getValue(id).let { it.copy(y = it.y + dx[i]) } }
        zIndex.forEach { (st, i) -> orientation[st] = orientation.getValue(st) + dx[i] }
        lastSolution = solution
        val maxShift = (xIndex.values + yIndex.values).maxOfOrNull { kotlin.math.abs(dx[it]) } ?: 0.0
        if (maxShift < 1e-7) break
    }
    val solution = lastSolution ?: return failure(GeodesyError.NOT_CONVERGED)
    val converged = (xIndex.values + yIndex.values).all { kotlin.math.abs(solution.unknowns[it]) < 1e-4 }
    if (!converged) return failure(GeodesyError.NOT_CONVERGED)

    // Poprawki z ostatniej iteracji: v = A·dx − l, gdzie dx ≈ 0 — równe −l po ostatnim kroku.
    val residuals = solution.residuals
    val q = solution.cofactor
    val pointCofactors = points.filter { it.id in xIndex || it.id in yIndex }.associate { p ->
        val ix = xIndex[p.id]
        val iy = yIndex[p.id]
        p.id to Triple(
            ix?.let { q[it][it] } ?: 0.0,
            iy?.let { q[it][it] } ?: 0.0,
            if (ix != null && iy != null) q[ix][iy] else 0.0,
        )
    }
    return success(
        NetworkAdjustment(
            coordinates = coords.toMap(),
            orientations = orientation.mapValues { Angle(it.value).normalized() },
            residuals = residuals,
            weightedSquareSum = solution.weightedSquareSum,
            degreesOfFreedom = solution.degreesOfFreedom,
            unitError = solution.unitError,
            iterations = iterations,
            pointCofactors = pointCofactors,
        ),
    )
}

private fun azimuthRad(from: Coordinates, to: Coordinates) = atan2(to.y - from.y, to.x - from.x)

private fun signedRad(value: Double) = Angle(value).signed().radians

private fun addAzimuthPartials(
    row: DoubleArray,
    from: String,
    to: String,
    coords: Map<String, Coordinates>,
    xIndex: Map<String, Int>,
    yIndex: Map<String, Int>,
    sign: Double,
) {
    val a = coords.getValue(from)
    val b = coords.getValue(to)
    val dx = b.x - a.x
    val dy = b.y - a.y
    val d2 = dx * dx + dy * dy
    // A = atan2(Δy, Δx): ∂A/∂x_to = −Δy/d², ∂A/∂y_to = Δx/d².
    xIndex[to]?.let { row[it] += sign * (-dy / d2) }
    yIndex[to]?.let { row[it] += sign * (dx / d2) }
    xIndex[from]?.let { row[it] += sign * (dy / d2) }
    yIndex[from]?.let { row[it] += sign * (-dx / d2) }
}
