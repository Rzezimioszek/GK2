package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.calc.AngularIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.DesignSurface
import com.wordpress.swiateklukasz.gk2.core.data.calc.EarthworksInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.Point3Snapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CircularCurveInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ControlPair
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.HelmertInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.InverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.IntermediateReading
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogStation
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingNetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.LinearIntersectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkObservationData
import com.wordpress.swiateklukasz.gk2.core.data.calc.ObservationType
import com.wordpress.swiateklukasz.gk2.core.data.calc.OpenTraverseInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.OrthogonalInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PolarInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ResectionInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.TransitionCurveInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.Side
import com.wordpress.swiateklukasz.gk2.core.geodesy.TraverseAngles
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.help.calculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.help.help
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchElement
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchLineStyle
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchPointKind
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.buildSketch
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.bounds
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.niceFactor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SketchAndHelpTest {
    private fun grad(g: Double) = Angle.grad(g).radians
    private val sec = Angle.deg(1.0 / 3600).radians
    private val a = PointSnapshot("A", 0.0, 0.0)
    private val b = PointSnapshot("B", 5.0, 0.0)
    private val c = PointSnapshot("C", 5.0, 5.0)

    /** Po jednym obliczeniu każdego rodzaju. */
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
        NetworkInput(
            fixed = listOf(PointSnapshot("A", 1027.932, 1027.521), PointSnapshot("B", 1130.285, 1181.507),
                PointSnapshot("C", 1490.281, 1541.544), PointSnapshot("D", 1541.380, 1696.033)),
            unknown = listOf(PointSnapshot("1", 1181.519, 1335.614), PointSnapshot("2", 1335.492, 1438.643)),
            observations = listOf(
                NetworkObservationData(ObservationType.ANGLE, "B", "A", "1", Angle.deg(195 + 13 / 60.0 + 18.8 / 3600).radians, 10 * sec),
                NetworkObservationData(ObservationType.ANGLE, "1", "B", "2", Angle.deg(142 + 10 / 60.0 + 39.4 / 3600).radians, 10 * sec),
                NetworkObservationData(ObservationType.ANGLE, "2", "1", "C", Angle.deg(179 + 50 / 60.0 + 10.0 / 3600).radians, 10 * sec),
                NetworkObservationData(ObservationType.ANGLE, "C", "2", "D", Angle.deg(218 + 5 / 60.0 + 40.0 / 3600).radians, 10 * sec),
                NetworkObservationData(ObservationType.DISTANCE, "B", "1", value = 162.400, sigma = 0.01),
                NetworkObservationData(ObservationType.DISTANCE, "1", "2", value = 185.264, sigma = 0.01),
                NetworkObservationData(ObservationType.DISTANCE, "2", "C", value = 236.040, sigma = 0.01),
            ),
        ),
        LevelingNetworkInput(
            benchmarks = listOf(HeightSnapshot("R1", 107.276), HeightSnapshot("R2", 105.223), HeightSnapshot("R3", 106.831)),
            observations = listOf(
                LevelingObservationData("x", "R1", 2.722, 1.0),
                LevelingObservationData("y", "R1", 3.274, 1.0),
                LevelingObservationData("y", "x", 0.558, 1.0),
                LevelingObservationData("x", "R3", 2.277, 0.5),
                LevelingObservationData("y", "R2", 1.226, 0.5),
            ),
        ),
        HelmertInput(
            control = listOf(
                ControlPair("10", 400.0, 600.0, 1800.000, 2700.000),
                ControlPair("20", 1500.0, 600.0, 1993.444, 1609.818),
                ControlPair("30", 400.0, 2000.0, 3185.625, 2945.539),
            ),
            points = listOf(PointSnapshot("1", 400.0, 200.0)),
            suffix = "_T",
        ),
        CircularCurveInput(
            PointSnapshot("A", 0.0, 0.0), PointSnapshot("W", 200.0, 0.0), PointSnapshot("B", 200.0, 200.0),
            radius = 100.0, step = 20.0, prefix = "L",
        ),
        TransitionCurveInput(
            PointSnapshot("1", 467.940, 248.200), PointSnapshot("W", 514.000, 593.340), PointSnapshot("2", 158.540, 588.680),
            radius = 235.400, clothoidLength = 101.050, step = 17.0,
        ),
        EarthworksInput(terrain, DesignSurface.BALANCED),
        ContoursInput(terrain, interval = 0.5),
        LevelingLogInput(
            HeightSnapshot("R1", 100.0),
            listOf(
                LevelingLogStation("PP1", 1.500, 1.200, intermediates = listOf(IntermediateReading("5", 1.0))),
                LevelingLogStation("R2", 0.800, 1.900),
            ),
            end = HeightSnapshot("R2", 99.196), lengthKm = 0.2, toleranceMmPerKm = 20.0,
        ),
    )

    /** Pagórek na siatce 5×5 co 10 m. */
    private val terrain: List<Point3Snapshot>
        get() = (0 until 5).flatMap { i ->
            (0 until 5).map { j -> Point3Snapshot("T${i * 5 + j + 1}", 5540000.0 + i * 10, 7395000.0 + j * 10, 230 + 2 * kotlin.math.exp(-((i - 2.0) * (i - 2.0) + (j - 2.0) * (j - 2.0)) / 3)) }
        }

    private fun sketch(input: CalculationInput) =
        buildSketch(input, (input.compute() as GeodesyResult.Success).value, AngleUnit.GRAD, 3)

    @Test
    fun `każdy rodzaj obliczenia ma szkic z wyznaczonymi punktami i kartę objaśnienia`() {
        assertEquals(CalculatorType.entries.toSet(), samples.map { it.calculatorType() }.toSet())
        samples.forEach { input ->
            val s = sketch(input)
            assertFalse("pusty szkic: ${input.title}", s.isEmpty)
            assertNotNull(s.bounds())
            val out = (input.compute() as GeodesyResult.Success).value
            val newNames = s.elements.filterIsInstance<SketchElement.Point>().filter { it.kind != SketchPointKind.KNOWN }.map { it.label }
            out.points.forEach { p -> assertTrue("brak ${p.name} na szkicu ${input.title}", newNames.any { it.startsWith(p.name) }) }
        }
        CalculatorType.entries.forEach { t ->
            val h = t.help()
            assertTrue(h.summary.isNotBlank())
            assertTrue("$t bez wzorów", h.sections.any { s -> s.lines.any { it.startsWith("=") } })
            assertTrue("$t bez źródeł", h.sections.any { it.title == "Źródła" })
        }
    }

    @Test
    fun `zadanie odwrotne - strzałka północy, łuk azymutu 50g i odcinek ze strzałką`() {
        val s = sketch(samples[0])
        assertEquals(1, s.elements.count { it is SketchElement.NorthArrow })
        val arc = s.elements.filterIsInstance<SketchElement.AngleArc>().single()
        assertEquals(0.0, arc.from, 0.0)
        assertEquals(grad(50.0), arc.sweep, 1e-12)
        assertEquals(SketchLineStyle.ARROW, s.elements.filterIsInstance<SketchElement.Line>().single().style)
    }

    @Test
    fun `domiary - spodek leży na linii pomiarowej, a rzędna jest do niej prostopadła`() {
        val s = sketch(samples[2])
        val foot = s.elements.filterIsInstance<SketchElement.Point>().single { it.kind == SketchPointKind.AUX }.at
        assertEquals(0.0, foot.y, 1e-9) // linia A–B leży na osi X
        val offset = s.elements.filterIsInstance<SketchElement.Line>().single { it.style == SketchLineStyle.DASHED }
        assertEquals(foot, offset.a)
        assertEquals(foot.x, offset.b.x, 1e-9)
    }

    @Test
    fun `wcięcie kątowe - łuki wewnątrz trójkąta mają miarę kątów`() {
        val arcs = sketch(samples[4]).elements.filterIsInstance<SketchElement.AngleArc>()
        assertEquals(2, arcs.size)
        arcs.forEach { assertEquals(grad(50.0), it.sweep, 1e-9) }
    }

    @Test
    fun `sieć - elipsy powiększone, niwelacja - repery jako punkty dane`() {
        val net = sketch(samples[8])
        assertEquals(2, net.elements.count { it is SketchElement.Ellipse })
        assertTrue(net.notes.any { it.startsWith("Elipsy błędów powiększone") })
        val lev = sketch(samples[9]).elements.filterIsInstance<SketchElement.Point>()
        assertEquals(3, lev.count { it.kind == SketchPointKind.KNOWN })
        assertEquals(2, lev.count { it.kind == SketchPointKind.NEW })
    }

    @Test
    fun `łuk - krzywa przechodzi kolejno od PŁ do KŁ`() {
        val s = sketch(samples[11])
        val curve = s.elements.filterIsInstance<SketchElement.Polyline>().single().points
        val names = (samples[11].compute() as GeodesyResult.Success).value.points.associateBy { it.name }
        assertEquals(names.getValue("LPŁ").coordinates, curve.first())
        assertEquals(names.getValue("LKŁ").coordinates, curve.last())
        // Kolejne odcinki krótkie (bez przeskoków przez łuk).
        curve.zipWithNext().forEach { (p, q) -> assertTrue(p.distanceTo(q) <= 20.0 + 1e-6) }
    }

    @Test
    fun `współczynnik powiększenia 1-2-5`() {
        assertEquals(1.0, niceFactor(0.3), 0.0)
        assertEquals(2000.0, niceFactor(3456.0), 0.0)
        assertEquals(500.0, niceFactor(999.0), 0.0)
        assertEquals(10.0, niceFactor(10.0), 0.0)
        assertTrue(abs(niceFactor(50.0) - 50.0) < 1e-9)
    }
}
