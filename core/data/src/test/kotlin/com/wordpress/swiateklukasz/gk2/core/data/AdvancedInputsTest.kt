package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationJson
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ControlPair
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResidualKind
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nowe typy obliczeń na przykładach ze skryptu T. Gargula (te same co w testach rdzenia). */
class AdvancedInputsTest {

    private fun dms(d: Int, m: Int, s: Double) = Angle.deg(d + m / 60.0 + s / 3600.0).radians
    private val second = Angle.deg(1.0 / 3600.0).radians
    private fun out(input: CalculationInput) = (input.compute() as GeodesyResult.Success).value

    /** Gargula s. 73: ciąg poligonowy wyrównany ściśle. */
    val traverse = NetworkInput(
        fixed = listOf(
            PointSnapshot("A", 1027.932, 1027.521), PointSnapshot("B", 1130.285, 1181.507),
            PointSnapshot("C", 1490.281, 1541.544), PointSnapshot("D", 1541.380, 1696.033),
        ),
        unknown = listOf(PointSnapshot("1", 1181.519, 1335.614), PointSnapshot("2", 1335.492, 1438.643)),
        observations = listOf(
            NetworkObservationData(ObservationType.ANGLE, "B", "A", "1", dms(195, 13, 18.8), 10 * second),
            NetworkObservationData(ObservationType.ANGLE, "1", "B", "2", dms(142, 10, 39.4), 10 * second),
            NetworkObservationData(ObservationType.ANGLE, "2", "1", "C", dms(179, 50, 10.0), 10 * second),
            NetworkObservationData(ObservationType.ANGLE, "C", "2", "D", dms(218, 5, 40.0), 10 * second),
            NetworkObservationData(ObservationType.DISTANCE, "B", "1", value = 162.400, sigma = 0.01),
            NetworkObservationData(ObservationType.DISTANCE, "1", "2", value = 185.264, sigma = 0.01),
            NetworkObservationData(ObservationType.DISTANCE, "2", "C", value = 185.836, sigma = 0.01),
        ),
    )

    /** Gargula s. 24: sieć niwelacyjna. */
    val leveling = LevelingNetworkInput(
        benchmarks = listOf(HeightSnapshot("R1", 107.276), HeightSnapshot("R2", 105.223), HeightSnapshot("R3", 106.831)),
        observations = listOf(
            LevelingObservationData("x", "R1", 2.722, 1.0),
            LevelingObservationData("y", "R1", 3.274, 1.0),
            LevelingObservationData("y", "x", 0.558, 1.0),
            LevelingObservationData("x", "R3", 2.277, 0.5),
            LevelingObservationData("y", "R2", 1.226, 0.5),
        ),
    )

    /** Gargula s. 87: transformacja z 3 punktów dostosowania. */
    val helmert = HelmertInput(
        control = listOf(
            ControlPair("10", 400.0, 600.0, 1800.000, 2700.000),
            ControlPair("20", 1500.0, 600.0, 1993.444, 1609.818),
            ControlPair("30", 400.0, 2000.0, 3185.625, 2945.539),
        ),
        points = listOf(PointSnapshot("1", 400.0, 200.0), PointSnapshot("5", 100.0, 400.0)),
        suffix = "_T",
    )

    val circular = CircularCurveInput(
        PointSnapshot("A", 0.0, 0.0), PointSnapshot("W", 200.0, 0.0), PointSnapshot("B", 200.0, 200.0),
        radius = 100.0, step = 20.0, prefix = "L",
    )

    val transition = TransitionCurveInput(
        PointSnapshot("1", 467.940, 248.200), PointSnapshot("W", 514.000, 593.340), PointSnapshot("2", 158.540, 588.680),
        radius = 235.400, clothoidLength = 101.050, step = 17.0,
    )

    @Test
    fun `ciąg z Gargula s_73 jako zapis obliczenia`() {
        val o = out(traverse)
        assertEquals(listOf("1", "2"), o.points.map { it.name })
        assertEquals(1181.526, o.points[0].x, 0.001)
        assertEquals(1335.632, o.points[0].y, 0.001)
        assertEquals(1335.512, o.points[1].x, 0.001)
        assertEquals(3.088, o.values.getValue(CalculationValue.UNIT_ERROR), 0.01)
        assertEquals(3.0, o.values.getValue(CalculationValue.DEGREES_OF_FREEDOM), 0.0)
        assertEquals(0.029, o.accuracies.first { it.name == "1" }.mp, 0.001)
        assertEquals(7, o.residuals.size)
        assertEquals(ResidualKind.LENGTH, o.residuals[4].kind)
        assertEquals(0.019, o.residuals[4].value, 0.001)
    }

