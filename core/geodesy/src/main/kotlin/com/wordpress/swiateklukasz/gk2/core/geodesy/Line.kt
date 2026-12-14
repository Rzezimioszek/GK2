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
