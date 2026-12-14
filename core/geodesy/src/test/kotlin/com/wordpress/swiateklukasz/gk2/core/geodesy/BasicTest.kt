package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class BasicTest {

    // Przykład 3-4-5: ΔX = 300, ΔY = 400 ⇒ d = 500, Az = arctg(4/3) = 59,033447g
    private val a = Coordinates(1000.0, 1000.0)
    private val b = Coordinates(1300.0, 1400.0)

    @Test
    fun `zadanie odwrotne - przykład 3-4-5`() {
        val result = azimuthAndDistance(a, b).assertSuccess()
        assertEquals(500.0, result.distance, MM)
        assertEquals(59.033447, result.azimuth.grads, 1e-6)
    }

    @Test
    fun `azymut we wszystkich ćwiartkach`() {
        val o = Coordinates(0.0, 0.0)
        fun az(dx: Double, dy: Double) = azimuthAndDistance(o, Coordinates(dx, dy)).assertSuccess().azimuth.grads
        assertEquals(0.0, az(100.0, 0.0), 1e-9)          // Północ
        assertEquals(100.0, az(0.0, 100.0), 1e-9)        // Wschód
        assertEquals(200.0, az(-100.0, 0.0), 1e-9)       // Południe
        assertEquals(300.0, az(0.0, -100.0), 1e-9)       // Zachód
        assertEquals(140.966553, az(-300.0, 400.0), 1e-6) // II ćwiartka: 200g − 59,033447g
        assertEquals(259.033447, az(-300.0, -400.0), 1e-6) // III ćwiartka
        assertEquals(340.966553, az(300.0, -400.0), 1e-6)  // IV ćwiartka
    }

    @Test
    fun `zadanie odwrotne na współrzędnych PL-2000`() {
        val from = PL2000
        val to = Coordinates(PL2000.x + 300.0, PL2000.y + 400.0)
        val result = azimuthAndDistance(from, to).assertSuccess()
        assertEquals(500.0, result.distance, MM)
        assertEquals(59.033447, result.azimuth.grads, 1e-6)
    }

    @Test
    fun `zadanie odwrotne - punkty pokrywające się`() {
        azimuthAndDistance(a, a).assertFailure(GeodesyError.COINCIDENT_POINTS)
    }

    @Test
    fun `metoda biegunowa - przykład 3-4-5`() {
        val result = polarPoint(a, Angle.grad(59.03344706), 500.0).assertSuccess()
        assertCoordinates(b, result)
    }

    @Test
    fun `metoda biegunowa - kierunki główne`() {
        val o = Coordinates(0.0, 0.0)
        assertCoordinates(Coordinates(100.0, 0.0), polarPoint(o, Angle.grad(0.0), 100.0).assertSuccess())
        assertCoordinates(Coordinates(0.0, 100.0), polarPoint(o, Angle.grad(100.0), 100.0).assertSuccess())
        assertCoordinates(Coordinates(-100.0, 0.0), polarPoint(o, Angle.grad(200.0), 100.0).assertSuccess())
        assertCoordinates(Coordinates(0.0, -100.0), polarPoint(o, Angle.grad(300.0), 100.0).assertSuccess())
    }

    @Test
    fun `metoda biegunowa - odrzuca ujemną odległość i NaN`() {
        polarPoint(a, Angle.ZERO, -1.0).assertFailure(GeodesyError.INVALID_DISTANCE)
        polarPoint(a, Angle.ZERO, Double.NaN).assertFailure(GeodesyError.INVALID_DISTANCE)
    }

    @Test
    fun `metoda biegunowa z nawiązaniem`() {
        // Nawiązanie na Północ (Az = 0), kąt 100g w prawo ⇒ kierunek na Wschód.
        val station = Coordinates(0.0, 0.0)
        val reference = Coordinates(100.0, 0.0)
        val result = polarPointFromReference(station, reference, Angle.grad(100.0), 50.0).assertSuccess()
        assertCoordinates(Coordinates(0.0, 50.0), result)
    }

    @Test
    fun `metoda biegunowa z nawiązaniem - kąt przekraczający 400g po dodaniu`() {
        // Nawiązanie na Zachód (300g) + 150g = 450g ≡ 50g (NE)
        val station = Coordinates(0.0, 0.0)
        val reference = Coordinates(0.0, -10.0)
        val result = polarPointFromReference(station, reference, Angle.grad(150.0), 100.0).assertSuccess()
        assertCoordinates(Coordinates(70.710678, 70.710678), result)
    }

    @Test
    fun `kąt poziomy mierzony w prawo`() {
        val s = Coordinates(0.0, 0.0)
        val west = Coordinates(0.0, -100.0)
        val north = Coordinates(100.0, 0.0)
        assertEquals(100.0, horizontalAngle(west, s, north).assertSuccess().grads, 1e-9)
        assertEquals(300.0, horizontalAngle(north, s, west).assertSuccess().grads, 1e-9)
    }

    @Test
    fun `zadanie wprost i odwrotne są wzajemnie odwrotne (PL-2000, 1000 losowych par)`() {
        val random = Random(2000)
        repeat(1000) {
            val p = random.pointNear(PL2000)
            val q = random.pointNear(PL2000)
            val inverse = azimuthAndDistance(p, q).assertSuccess()
            val back = polarPoint(p, inverse.azimuth, inverse.distance).assertSuccess()
            assertCoordinates(q, back, tolerance = 1e-6) // 1 µm
        }
    }
}
