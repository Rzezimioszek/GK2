package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * Geodezja inżynieryjna — tematy ćwiczeń (rama, trasa z klotoidami, realizacja kąta i długości,
 * stanowisko swobodne, łuk kołowy, linia o zadanym spadku, roboty ziemne). Instrukcje podają wzory
 * bez wyników liczbowych, więc sprawdzamy je przykładami liczonymi ręcznie i kontrolami geometrycznymi.
 */
class EngineeringSurveyTest {

    private val second = Angle.deg(1.0 / 3600.0).radians
    private val cc = Angle.grad(1e-4).radians

    // --- Temat 5: realizacja kąta i długości ---

    @Test
    fun `liczba serii pomiarowych n = (m_instr - m_zad)²`() {
        assertEquals(4, requiredSeriesCount(6.0, 3.0).assertSuccess())
        assertEquals(1, requiredSeriesCount(5.0, 5.0).assertSuccess())
        assertEquals(12, requiredSeriesCount(10.0, 3.0).assertSuccess()) // 11,1 → 12
        requiredSeriesCount(0.0, 3.0).assertFailure(GeodesyError.INVALID_WEIGHT)
    }

    @Test
    fun `przesunięcie kątowe i liniowe p = Δα·D`() {
        val shift = angularStakeoutShift(Angle.grad(50.0), Angle.grad(49.9990), 100.0)
        assertEquals(0.0010, shift.angularShift.grads, 1e-12)
        assertEquals(100.0 * 0.001 * PI / 200, shift.linearShift, 1e-12) // 1,57 mm w prawo
    }

    @Test
    fun `średnia i błąd średni z serii m = √(vv - (n−1))`() {
        val series = weightedMean(listOf(25.012, 25.010, 25.015, 25.011)).assertSuccess()
        assertEquals(25.012, series.value, 1e-12)
        assertEquals(sqrt((0.0 + 4e-6 + 9e-6 + 1e-6) / 3), series.unitError!!, 1e-12)
    }

    @Test
    fun `miary biegunowe - zadanie odwrotne do metody biegunowej`() {
        val random = Random(5)
        repeat(200) {
            val station = random.pointNear(PL2000)
            val reference = random.pointNear(PL2000)
            val target = random.pointNear(PL2000)
            val measures = polarStakeout(station, reference, target).assertSuccess()
            assertCoordinates(
                target,
                polarPointFromReference(station, reference, measures.angle, measures.distance).assertSuccess(),
                1e-6,
            )
        }
    }

    // --- Temat 1: rama budowlano-montażowa (poprawki trasowania metodą ścisłą) ---

    @Test
    fun `rama - poprawki trasowania z wyrównania ścisłego`() {
        val nominal = mapOf(
            "1" to Coordinates(0.0, 0.0),
            "2" to Coordinates(100.0, 0.0),
            "3" to Coordinates(100.0, 50.0),
            "4" to Coordinates(0.0, 50.0),
        )
        // Punkty wytyczone wstępnie (pkt 1 stały, 2 na kierunku wyjściowym A₁₂ = 0).
        val staked = mapOf(
            "1" to Coordinates(0.0, 0.0),
            "2" to Coordinates(100.012, 0.0),
            "3" to Coordinates(99.991, 50.008),
            "4" to Coordinates(-0.006, 49.987),
        )
        fun d(a: String, b: String) = staked.getValue(a).distanceTo(staked.getValue(b))
        fun angle(st: String, l: String, r: String) =
            horizontalAngle(staked.getValue(l), staked.getValue(st), staked.getValue(r)).assertSuccess()
        val md = 0.002
        val ma = 10 * cc
        val result = adjustNetwork(
            points = listOf(
                NetworkPoint.fixed("1", nominal.getValue("1")),
                NetworkPoint("2", nominal.getValue("2"), fixedY = true), // warunek kierunku 1–2
                NetworkPoint.unknown("3", nominal.getValue("3")),
                NetworkPoint.unknown("4", nominal.getValue("4")),
            ),
            observations = listOf(
                NetworkObservation.Distance("1", "2", d("1", "2"), md),
                NetworkObservation.Distance("2", "3", d("2", "3"), md),
                NetworkObservation.Distance("3", "4", d("3", "4"), md),
                NetworkObservation.Distance("4", "1", d("4", "1"), md),
                // Kąty wewnętrzne α, β, γ, δ (α + v = A₁₄ − A₁₂ itd.).
                NetworkObservation.HorizontalAngle("1", "2", "4", angle("1", "2", "4"), ma),
                NetworkObservation.HorizontalAngle("2", "3", "1", angle("2", "3", "1"), ma),
                NetworkObservation.HorizontalAngle("3", "4", "2", angle("3", "4", "2"), ma),
                NetworkObservation.HorizontalAngle("4", "1", "3", angle("4", "1", "3"), ma),
            ),
        ).assertSuccess()
        assertEquals(3, result.degreesOfFreedom) // 8 obserwacji, 5 niewiadomych
        staked.forEach { (id, p) -> assertCoordinates(p, result.coordinates.getValue(id), 1e-6) }
        val correction3 = stakeoutCorrection(nominal.getValue("3"), result.coordinates.getValue("3"))
        assertEquals(0.009, correction3.dx, 1e-6)
        assertEquals(-0.008, correction3.dy, 1e-6)
    }

