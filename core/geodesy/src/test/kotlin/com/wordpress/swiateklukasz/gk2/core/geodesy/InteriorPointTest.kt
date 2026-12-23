package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InteriorPointTest {
    private fun ring(vararg p: Pair<Double, Double>) = p.map { (x, y) -> Coordinates(5_540_000 + x, 7_395_000 + y) }

    @Test
    fun `kwadrat - środek`() {
        val p = interiorPoint(listOf(ring(0.0 to 0.0, 0.0 to 100.0, 100.0 to 100.0, 100.0 to 0.0)))!!
        assertEquals(5_540_050.0, p.x, 1.0)
        assertEquals(7_395_050.0, p.y, 1.0)
    }

    @Test
    fun `działka w kształcie L - punkt w ramieniu, nie w pustym rogu`() {
        // Ramiona szerokości 10; środek obwiedni (50, 50) leży poza działką.
        val l = ring(0.0 to 0.0, 0.0 to 100.0, 10.0 to 100.0, 10.0 to 10.0, 100.0 to 10.0, 100.0 to 0.0)
        val p = interiorPoint(listOf(l))!!
        val x = p.x - 5_540_000
        val y = p.y - 7_395_000
        assertTrue("$x $y", (x in 1.0..9.0 && y in 1.0..99.0) || (y in 1.0..9.0 && x in 1.0..99.0))
    }

    @Test
    fun `otwór w środku i bardzo wąski pas`() {
        val hole = ring(20.0 to 20.0, 20.0 to 80.0, 80.0 to 80.0, 80.0 to 20.0)
        val p = interiorPoint(listOf(ring(0.0 to 0.0, 0.0 to 100.0, 100.0 to 100.0, 100.0 to 0.0), hole))!!
        val x = p.x - 5_540_000
        val y = p.y - 7_395_000
        assertTrue("$x $y", x !in 20.0..80.0 || y !in 20.0..80.0)

        // Ukośna droga 1000 × 2 m.
        val road = ring(0.0 to 0.0, 1000.0 to 1000.0, 1002.0 to 1000.0, 2.0 to 0.0)
        val r = interiorPoint(listOf(road))!!
        val d = (r.x - 5_540_000) - (r.y - 7_395_000)
        assertTrue("$d", d in 0.0..2.0)
    }

    @Test
    fun `zdegenerowane`() {
        assertNull(interiorPoint(emptyList()))
        assertNull(interiorPoint(listOf(ring(0.0 to 0.0, 0.0 to 10.0, 0.0 to 20.0))))
    }
}
