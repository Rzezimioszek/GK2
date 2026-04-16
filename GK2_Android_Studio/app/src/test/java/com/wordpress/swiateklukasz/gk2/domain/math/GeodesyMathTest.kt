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

    @Test
    fun polarPoint0GradsShouldBeNorth() {
        val distance = 100.0
        val azimuth = 0.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, "P1")
        
        assertEquals(100.0, result.x, delta)
        assertEquals(0.0, result.y, delta)
    }

    @Test
    fun polarPoint100GradsShouldBeEast() {
        val distance = 100.0
        val azimuth = 100.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, "P1")
        
        assertEquals(0.0, result.x, delta)
        assertEquals(100.0, result.y, delta)
    }

    @Test
    fun polarPoint200GradsShouldBeSouth() {
        val distance = 100.0
        val azimuth = 200.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, "P1")
        
        assertEquals(-100.0, result.x, delta)
        assertEquals(0.0, result.y, delta)
    }

    @Test
    fun polarPoint300GradsShouldBeWest() {
        val distance = 100.0
        val azimuth = 300.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, "P1")
        
        assertEquals(0.0, result.x, delta)
        assertEquals(-100.0, result.y, delta)
    }

    @Test
    fun polarPoint45DegreesInGradsShouldBeInFirstQuadrant() {
        val distance = 100.0
        val azimuth = 50.0 // 50g = 45 stopni
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, "P1")
        
        val expected = 100.0 * kotlin.math.sqrt(2.0) / 2.0
        assertEquals(expected, result.x, delta)
        assertEquals(expected, result.y, delta)
    }

    @Test
    fun orthogonalPointShouldBeCorrectForNorthLine() {
        val pointA = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val pointB = GeoPoint(x = 100.0, y = 0.0, id = "B") // Kierunek N
        val tolerance = 1e-4

        // 1. Domiar w prawo (+offset)
        val resultRight = GeodesyMath.calculateOrthogonalPoint(pointA, pointB, 50.0, 10.0, "P1")
        assertEquals(50.0, resultRight.x, tolerance)
        assertEquals(10.0, resultRight.y, tolerance)

        // 2. Domiar w lewo (-offset)
        val resultLeft = GeodesyMath.calculateOrthogonalPoint(pointA, pointB, 50.0, -10.0, "P2")
        assertEquals(50.0, resultLeft.x, tolerance)
        assertEquals(-10.0, resultLeft.y, tolerance)
    }

    @Test
    fun orthogonalPointShouldBeCorrectForEastLine() {
        val pointA = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val pointB = GeoPoint(x = 0.0, y = 100.0, id = "B") // Kierunek E
        val tolerance = 1e-4

        // Domiar w prawo (+offset) od linii skierowanej na Wschód
        // Linia A->B idzie wzdłuż osi Y. Domiar w prawo (+PI/2) skieruje nas na Południe (-X).
        val resultRight = GeodesyMath.calculateOrthogonalPoint(pointA, pointB, 50.0, 10.0, "P1")
        assertEquals(-10.0, resultRight.x, tolerance)
        assertEquals(50.0, resultRight.y, tolerance)
    }

    @Test
    fun orthogonalPointWithDifferentChainage() {
        val pointA = GeoPoint(x = 100.0, y = 100.0, id = "A")
        val pointB = GeoPoint(x = 200.0, y = 200.0, id = "B") // Kierunek NE (45 stopni)
        val tolerance = 1e-4

        // chainage = 0, offset = 10
        val result = GeodesyMath.calculateOrthogonalPoint(pointA, pointB, 0.0, 10.0, "P1")
        
        // Azymut AB = 45 stopni. Azymut prostopadły = 135 stopni (SE).
        // cos(135) = -sqrt(2)/2, sin(135) = sqrt(2)/2
        val expectedX = 100.0 + 10.0 * (-kotlin.math.sqrt(2.0) / 2.0)
        val expectedY = 100.0 + 10.0 * (kotlin.math.sqrt(2.0) / 2.0)
        
        assertEquals(expectedX, result.x, tolerance)
        assertEquals(expectedY, result.y, tolerance)
    }
}
