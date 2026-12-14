package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Strona linii A → B, patrząc z A na B. */
enum class Side { LEFT, RIGHT }

/** Dwa rozwiązania wcięcia liniowego — po prawej i po lewej stronie A → B (przy styczności równe). */
data class LinearIntersection(val right: Coordinates, val left: Coordinates) {
    fun on(side: Side): Coordinates = if (side == Side.RIGHT) right else left
}

/**
 * Wcięcie liniowe: punkt odległy o [distanceFromA] od A i [distanceFromB] od B
 * (przecięcie dwóch okręgów).
 */
fun linearIntersection(
    a: Coordinates,
    b: Coordinates,
    distanceFromA: Double,
    distanceFromB: Double,
): GeodesyResult<LinearIntersection> {
    if (!(distanceFromA > 0.0) || !(distanceFromB > 0.0)) return failure(GeodesyError.INVALID_DISTANCE)
    val base = a.distanceTo(b)
    if (base < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)

    // Tolerancja pozwala przyjąć styczność mimo błędów zaokrągleń w danych z terenu.
    val tolerance = 1e-9 * max(base, max(distanceFromA, distanceFromB))
    if (base > distanceFromA + distanceFromB + tolerance) return failure(GeodesyError.NO_INTERSECTION)
    if (base < kotlin.math.abs(distanceFromA - distanceFromB) - tolerance) return failure(GeodesyError.NO_INTERSECTION)

    // Rzut punktu na AB (bieżąca) i domiar.
    val chainage = (distanceFromA * distanceFromA - distanceFromB * distanceFromB + base * base) / (2 * base)
    val offset = sqrt(max(0.0, distanceFromA * distanceFromA - chainage * chainage))

    val right = orthogonalPoint(a, b, LineOffsets(chainage, offset)).getOrThrow()
    val left = orthogonalPoint(a, b, LineOffsets(chainage, -offset)).getOrThrow()
    return success(LinearIntersection(right = right, left = left))
}

/**
 * Wcięcie kątowe w przód.
 *
 * @param alpha kąt wewnętrzny trójkąta przy A (między AB a AP).
 * @param beta kąt wewnętrzny przy B (między BA a BP).
 * @param side po której stronie A → B leży wyznaczany punkt.
 */
fun angularIntersection(
    a: Coordinates,
    b: Coordinates,
    alpha: Angle,
    beta: Angle,
    side: Side,
): GeodesyResult<Coordinates> {
    val base = a.distanceTo(b)
    if (base < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    val gamma = PI - alpha.radians - beta.radians
    if (alpha.radians <= 0.0 || beta.radians <= 0.0 || gamma <= 1e-12) return failure(GeodesyError.INVALID_ANGLES)

    // Twierdzenie sinusów: |AP| = |AB| · sin β / sin γ.
    val distanceAP = base * sin(beta.radians) / sin(gamma)
    val direction = if (side == Side.RIGHT) rawAzimuth(a, b) + alpha else rawAzimuth(a, b) - alpha
    return success(movedBy(a, direction.normalized(), distanceAP))
}
