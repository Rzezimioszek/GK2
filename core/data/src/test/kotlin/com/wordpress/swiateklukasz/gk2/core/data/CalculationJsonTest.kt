package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationJson
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculationJsonTest {

    private val a = PointSnapshot("A", 0.0, 0.0)
    private val b = PointSnapshot("B", 5.0, 0.0)
    private val c = PointSnapshot("C", 5.0, 5.0)

    private fun grad(g: Double) = Angle.grad(g).radians

    /** Po jednym przykładzie każdego typu — dodając typ, dopisz go tutaj. */
    private val samples: List<CalculationInput> = listOf(
        InverseInput(a, c),
        PolarInput(a, b, listOf(PolarInput.PolarTarget("101", grad(100.0), 10.0))),
        OrthogonalInput(a, b, measuredLength = 5.01, targets = listOf(OrthogonalInput.OrthogonalTarget("7", 2.505, 1.0))),
        LinearIntersectionInput(a, b, 3.0, 4.0, Side.RIGHT, "P"),
        AngularIntersectionInput(a, b, grad(50.0), grad(50.0), Side.LEFT, "Q"),
        ResectionInput(
            PointSnapshot("L", 100.0, 0.0), PointSnapshot("M", 100.0, 100.0), PointSnapshot("R", 0.0, 100.0),
            grad(70.483276), grad(59.033448), "S",
        ),
        AreaInput(listOf(a, b, c)),
        OpenTraverseInput(
            PointSnapshot("A", 2000.0, 3000.0), PointSnapshot("B", 2010.0, 3300.0),
            PointSnapshot("C", 1719.50, 3932.75), PointSnapshot("D", 1421.10, 4199.10),
            listOf(245.5720, 154.3320, 254.8050, 170.2000, 230.8090).map(::grad),
            listOf(150.00, 200.00, 175.50, 210.80), TraverseAngles.LEFT, listOf("1", "2", "3"),
        ),
    )

    @Test
    fun `każdy typ obliczenia przechodzi przez JSON bez strat i liczy się tak samo`() {
        samples.forEach { input ->
            val decoded = CalculationJson.decodeInput(CalculationJson.encodeInput(input))
            assertEquals(input, decoded)
            val out = (input.compute() as GeodesyResult.Success).value
            assertEquals(out, CalculationJson.decodeOutput(CalculationJson.encodeOutput(out)))
            assertEquals(out, (decoded.compute() as GeodesyResult.Success).value)
        }
    }

    @Test
    fun `nazwy typów w JSON są stałe (format zapisu)`() {
        assertEquals(
            listOf("inverse", "polar", "orthogonal", "linearIntersection", "angularIntersection", "resection", "area", "openTraverse"),
            samples.map(CalculationJson::typeOf),
        )
    }

    @Test
    fun `stały format JSON - zapis z wersji 1 nadal się odczytuje`() {
        val stored = """{"type":"inverse","from":{"name":"A","x":0.0,"y":0.0},"to":{"name":"C","x":5.0,"y":5.0},"nowePole":1}"""
        val out = (CalculationJson.decodeInput(stored, 1).compute() as GeodesyResult.Success).value
        assertEquals(50.0, Angle(out.values.getValue(CalculationValue.AZIMUTH)).grads, 1e-9)
        assertEquals(kotlin.math.sqrt(50.0), out.values.getValue(CalculationValue.DISTANCE), 1e-12)
    }

    @Test
    fun `wyniki przykładowe - ciąg z tabeli 8_2 Jagielskiego i wcięcie 3-4-5`() {
        val traverse = (samples[7].compute() as GeodesyResult.Success).value
        assertEquals(listOf("1", "2", "3"), traverse.points.map { it.name })
        assertEquals(1915.40, traverse.points[0].x, 0.01)
        assertEquals(3416.41, traverse.points[0].y, 0.01)
        val p = (samples[3].compute() as GeodesyResult.Success).value.points.single()
        assertEquals(1.8, p.x, 1e-9)
        assertEquals(2.4, p.y, 1e-9)
    }

    @Test
    fun `błędne dane - nazwany błąd, nie wyjątek`() {
        val tooFar = LinearIntersectionInput(a, b, 1.0, 1.0, Side.RIGHT, "P")
        assertEquals(GeodesyResult.Failure(GeodesyError.NO_INTERSECTION), tooFar.compute())
        val badNames = (samples[7] as OpenTraverseInput).copy(newPointNames = listOf("1"))
        assertEquals(GeodesyResult.Failure(GeodesyError.OBSERVATION_COUNT_MISMATCH), badNames.compute())
    }
}
