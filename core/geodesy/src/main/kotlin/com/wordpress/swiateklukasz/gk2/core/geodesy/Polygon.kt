package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.abs

/**
 * @property area pole powierzchni [m²].
 * @property perimeter obwód wieloboku zamkniętego [m].
 * @property isClockwise czy wierzchołki podano zgodnie z ruchem wskazówek zegara (w układzie X=N, Y=E).
 */
data class PolygonMeasures(val area: Double, val perimeter: Double, val isClockwise: Boolean)

/**
 * Pole wieloboku wzorem Gaussa: 2P = Σ Xᵢ (Yᵢ₊₁ − Yᵢ₋₁).
 *
 * Współrzędne są najpierw przesuwane względem pierwszego wierzchołka — przy wartościach
 * rzędu milionów metrów (PL-2000) liczenie „wprost” traci kilka cyfr znaczących.
 */
fun polygonMeasures(vertices: List<Coordinates>): GeodesyResult<PolygonMeasures> {
    if (vertices.size < 3) return failure(GeodesyError.NOT_ENOUGH_POINTS)

    val origin = vertices.first()
    val local = vertices.map { it - origin }
    val n = local.size

    var doubleArea = 0.0
    var perimeter = 0.0
    for (i in 0 until n) {
        val prev = local[(i - 1 + n) % n]
        val next = local[(i + 1) % n]
        doubleArea += local[i].x * (next.y - prev.y)
        perimeter += local[i].distanceTo(next)
    }
    // W układzie X=N, Y=E (lewoskrętnym) dodatnia suma oznacza obieg zgodny z ruchem wskazówek zegara.
    return success(PolygonMeasures(abs(doubleArea) / 2.0, perimeter, isClockwise = doubleArea > 0))
}
