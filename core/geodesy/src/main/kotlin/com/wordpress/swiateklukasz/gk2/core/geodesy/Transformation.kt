package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/** Punkt dostosowania: współrzędne w układzie pierwotnym i wtórnym. */
data class ControlPoint(val source: Coordinates, val target: Coordinates)

/**
 * Transformacja Helmerta (przez podobieństwo) wyrównana metodą najmniejszych kwadratów,
 * w postaci ze skryptu T. Gargula (biegun w środku ciężkości punktów dostosowania):
 *
 *   X − X₀ = (x − x₀)·C + (y − y₀)·S
 *   Y − Y₀ = (y − y₀)·C − (x − x₀)·S,   C = k·cos α, S = k·sin α.
 */
data class HelmertTransformation(
    val sourceCentroid: Coordinates,
    val targetCentroid: Coordinates,
    val c: Double,
    val s: Double,
    /** Poprawki V do współrzędnych wtórnych punktów dostosowania (x = V_X, y = V_Y). */
    val residuals: List<Coordinates>,
) {
    val scale: Double get() = hypot(c, s)
    val rotation: Angle get() = Angle(atan2(s, c)).normalized()

    /** M_X = √([V_X²]/s), M_Y analogicznie (konwencja skryptu), M_t = √(M_X² + M_Y²). */
    val meanErrorX: Double get() = sqrt(residuals.sumOf { it.x * it.x } / residuals.size)
    val meanErrorY: Double get() = sqrt(residuals.sumOf { it.y * it.y } / residuals.size)
    val meanError: Double get() = hypot(meanErrorX, meanErrorY)

    fun transform(point: Coordinates): Coordinates {
        val dx = point.x - sourceCentroid.x
        val dy = point.y - sourceCentroid.y
        return Coordinates(targetCentroid.x + dx * c + dy * s, targetCentroid.y + dy * c - dx * s)
    }
}

fun helmertTransformation(controlPoints: List<ControlPoint>): GeodesyResult<HelmertTransformation> {
    if (controlPoints.size < 2) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    val n = controlPoints.size
    val src = Coordinates(controlPoints.sumOf { it.source.x } / n, controlPoints.sumOf { it.source.y } / n)
    val dst = Coordinates(controlPoints.sumOf { it.target.x } / n, controlPoints.sumOf { it.target.y } / n)
    var sxx = 0.0
    var c = 0.0
    var s = 0.0
    for (p in controlPoints) {
        val dx = p.source.x - src.x
        val dy = p.source.y - src.y
        val dX = p.target.x - dst.x
        val dY = p.target.y - dst.y
        sxx += dx * dx + dy * dy
        c += dx * dX + dy * dY
        s += dy * dX - dx * dY
    }
    if (sxx < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    c /= sxx
    s /= sxx
    val partial = HelmertTransformation(src, dst, c, s, emptyList())
    val residuals = controlPoints.map { p ->
        val t = partial.transform(p.source)
        Coordinates(t.x - p.target.x, t.y - p.target.y)
    }
    return success(partial.copy(residuals = residuals))
}
