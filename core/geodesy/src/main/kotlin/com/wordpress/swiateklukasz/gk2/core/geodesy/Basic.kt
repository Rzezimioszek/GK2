package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Wynik zadania odwrotnego: azymut i odległość pozioma od punktu A do B. */
data class AzimuthDistance(val azimuth: Angle, val distance: Double)

/**
 * Zadanie odwrotne (azymut i odległość z A do B).
 * Azymut w przedziale [0, 400g), liczony od Północy zgodnie z ruchem wskazówek zegara.
 */
fun azimuthAndDistance(from: Coordinates, to: Coordinates): GeodesyResult<AzimuthDistance> {
    val distance = from.distanceTo(to)
    if (distance < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    return success(AzimuthDistance(rawAzimuth(from, to), distance))
}

/**
 * Kąt poziomy na stanowisku [station] mierzony w prawo (zgodnie z ruchem wskazówek zegara)
 * od kierunku na [left] do kierunku na [right]. Wynik w [0, 400g).
 */
fun horizontalAngle(left: Coordinates, station: Coordinates, right: Coordinates): GeodesyResult<Angle> {
    if (station.distanceTo(left) < COINCIDENCE_TOLERANCE_M ||
        station.distanceTo(right) < COINCIDENCE_TOLERANCE_M
    ) return failure(GeodesyError.COINCIDENT_POINTS)
    return success((rawAzimuth(station, right) - rawAzimuth(station, left)).normalized())
}

/** Zadanie wprost (metoda biegunowa): punkt w odległości [distance] od [station] w kierunku [azimuth]. */
fun polarPoint(station: Coordinates, azimuth: Angle, distance: Double): GeodesyResult<Coordinates> {
    if (!(distance >= 0.0) || distance.isInfinite()) return failure(GeodesyError.INVALID_DISTANCE)
    return success(movedBy(station, azimuth, distance))
}

/**
 * Metoda biegunowa z nawiązaniem: kierunek = azymut stanowisko → punkt nawiązania + [angle]
 * (kąt mierzony w prawo od kierunku na nawiązanie).
 */
fun polarPointFromReference(
    station: Coordinates,
    reference: Coordinates,
    angle: Angle,
    distance: Double,
): GeodesyResult<Coordinates> {
    if (station.distanceTo(reference) < COINCIDENCE_TOLERANCE_M) return failure(GeodesyError.COINCIDENT_POINTS)
    val azimuth = (rawAzimuth(station, reference) + angle).normalized()
    return polarPoint(station, azimuth, distance)
}

/** Azymut bez walidacji (punkty muszą być różne). */
internal fun rawAzimuth(from: Coordinates, to: Coordinates): Angle =
    Angle(atan2(to.y - from.y, to.x - from.x)).normalized()

internal fun movedBy(origin: Coordinates, azimuth: Angle, distance: Double) = Coordinates(
    x = origin.x + distance * cos(azimuth.radians),
    y = origin.y + distance * sin(azimuth.radians),
)
