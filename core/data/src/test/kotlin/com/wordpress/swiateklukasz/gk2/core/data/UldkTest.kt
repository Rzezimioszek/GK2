package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.uldk.HttpText
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkClient
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkResult
import com.wordpress.swiateklukasz.gk2.core.data.uldk.Wkt
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Odpowiedzi nagrane z https://uldk.gugik.gov.pl/ (14.12.2026). */
class UldkTest {

    private val parcel844 =
        "1\n121806_2.0004.844/34|małopolskie|powiat wadowicki|Spytkowice|Ryczów|844/34|SRID=2178;POLYGON((7395821.42 5540830.5," +
            "7395812.06 5540837.72,7395798.12 5540818.59,7395812.16 5540814,7395812.43 5540818.11,7395814.18 5540821.53,7395821.42 5540830.5))\n"

    private class Recorder(private val response: String) : HttpText {
        val urls = mutableListOf<String>()
        override suspend fun get(url: String): String = response.also { urls += url }
    }

    @Test
    fun `działka 844_34 z ćwiczenia - pole 0,0256 ha zgodne z księgą wieczystą`() = runTest {
        val http = Recorder(parcel844)
        val result = UldkClient(http).search(UldkObjectType.PARCEL, "Ryczów 844/34", CoordinateSystem.PL2000_7)
        val parcel = (result as UldkResult.Found).objects.single()
        assertEquals("121806_2.0004.844/34", parcel.id)
        assertEquals("Działka 844/34, Ryczów", parcel.title)
        assertEquals("Spytkowice", parcel.commune)
        assertEquals(6, parcel.outerVertices.size) // bez powtórzonego punktu zamykającego
        // ULDK podaje (wschód, północ) — w aplikacji X = północ.
        assertEquals(Coordinates(5540830.5, 7395821.42), parcel.outerVertices.first())
        assertEquals(255.6, parcel.area, 0.05)
        assertEquals(0.0256, parcel.area / 10_000, 0.00005)
        val url = http.urls.single()
        assertTrue(url, url.contains("request=GetParcelByIdOrNr") && url.contains("id=Ryczów%20844%2F34".replace("ó", "%C3%B3")))
        assertTrue(url, url.contains("srid=2178") && url.contains("geom_wkt"))
    }

    @Test
    fun `wiele działek o tej samej nazwie obrębu i numerze`() = runTest {
        val text = "3\n060405_2.0223.756|lubelskie|p|Mircze|Stara Wieś|756|POLYGON((1 2,3 4,5 7,1 2))\n" +
            "061502_2.0010.756|lubelskie|p|Borki|Stara Wieś|756|POLYGON((1 2,3 4,5 7,1 2))\n" +
            "120707_2.0018.756|małopolskie|p|Limanowa|Stara Wieś|756|POLYGON((1 2,3 4,5 7,1 2))\n"
        val found = UldkClient(Recorder(text)).search(UldkObjectType.PARCEL, "Stara Wieś 756", CoordinateSystem.PL1992) as UldkResult.Found
        assertEquals(listOf("Mircze", "Borki", "Limanowa"), found.objects.map { it.commune })
    }

    @Test
    fun `brak wyników i błąd połączenia`() = runTest {
        val notFound = "-1 brak wyników\nbłędny format odpowiedzi XML, usługa zwróciła odpowiedź"
        assertTrue(UldkClient(Recorder(notFound)).search(UldkObjectType.BUILDING, "x", CoordinateSystem.PL1992) is UldkResult.NotFound)
        assertTrue(UldkClient(Recorder("0\n")).search(UldkObjectType.PARCEL, "x", CoordinateSystem.PL1992) is UldkResult.NotFound)
        val offline = UldkClient { error("Unable to resolve host") }
        assertTrue(offline.search(UldkObjectType.PARCEL, "x", CoordinateSystem.PL1992) is UldkResult.Failure)
    }

    @Test
    fun `obiekt w punkcie - współrzędne w kolejności wschód, północ z kodem EPSG`() = runTest {
        val http = Recorder("0\n121806_2.0004|Ryczów|Spytkowice|powiat wadowicki|małopolskie|POLYGON((1 2,3 4,5 7,1 2))\n")
        val r = UldkClient(http).at(UldkObjectType.REGION, Coordinates(5540825.0, 7395812.0), CoordinateSystem.PL2000_7)
        assertEquals("Obręb Ryczów", (r as UldkResult.Found).objects.single().title)
        assertTrue(http.urls.single(), http.urls.single().contains("xy=7395812.0%2C5540825.0%2C2178"))
    }

    @Test
    fun `przyciąganie do załamania - przez PL-1992 i z powrotem`() = runTest {
        // Wierzchołek działki 844/34 w PL-1992 (pyproj) i odpowiedź usługi.
        val http = Recorder("0\nPOINT(539191.51778915 236510.253037636)\n1.80293410642004\n")
        val snapped = UldkClient(http).snap(Coordinates(5540831.5, 7395822.9), CoordinateSystem.PL2000_7, 10.0)!!
        assertEquals(1.803, snapped.distance, 0.001)
        // Wynik z powrotem w PL-2000 trafia w wierzchołek z geometrii działki (do kilku cm — inna realizacja danych).
        assertEquals(5540830.5, snapped.point.x, 0.1)
        assertEquals(7395821.42, snapped.point.y, 0.1)
        assertTrue(http.urls.single().contains("request=SnapToPoint") && !http.urls.single().contains("srid"))
        assertNull(UldkClient(Recorder("brak punktow w promieniu 10 m")).snap(Coordinates(0.0, 0.0), CoordinateSystem.PL1992, 10.0))
    }

    @Test
    fun `WKT - wielobok z otworem i multipoligon`() {
        val holes = Wkt.polygons("POLYGON((0 0,10 0,10 10,0 10,0 0),(2 2,4 2,4 4,2 4,2 2))")
        assertEquals(1, holes.size)
        assertEquals(2, holes[0].size)
        assertEquals(4, holes[0][1].size)
        val multi = Wkt.polygons("SRID=2180;MULTIPOLYGON(((0 0,1 0,1 1,0 0)),((5 5,6 5,6 6,5 5)))")
        assertEquals(2, multi.size)
        assertEquals(Coordinates(5.0, 5.0), multi[1][0][0])
    }
}
