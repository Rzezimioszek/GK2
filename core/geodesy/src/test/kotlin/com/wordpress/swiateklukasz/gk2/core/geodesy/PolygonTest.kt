package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PolygonTest {

    private val square = listOf(
        Coordinates(0.0, 0.0),
        Coordinates(100.0, 0.0),   // N
        Coordinates(100.0, 100.0), // NE
        Coordinates(0.0, 100.0),   // E
    )

    @Test
    fun `kwadrat 100 x 100 m`() {
        val result = polygonMeasures(square).assertSuccess()
        assertEquals(10_000.0, result.area, 1e-9)
        assertEquals(400.0, result.perimeter, 1e-9)
        assertTrue(result.isClockwise) // N → E → S na mapie to obieg w prawo
    }

    @Test
    fun `kolejność obiegu nie zmienia pola`() {
        val result = polygonMeasures(square.reversed()).assertSuccess()
        assertEquals(10_000.0, result.area, 1e-9)
        assertFalse(result.isClockwise)
    }

    @Test
    fun `trójkąt 3-4-5 ma pole 6`() {
        val result = polygonMeasures(listOf(Coordinates(0.0, 0.0), Coordinates(3.0, 0.0), Coordinates(0.0, 4.0))).assertSuccess()
        assertEquals(6.0, result.area, 1e-12)
        assertEquals(12.0, result.perimeter, 1e-12)
    }

    @Test
    fun `wielobok wklęsły (litera L)`() {
        val l = listOf(
            Coordinates(0.0, 0.0), Coordinates(20.0, 0.0), Coordinates(20.0, 10.0),
            Coordinates(10.0, 10.0), Coordinates(10.0, 30.0), Coordinates(0.0, 30.0),
        )
        assertEquals(400.0, polygonMeasures(l).assertSuccess().area, 1e-9)
    }

    @Test
    fun `działka 1 ha na współrzędnych PL-2000 - dokładnie do 0,01 m2`() {
        val parcel = square.map { Coordinates(it.x + PL2000.x, it.y + PL2000.y) }
        assertEquals(10_000.0, polygonMeasures(parcel).assertSuccess().area, 1e-2)
    }

    @Test
    fun `za mało wierzchołków`() {
        polygonMeasures(square.take(2)).assertFailure(GeodesyError.NOT_ENOUGH_POINTS)
    }
}
