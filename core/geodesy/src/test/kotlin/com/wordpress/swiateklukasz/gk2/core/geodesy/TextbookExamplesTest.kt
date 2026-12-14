package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Przykłady liczbowe z podręcznika: A. Jagielski, „Geodezja I”, wyd. II, Kraków 2005, rozdz. 8.
 *
 * Podręcznik podaje wyniki zaokrąglone do 0,01 m, a poprawki rozrzuca ręcznie
 * (pełne cc i pełne centymetry), dlatego współrzędne porównujemy z tolerancją 1 cm.
 */
class TextbookExamplesTest {

    private val cm = 0.01

    // Punkty nawiązania z tabeli 8.2.
    private val a = Coordinates(2000.00, 3000.00)
    private val b = Coordinates(2010.00, 3300.00)
    private val c = Coordinates(1719.50, 3932.75)
    private val d = Coordinates(1421.10, 4199.10)

    @Test
    fun `azymuty boków nawiązania z tabeli 8_2`() {
        assertAngle(Angle.grad(97.8787), azimuthAndDistance(a, b).assertSuccess().azimuth, 1e-4)
        assertAngle(Angle.grad(153.6090), azimuthAndDistance(c, d).assertSuccess().azimuth, 1e-4)
    }

    @Test
    fun `azymuty boków i przekątnych kwadratu (rys_ 8_9)`() {
        val p1 = Coordinates(100.0, 0.0)
        val p2 = Coordinates(100.0, 100.0)
        val p3 = Coordinates(0.0, 100.0)
        val p4 = Coordinates(0.0, 0.0)
        assertAngle(Angle.deg(90.0), azimuthAndDistance(p1, p2).assertSuccess().azimuth)
        assertAngle(Angle.deg(270.0), azimuthAndDistance(p3, p4).assertSuccess().azimuth)
        assertAngle(Angle.deg(0.0), azimuthAndDistance(p4, p1).assertSuccess().azimuth)
        assertAngle(Angle.deg(180.0), azimuthAndDistance(p2, p3).assertSuccess().azimuth)
        assertAngle(Angle.deg(135.0), azimuthAndDistance(p1, p3).assertSuccess().azimuth)
        assertAngle(Angle.deg(225.0), azimuthAndDistance(p2, p4).assertSuccess().azimuth)
    }

    @Test
    fun `ciąg sytuacyjny otwarty, nawiązany obustronnie (tabela 8_2)`() {
        val result = openTraverse(
            startReference = a, start = b, end = c, endReference = d,
            angles = listOf(245.5720, 154.3320, 254.8050, 170.2000, 230.8090).map(Angle::grad),
            distances = listOf(150.00, 200.00, 175.50, 210.80),
        ).assertSuccess()

        // Kąty lewe: [α]p = 1055,7180g, [α]t = 1055,7303g → f_α = −1c23cc.
        assertEquals(-0.0123, result.angularMisclosure.grads, 1e-4)

        val expectedAzimuths = listOf(143.4532, 97.7876, 152.5951, 122.7975)
        expectedAzimuths.zip(result.azimuths).forEach { (expected, actual) ->
            assertAngle(Angle.grad(expected), actual, 1e-4)
        }

        assertEquals(736.30, result.length, 1e-9)
        assertEquals(-0.10, result.misclosureX, 0.005)
        assertEquals(-0.11, result.misclosureY, 0.005)
        assertEquals(0.15, result.linearMisclosure, 0.005)

        val expectedPoints = listOf(
            Coordinates(1915.40, 3416.41), // 1
            Coordinates(1922.38, 3616.32), // 2
            Coordinates(1793.35, 3735.29), // 3
        )
        assertEquals(expectedPoints.size, result.points.size)
        expectedPoints.zip(result.points).forEach { (expected, actual) -> assertCoordinates(expected, actual, cm) }
    }

    @Test
    fun `domiary prostokątne grupy punktów posiłkowych (rys_ 8_15)`() {
        val start = Coordinates(4950.12, 7251.84) // 541
        val end = Coordinates(4964.44, 7064.95) // 542
        // Rzędna w prawo (patrząc od 541 do 542) ze znakiem plus — jak w podręczniku.
        val measured = listOf(
            LineOffsets(34.75, 0.00),
            LineOffsets(47.93, -15.68),
            LineOffsets(47.93, -22.47),
            LineOffsets(78.12, 23.94),
            LineOffsets(124.56, 12.40),
        )

        val result = orthogonalSurvey(start, end, measuredLength = 187.50, offsets = measured).assertSuccess()

        assertEquals(187.438, result.computedLength, 0.0005)
        assertEquals(0.062, result.misclosure, 0.0005)
        val expected = listOf(
            Coordinates(4952.77, 7217.20),
            Coordinates(4938.15, 7202.87),
            Coordinates(4931.38, 7202.35),
            Coordinates(4979.95, 7175.80),
            Coordinates(4971.99, 7128.63),
        )
        expected.zip(result.points).forEach { (e, actual) -> assertCoordinates(e, actual, cm) }
    }
}
