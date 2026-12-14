package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.ceil
import kotlin.math.hypot

/** Miary biegunowe do tyczenia: kąt w prawo od kierunku nawiązania i odległość ze stanowiska. */
data class PolarStakeout(val angle: Angle, val distance: Double)

/**
 * Miary realizacyjne metodą biegunową ze [station] z nawiązaniem na [reference] —
 * zadanie odwrotne do [polarPointFromReference].
 */
fun polarStakeout(station: Coordinates, reference: Coordinates, target: Coordinates): GeodesyResult<PolarStakeout> =
    horizontalAngle(left = reference, station = station, right = target)
        .map { PolarStakeout(it, station.distanceTo(target)) }

/**
 * Liczba serii pomiarowych potrzebna, by średnia osiągnęła błąd [requiredError] przy
 * błędzie pojedynczego pomiaru [singleMeasurementError]: m = m₁/√n → n = ⌈(m₁/m)²⌉.
 * Obie wartości w tych samych jednostkach.
 */
fun requiredSeriesCount(singleMeasurementError: Double, requiredError: Double): GeodesyResult<Int> {
    if (!(singleMeasurementError > 0.0) || !(requiredError > 0.0)) return failure(GeodesyError.INVALID_WEIGHT)
    val ratio = singleMeasurementError / requiredError
    // Odcinamy szum zmiennoprzecinkowy (np. 2,0000000001 → 2).
    return success(maxOf(1, ceil(ratio * ratio - 1e-9).toInt()))
}

/**
 * Realizacja zadanego kąta: przesunięcie kątowe Δα = α − ᾱ⁽ᵃ⁾ i liniowe p = Δα·D⁽ᵃ⁾
 * (dodatnie p — przesunąć punkt tymczasowy w prawo, patrząc ze stanowiska, bo kąty rosną w prawo).
 */
data class AngularStakeoutShift(val angularShift: Angle, val linearShift: Double)

fun angularStakeoutShift(designed: Angle, measuredMean: Angle, measuredDistance: Double): AngularStakeoutShift {
    val delta = (designed - measuredMean).signed()
    return AngularStakeoutShift(delta, delta.radians * measuredDistance)
}

/** Przesunięcie punktu względem położenia docelowego (np. poprawki trasowania ramy). */
data class CoordinateShift(val dx: Double, val dy: Double) {
    val length: Double get() = hypot(dx, dy)
}

/** Poprawki trasowania: dx = X_nom − X_wyr, dy = Y_nom − Y_wyr — o tyle przesunąć punkt wstępnie wytyczony. */
fun stakeoutCorrection(nominal: Coordinates, actual: Coordinates) = CoordinateShift(nominal.x - actual.x, nominal.y - actual.y)
