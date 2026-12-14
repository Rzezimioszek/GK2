package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI

class GeodesyMathTest {

    private val origin = GeoPoint(x = 0.0, y = 0.0, id = "origin")
    private val delta = 1e-9

    @Test
    fun azimuthToNorthShouldBe0() {
        val target = GeoPoint(x = 100.0, y = 0.0, id = "north")
        val result = GeodesyMath.azimuthRad(origin, target)
        assertEquals(0.0, result, delta)
    }

    @Test
    fun azimuthToEastShouldBePiHalf() {
        val target = GeoPoint(x = 0.0, y = 100.0, id = "east")
        val result = GeodesyMath.azimuthRad(origin, target)
        assertEquals(PI / 2.0, result, delta)
    }

    @Test
    fun azimuthToSouthShouldBePi() {
        val target = GeoPoint(x = -100.0, y = 0.0, id = "south")
        val result = GeodesyMath.azimuthRad(origin, target)
        assertEquals(PI, result, delta)
    }

    @Test
    fun azimuthToWestShouldBe3PiHalf() {
        val target = GeoPoint(x = 0.0, y = -100.0, id = "west")
        val result = GeodesyMath.azimuthRad(origin, target)
        assertEquals(3 * PI / 2.0, result, delta)
    }

    @Test
    fun polarPoint0GradsShouldBeNorth() {
        val distance = 100.0
        val azimuth = 0.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, AngleUnit.GRAD, "P1")
        
        assertEquals(100.0, result.x, delta)
        assertEquals(0.0, result.y, delta)
    }

    @Test
    fun polarPoint100GradsShouldBeEast() {
        val distance = 100.0
        val azimuth = 100.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, AngleUnit.GRAD, "P1")
        
        assertEquals(0.0, result.x, delta)
        assertEquals(100.0, result.y, delta)
    }

    @Test
    fun polarPoint200GradsShouldBeSouth() {
        val distance = 100.0
        val azimuth = 200.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, AngleUnit.GRAD, "P1")
        
        assertEquals(-100.0, result.x, delta)
        assertEquals(0.0, result.y, delta)
    }

    @Test
    fun polarPoint300GradsShouldBeWest() {
        val distance = 100.0
        val azimuth = 300.0
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, AngleUnit.GRAD, "P1")
        
        assertEquals(0.0, result.x, delta)
        assertEquals(-100.0, result.y, delta)
    }

    @Test
    fun polarPoint45DegreesInGradsShouldBeInFirstQuadrant() {
        val distance = 100.0
        val azimuth = 50.0 // 50g = 45 stopni
        val result = GeodesyMath.calculatePolarPoint(origin, distance, azimuth, AngleUnit.GRAD, "P1")
        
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

    @Test
    fun linearIntersectionTwoPoints() {
        val pointA = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val pointB = GeoPoint(x = 100.0, y = 0.0, id = "B") // Linia A->B wzdłuż X (Północ)
        val tolerance = 1e-4

        // Szukamy punktów oddalonych o 100 od A i 100 od B
        // Powinny być w x = 50, y = +/- sqrt(100^2 - 50^2) = +/- 86.6025
        val result = GeodesyMath.calculateLinearIntersection(pointA, pointB, 100.0, 100.0)

        assertNotNull(result)
        val (p1, p2) = result!!
        
        assertEquals(50.0, p1.x, tolerance)
        assertEquals(86.60254, p1.y, tolerance)
        
        assertEquals(50.0, p2.x, tolerance)
        assertEquals(-86.60254, p2.y, tolerance)
    }

    @Test
    fun linearIntersectionNoResultTooFar() {
        val pointA = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val pointB = GeoPoint(x = 100.0, y = 0.0, id = "B")
        
        // Odległość między A i B wynosi 100. Suma promieni 40+40=80 < 100. Brak przecięcia.
        val result = GeodesyMath.calculateLinearIntersection(pointA, pointB, 40.0, 40.0)
        
        assertNull(result)
    }

    @Test
    fun linearIntersectionNoResultInside() {
        val pointA = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val pointB = GeoPoint(x = 10.0, y = 0.0, id = "B")
        
        // B jest wewnątrz okręgu A (r=100). Okrąg B (r=40) nie dosięga brzegu A.
        val result = GeodesyMath.calculateLinearIntersection(pointA, pointB, 100.0, 40.0)
        
        assertNull(result)
    }

    @Test
    fun calculateAngleShouldBeCorrect() {
        val s = GeoPoint(x = 0.0, y = 0.0, id = "S")
        val l = GeoPoint(x = 0.0, y = -100.0, id = "L") // West (300g)
        val p = GeoPoint(x = 100.0, y = 0.0, id = "P") // North (0g)
        
        // Angle P - L = 0 - 300 = -300 -> 100g
        val angle = GeodesyMath.calculateAngle(l, s, p, AngleUnit.GRAD)
        assertEquals(100.0, angle, delta)
    }

    @Test
    fun angularIntersectionShouldBeCorrect() {
        // Trójkąt równoboczny o boku 100
        val a = GeoPoint(x = 0.0, y = 0.0, id = "A")
        val b = GeoPoint(x = 100.0, y = 0.0, id = "B") // AB na osi X
        
        // Kąty 60 stopni = 66.6667 gradów
        val angle = 66.66666666666667
        val result = GeodesyMath.calculateAngularIntersection(a, b, angle, angle, AngleUnit.GRAD)
        
        assertNotNull(result)
        // Wysokość trójkąta równobocznego: 100 * sqrt(3)/2 = 86.6025
        assertEquals(50.0, result!!.x, 1e-4)
        assertEquals(86.6025, result.y, 1e-4)
    }

    @Test
    fun resectionShouldBeCorrect() {
        // Known points
        val l = GeoPoint(x = 100.0, y = 0.0, id = "L")
        val m = GeoPoint(x = 100.0, y = 100.0, id = "M")
        val r = GeoPoint(x = 0.0, y = 100.0, id = "R")
        
        // Target Point P(50, 0)
        // Azimuths from P(50, 0):
        // P -> L(100, 0): dX=50, dY=0 -> 0g
        // P -> M(100, 100): dX=50, dY=100 -> atan2(100, 50) = 1.1071487 rad = 70.483276g
        // P -> R(0, 100): dX=-50, dY=100 -> atan2(100, -50) = 2.0344439 rad = 129.516724g
        
        // a1 (L-P-M) = azPM - azPL = 70.483276g - 0g = 70.483276g
        // a2 (M-P-R) = azPR - azPM = 129.516724g - 70.483276g = 59.033448g
        
        val result = GeodesyMath.calculateResection(l, m, r, 70.483276, 59.033448, AngleUnit.GRAD)
        
        assertNotNull(result)
        assertEquals(50.0, result!!.x, 1e-4)
        assertEquals(0.0, result.y, 1e-4)
    }

    @Test
    fun resectionShouldReturnNullForDangerCircle() {
        // Known points
        val l = GeoPoint(x = 100.0, y = 0.0, id = "L")
        val m = GeoPoint(x = 100.0, y = 100.0, id = "M")
        val r = GeoPoint(x = 0.0, y = 100.0, id = "R")
        
        // Point P(0,0) lies on the circumcircle of LMR
        // a1 (L-P-M) = 50g
        // a2 (M-P-R) = 50g
        
        val result = GeodesyMath.calculateResection(l, m, r, 50.0, 50.0, AngleUnit.GRAD)
        assertNull(result)
    }
}
