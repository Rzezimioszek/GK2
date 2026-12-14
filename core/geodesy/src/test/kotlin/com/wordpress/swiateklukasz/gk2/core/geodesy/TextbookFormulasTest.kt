package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * Niezależna kontrola: nasze funkcje kontra wzory w symbolice Hausbrandta z podręcznika
 * A. Jagielski, „Geodezja I”, rozdz. 8 — liczone wprost, na losowych danych.
 * Zgodność potwierdza też konwencję znaków (punkt wcinany po prawej stronie bazy A → B).
 */
class TextbookFormulasTest {

    private val random = Random(2005)

    private fun ctg(angle: Angle) = 1.0 / tan(angle.radians)

    @Test
    fun `wcięcie kątowe w przód - wzór (8_76)`() {
        repeat(500) {
            val a = random.pointNear(PL2000)
            val b = random.pointNear(PL2000)
            val alpha = Angle.grad(random.nextDouble(20.0, 150.0))
            val beta = Angle.grad(random.nextDouble(20.0, 180.0 - alpha.grads))
            val ca = ctg(alpha)
            val cb = ctg(beta)
            val expected = Coordinates(
                x = (a.x * cb + a.y + b.x * ca - b.y) / (ca + cb),
                y = (-a.x + a.y * cb + b.x + b.y * ca) / (ca + cb),
            )
            assertCoordinates(expected, angularIntersection(a, b, alpha, beta, Side.RIGHT).assertSuccess(), 1e-5)
        }
    }

    @Test
    fun `wcięcie liniowe - wzór (8_80) z karnotianami`() {
        repeat(500) {
            val a = random.pointNear(PL2000)
            val b = random.pointNear(PL2000)
            val p = random.pointNear(PL2000)
            val sa = b.distanceTo(p) // a = BP
            val sb = a.distanceTo(p) // b = AP
            val sc = a.distanceTo(b)
            val ka = -sa * sa + sb * sb + sc * sc
            val kb = sa * sa - sb * sb + sc * sc
            val kc = sa * sa + sb * sb - sc * sc
            val fourP = sqrt(ka * kb + ka * kc + kb * kc)
            val expected = Coordinates(
                x = (a.x * kb + a.y * fourP + b.x * ka - b.y * fourP) / (ka + kb),
                y = (-a.x * fourP + a.y * kb + b.x * fourP + b.y * ka) / (ka + kb),
            )
            assertCoordinates(expected, linearIntersection(a, b, sb, sa).assertSuccess().right, 1e-5)
        }
    }

    @Test
    fun `przecięcie prostych - wzory (8_52) i (8_53)`() {
        repeat(500) {
            val a = random.pointNear(PL2000)
            val b = random.pointNear(PL2000)
            val c = random.pointNear(PL2000)
            val d = random.pointNear(PL2000)
            // Liczymy względem A, żeby wzór podręcznikowy nie tracił cyfr na dużych współrzędnych.
            val a1 = -(b.y - a.y)
            val b1 = b.x - a.x
            val c1 = 0.0
            val a2 = -(d.y - c.y)
            val b2 = d.x - c.x
            val c2 = -(c.y - a.y) * b2 + (c.x - a.x) * (d.y - c.y)
            val det = a1 * b2 - a2 * b1
            if (kotlin.math.abs(det) < 1e3) return@repeat // prawie równoległe — pomijamy
            val expected = Coordinates(
                x = a.x + (b1 * c2 - b2 * c1) / det,
                y = a.y + (a2 * c1 - a1 * c2) / det,
            )
            assertCoordinates(expected, lineIntersection(a, b, c, d).assertSuccess(), 1e-4)
        }
    }

    @Test
    fun `domiary prostokątne ze współrzędnych - wzór (8_85)`() {
        repeat(500) {
            val a = random.pointNear(PL2000)
            val b = random.pointNear(PL2000)
            val p = random.pointNear(PL2000)
            val az = azimuthAndDistance(a, b).assertSuccess().azimuth.radians
            val dx = p.x - a.x
            val dy = p.y - a.y
            val result = lineOffsets(a, b, p).assertSuccess()
            org.junit.Assert.assertEquals(dy * sin(az) + dx * cos(az), result.chainage, 1e-6)
            org.junit.Assert.assertEquals(dy * cos(az) - dx * sin(az), result.offset, 1e-6)
        }
    }
}
