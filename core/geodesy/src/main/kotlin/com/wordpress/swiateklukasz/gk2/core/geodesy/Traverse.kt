package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.hypot

/** Rodzaj kątów wierzchołkowych ciągu względem kierunku obliczeń. */
enum class TraverseAngles {
    /**
     * Kąty lewe α — mierzone w prawo od kierunku wstecz do kierunku w przód
     * (leżą po lewej stronie ciągu). Azymut: A_n = A_p + α − 200g.
     */
    LEFT,

    /** Kąty prawe β = 400g − α. Azymut: A_n = A_p − β + 200g. */
    RIGHT,
}

/**
 * Wynik ciągu poligonowego wyrównanego metodą przybliżoną.
 *
 * @property points współrzędne punktów wyznaczanych (bez punktów nawiązania).
 * @property azimuths azymuty boków ciągu po poprawieniu kątów (od pierwszego do ostatniego boku).
 * @property angularMisclosure odchyłka kątowa w rodzaju kątów podanych na wejściu:
 *   f_α = [α]p − [α]t dla lewych, f_β = [β]p − [β]t dla prawych.
 * @property misclosureX odchyłka przyrostów f_x = [Δx]p − [Δx]t.
 * @property misclosureY odchyłka przyrostów f_y = [Δy]p − [Δy]t.
 * @property length długość ciągu L (suma boków).
 */
data class TraverseResult(
    val points: List<Coordinates>,
    val azimuths: List<Angle>,
    val angularMisclosure: Angle,
    val misclosureX: Double,
    val misclosureY: Double,
    val length: Double,
) {
    /** Odchyłka liniowa f_L = √(f_x² + f_y²). */
    val linearMisclosure: Double get() = hypot(misclosureX, misclosureY)
}

/**
 * Ciąg poligonowy otwarty, dwustronnie nawiązany (nawiązanie pełne), wyrównany metodą
 * przybliżoną: odchyłka kątowa rozłożona po równo na kąty, odchyłki przyrostów
 * proporcjonalnie do długości boków.
 *
 * Kolejność punktów: [startReference] → [start] → punkty wyznaczane → [end] → [endReference].
 *
 * @param angles kąty wierzchołkowe na [start], kolejnych punktach wyznaczanych i [end]
 * (o jeden więcej niż boków).
 * @param distances długości boków (zredukowane do poziomu), od [start] do [end].
 *
 * Porównanie odchyłek z dopuszczalnymi należy do wywołującego — limity zależą od instrukcji.
 */
fun openTraverse(
    startReference: Coordinates,
    start: Coordinates,
    end: Coordinates,
    endReference: Coordinates,
    angles: List<Angle>,
    distances: List<Double>,
    angleType: TraverseAngles = TraverseAngles.LEFT,
): GeodesyResult<TraverseResult> {
    if (distances.isEmpty()) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    if (angles.size != distances.size + 1) return failure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
    if (distances.any { !(it > 0.0) || it.isInfinite() }) return failure(GeodesyError.INVALID_DISTANCE)
    if (startReference.distanceTo(start) < COINCIDENCE_TOLERANCE_M ||
        end.distanceTo(endReference) < COINCIDENCE_TOLERANCE_M
    ) return failure(GeodesyError.COINCIDENT_POINTS)

    val leftAngles = when (angleType) {
        TraverseAngles.LEFT -> angles
        TraverseAngles.RIGHT -> angles.map { Angle.FULL - it }
    }
    val n = leftAngles.size

    // Odchyłka kątowa: [α]t = A_K − A_P + n·200g (porównanie modulo 400g).
    val startAzimuth = rawAzimuth(startReference, start)
    val endAzimuth = rawAzimuth(end, endReference)
    val measuredSum = leftAngles.fold(Angle.ZERO) { acc, angle -> acc + angle }
    val angularMisclosure = (measuredSum - (endAzimuth - startAzimuth + Angle.HALF * n.toDouble())).signed()
    val angleCorrection = -angularMisclosure / n.toDouble()

    // Azymuty boków: A_n = A_p + α − 200g (ostatni kąt daje azymut boku nawiązania — już znany).
    val azimuths = ArrayList<Angle>(distances.size)
    var azimuth = startAzimuth
    for (i in distances.indices) {
        azimuth = (azimuth + leftAngles[i] + angleCorrection - Angle.HALF).normalized()
        azimuths += azimuth
    }

    val increments = distances.zip(azimuths) { d, az -> movedBy(Coordinates(0.0, 0.0), az, d) }
    val length = distances.sum()
    val misclosureX = increments.sumOf { it.x } - (end.x - start.x)
    val misclosureY = increments.sumOf { it.y } - (end.y - start.y)

    val points = ArrayList<Coordinates>(distances.size - 1)
    var x = start.x
    var y = start.y
    for (i in 0 until distances.size - 1) {
        x += increments[i].x - misclosureX * distances[i] / length
        y += increments[i].y - misclosureY * distances[i] / length
        points += Coordinates(x, y)
    }

    return success(
        TraverseResult(
            points = points,
            azimuths = azimuths,
            angularMisclosure = if (angleType == TraverseAngles.LEFT) angularMisclosure else -angularMisclosure,
            misclosureX = misclosureX,
            misclosureY = misclosureY,
            length = length,
        ),
    )
}
