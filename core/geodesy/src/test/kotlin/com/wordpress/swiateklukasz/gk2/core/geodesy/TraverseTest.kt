package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class TraverseTest {

    private val random = Random(8_23)

    /** Bezbłędne obserwacje ciągu przez zadane punkty (kąty lewe). */
    private fun observe(points: List<Coordinates>): Pair<List<Angle>, List<Double>> {
        val angles = (1 until points.lastIndex).map { i ->
            horizontalAngle(left = points[i - 1], station = points[i], right = points[i + 1]).assertSuccess()
        }
        val distances = (1 until points.lastIndex - 1).map { i -> points[i].distanceTo(points[i + 1]) }
        return angles to distances
    }

    /** Punkty: [0] nawiązanie, [1] początek, …, [lastIndex − 1] koniec, [lastIndex] nawiązanie. */
    private fun randomTraverse(newPoints: Int): List<Coordinates> {
        // Ciąg „wydłużony” na wschód, jak zaleca praktyka — boki 100–250 m.
        var current = random.pointNear(PL2000, 50.0)
        val result = mutableListOf(Coordinates(current.x + random.nextDouble(-300.0, 300.0), current.y - 300.0), current)
        repeat(newPoints + 1) {
            val az = Angle.grad(random.nextDouble(60.0, 140.0))
            current = movedBy(current, az, random.nextDouble(100.0, 250.0))
            result += current
        }
        result += Coordinates(current.x + random.nextDouble(-300.0, 300.0), current.y + 300.0)
        return result
    }

    @Test
    fun `bezbłędne obserwacje - zerowe odchyłki i dokładne punkty`() {
        repeat(200) {
            val truth = randomTraverse(newPoints = random.nextInt(1, 8))
            val (angles, distances) = observe(truth)
            val result = openTraverse(truth[0], truth[1], truth[truth.lastIndex - 1], truth.last(), angles, distances)
                .assertSuccess()
            assertEquals(0.0, result.angularMisclosure.grads, 1e-9)
            assertEquals(0.0, result.linearMisclosure, 1e-6)
            truth.subList(2, truth.lastIndex - 1).zip(result.points).forEach { (e, a) -> assertCoordinates(e, a, 1e-6) }
        }
    }

    @Test
    fun `kąty prawe dają ten sam wynik co lewe`() {
        val truth = randomTraverse(4)
        val (angles, distances) = observe(truth)
        val noisy = angles.map { it + Angle.grad(random.nextDouble(-0.002, 0.002)) }
        val left = openTraverse(truth[0], truth[1], truth[6], truth[7], noisy, distances).assertSuccess()
        val right = openTraverse(
            truth[0], truth[1], truth[6], truth[7], noisy.map { Angle.FULL - it }, distances, TraverseAngles.RIGHT,
        ).assertSuccess()
        left.points.zip(right.points).forEach { (l, r) -> assertCoordinates(l, r, 1e-9) }
        assertEquals(left.angularMisclosure.grads, -right.angularMisclosure.grads, 1e-9)
    }

    @Test
    fun `obliczenie w przeciwnym kierunku daje te same punkty`() {
        // Kąty lewe w jednym kierunku są kątami prawymi w drugim.
        val truth = randomTraverse(3)
        val (angles, distances) = observe(truth)
        val noisyAngles = angles.map { it + Angle.grad(random.nextDouble(-0.002, 0.002)) }
        val noisyDistances = distances.map { it + random.nextDouble(-0.02, 0.02) }
        val forward = openTraverse(truth[0], truth[1], truth[5], truth[6], noisyAngles, noisyDistances).assertSuccess()
        val backward = openTraverse(
            truth[6], truth[5], truth[1], truth[0],
            noisyAngles.reversed(), noisyDistances.reversed(), TraverseAngles.RIGHT,
        ).assertSuccess()
        // Metoda przybliżona nie jest ściśle symetryczna — różnice rzędu dziesiątych mm.
        forward.points.zip(backward.points.reversed()).forEach { (f, b) -> assertCoordinates(f, b, 1e-3) }
    }

    @Test
    fun `odchyłka kątowa przez granicę 0-400g ma właściwy znak`() {
        val truth = randomTraverse(2)
        val (angles, distances) = observe(truth)
        val disturbed = angles.toMutableList().also { it[0] = it[0] + Angle.grad(0.01) }
        val result = openTraverse(truth[0], truth[1], truth[4], truth[5], disturbed, distances).assertSuccess()
        assertEquals(0.01, result.angularMisclosure.grads, 1e-9)
    }

    @Test
    fun `ciąg z jednym bokiem - tylko kontrola, bez punktów`() {
        val truth = randomTraverse(0)
        val (angles, distances) = observe(truth)
        val result = openTraverse(truth[0], truth[1], truth[2], truth[3], angles, distances).assertSuccess()
        assertEquals(0, result.points.size)
        assertEquals(0.0, result.linearMisclosure, 1e-6)
    }

    @Test
    fun `błędne dane`() {
        val p = listOf(Coordinates(0.0, 0.0), Coordinates(0.0, 100.0), Coordinates(0.0, 200.0), Coordinates(0.0, 300.0))
        val twoAngles = listOf(Angle.HALF, Angle.HALF)
        openTraverse(p[0], p[1], p[2], p[3], listOf(Angle.HALF), emptyList()).assertFailure(GeodesyError.NOT_ENOUGH_POINTS)
        openTraverse(p[0], p[1], p[2], p[3], listOf(Angle.HALF), listOf(100.0))
            .assertFailure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
        openTraverse(p[0], p[1], p[2], p[3], twoAngles, listOf(-1.0)).assertFailure(GeodesyError.INVALID_DISTANCE)
        openTraverse(p[1], p[1], p[2], p[3], twoAngles, listOf(100.0)).assertFailure(GeodesyError.COINCIDENT_POINTS)
    }
}