    // --- Temat 7: stanowisko swobodne (kątowo-liniowe wcięcie wstecz) ---

    @Test
    fun `stanowisko swobodne - kierunki i odległości do trzech punktów osnowy`() {
        val random = Random(7)
        val control = mapOf(
            "8002" to Coordinates(5000.0, 3000.0),
            "8003" to Coordinates(5080.0, 3120.0),
            "8004" to Coordinates(4930.0, 3150.0),
        )
        val station = Coordinates(5010.123, 3071.456)
        val orientation = Angle.grad(123.4567)
        val observations = control.flatMap { (id, p) ->
            val az = azimuthAndDistance(station, p).assertSuccess()
            listOf(
                NetworkObservation.Direction("S", id, (az.azimuth - orientation).normalized(), 3 * cc),
                NetworkObservation.Distance("S", id, az.distance + random.nextDouble(-0.001, 0.001), 0.002),
            )
        }
        val result = adjustNetwork(
            points = control.map { NetworkPoint.fixed(it.key, it.value) } +
                NetworkPoint.unknown("S", Coordinates(5000.0, 3060.0)), // przybliżenie z „oka”
            observations = observations,
        ).assertSuccess()
        assertCoordinates(station, result.coordinates.getValue("S"), 0.002)
        assertAngle(orientation, result.orientations.getValue("S"), 5e-4)
        assertEquals(3, result.degreesOfFreedom)
    }

    // --- Temat 8: łuk kołowy ---

    @Test
    fun `łuk kołowy - kąt zwrotu 100g, R = 100 m`() {
        val curve = circularCurve(
            start = Coordinates(0.0, 0.0),
            vertex = Coordinates(200.0, 0.0),
            end = Coordinates(200.0, 200.0),
            radius = 100.0,
        ).assertSuccess()
        assertEquals(Turn.RIGHT, curve.turn)
        assertEquals(100.0, curve.turnAngle.grads, 1e-9)
        assertEquals(100.0, curve.tangentLength, 1e-9)
        assertEquals(50 * PI, curve.arcLength, 1e-9)
        assertEquals(100 * (sqrt(2.0) - 1), curve.externalDistance, 1e-9)
        assertCoordinates(Coordinates(100.0, 0.0), curve.start)
        assertCoordinates(Coordinates(200.0, 100.0), curve.end)
        assertCoordinates(Coordinates(100.0, 100.0), curve.center)
        assertCoordinates(Coordinates(100.0 + 100 / sqrt(2.0), 100 - 100 / sqrt(2.0)), curve.middle)
        assertCoordinates(curve.middle, curve.pointAt(curve.arcLength / 2))
        assertCoordinates(curve.end, curve.pointAt(curve.arcLength))
    }

