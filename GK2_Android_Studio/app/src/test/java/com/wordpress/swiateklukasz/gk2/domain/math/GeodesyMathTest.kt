package com.wordpress.swiateklukasz.gk2.domain.math

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class GeodesyMathTest {

    private val origin = GeoPoint(x = 0.0, y = 0.0, id = "origin")
    private val delta = 1e-9

    @Test
    fun azimuthToNorthShouldBe0() {
        val target = GeoPoint(x = 100.0, y = 0.0, id = "north")
        val result = GeodesyMath.azimuth(origin, target)
        assertEquals(0.0, result, delta)
    }

    @Test
    fun azimuthToEastShouldBePiHalf() {
        val target = GeoPoint(x = 0.0, y = 100.0, id = "east")
        val result = GeodesyMath.azimuth(origin, target)
        assertEquals(PI / 2.0, result, delta)
    }

    @Test
    fun azimuthToSouthShouldBePi() {
        val target = GeoPoint(x = -100.0, y = 0.0, id = "south")
        val result = GeodesyMath.azimuth(origin, target)
        assertEquals(PI, result, delta)
    }

    @Test
    fun azimuthToWestShouldBe3PiHalf() {
        val target = GeoPoint(x = 0.0, y = -100.0, id = "west")
        val result = GeodesyMath.azimuth(origin, target)
        assertEquals(3 * PI / 2.0, result, delta)
    }
}
