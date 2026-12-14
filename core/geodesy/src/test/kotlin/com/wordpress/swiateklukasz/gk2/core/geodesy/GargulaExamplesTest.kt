package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Przykłady ze skryptu: T. Gargula, „Rachunek wyrównawczy. Przykłady opracowania ćwiczeń”,
 * Kraków 2005 (numery stron w nazwach testów).
 *
 * Skrypt podaje wyniki zaokrąglone (współrzędne do mm, kąty do 0,1″) i wykonuje jedną iterację
 * od współrzędnych przybliżonych; my iterujemy do zbieżności — stąd tolerancje rzędu 1–3 mm.
 */
class GargulaExamplesTest {

    private fun dms(d: Int, m: Int, s: Double) = Angle.deg(d + m / 60.0 + s / 3600.0)
    private val second = Angle.deg(1.0 / 3600.0).radians

    // --- s. 6: prawo przenoszenia błędów (wcięcie w przód, ocena a priori) ---

    @Test
    fun `s_6 - błędy średnie punktu wcięcia w przód z prawa przenoszenia błędów`() {
        val a = Coordinates(1357.20, 1448.22)
        val b = Coordinates(1393.22, 2896.53)
        val alpha = dms(54, 26, 55.0)
        val beta = dms(63, 21, 8.0)
        // A_AP = A_AB − α — punkt P po lewej stronie A → B.
        val p = angularIntersection(a, b, alpha, beta, Side.LEFT).assertSuccess()
        assertCoordinates(Coordinates(2568.962, 2269.469), p, 0.001)

        val result = adjustNetwork(
            points = listOf(NetworkPoint.fixed("A", a), NetworkPoint.fixed("B", b), NetworkPoint.unknown("P", p)),
            observations = listOf(
                NetworkObservation.HorizontalAngle("A", left = "P", right = "B", value = alpha, sigma = 10 * second),
                NetworkObservation.HorizontalAngle("B", left = "A", right = "P", value = beta, sigma = 10 * second),
            ),
        ).assertSuccess()
        assertNull(result.unitError) // brak obserwacji nadliczbowych — ocena a priori
        val accuracy = result.accuracy("P")!!
        // Erratum skryptu: pochodne ∂x/∂α = 1460,16 m i ∂x/∂β = 1246,98 m (s. 7) dają
        // m_x = √(1460,16² + 1246,98²)·10″/ρ″ = 0,093 m, a nie wydrukowane 0,089 m
        // (we wzorze wstawiono 1638,34). m_y = 0,055 m zgadza się; m_P = 0,108 m (wydruk: 0,105).
        assertEquals(0.093, accuracy.mx, 0.0005)
        assertEquals(0.055, accuracy.my, 0.001)
        assertEquals(0.108, accuracy.mp, 0.0005)
    }

    // --- s. 8: punkt węzłowy w niwelacji (spostrzeżenia bezpośrednie) ---

    @Test
    fun `s_8 - punkt węzłowy, średnia ważona`() {
        val mean = weightedMean(listOf(314.496, 314.482, 314.490), listOf(1 / 1.5, 1 / 2.0, 1 / 2.0)).assertSuccess()
        assertEquals(314.490, mean.value, 0.0005)
        assertEquals(0.0053, mean.unitError!!, 0.00005)
        assertEquals(0.0041, mean.meanError!!, 0.00005)

        val network = adjustLevelingNetwork(
            benchmarks = mapOf("R1" to 318.097, "R2" to 333.078, "R3" to 303.900),
            observations = listOf(
                LevelingObservation("R1", "W", -3.601, 1.5),
                LevelingObservation("R2", "W", -18.596, 2.0),
                LevelingObservation("W", "R3", -10.590, 2.0),
            ),
        ).assertSuccess()
        assertEquals(mean.value, network.heights.getValue("W"), 1e-9)
        assertEquals(mean.unitError!!, network.unitError!!, 1e-9)
    }

    // --- s. 17: wyrównanie stacyjne ---

