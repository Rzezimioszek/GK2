package com.wordpress.swiateklukasz.gk2.core.geodesy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

/** Wartości referencyjne z PROJ 9.7 (pyproj 3.7): EPSG 2176–2180 → EPSG 4326. */
class ProjectionsTest {

    private val reference = listOf(
        Triple(2176, Coordinates(5523456.789, 5567890.123), GeographicCoordinates(49.843632406956, 15.943941752825)),
        Triple(2176, Coordinates(5810000.0, 5400000.0), GeographicCoordinates(52.414188105856, 13.530173335170)),
        Triple(2177, Coordinates(5650000.0, 6500000.0), GeographicCoordinates(50.985162547479, 18.000000000000)),
        Triple(2177, Coordinates(6050000.0, 6420000.0), GeographicCoordinates(54.573585221428, 16.762842856367)),
        Triple(2178, Coordinates(5541234.567, 7412345.678), GeographicCoordinates(50.000877856289, 19.777280212726)),
        Triple(2178, Coordinates(5812345.678, 7512345.678), GeographicCoordinates(52.444266259105, 21.181578624946)),
        Triple(2178, Coordinates(6020000.0, 7600000.0), GeographicCoordinates(54.300595859683, 22.536217637865)),
        Triple(2179, Coordinates(5600000.0, 8500000.0), GeographicCoordinates(50.535664217320, 24.000000000000)),
        Triple(2179, Coordinates(5780000.0, 8380000.0), GeographicCoordinates(52.140667556673, 22.247014520268)),
        Triple(2180, Coordinates(500000.0, 500000.0), GeographicCoordinates(52.365947620634, 19.000000000000)),
        Triple(2180, Coordinates(250000.0, 650000.0), GeographicCoordinates(50.098282615220, 21.098002165914)),
        Triple(2180, Coordinates(735000.0, 230000.0), GeographicCoordinates(54.407202937303, 14.837846996242)),
    )

    /** 1e-9° ≈ 0,1 mm na powierzchni Ziemi. */
    private val degreeTolerance = 1e-9

    @Test
    fun `płaskie na geograficzne zgodne z PROJ`() {
        reference.forEach { (epsg, plane, geo) ->
            val result = CoordinateSystem.fromEpsg(epsg)!!.toGeographic(plane)
            assertEquals("φ EPSG:$epsg", geo.latitude, result.latitude, degreeTolerance)
            assertEquals("λ EPSG:$epsg", geo.longitude, result.longitude, degreeTolerance)
        }
    }

    @Test
    fun `geograficzne na płaskie zgodne z PROJ (do 1 mm)`() {
        reference.forEach { (epsg, plane, geo) ->
            // Wartości referencyjne geograficzne mają 12 miejsc (≈ 0,1 µm) — zaokrąglenie nie przeszkadza.
            assertCoordinates(plane, CoordinateSystem.fromEpsg(epsg)!!.fromGeographic(geo), 0.001)
        }
    }

    @Test
    fun `tam i z powrotem w całej Polsce poniżej 0,1 mm`() {
        val random = Random(2000)
        repeat(2000) {
            val lat = random.nextDouble(49.0, 54.9)
            val lon = random.nextDouble(14.1, 24.2)
            val zone = CoordinateSystem.pl2000ZoneFor(lon)
            listOf(zone, CoordinateSystem.PL1992).forEach { system ->
                val plane = system.fromGeographic(GeographicCoordinates(lat, lon))
                val back = system.toGeographic(plane)
                assertCoordinates(plane, system.fromGeographic(back), 1e-4)
            }
        }
    }

    @Test
    fun `strefy PL-2000 i zgadywanie układu ze współrzędnych`() {
        assertEquals(CoordinateSystem.PL2000_5, CoordinateSystem.pl2000ZoneFor(14.5))
        assertEquals(CoordinateSystem.PL2000_6, CoordinateSystem.pl2000ZoneFor(18.0))
        assertEquals(CoordinateSystem.PL2000_7, CoordinateSystem.pl2000ZoneFor(19.5))
        assertEquals(CoordinateSystem.PL2000_8, CoordinateSystem.pl2000ZoneFor(23.0))

        val zone7 = listOf(Coordinates(5541234.5, 7412345.6), Coordinates(5542000.0, 7413000.0))
        assertEquals(CoordinateSystem.PL2000_7, CoordinateSystem.guess(zone7))
        assertEquals(CoordinateSystem.PL1992, CoordinateSystem.guess(listOf(Coordinates(250000.0, 650000.0))))
        assertNull(CoordinateSystem.guess(listOf(Coordinates(2000.0, 3000.0)))) // lokalny (tabela Jagielskiego)
        assertNull(CoordinateSystem.guess(listOf(Coordinates(5541234.5, 7412345.6), Coordinates(5541234.5, 6412345.6))))
        assertNull(CoordinateSystem.guess(emptyList()))
    }
}