    @Test
    fun `łuk kołowy w lewo - odbicie lustrzane`() {
        val curve = circularCurve(Coordinates(0.0, 0.0), Coordinates(200.0, 0.0), Coordinates(200.0, -200.0), 100.0)
            .assertSuccess()
        assertEquals(Turn.LEFT, curve.turn)
        assertCoordinates(Coordinates(100.0, -100.0), curve.center)
        assertCoordinates(Coordinates(200.0, -100.0), curve.pointAt(curve.arcLength))
        // Każdy punkt łuku w odległości R od środka.
        (0..10).forEach { assertEquals(100.0, curve.pointAt(curve.arcLength * it / 10).distanceTo(curve.center), 1e-9) }
    }

    // --- Temat 3: klotoida ---

    @Test
    fun `klotoida - szereg zgodny ze wzorami z wykładu i z całkowaniem numerycznym`() {
        val a = 154.23
        val spiral = Clothoid(a)
        listOf(10.0, 50.0, 101.05, 150.0).forEach { length ->
            val p = spiral.localPoint(length)
            // Wzory z wykładu (trzy wyrazy szeregu).
            val l = length / a
            val xLecture = a * (l - l.pow(5) / 40 + l.pow(9) / 3456)
            val yLecture = a * (l.pow(3) / 6 - l.pow(7) / 336 + l.pow(11) / 42240)
            // Wzór z wykładu ucina szereg — różnica nie większa niż pierwszy pominięty wyraz.
            assertEquals(xLecture, p.x, a * l.pow(13) / 599_040 + 1e-12)
            assertEquals(yLecture, p.y, a * l.pow(15) / 9_676_800 + 1e-12)
            // dx = cos τ dL, dy = sin τ dL — całkowanie Simpsonem.
            val n = 2000
            val h = length / n
            var sx = 0.0
            var sy = 0.0
            for (i in 0..n) {
                val s = i * h
                val tau = s * s / (2 * a * a)
                val w = if (i == 0 || i == n) 1.0 else if (i % 2 == 1) 4.0 else 2.0
                sx += w * cos(tau)
                sy += w * sin(tau)
            }
            assertEquals(sx * h / 3, p.x, 1e-9)
            assertEquals(sy * h / 3, p.y, 1e-9)
        }
    }

    @Test
    fun `klotoida - zależności między elementami`() {
        val e = clothoidElements(radius = 235.400, length = 101.050).assertSuccess()
        assertEquals(sqrt(235.400 * 101.050), e.a, 1e-9)
        assertEquals(101.050 / (2 * 235.400), e.tau.radians, 1e-12) // τ = L/(2R)
        assertEquals(e.x, e.longTangent + e.subtangent, 1e-9) // T_D + U = X
        assertEquals(e.shortTangent * cos(e.tau.radians), e.subtangent, 1e-9)
        assertEquals(e.normal * sin(e.tau.radians), e.subnormal, 1e-9)
        assertEquals(atan(e.y / e.x), e.chordAngle.radians, 1e-12)
        assertTrue(e.shift > 0 && e.shift < e.y)
    }