    @Test
    fun `s_17 - wyrównanie stacyjne metodą pośredniczącą`() {
        val result = linearLeastSquares(
            design = listOf(
                listOf(1.0, 0.0, 0.0, 0.0),
                listOf(0.0, 1.0, 0.0, 0.0),
                listOf(0.0, 0.0, 1.0, 0.0),
                listOf(0.0, 0.0, 0.0, 1.0),
                listOf(1.0, 1.0, 1.0, 1.0),
                listOf(0.0, 0.0, 1.0, 1.0),
            ),
            observations = listOf(0.0, 0.0, 0.0, 0.0, -8.0, -7.0), // [cc]
            weights = listOf(2.0, 2.0, 2.0, 2.0, 5.0, 7.0),
        ).assertSuccess()
        listOf(-0.71, -0.71, -3.15, -3.15).zip(result.unknowns).forEach { (e, a) -> assertEquals(e, a, 0.005) }
        // Skrypt liczy V z X zaokrąglonego do 0,1cc (−0,7; −3,1) — stąd wydruk 0,4 i 0,8 zamiast 0,28 i 0,70.
        listOf(-0.71, -0.71, -3.15, -3.15, 0.28, 0.70).zip(result.residuals).forEach { (e, a) -> assertEquals(e, a, 0.01) }
        assertEquals(45.5, result.weightedSquareSum, 0.05)
        assertEquals(4.8, result.unitError!!, 0.05)
        listOf(2.7, 2.7, 2.5, 2.5).forEachIndexed { i, e -> assertEquals(e, result.unknownError(i)!!, 0.05) }
    }

    // --- s. 24: sieć niwelacyjna ---

    @Test
    fun `s_24 - wyrównanie sieci niwelacyjnej`() {
        val result = adjustLevelingNetwork(
            benchmarks = mapOf("R1" to 107.276, "R2" to 105.223, "R3" to 106.831),
            observations = listOf(
                LevelingObservation("x", "R1", 2.722, 1.0),
                LevelingObservation("y", "R1", 3.274, 1.0),
                LevelingObservation("y", "x", 0.558, 1.0),
                LevelingObservation("x", "R3", 2.277, 0.5),
                LevelingObservation("y", "R2", 1.226, 0.5),
            ),
        ).assertSuccess()
        assertEquals(104.555, result.heights.getValue("x"), 0.0005)
        assertEquals(103.998, result.heights.getValue("y"), 0.0005)
        listOf(-0.001, 0.004, -0.002, -0.001, -0.001).zip(result.residuals).forEach { (e, a) -> assertEquals(e, a, 0.0005) }
        assertEquals(0.0026, result.unitError!!, 0.00005) // 2,6 mm/km
        assertEquals(0.0014, result.heightErrors.getValue("x"), 0.00005)
        assertEquals(0.0014, result.heightErrors.getValue("y"), 0.00005)
    }

    // --- s. 32: wcięcie wstecz kątowe ---

    @Test
    fun `s_32 - wcięcie wstecz kątowe`() {
        val result = adjustNetwork(
            points = listOf(
                NetworkPoint.fixed("1", Coordinates(7108.75, -3034.50)),
                NetworkPoint.fixed("2", Coordinates(5953.34, -2142.62)),
                NetworkPoint.fixed("3", Coordinates(5282.99, -3148.85)),
                NetworkPoint.fixed("4", Coordinates(5453.62, -4528.10)),
                NetworkPoint.unknown("P", Coordinates(6307.48, -3708.87)),
            ),
            observations = listOf(
                NetworkObservation.HorizontalAngle("P", "1", "2", dms(62, 39, 13.7), second),
                NetworkObservation.HorizontalAngle("P", "2", "3", dms(48, 35, 43.0), second),
                NetworkObservation.HorizontalAngle("P", "3", "4", dms(72, 28, 28.9), second),
            ),
        ).assertSuccess()
        assertCoordinates(Coordinates(6307.520, -3708.907), result.coordinates.getValue("P"), 0.001)
        listOf(0.6, -0.9, 0.2).zip(result.residuals).forEach { (e, v) -> assertEquals(e, v / second, 0.1) }
        // Skrypt: [vv] = 1,15 z wyrazów wolnych zaokrąglonych do 0,1″; ściśle [vv] = 1,37 → m = 1,17″.
        assertEquals(1.1, result.unitError!!, 0.1)
        val accuracy = result.accuracy("P")!!
        // Macierz Q jak w skrypcie: Q_xx = 2,281·10⁻⁵, Q_yy = 2,043·10⁻⁵ (m_x = m·√Q_xx ≈ 0,005 m).
        assertEquals(kotlin.math.sqrt(2.281e-5), accuracy.mx / result.unitError!!, 2e-5)
        assertEquals(kotlin.math.sqrt(2.043e-5), accuracy.my / result.unitError!!, 2e-5)
        assertEquals(0.005, accuracy.mx, 0.001)
        assertEquals(0.005, accuracy.my, 0.001)
    }

