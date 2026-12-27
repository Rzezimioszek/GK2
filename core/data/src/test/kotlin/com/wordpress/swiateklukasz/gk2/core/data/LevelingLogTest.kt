package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationJson
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.IntermediateReading
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelingLogTest {
    private val log = LevelingLogInput(
        start = HeightSnapshot("R1", 100.0),
        stations = listOf(
            LevelingLogStation("PP1", 1.500, 1.200, 1.600, 1.302, listOf(IntermediateReading("5", 1.000))),
            LevelingLogStation("R2", 0.800, 1.900, 0.900, 2.000),
        ),
        end = HeightSnapshot("R2", 99.195), lengthKm = 0.25, toleranceMmPerKm = 20.0, setupToleranceMm = 4.0,
    )

    @Test
    fun `wysokości bez reperów, odchyłka i dopuszczalna`() {
        val out = log.compute().getOrThrow()
        assertEquals(setOf("5", "PP1"), out.heights.keys)
        assertEquals(100.297, out.heights.getValue("PP1"), 1e-9)
        assertEquals(100.500, out.heights.getValue("5"), 1e-9)
        assertEquals(0.004, out.values.getValue(CalculationValue.LEVELING_MISCLOSURE), 1e-9)
        assertEquals(0.010, out.values.getValue(CalculationValue.LEVELING_TOLERANCE), 1e-9)
        assertEquals(0.002, out.values.getValue(CalculationValue.SETUP_DISCREPANCY), 1e-9)
        assertEquals(2, out.residuals.size)
    }

    @Test
    fun `ciąg wiszący nie ma odchyłki ani poprawek`() {
        val out = log.copy(end = null).compute().getOrThrow()
        assertTrue(CalculationValue.LEVELING_MISCLOSURE !in out.values)
        assertTrue(out.residuals.isEmpty())
        assertEquals(99.199, out.heights.getValue("R2"), 1e-9)
    }

    @Test
    fun `zapis JSON odtwarza dziennik`() {
        assertEquals(log, CalculationJson.decodeInput(CalculationJson.encodeInput(log), CalculationJson.FORMAT_VERSION))
    }
}
