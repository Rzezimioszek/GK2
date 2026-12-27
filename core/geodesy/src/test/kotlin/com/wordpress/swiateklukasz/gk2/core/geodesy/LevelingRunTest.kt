package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelingRunTest {

    @Test
    fun `ciąg wiszący z punktem pośrednim`() {
        val r = levelingRun(100.0, listOf(LevelingStation(1.500, 1.200, intermediates = listOf(1.000, 1.700)), LevelingStation(0.800, 1.900))).getOrThrow()
        assertEquals(100.300, r.foreHeights[0], 1e-9)
        assertEquals(99.200, r.foreHeights[1], 1e-9)
        assertEquals(100.500, r.intermediateHeights[0][0], 1e-9)
        assertEquals(99.800, r.intermediateHeights[0][1], 1e-9)
        assertEquals(r.heightDifference, r.sumBack - r.sumFore, 1e-12)
        assertNull(r.misclosure)
        assertNull(r.maxSetupDiscrepancy)
    }

    @Test
    fun `odchyłka rozrzucona równo, koniec trafia w reper`() {
        val stations = listOf(LevelingStation(1.500, 1.200), LevelingStation(0.800, 1.900), LevelingStation(1.000, 0.700))
        val r = levelingRun(100.0, stations, endHeight = 99.494).getOrThrow()
        assertEquals(0.006, r.misclosure!!, 1e-9)
        r.corrections.forEach { assertEquals(-0.002, it, 1e-9) }
        assertEquals(100.298, r.foreHeights[0], 1e-9)
        assertEquals(99.494, r.foreHeights.last(), 1e-9)
    }

    @Test
    fun `dwa ustawienia - średnia i kontrola, pośrednie z pierwszego`() {
        val r = levelingRun(50.0, listOf(LevelingStation(1.234, 1.000, 1.336, 1.100, listOf(1.234)))).getOrThrow()
        assertEquals(50.235, r.foreHeights.single(), 1e-9)
        assertEquals(0.002, r.maxSetupDiscrepancy!!, 1e-9)
        assertEquals(50.0, r.intermediateHeights[0][0], 1e-9)
        assertEquals(r.heightDifference, r.sumBack - r.sumFore, 1e-12)
    }

    @Test
    fun `puste i niepełne dane`() {
        assertTrue(levelingRun(1.0, emptyList()) is GeodesyResult.Failure)
        assertTrue(levelingRun(1.0, listOf(LevelingStation(1.0, 1.0, back2 = 1.0))) is GeodesyResult.Failure)
    }
}