    // --- s. 37 i 47: wcięcie wstecz kierunkowe, elipsa błędów ---

    private val directionResection by lazy {
        adjustNetwork(
            points = listOf(
                NetworkPoint.fixed("1", Coordinates(3301.17, -4408.82)),
                NetworkPoint.fixed("2", Coordinates(397.93, -3582.04)),
                NetworkPoint.fixed("3", Coordinates(858.74, -4936.63)),
                NetworkPoint.fixed("4", Coordinates(2051.78, -5347.76)),
                NetworkPoint.unknown("P", Coordinates(1803.30, -4126.20)),
            ),
            observations = listOf(
                NetworkObservation.Direction("P", "1", dms(94, 0, 13.2), second),
                NetworkObservation.Direction("P", "2", dms(263, 31, 8.2), second),
                NetworkObservation.Direction("P", "3", dms(325, 18, 49.2), second),
                NetworkObservation.Direction("P", "4", dms(26, 11, 11.7), second),
            ),
        ).assertSuccess()
    }

    @Test
    fun `s_37 - wcięcie wstecz kierunkowe`() {
        val result = directionResection
        assertCoordinates(Coordinates(1803.292, -4126.260), result.coordinates.getValue("P"), 0.001)
        assertAngle(dms(255, 18, 46.9), result.orientations.getValue("P"), Angle.deg(0.15 / 3600).grads)
        listOf(2.0, -2.2, 3.5, -3.3).zip(result.residuals).forEach { (e, v) -> assertEquals(e, v / second, 0.1) }
        assertEquals(5.6, result.unitError!!, 0.06) // √(31,71) = 5,63; u nas 5,65 (pełna iteracja)
        assertEquals(0.036, result.accuracy("P")!!.mx, 0.0005)
        assertEquals(0.026, result.accuracy("P")!!.my, 0.0005)
    }

    @Test
    fun `s_47 - błąd położenia punktu i elipsa błędu średniego`() {
        // Dane wprost ze skryptu (Q z wcięcia kierunkowego, m = 5,6″).
        val ellipse = errorEllipse(qxx = 4.005e-5, qyy = 2.119e-5, qxy = -5.554e-6, m0 = 5.6)
        assertEquals(0.036, ellipse.semiMajor, 0.0005)
        assertEquals(0.025, ellipse.semiMinor, 0.0005)
        assertAngle(dms(164, 45, 6.0), ellipse.azimuth, Angle.deg(5.0 / 3600).grads)

        // To samo z pełnego wyrównania.
        val accuracy = directionResection.accuracy("P")!!
        assertEquals(0.044, accuracy.mp, 0.0005)
        assertEquals(0.036, accuracy.ellipse.semiMajor, 0.0005)
        assertEquals(0.025, accuracy.ellipse.semiMinor, 0.0005)
        assertAngle(dms(164, 45, 6.0), accuracy.ellipse.azimuth, 0.05)
    }

    // --- s. 49: wcięcie w przód kierunkowe (stałe orientacji wyznaczone wcześniej) ---

    @Test
    fun `s_49 - wcięcie w przód kierunkowe`() {
        val z1 = dms(223, 47, 48.5)
        val z2 = dms(249, 35, 28.7)
        val z3 = dms(288, 47, 15.0)
        val result = adjustNetwork(
            points = listOf(
                NetworkPoint.fixed("1", Coordinates(2051.78, -5347.76)),
                NetworkPoint.fixed("2", Coordinates(858.74, -4936.63)),
                NetworkPoint.fixed("3", Coordinates(397.93, -3582.04)),
                NetworkPoint.unknown("P", Coordinates(1803.30, -4126.20)),
            ),
            // Azymut = kierunek + stała orientacji; wagi ze skryptu: 0,5; 0,67; 0,5.
            observations = listOf(
                NetworkObservation.Azimuth("1", "P", dms(237, 42, 6.8) + z1, second / kotlin.math.sqrt(0.5)),
                NetworkObservation.Azimuth("2", "P", dms(151, 2, 10.0) + z2, second / kotlin.math.sqrt(0.67)),
                NetworkObservation.Azimuth("3", "P", dms(50, 2, 37.0) + z3, second / kotlin.math.sqrt(0.5)),
            ),
        ).assertSuccess()
        assertCoordinates(Coordinates(1803.293, -4126.267), result.coordinates.getValue("P"), 0.001)
        assertEquals(0.1, result.unitError!!, 0.05)
        assertEquals(0.001, result.accuracy("P")!!.mp, 0.0005)
    }

