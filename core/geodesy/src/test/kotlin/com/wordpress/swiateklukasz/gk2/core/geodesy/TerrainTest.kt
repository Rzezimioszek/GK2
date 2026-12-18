package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TerrainTest {

    private fun <T> GeodesyResult<T>.ok(): T = (this as GeodesyResult.Success).value

    /** Siatka n×n punktów co [step] m z wysokością h(x, y), przy dużych współrzędnych PL-2000. */
    private fun grid(n: Int, step: Double, h: (Double, Double) -> Double): List<SpatialPoint> =
        (0 until n).flatMap { i -> (0 until n).map { j -> SpatialPoint(5_540_000.0 + i * step, 7_395_000.0 + j * step, h(i * step, j * step)) } }

    @Test fun triangulationCoversGrid() {
        val tin = triangulate(grid(3, 10.0) { _, _ -> 0.0 }).ok()
        assertEquals(8, tin.triangles.size)
        assertEquals(400.0, tin.area, 1e-6)
        // Punkty losowe — suma pól trójkątów = pole otoczki wypukłej.
        val rnd = java.util.Random(7)
        val pts = List(60) { SpatialPoint(rnd.nextDouble() * 100, rnd.nextDouble() * 100, 0.0) } +
            listOf(SpatialPoint(-1.0, -1.0, 0.0), SpatialPoint(101.0, -1.0, 0.0), SpatialPoint(101.0, 101.0, 0.0), SpatialPoint(-1.0, 101.0, 0.0))
        val t2 = triangulate(pts).ok()
        assertEquals(102.0 * 102.0, t2.area, 1e-6)
        assertEquals(2 * pts.size - 2 - 4, t2.triangles.size)
    }

    @Test fun duplicatesAndCollinear() {
        assertTrue(triangulate(listOf(SpatialPoint(0.0, 0.0, 1.0), SpatialPoint(0.0, 0.0, 2.0), SpatialPoint(1.0, 0.0, 1.0))) is GeodesyResult.Failure)
        assertTrue(triangulate(listOf(SpatialPoint(0.0, 0.0, 1.0), SpatialPoint(1.0, 0.0, 2.0), SpatialPoint(2.0, 0.0, 1.0))) is GeodesyResult.Failure)
    }

    @Test fun volumesFlatAndInclined() {
        // Teren płaski H = 10 na 20×20 m, projekt 11 — nasyp 400 m³.
        val flat = triangulate(grid(3, 10.0) { _, _ -> 10.0 }).ok()
        val v = earthworkVolumes(flat) { _, _ -> 11.0 }
        assertEquals(400.0, v.volumes.fill, 1e-6)
        assertEquals(0.0, v.volumes.cut, 1e-9)
        // Teren nachylony h = 0.1·x na 10×10 m, poziom 0.5: wykop = nasyp = 12.5 m³ (ściśle, także w trójkątach przeciętych).
        val slope = triangulate(grid(2, 10.0) { x, _ -> 0.1 * x }).ok()
        val r = earthworkVolumes(slope) { _, _ -> 0.5 }
        assertEquals(12.5, r.volumes.fill, 1e-9)
        assertEquals(12.5, r.volumes.cut, 1e-9)
        assertEquals(50.0, r.fillArea, 1e-9)
        assertEquals(50.0, r.cutArea, 1e-9)
        assertEquals(0.5, balancedLevel(slope), 1e-12)
        // Poziom zrównoważony daje bilans zero na dowolnym terenie.
        val rnd = java.util.Random(3)
        val bumpy = triangulate(grid(6, 5.0) { _, _ -> 230 + rnd.nextDouble() * 2 }).ok()
        val h0 = balancedLevel(bumpy)
        val b = earthworkVolumes(bumpy) { _, _ -> h0 }
        assertEquals(0.0, b.volumes.balance, 1e-6)
        assertTrue(b.volumes.cut > 0)
    }

    @Test fun contourLines() {
        val slope = triangulate(grid(3, 5.0) { x, _ -> 0.1 * x }).ok() // h 0…1 wzdłuż X
        val lines = contours(slope, 0.25).ok()
        assertEquals(listOf(0.25, 0.5, 0.75), lines.map { it.level })
        val half = lines.first { it.level == 0.5 }
        assertTrue(half.points.all { abs(it.x - 5_540_005.0) < 1e-6 })
        assertEquals(0.0, half.points.minOf { it.y } - 7_395_000.0, 1e-6)
        assertEquals(10.0, half.points.maxOf { it.y } - 7_395_000.0, 1e-6)
        // Wzgórze — warstwice zamknięte.
        val hill = triangulate(grid(7, 1.0) { x, y -> 10 - ((x - 3) * (x - 3) + (y - 3) * (y - 3)) / 4 }).ok()
        val closed = contours(hill, 1.0).ok().filter { it.level >= 9.0 }
        assertTrue(closed.isNotEmpty() && closed.all { it.closed })
    }
}
