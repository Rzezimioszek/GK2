package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.feature.history.export.ReportContext
import com.wordpress.swiateklukasz.gk2.feature.history.export.ResultCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultExportTest {
    private val a = PointSnapshot("A", 0.0, 0.0)
    private val c = PointSnapshot("C", 5.0, 5.0)

    private fun calc(id: Long, input: CalculationInput) =
        Calculation(id, 1, input.title, input, (input.compute() as GeodesyResult.Success).value, 1_765_000_000_000 + id)

    private val context = ReportContext("Test; projekt", "PL-2000 strefa 7", AngleUnit.GRAD, 3, 1_765_000_000_000)

    private val calculations = listOf(
        calc(1, InverseInput(a, c)),
        calc(2, PolarInput(a, c, listOf(PolarInput.PolarTarget("101", Angle.grad(100.0).radians, 10.0)))),
        calc(
            3,
            CircularCurveInput(
                PointSnapshot("A", 0.0, 0.0), PointSnapshot("W", 200.0, 0.0), PointSnapshot("B", 200.0, 200.0),
                radius = 100.0, step = 20.0, prefix = "L",
            ),
        ),
    )

    @Test
    fun `CSV - nagłówek, sekcje, przecinek dziesiętny w liczbach, grupy tyczenia`() {
        val lines = ResultCsv.build(context, calculations).trimEnd().lines()
        assertEquals("obliczenie;data;sekcja;pozycja;wartość", lines[0])
        val azimuth = lines.single { ";Wynik;Azymut;" in it }
        assertTrue(azimuth, azimuth.endsWith(";50.0000g"))
        val x = lines.single { ";Wynik;101  X;" in it }
        assertTrue(x, Regex(";-?\\d+,\\d{3}$").containsMatchIn(x))
        assertTrue(lines.any { ";Dane;Od;" in it })
        assertTrue(lines.any { ";Miary do tyczenia (biegunowo);Stanowisko " in it })
        // Każdy wiersz ma 5 kolumn (pola ze średnikiem byłyby w cudzysłowach).
        lines.forEach { line ->
            var quoted = false
            val separators = line.count { ch -> if (ch == '"') quoted = !quoted; ch == ';' && !quoted }
            assertEquals(line, 4, separators)
        }
        assertTrue(lines.any { "\"A  (0.000; 0.000)\"" in it })
    }
}
