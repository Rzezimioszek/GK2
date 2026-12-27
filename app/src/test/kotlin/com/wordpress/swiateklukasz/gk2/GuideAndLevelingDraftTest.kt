package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.calc.DraftIntermediate
import com.wordpress.swiateklukasz.gk2.feature.calc.DraftStation
import com.wordpress.swiateklukasz.gk2.feature.calc.LevelingDraft
import com.wordpress.swiateklukasz.gk2.feature.calc.evaluate
import com.wordpress.swiateklukasz.gk2.feature.guide.directionText
import com.wordpress.swiateklukasz.gk2.feature.guide.distanceText
import com.wordpress.swiateklukasz.gk2.feature.guide.guidance
import com.wordpress.swiateklukasz.gk2.feature.guide.headingOf
import com.wordpress.swiateklukasz.gk2.feature.guide.searchRadius
import com.wordpress.swiateklukasz.gk2.feature.guide.smoothHeading
import com.wordpress.swiateklukasz.gk2.feature.guide.trueNorthInGrid
import com.wordpress.swiateklukasz.gk2.feature.guide.turnAngle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideAndLevelingDraftTest {

    @Test
    fun `odległość, azymut i skręt`() {
        val g = guidance(Coordinates(100.0, 100.0), Coordinates(100.0, 90.0))
        assertEquals(10.0, g.distance, 1e-9)
        assertEquals(270.0, g.azimuth, 1e-9)
        assertEquals(-80.0, turnAngle(270.0, 350.0), 1e-9)
        assertEquals(20.0, turnAngle(10.0, 350.0), 1e-9)
        assertEquals("w lewo", directionText(-80.0))
        assertEquals("za Tobą", directionText(-170.0))
        assertEquals("na wprost", directionText(10.0))
    }

    @Test
    fun `wygładzanie przechodzi przez północ najkrótszą drogą`() {
        assertEquals(0.0, turnAngle(smoothHeading(350.0, 10.0, 0.5), 0.0), 1e-9)
    }

    @Test
    fun `zbieżność południków - zero na osi strefy, dodatnia na wschód`() {
        val z = CoordinateSystem.PL2000_7
        assertEquals(0.0, trueNorthInGrid(z, GeographicCoordinates(50.0, 21.0)), 1e-6)
        // γ ≈ Δλ·sin φ; na wschód od osi północ geograficzna odchyla się na zachód siatki.
        assertEquals(-0.766, trueNorthInGrid(z, GeographicCoordinates(50.0, 22.0)), 0.005)
    }

    @Test
    fun `kierunek telefonu płasko, pionowo i po obrocie ekranu`() {
        // Płasko, góra ekranu na wschód: oś y urządzenia = wschód, x = południe, z = góra.
        val flat = floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
        assertEquals(90.0, headingOf(flat, 0)!!, 1e-6)
        // Ekran obrócony (ROTATION_90): góra ekranu to oś x, czyli południe.
        assertEquals(180.0, headingOf(flat, 1)!!, 1e-6)
        // Pionowo, patrząc na wschód: y = góra, z (do użytkownika) = zachód, x = południe.
        val upright = floatArrayOf(0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f)
        assertEquals(90.0, headingOf(upright, 0)!!, 1e-6)
    }

    @Test
    fun `promień poszukiwań i zapis odległości`() {
        assertEquals(3, searchRadius(1.2f))
        assertEquals(6, searchRadius(5.1f))
        assertEquals(10, searchRadius(null))
        assertEquals("1.23 km", distanceText(1234.0))
        assertEquals("57 m", distanceText(57.3))
        assertEquals("4.2 m", distanceText(4.21))
    }

    private fun point(id: Long, name: String, h: Double?) =
        Point(id, 1, name, 0.0, 0.0, h, null, false, PointOrigin.MANUAL, 0, 0)

    private val points = listOf(point(1, "R1", 100.0), point(2, "R2", 99.2), point(3, "5", 90.0))

    @Test
    fun `dziennik liczy kompletne stanowiska, mm na metry`() {
        val d = LevelingDraft(startId = 1, stations = listOf(DraftStation("PP1", "1500", "1200", intermediates = listOf(DraftIntermediate("5", "1000"), DraftIntermediate())), DraftStation("PP2", "800")))
        val r = d.evaluate(points)
        val input = r.input!!
        assertEquals(1, input.stations.size)
        assertEquals(1.5, input.stations[0].back, 1e-12)
        assertEquals(1, input.stations[0].intermediates.size)
        assertTrue(r.hints.any { it.startsWith("Stanowisko 2 jest nieuzupełnione") })
        assertTrue(r.hints.any { it.contains("zastąpi dotychczasowe H punktów: 5.") })
        assertTrue(r.hints.any { it.contains("Tylko w historii") && it.contains("PP1") })
    }

    @Test
    fun `reper końcowy zamyka ciąg dopiero po dojściu, powrót na początek zamyka sam`() {
        val open = LevelingDraft(startId = 1, endId = 2, stations = listOf(DraftStation("PP1", "1500", "1200")))
        assertNull(open.evaluate(points).input!!.end)
        assertEquals("R2", open.copy(stations = open.stations + DraftStation("R2", "800", "1900")).evaluate(points).input!!.end?.name)
        assertEquals("R1", open.copy(endId = null, stations = open.stations + DraftStation("R1", "800", "1100")).evaluate(points).input!!.end?.name)
    }

    @Test
    fun `powtórzone numery są błędem, za duży odczyt ostrzeżeniem`() {
        val dup = LevelingDraft(startId = 1, stations = listOf(DraftStation("A", "1500", "1200"), DraftStation("A", "1500", "1200")))
        assertNull(dup.evaluate(points).input)
        assertTrue(dup.evaluate(points).errors.isNotEmpty())
        val big = LevelingDraft(startId = 1, millimetres = false, stations = listOf(DraftStation("A", "1500", "1200"))).evaluate(points)
        assertNotNull(big.input)
        assertTrue(big.hints.any { it.contains("sprawdź jednostkę") })
    }

    @Test
    fun `zmiana jednostki przelicza odczyty, nowe stanowisko dostaje wolny numer`() {
        val m = LevelingDraft(stations = listOf(DraftStation("PP2", "1234", ""))).withUnit(false)
        assertEquals("1.234", m.stations[0].back)
        assertEquals("", m.stations[0].foreReading)
        assertEquals("1234", m.withUnit(true).stations[0].back)
        assertEquals("PP3", m.addStation().stations.last().fore)
    }
}
