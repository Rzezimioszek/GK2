package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import kotlin.random.Random

/** 0,1 mm — wymagana dokładność współrzędnych w przykładach. */
const val MM = 1e-4

/** Typowe współrzędne w układzie PL-2000 (strefa 7) — duże liczby sprawdzają stabilność numeryczną. */
val PL2000 = Coordinates(5_812_345.678, 7_512_345.678)

fun assertCoordinates(expected: Coordinates, actual: Coordinates, tolerance: Double = MM) {
    assertEquals("X", expected.x, actual.x, tolerance)
    assertEquals("Y", expected.y, actual.y, tolerance)
}

/** Porównanie kątów modulo pełny kąt (0g ≡ 400g). */
fun assertAngle(expected: Angle, actual: Angle, toleranceGrad: Double = 1e-6) {
    val diff = (actual - expected).distanceToMultipleOf(Angle.FULL)
    assertTrue("oczekiwano $expected, jest $actual", diff.grads <= toleranceGrad)
}

fun <T> GeodesyResult<T>.assertSuccess(): T = when (this) {
    is GeodesyResult.Success -> value
    is GeodesyResult.Failure -> fail("Oczekiwano sukcesu, jest $error") as Nothing
}

fun GeodesyResult<*>.assertFailure(expected: GeodesyError) {
    assertEquals(GeodesyResult.Failure(expected), this)
}

/** Losowy punkt w promieniu ~2 km od [center] (stałe ziarno — testy powtarzalne). */
fun Random.pointNear(center: Coordinates, radius: Double = 2_000.0) = Coordinates(
    center.x + nextDouble(-radius, radius),
    center.y + nextDouble(-radius, radius),
)
