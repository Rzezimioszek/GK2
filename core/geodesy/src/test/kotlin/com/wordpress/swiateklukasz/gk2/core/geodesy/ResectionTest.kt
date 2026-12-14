package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ResectionTest {

    private val left = Coordinates(100.0, 0.0)
    private val middle = Coordinates(100.0, 100.0)
    private val right = Coordinates(0.0, 100.0)

    /** Kąty, jakie zmierzyłby instrument ustawiony w [station]. */
    private fun measured(l: Coordinates, m: Coordinates, r: Coordinates, station: Coordinates) =
        horizontalAngle(l, station, m).assertSuccess() to horizontalAngle(m, station, r).assertSuccess()

    @Test
    fun `wcięcie wstecz - przykład z poprzedniej wersji aplikacji`() {
        // P(50, 0): α = 70,483276g, β = 59,033448g
        val result = resection(left, middle, right, Angle.grad(70.483276), Angle.grad(59.033448)).assertSuccess()
        assertCoordinates(Coordinates(50.0, 0.0), result.point)
    }

    @Test
    fun `wcięcie wstecz - stanowisko wewnątrz trójkąta`() {
        val station = Coordinates(60.0, 60.0)
        val (alpha, beta) = measured(left, middle, right, station)
        assertCoordinates(station, resection(left, middle, right, alpha, beta).assertSuccess().point)
    }

    @Test
    fun `wcięcie wstecz - stanowisko daleko poza trójkątem`() {
        val station = Coordinates(-2_000.0, -1_500.0)
        val (alpha, beta) = measured(left, middle, right, station)
        assertCoordinates(station, resection(left, middle, right, alpha, beta).assertSuccess().point)
    }

    @Test
    fun `wcięcie wstecz - koło niebezpieczne`() {
        // P(0,0) leży na okręgu przez L, M, R (środek (50,50), promień 70,71).
        resection(left, middle, right, Angle.grad(50.0), Angle.grad(50.0))
            .assertFailure(GeodesyError.DANGER_CIRCLE)
    }

    @Test
    fun `wcięcie wstecz - blisko koła niebezpiecznego margines jest mały`() {
        val nearCircle = Coordinates(0.0, -0.5)
        val (alpha, beta) = measured(left, middle, right, nearCircle)
        val result = resection(left, middle, right, alpha, beta).assertSuccess()
        assertTrue("margines ${result.dangerCircleMargin}", result.dangerCircleMargin.grads < 1.0)

        val farFromCircle = Coordinates(-500.0, -500.0)
        val (a2, b2) = measured(left, middle, right, farFromCircle)
        assertTrue(resection(left, middle, right, a2, b2).assertSuccess().dangerCircleMargin.grads > 10.0)
    }

    @Test
    fun `wcięcie wstecz - punkty dostosowania współliniowe`() {
        resection(Coordinates(0.0, 0.0), Coordinates(0.0, 50.0), Coordinates(0.0, 100.0), Angle.grad(30.0), Angle.grad(30.0))
            .assertFailure(GeodesyError.COLLINEAR_POINTS)
    }

    @Test
    fun `wcięcie wstecz odtwarza stanowisko (PL-2000, 1000 losowych układów)`() {
        val random = Random(1803)
        var checked = 0
        repeat(1000) {
            val l = random.pointNear(PL2000)
            val m = random.pointNear(PL2000)
            val r = random.pointNear(PL2000)
            val station = random.pointNear(PL2000)
            val (alpha, beta) = measured(l, m, r, station)
            val result = resection(l, m, r, alpha, beta)
            val solved = result.getOrNull() ?: return@repeat // współliniowe lub na kole — sprawdzone wyżej
            if (solved.dangerCircleMargin.grads < 2.0) return@repeat // źle uwarunkowane, poza zakresem testu
            assertCoordinates(station, solved.point, tolerance = 1e-4)
            checked++
        }
        assertTrue("sprawdzono tylko $checked przypadków", checked > 800)
    }
}