    // --- s. 54 i 64: czworobok geodezyjny ---

    private val quadrilateralPoints = listOf(
        NetworkPoint.fixed("A", Coordinates(1000.00, 0.00)),
        NetworkPoint.fixed("C", Coordinates(1000.00, 1000.00)),
        NetworkPoint.unknown("B", Coordinates(421.65, 552.58)),
        NetworkPoint.unknown("D", Coordinates(1852.23, 133.38)),
    )

    @Test
    fun `s_54 - czworobok kątowy`() {
        fun angle(st: String, l: String, r: String, d: Int, m: Int, s: Double) =
            NetworkObservation.HorizontalAngle(st, l, r, dms(d, m, s), second)
        val result = adjustNetwork(
            quadrilateralPoints,
            listOf(
                angle("A", "D", "C", 81, 6, 13.0),
                angle("A", "C", "B", 46, 18, 12.0),
                angle("B", "A", "D", 27, 21, 45.0),
                angle("B", "D", "C", 54, 3, 30.0),
                angle("C", "B", "A", 52, 16, 27.0),
                angle("C", "A", "D", 44, 31, 21.0),
                angle("D", "C", "B", 29, 8, 52.0),
                angle("D", "B", "A", 25, 13, 37.0),
            ),
        ).assertSuccess()
        // Skrypt: jedna iteracja i współczynniki zaokrąglone (sam zauważa VᵀV 78,41 ≠ 78,80).
        assertCoordinates(Coordinates(421.661, 552.586), result.coordinates.getValue("B"), 0.002)
        assertCoordinates(Coordinates(1852.249, 133.394), result.coordinates.getValue("D"), 0.002)
        assertEquals(4.4, result.unitError!!, 0.1)
        val b = result.accuracy("B")!!
        val d = result.accuracy("D")!!
        assertEquals(0.012, b.mx, 0.001)
        assertEquals(0.013, b.my, 0.001)
        assertEquals(0.025, d.mx, 0.001)
        assertEquals(0.013, d.my, 0.001)
        assertEquals(0.018, b.mp, 0.001)
        assertEquals(0.028, d.mp, 0.001)
    }

    @Test
    fun `s_64 - czworobok liniowy`() {
        fun dist(from: String, to: String, value: Double) = NetworkObservation.Distance(from, to, value, 1.0)
        val result = adjustNetwork(
            quadrilateralPoints,
            listOf(
                dist("A", "B", 799.82),
                dist("B", "D", 1490.64),
                dist("B", "C", 731.26),
                dist("C", "D", 1215.40),
                dist("D", "A", 862.64),
            ),
        ).assertSuccess()
        assertCoordinates(Coordinates(421.680, 552.480), result.coordinates.getValue("B"), 0.002)
        assertCoordinates(Coordinates(1852.240, 133.478), result.coordinates.getValue("D"), 0.002)
        listOf(-0.015, 0.019, -0.009, -0.010, -0.011).zip(result.residuals).forEach { (e, a) -> assertEquals(e, a, 0.001) }
        assertEquals(0.030, result.unitError!!, 0.001)
        val b = result.accuracy("B")!!
        val d = result.accuracy("D")!!
        assertEquals(0.023, b.mx, 0.001)
        assertEquals(0.032, b.my, 0.001)
        assertEquals(0.024, d.mx, 0.001)
        assertEquals(0.045, d.my, 0.001)
    }

    // --- s. 73: ciąg poligonowy metodą pośredniczącą ---