    @Test
    fun `trasa z symetrycznymi klotoidami - dane przykładowe z tematu 3`() {
        val p1 = Coordinates(467.940, 248.200)
        val w = Coordinates(514.000, 593.340)
        val p2 = Coordinates(158.540, 588.680)
        val r = 235.400
        val l = 101.050
        val route = transitionCurve(p1, w, p2, r, l).assertSuccess()
        val e = route.clothoid
        val gamma = route.turnAngle.radians

        assertEquals(gamma - 2 * e.tau.radians, route.arcAngle.radians, 1e-12) // γ = α + 2τ
        assertEquals(route.tangentLength, w.distanceTo(route.o1), 1e-9)
        assertEquals(route.tangentLength, w.distanceTo(route.o2), 1e-9)
        assertEquals(e.centerX + (r + e.shift) * tan(gamma / 2), route.tangentLength, 1e-9)
        // O1 i O2 na stycznych, SŁ na dwusiecznej w odległości Z od wierzchołka.
        assertEquals(0.0, lineOffsets(p1, w, route.o1).assertSuccess().offset, 1e-9)
        assertEquals(0.0, lineOffsets(w, p2, route.o2).assertSuccess().offset, 1e-9)
        assertEquals(route.externalDistance, w.distanceTo(route.middle), 1e-9)
        assertEquals(r, route.center.distanceTo(route.middle), 1e-9)
        assertEquals(r, route.center.distanceTo(route.p1), 1e-9)
        assertEquals(r, route.center.distanceTo(route.p2), 1e-9)
        assertEquals(w.distanceTo(route.p1), w.distanceTo(route.p2), 1e-9) // symetria

        // Ciągłość i gładkość w punktach styku (kierunek przed i za P1, P2 taki sam).
        listOf(l, l + route.arcLength).forEach { s ->
            val before = route.pointAt(s - 1e-3)
            val at = route.pointAt(s)
            val after = route.pointAt(s + 1e-3)
            assertEquals(2e-3, before.distanceTo(at) + at.distanceTo(after), 1e-8)
            // Bez załamania: kierunki cięciw 1 mm różnią się tylko o krzywiznę (≈ 1 mm / R), nie o τ.
            val kink = (rawAzimuth(at, after) - rawAzimuth(before, at)).signed().radians
            assertEquals(0.0, kink, 1.5e-3 / 235.400)
        }
        assertCoordinates(route.p1, route.pointAt(l), 1e-9)
        assertCoordinates(route.middle, route.pointAt(route.totalLength / 2), 1e-9)
        assertCoordinates(route.o2, route.pointAt(route.totalLength), 1e-9)
    }

    @Test
    fun `klotoida - miary do tyczenia punktów pośrednich zgodne ze wzorami z wykładu`() {
        val w = Coordinates(514.000, 593.340)
        val route = transitionCurve(Coordinates(467.940, 248.200), w, Coordinates(158.540, 588.680), 235.400, 101.050)
            .assertSuccess()
        val e = route.clothoid
        val side = if (route.turn == Turn.RIGHT) 1.0 else -1.0
        val spiral = Clothoid(e.a)
        listOf(17.0, 34.0, 51.0, 68.0, 85.0, 101.05).forEach { li ->
            val local = spiral.localPoint(li)
            val point = route.pointAt(li)
            // o, O — ortogonalnie od stycznej głównej: odcięta X_i, rzędna Y_i.
            val fromTangent = lineOffsets(route.o1, w, point).assertSuccess()
            assertEquals(local.x, fromTangent.chainage, 1e-9)
            assertEquals(local.y, side * fromTangent.offset, 1e-9)
            // o, c — od cięciwy OP: X' = X cos ω + Y sin ω, Y' = −X sin ω + Y cos ω.
            val omega = e.chordAngle.radians
            val fromChord = lineOffsets(route.o1, route.p1, point).assertSuccess()
            assertEquals(local.x * cos(omega) + local.y * sin(omega), fromChord.chainage, 1e-9)
            assertEquals(-local.x * sin(omega) + local.y * cos(omega), side * fromChord.offset, 1e-9)
            // b, O — biegunowo z O: kąt kierunkowy ωᵢ = arctg(Yᵢ/Xᵢ) od stycznej, odległość Cᵢ.
            val polar = polarStakeout(route.o1, w, point).assertSuccess()
            assertEquals(atan(local.y / local.x), abs(polar.angle.signed().radians), 1e-12)
            assertEquals(sqrt(local.x * local.x + local.y * local.y), polar.distance, 1e-9)
        }
    }

    @Test
    fun `za długie klotoidy nie mieszczą się w kącie zwrotu`() {
        transitionCurve(Coordinates(0.0, 0.0), Coordinates(100.0, 0.0), Coordinates(200.0, 10.0), 100.0, 80.0)
            .assertFailure(GeodesyError.CURVE_DOES_NOT_FIT)
    }

    // --- Temat 9: linia o zadanym spadku ---

