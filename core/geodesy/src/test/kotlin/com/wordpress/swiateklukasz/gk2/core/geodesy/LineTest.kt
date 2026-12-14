package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt
import kotlin.random.Random

class LineTest {

    private val a = Coordinates(0.0, 0.0)
    private val north = Coordinates(100.0, 0.0)
    private val east = Coordinates(0.0, 100.0)

    @Test
    fun `domiar dodatni w prawo, ujemny w lewo - linia na Północ`() {
        assertCoordinates(Coordinates(50.0, 10.0), orthogonalPoint(a, north, LineOffsets(50.0, 10.0)).assertSuccess())
        assertCoordinates(Coordinates(50.0, -10.0), orthogonalPoint(a, north, LineOffsets(50.0, -10.0)).assertSuccess())
    }

    @Test
    fun `domiar w prawo od linii na Wschód prowadzi na Południe`() {
        assertCoordinates(Coordinates(-10.0, 50.0), orthogonalPoint(a, east, LineOffsets(50.0, 10.0)).assertSuccess())
    }

    @Test
    fun `domiar od linii ukośnej`() {
        // Linia 3-4-5 (u = (0,6; 0,8)); bieżąca 5, domiar 5 w prawo ⇒ (3 − 4; 4 + 3)
        val b = Coordinates(300.0, 400.0)
        assertCoordinates(Coordinates(-1.0, 7.0), orthogonalPoint(a, b, LineOffsets(5.0, 5.0)).assertSuccess())
    }

    @Test
    fun `rzut punktu na linię daje bieżącą i domiar ze znakiem`() {
        val offsets = lineOffsets(a, north, Coordinates(30.0, -7.0)).assertSuccess()
        assertEquals(30.0, offsets.chainage, MM)
        assertEquals(-7.0, offsets.offset, MM)
    }

    @Test
    fun `punkt na prostej, także przed początkiem i za końcem`() {
        val b = Coordinates(300.0, 400.0)
        assertCoordinates(Coordinates(150.0, 200.0), pointOnLine(a, b, 250.0).assertSuccess())
        assertCoordinates(Coordinates(-60.0, -80.0), pointOnLine(a, b, -100.0).assertSuccess())
        assertCoordinates(Coordinates(360.0, 480.0), pointOnLine(a, b, 600.0).assertSuccess())
    }

    @Test
    fun `linia o zerowej długości`() {
        orthogonalPoint(a, a, LineOffsets(1.0, 1.0)).assertFailure(GeodesyError.COINCIDENT_POINTS)
        lineOffsets(a, a, north).assertFailure(GeodesyError.COINCIDENT_POINTS)
    }

    @Test
    fun `domiary wprost i odwrotnie (PL-2000, 1000 losowych przypadków)`() {
        val random = Random(1992)
        repeat(1000) {
            val start = random.pointNear(PL2000)
            val end = random.pointNear(PL2000)
            val point = random.pointNear(PL2000)
            val offsets = lineOffsets(start, end, point).assertSuccess()
            assertCoordinates(point, orthogonalPoint(start, end, offsets).assertSuccess(), tolerance = 1e-6)
        }
    }

    @Test
    fun `bieżąca i domiar spełniają Pitagorasa`() {
        val offsets = lineOffsets(a, Coordinates(10.0, 10.0), Coordinates(0.0, 10.0)).assertSuccess()
        assertEquals(sqrt(50.0), offsets.chainage, 1e-9)
        assertEquals(sqrt(50.0), offsets.offset, 1e-9) // (0,10) leży na prawo od linii na NE
    }
}