    @Test
    fun `sieć niwelacyjna z Gargula s_24 - wysokości do zapisania jako H`() {
        val o = out(leveling)
        assertEquals(setOf("x", "y"), o.heights.keys)
        assertEquals(104.555, o.heights.getValue("x"), 0.0005)
        assertEquals(103.998, o.heights.getValue("y"), 0.0005)
        assertEquals(0.0026, o.values.getValue(CalculationValue.UNIT_ERROR_LEVELING), 0.00005)
        assertEquals(0.0014, o.heightErrors.getValue("x"), 0.00005)
        assertTrue(o.points.isEmpty())
    }

    @Test
    fun `transformacja z Gargula s_87 - nowe punkty z przyrostkiem`() {
        val o = out(helmert)
        assertEquals(listOf("1_T", "5_T"), o.points.map { it.name })
        assertEquals(1403.750, o.points[0].x, 0.0015)
        assertEquals(2629.060, o.points[0].y, 0.0015)
        assertEquals(1.005631, o.values.getValue(CalculationValue.SCALE), 1e-6)
        assertEquals(88.80752, Angle(o.values.getValue(CalculationValue.ROTATION)).grads, 1e-5)
        assertEquals(0.503, o.values.getValue(CalculationValue.MEAN_ERROR), 0.0005)
        assertEquals(-0.198, o.residuals.first().value, 0.0015)
        assertEquals(-0.583, o.residuals.first().value2!!, 0.0015)
    }

    @Test
    fun `łuk kołowy - punkty główne, pośrednie co 20 m i miary tyczenia`() {
        val o = out(circular)
        // Łuk 157,08 m → pośrednie na 20, 40, …, 140 m = 7 punktów.
        assertEquals(listOf("LPŁ", "LSŁ", "LKŁ") + (1..7).map { "L$it" }, o.points.map { it.name })
        assertEquals(100.0, o.values.getValue(CalculationValue.TANGENT_LENGTH), 1e-9)
        // Tyczenie z PŁ na W: kąt między styczną a cięciwą = φ/2, cięciwa 2R·sin(φ/2).
        val first = o.stakeout.first { it.name == "L1" }
        assertEquals("LPŁ", first.station)
        assertEquals("W", first.reference)
        assertEquals(0.1, first.angleRadians, 1e-12) // φ = 20/100 rad → φ/2 = 0,1 rad
        assertEquals(2 * 100 * kotlin.math.sin(0.1), first.distance, 1e-9)
        assertEquals("LKŁ", o.stakeout.first { it.name == "L7" }.station)
    }

    @Test
    fun `trasa z klotoidami - pięć punktów głównych i pośrednie`() {
        val o = out(transition)
        assertEquals(listOf("O1", "P1", "SŁ", "P2", "O2"), o.points.take(5).map { it.name })
        val total = o.values.getValue(CalculationValue.TOTAL_LENGTH)
        assertEquals((total / 17.0).toInt(), o.points.size - 5)
        assertEquals(kotlin.math.sqrt(235.4 * 101.05), o.values.getValue(CalculationValue.CLOTHOID_PARAMETER), 1e-9)
    }

    @Test
    fun `nowe typy przechodzą przez JSON i mają stałe nazwy`() {
        val samples = listOf(traverse, leveling, helmert, circular, transition)
        samples.forEach { input ->
            val decoded = CalculationJson.decodeInput(CalculationJson.encodeInput(input))
            assertEquals(input, decoded)
            val o = out(input)
            assertEquals(o, CalculationJson.decodeOutput(CalculationJson.encodeOutput(o)))
        }
        assertEquals(
            listOf("network", "leveling", "helmert", "circularCurve", "transitionCurve"),
            samples.map(CalculationJson::typeOf),
        )
    }

    @Test
    fun `stary zapis wyniku bez nowych pól nadal się odczytuje`() {
        val old = """{"points":[{"name":"P","x":1.0,"y":2.0}],"values":{"distance":5.0}}"""
        val o = CalculationJson.decodeOutput(old)
        assertEquals(1, o.points.size)
        assertTrue(o.heights.isEmpty() && o.accuracies.isEmpty() && o.stakeout.isEmpty())
    }

    @Test
    fun `błędy - za mało punktów dostosowania, krzywa się nie mieści`() {
        assertEquals(
            GeodesyResult.Failure(GeodesyError.NOT_ENOUGH_POINTS),
            helmert.copy(control = helmert.control.take(1)).compute(),
        )
        assertEquals(
            GeodesyResult.Failure(GeodesyError.CURVE_DOES_NOT_FIT),
            TransitionCurveInput(
                PointSnapshot("A", 0.0, 0.0), PointSnapshot("W", 100.0, 0.0), PointSnapshot("B", 200.0, 10.0), 100.0, 80.0,
            ).compute(),
        )
    }
}
