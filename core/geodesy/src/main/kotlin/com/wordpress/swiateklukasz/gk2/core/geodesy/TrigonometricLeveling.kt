package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.atan2
import kotlin.math.tan

/**
 * Wysokość stanowiska z pomiaru na reper (niwelacja trygonometryczna):
 * H_St = H_Rp + s − d_R·ctg z_R − i.
 *
 * @param signalHeight wysokość sygnału (lustra) s nad reperem.
 * @param horizontalDistance odległość pozioma d_R do repera.
 * @param zenith kąt zenitalny z_R na sygnał.
 * @param instrumentHeight wysokość instrumentu i.
 */
fun stationHeightFromBenchmark(
    benchmarkHeight: Double,
    signalHeight: Double,
    horizontalDistance: Double,
    zenith: Angle,
    instrumentHeight: Double,
): Double = benchmarkHeight + signalHeight - horizontalDistance / tan(zenith.radians) - instrumentHeight

/** Wysokość punktu linii o stałym spadku [slope] (np. 0,02 = 2%, ze znakiem) w odległości [distance]. */
fun gradeLineHeight(startHeight: Double, distance: Double, slope: Double): Double = startHeight + distance * slope

/**
 * Kąt zenitalny, pod którym należy celować na sygnał [signalHeight], by jego podstawa była
 * na wysokości [targetHeight]: z = arcctg((H − H_St − i + s) / d).
 */
fun zenithAngleForHeight(
    stationHeight: Double,
    instrumentHeight: Double,
    targetHeight: Double,
    signalHeight: Double,
    horizontalDistance: Double,
): GeodesyResult<Angle> {
    if (!(horizontalDistance > 0.0)) return failure(GeodesyError.INVALID_DISTANCE)
    val dh = targetHeight - stationHeight - instrumentHeight + signalHeight
    return success(Angle(atan2(horizontalDistance, dh)))
}
