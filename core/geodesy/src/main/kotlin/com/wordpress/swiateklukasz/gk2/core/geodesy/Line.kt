package com.wordpress.swiateklukasz.gk2.core.geodesy

/**
 * Miary punktu względem linii pomiarowej A → B.
 *
 * @property chainage bieżąca — odległość wzdłuż linii od A (ujemna: przed A).
 * @property offset domiar — odległość prostopadła; **dodatni w prawo**, ujemny w lewo
 * (patrząc z A na B).
 */
data class LineOffsets(val chainage: Double, val offset: Double)

/** Metoda ortogonalna (domiary prostokątne): współrzędne z bieżącej i domiaru. */
fun orthogonalPoint(
    lineStart: Coordinates,
    lineEnd: Coordinates,
    offsets: LineOffsets,
): GeodesyResult<Coordinates> = withUnitVector(lineStart, lineEnd) { ux, uy ->
    // Wektor w prawo od kierunku (ux, uy) w układzie X=N, Y=E to (-uy, ux).
    Coordinates(
        x = lineStart.x + offsets.chainage * ux - offsets.offset * uy,
        y = lineStart.y + offsets.chainage * uy + offsets.offset * ux,
    )
}

/** Zadanie odwrotne do [orthogonalPoint]: rzut punktu na linię A → B. */
fun lineOffsets(
    lineStart: Coordinates,
    lineEnd: Coordinates,
    point: Coordinates,
): GeodesyResult<LineOffsets> = withUnitVector(lineStart, lineEnd) { ux, uy ->
    val vx = point.x - lineStart.x
    val vy = point.y - lineStart.y
    LineOffsets(chainage = vx * ux + vy * uy, offset = vy * ux - vx * uy)
}

/** Punkt na prostej A → B w odległości [distanceFromStart] od A (ujemna: przed A). */
fun pointOnLine(
    lineStart: Coordinates,
    lineEnd: Coordinates,
    distanceFromStart: Double,
): GeodesyResult<Coordinates> = orthogonalPoint(lineStart, lineEnd, LineOffsets(distanceFromStart, 0.0))

private inline fun <T> withUnitVector(
    a: Coordinates,
    b: Coordinates,
    block: (ux: Double, uy: Double) -> T,
): GeodesyResult<T> {
    val length = a.distanceTo(b)
    if (length < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    return success(block((b.x - a.x) / length, (b.y - a.y) / length))
}

/**
 * Wynik opracowania linii pomiarowej (grupy punktów na domiarach prostokątnych).
 *
 * @property computedLength długość A → B obliczona ze współrzędnych.
 * @property misclosure odchyłka f_d = miara końcowa pomierzona − długość obliczona.
 * @property points współrzędne punktów, w kolejności miar.
 */
data class OrthogonalSurvey(
    val computedLength: Double,
    val misclosure: Double,
    val points: List<Coordinates>,
)

/**
 * Metoda ortogonalna dla całej linii pomiarowej A → B z pomierzoną miarą końcową
 * ([measuredLength], miara bieżąca punktu B).
 *
 * Odchyłkę f_d rozrzuca się na bieżące proporcjonalnie do ich wartości (bieżąca B trafia
 * dokładnie w B); domiary pozostają bez zmian. Sprawdzenie f_d z odchyłką dopuszczalną
 * należy do wywołującego — limity zależą od instrukcji technicznej.
 */
fun orthogonalSurvey(
    lineStart: Coordinates,
    lineEnd: Coordinates,
    measuredLength: Double,
    offsets: List<LineOffsets>,
): GeodesyResult<OrthogonalSurvey> {
    if (!(measuredLength > 0.0) || measuredLength.isInfinite()) return failure(GeodesyError.INVALID_DISTANCE)
    val computedLength = lineStart.distanceTo(lineEnd)
    if (computedLength < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    val scale = computedLength / measuredLength
    val points = offsets.map {
        orthogonalPoint(lineStart, lineEnd, LineOffsets(it.chainage * scale, it.offset)).getOrThrow()
    }
    return success(OrthogonalSurvey(computedLength, measuredLength - computedLength, points))
}

/** Punkt przecięcia prostych A–B i C–D. */
fun lineIntersection(
    a: Coordinates,
    b: Coordinates,
    c: Coordinates,
    d: Coordinates,
): GeodesyResult<Coordinates> {
    val ab = a.distanceTo(b)
    val cd = c.distanceTo(d)
    if (ab < COINCIDENCE_TOLERANCE_M || cd < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    val ux = (b.x - a.x) / ab
    val uy = (b.y - a.y) / ab
    val vx = (d.x - c.x) / cd
    val vy = (d.y - c.y) / cd
    // Iloczyn wektorowy kierunków jednostkowych = sinus kąta między prostymi.
    val sinAngle = ux * vy - uy * vx
    if (kotlin.math.abs(sinAngle) < 1e-12) return failure(GeodesyError.PARALLEL_LINES)
    // A + t·u = C + s·v  →  t = ((C − A) × v) / (u × v)
    val t = ((c.x - a.x) * vy - (c.y - a.y) * vx) / sinAngle
    return success(Coordinates(a.x + t * ux, a.y + t * uy))
}