    @Test
    fun `wysokość stanowiska z repera i kąty zenitalne dla linii o stałym spadku`() {
        // Gdy i = s: H_St = H_Rp − d_R·ctg z_R.
        val hSt = stationHeightFromBenchmark(
            benchmarkHeight = 210.000, signalHeight = 1.5, horizontalDistance = 40.0,
            zenith = Angle.grad(101.0), instrumentHeight = 1.5,
        )
        assertEquals(210.0 - 40.0 / tan(Angle.grad(101.0).radians), hSt, 1e-12)
        assertTrue(hSt > 210.0) // celowa w dół — reper niżej niż oś instrumentu

        val slope = -0.025
        val zenithAngles = listOf(10.0, 20.0, 30.0, 40.0, 50.0).map { d ->
            val h = gradeLineHeight(hSt, d, slope)
            assertEquals(hSt + d * slope, h, 1e-12)
            zenithAngleForHeight(hSt, instrumentHeight = 1.55, targetHeight = h, signalHeight = 1.55, horizontalDistance = d)
                .assertSuccess()
        }
        // Przy i = s kąt zenitalny jest ten sam dla każdego punktu linii; spadek ujemny → z > 100g.
        zenithAngles.forEach { assertAngle(zenithAngles.first(), it, 1e-9) }
        assertEquals(100.0 + atan(0.025) * 200 / PI, zenithAngles.first().grads, 1e-9)
    }

    // --- Temat 10: aproksymacja płaszczyzną i bilans mas ziemnych ---

    @Test
    fun `płaszczyzna - punkty dokładnie na płaszczyźnie`() {
        val points = (0..3).flatMap { i -> (0..4).map { j -> SpatialPoint(i * 10.0, j * 10.0, 200 + 0.01 * i * 10 - 0.02 * j * 10) } }
        val fit = fitPlane(points).assertSuccess()
        assertEquals(0.01, fit.ex, 1e-12)
        assertEquals(-0.02, fit.ey, 1e-12)
        assertEquals(0.0, fit.z0, 1e-9)
        fit.residuals.forEach { assertEquals(0.0, it, 1e-9) }
        assertEquals(0.0, fit.unitError!!, 1e-6)
    }

    @Test
    fun `płaszczyzna - suma poprawek zero, m0 z n−3 stopniami swobody`() {
        val random = Random(10)
        val points = (0..4).flatMap { i -> (0..3).map { j -> SpatialPoint(i * 20.0, j * 20.0, 150 + random.nextDouble(-0.3, 0.3)) } }
        val fit = fitPlane(points).assertSuccess()
        assertEquals(0.0, fit.residuals.sum(), 1e-9) // płaszczyzna przez średnią — bilans zerowy
        assertEquals(sqrt(fit.residuals.sumOf { it * it } / (points.size - 3)), fit.unitError!!, 1e-12)
        points.zip(fit.residuals).forEach { (p, v) -> assertEquals(fit.heightAt(p.x, p.y) - p.h, v, 1e-9) }
    }

    @Test
    fun `bilans mas - oczka jednorodne i przecięte linią zerowych robót`() {
        val uniform = gridEarthworks(List(3) { List(3) { 0.1 } }, cellSize = 10.0).assertSuccess()
        assertEquals(4 * 100 * 0.1, uniform.fill, 1e-9)
        assertEquals(0.0, uniform.cut, 1e-12)
        // Oczko z liniową zmianą +1 → −1: po połowie nasypu i wykopu, każda 4 m²·0,5·0,5 m.
        val mixed = gridEarthworks(listOf(listOf(1.0, -1.0), listOf(1.0, -1.0)), cellSize = 2.0).assertSuccess()
        assertEquals(1.0, mixed.fill, 1e-12)
        assertEquals(1.0, mixed.cut, 1e-12)
        assertEquals(0.0, mixed.balance, 1e-12)
        // Bilans zawsze równy Σ(średnia poprawek oczka)·d² — wzór z instrukcji.
        val random = Random(3)
        val grid = List(4) { List(5) { random.nextDouble(-0.5, 0.5) } }
        val volumes = gridEarthworks(grid, 20.0).assertSuccess()
        val expected = (0 until 3).sumOf { r ->
            (0 until 4).sumOf { c -> (grid[r][c] + grid[r][c + 1] + grid[r + 1][c] + grid[r + 1][c + 1]) / 4 * 400 }
        }
        assertEquals(expected, volumes.balance, 1e-9)
    }
}