    @Test
    fun `s_73 - ścisłe wyrównanie ciągu poligonowego`() {
        val mb = 10 * second
        val md = 0.01
        val result = adjustNetwork(
            points = listOf(
                NetworkPoint.fixed("A", Coordinates(1027.932, 1027.521)),
                NetworkPoint.fixed("B", Coordinates(1130.285, 1181.507)),
                NetworkPoint.fixed("C", Coordinates(1490.281, 1541.544)),
                NetworkPoint.fixed("D", Coordinates(1541.380, 1696.033)),
                NetworkPoint.unknown("1", Coordinates(1181.519, 1335.614)),
                NetworkPoint.unknown("2", Coordinates(1335.492, 1438.643)),
            ),
            observations = listOf(
                NetworkObservation.HorizontalAngle("B", "A", "1", dms(195, 13, 18.8), mb),
                NetworkObservation.HorizontalAngle("1", "B", "2", dms(142, 10, 39.4), mb),
                NetworkObservation.HorizontalAngle("2", "1", "C", dms(179, 50, 10.0), mb),
                NetworkObservation.HorizontalAngle("C", "2", "D", dms(218, 5, 40.0), mb),
                NetworkObservation.Distance("B", "1", 162.400, md),
                NetworkObservation.Distance("1", "2", 185.264, md),
                NetworkObservation.Distance("2", "C", 185.836, md),
            ),
        ).assertSuccess()
        assertCoordinates(Coordinates(1181.526, 1335.632), result.coordinates.getValue("1"), 0.001)
        assertCoordinates(Coordinates(1335.512, 1438.659), result.coordinates.getValue("2"), 0.001)
        // Poprawki kątów: skrypt liczy jedną iterację na zaokrąglonych współczynnikach (sam podaje
        // w kontroli 28,61 ≠ 28,67), stąd różnice do 0,7″; ich suma (odchyłka kątowa) musi się zgadzać.
        listOf(-1.2, -8.7, -23.8, -40.7).forEachIndexed { i, e -> assertEquals(e, result.residuals[i] / second, 0.8) }
        assertEquals(-74.4, (0..3).sumOf { result.residuals[it] } / second, 0.1)
        listOf(0.019, 0.010, 0.010).forEachIndexed { i, e -> assertEquals(e, result.residuals[4 + i], 0.001) }
        assertEquals(3.088, result.unitError!!, 0.01)
        val p1 = result.accuracy("1")!!
        val p2 = result.accuracy("2")!!
        assertEquals(0.017, p1.mx, 0.001)
        assertEquals(0.024, p1.my, 0.001)
        assertEquals(0.022, p2.mx, 0.001)
        assertEquals(0.020, p2.my, 0.001)
        assertEquals(0.029, p1.mp, 0.001)
        assertEquals(0.029, p2.mp, 0.001)
    }

    // --- s. 87: transformacja Helmerta ---

    @Test
    fun `s_87 - transformacja współrzędnych dla trzech punktów dostosowania`() {
        val t = helmertTransformation(
            listOf(
                ControlPoint(Coordinates(400.0, 600.0), Coordinates(1800.000, 2700.000)),
                ControlPoint(Coordinates(1500.0, 600.0), Coordinates(1993.444, 1609.818)),
                ControlPoint(Coordinates(400.0, 2000.0), Coordinates(3185.625, 2945.539)),
            ),
        ).assertSuccess()
        assertCoordinates(Coordinates(766.667, 1066.667), t.sourceCentroid, 0.0005)
        assertCoordinates(Coordinates(2326.356, 2418.452), t.targetCentroid, 0.0005)
        assertEquals(0.175892, t.c, 1e-6)
        assertEquals(0.990129, t.s, 1e-6)
        assertEquals(1.005631, t.scale, 1e-6)
        assertEquals(88.80752, t.rotation.grads, 1e-5)
        listOf(
            Coordinates(-0.198, -0.583),
            Coordinates(-0.161, 0.457),
            Coordinates(0.359, 0.127),
        ).zip(t.residuals).forEach { (e, a) -> assertCoordinates(e, a, 0.0015) }
        assertEquals(0.254, t.meanErrorX, 0.0005)
        assertEquals(0.434, t.meanErrorY, 0.0005)
        assertEquals(0.503, t.meanError, 0.0005)

        listOf(
            Coordinates(400.0, 200.0) to Coordinates(1403.750, 2629.060),
            Coordinates(700.0, 500.0) to Coordinates(1753.556, 2384.789),
            Coordinates(600.0, 900.0) to Coordinates(2132.019, 2554.158),
            Coordinates(200.0, 1000.0) to Coordinates(2160.676, 2967.799),
            Coordinates(100.0, 400.0) to Coordinates(1549.008, 2961.277),
        ).forEach { (source, expected) -> assertCoordinates(expected, t.transform(source), 0.0015) }
    }
}
