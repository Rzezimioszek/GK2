package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Test
import kotlin.math.sqrt
import kotlin.random.Random

class IntersectionsTest {

    // Baza A → B na Północ o długości 5; P(1,8; 2,4) tworzy trójkąt prostokątny 3-4-5.
    private val a = Coordinates(0.0, 0.0)
    private val b = Coordinates(5.0, 0.0)
    private val pRight = Coordinates(1.8, 2.4)
    private val pLeft = Coordinates(1.8, -2.4)

    // --- Wcięcie liniowe ---

    @Test
    fun `wcięcie liniowe - trójkąt 3-4-5, oba rozwiązania`() {
        val result = linearIntersection(a, b, 3.0, 4.0).assertSuccess()
        assertCoordinates(pRight, result.right)
        assertCoordinates(pLeft, result.left)
        assertCoordinates(pRight, result.on(Side.RIGHT))
    }

    @Test
    fun `wcięcie liniowe - okręgi styczne dają jeden punkt`() {
        val result = linearIntersection(a, Coordinates(10.0, 0.0), 4.0, 6.0).assertSuccess()
        assertCoordinates(Coordinates(4.0, 0.0), result.right)
        assertCoordinates(Coordinates(4.0, 0.0), result.left)
    }

    @Test
    fun `wcięcie liniowe - okręgi rozłączne lub zawierające się`() {
        linearIntersection(a, Coordinates(100.0, 0.0), 40.0, 40.0).assertFailure(GeodesyError.NO_INTERSECTION)
        linearIntersection(a, Coordinates(10.0, 0.0), 100.0, 40.0).assertFailure(GeodesyError.NO_INTERSECTION)
    }

    @Test
    fun `wcięcie liniowe - dane błędne`() {
        linearIntersection(a, a, 3.0, 4.0).assertFailure(GeodesyError.COINCIDENT_POINTS)
        linearIntersection(a, b, 0.0, 4.0).assertFailure(GeodesyError.INVALID_DISTANCE)
    }

    @Test
    fun `wcięcie liniowe odtwarza punkt z odległości (PL-2000)`() {
        val random = Random(42)
        repeat(500) {
            val pa = random.pointNear(PL2000)
            val pb = random.pointNear(PL2000)
            val target = random.pointNear(PL2000)
            val side = if (lineOffsets(pa, pb, target).assertSuccess().offset >= 0) Side.RIGHT else Side.LEFT
            val result = linearIntersection(pa, pb, pa.distanceTo(target), pb.distanceTo(target)).assertSuccess()
            // Punkty niemal na linii bazy są źle uwarunkowane (styczność) — tam wystarczy 1 mm.
            assertCoordinates(target, result.on(side), tolerance = 1e-3)
        }
    }

    // --- Wcięcie kątowe ---

    @Test
    fun `wcięcie kątowe - trójkąt 3-4-5`() {
        // α = arctg(2,4/1,8) = 59,033447g, β = arctg(2,4/3,2) = 40,966553g
        val alpha = Angle.grad(59.03344706)
        val beta = Angle.grad(40.96655294)
        assertCoordinates(pRight, angularIntersection(a, b, alpha, beta, Side.RIGHT).assertSuccess())
        assertCoordinates(pLeft, angularIntersection(a, b, alpha, beta, Side.LEFT).assertSuccess())
    }

    @Test
    fun `wcięcie kątowe - trójkąt równoboczny`() {
        val base = Coordinates(100.0, 0.0)
        val result = angularIntersection(a, base, Angle.deg(60.0), Angle.deg(60.0), Side.RIGHT).assertSuccess()
        assertCoordinates(Coordinates(50.0, 50.0 * sqrt(3.0)), result)
    }

    @Test
    fun `wcięcie kątowe - kąty nietworzące trójkąta`() {
        angularIntersection(a, b, Angle.grad(100.0), Angle.grad(100.0), Side.RIGHT)
            .assertFailure(GeodesyError.INVALID_ANGLES)
        angularIntersection(a, b, Angle.ZERO, Angle.grad(50.0), Side.RIGHT)
            .assertFailure(GeodesyError.INVALID_ANGLES)
        angularIntersection(a, a, Angle.grad(50.0), Angle.grad(50.0), Side.RIGHT)
            .assertFailure(GeodesyError.COINCIDENT_POINTS)
    }

    @Test
    fun `wcięcie kątowe odtwarza punkt z kątów (PL-2000)`() {
        val random = Random(7)
        repeat(500) {
            val pa = random.pointNear(PL2000)
            val pb = random.pointNear(PL2000)
            val target = random.pointNear(PL2000)
            val right = lineOffsets(pa, pb, target).assertSuccess().offset >= 0
            // Kąty wewnętrzne trójkąta (0–200g) przy A i B.
            val alpha = (if (right) horizontalAngle(pb, pa, target) else horizontalAngle(target, pa, pb)).assertSuccess()
            val beta = (if (right) horizontalAngle(target, pb, pa) else horizontalAngle(pa, pb, target)).assertSuccess()
            if (alpha.grads < 1.0 || beta.grads < 1.0 || (alpha + beta).grads > 199.0) return@repeat // źle uwarunkowane
            val result = angularIntersection(pa, pb, alpha, beta, if (right) Side.RIGHT else Side.LEFT).assertSuccess()
            assertCoordinates(target, result, tolerance = 1e-5)
        }
    }
}
