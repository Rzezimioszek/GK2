package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.uldk.HttpText
import com.wordpress.swiateklukasz.gk2.core.data.uldk.LocatorSearch
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkClient
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkResult
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugClient
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugKind
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugParser
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Odpowiedzi nagrane z https://services.gugik.gov.pl/uug/ (23.12.2026). */
class UugTest {
    private val none = """{"type":"address","found objects":15,"returned objects":0,"results":null}"""
    private val krakow = """{"type":"address","returned objects":1,"results":{"1":{"city":"Kraków","citypart":null,"street":"Długa","number":"10","teryt":"126101","code":"31-146","jednostka":"{Polska,małopolskie,Kraków,Kraków}","x":"567161.85","y":"244834.54","accuracy":"1","id":1}}}"""
    private val village = """{"type":"address","returned objects":1,"results":{"1":{"city":"Stara Wieś","street":null,"number":"5","code":"05-622","jednostka":"{Polska,mazowieckie,grójecki,\"Belsk Duży\"}","x":"623975.05","y":"439863.88","id":2}}}"""
    private val street = """{"type":"street","found objects":1,"results":{"1":{"street":"ulica Marszałkowska","city":"Warszawa","x":"637394.68","y":"486657.55","id":1,"jednostka":"{Warszawa,146501}"}}}"""
    private val cities = """{"type":"city","found objects":2,"results":{"1":{"city":"Ryczów","voivodeship":"małopolskie","county":"wadowicki","commune":"Spytkowice","x":"539262.7","y":"234796.54","id":1},"2":{"city":"Ryczów","voivodeship":"śląskie","county":"zawierciański","commune":"Ogrodzieniec","x":"542159.89","y":"284634.66","id":2}}}"""

    private class Fake(val answer: (String) -> String) : HttpText {
        val urls = mutableListOf<String>()
        override suspend fun get(url: String): String {
            val u = java.net.URLDecoder.decode(url, "UTF-8")
            urls += u
            return answer(u)
        }
    }

    private fun one(text: String) = (UugParser.parse(text) as UugResult.Found).places.single()

    @Test
    fun `adres, wieś bez ulic i ulica`() {
        val a = one(krakow)
        assertEquals("Długa 10, Kraków", a.title)
        assertEquals("31-146, gm. Kraków, pow. Kraków, woj. małopolskie", a.place)
        assertEquals(244834.54, a.x, 0.0) // X = północ
        assertEquals(50.0669731807666, a.position.latitude, 1e-6) // ta sama odpowiedź z srid=4326
        assertEquals(19.9387301280825, a.position.longitude, 1e-6)
        val v = one(village)
        assertEquals("Stara Wieś 5", v.title)
        assertEquals("Belsk Duży", v.commune)
        val s = one(street)
        assertEquals(UugKind.STREET, s.kind)
        assertEquals("ul. Marszałkowska, Warszawa", s.title)
        assertNull(s.commune)
    }

    @Test
    fun `brak wyników i zła odpowiedź`() {
        assertEquals(UugResult.NotFound, UugParser.parse(none))
        assertTrue(UugParser.parse("<html>502</html>") is UugResult.Failure)
    }

    @Test
    fun `zapis bez przecinka i z numerem lokalu`() = runTest {
        assertEquals(listOf("Kraków, Długa 10"), UugClient.addressVariants(" Kraków,  Długa 10 "))
        assertTrue("Nowy Sącz, Długa 5" in UugClient.addressVariants("Nowy Sącz Długa 5"))
        assertTrue("00-676 Warszawa, Marszałkowska 53" in UugClient.addressVariants("00-676 Warszawa Marszałkowska 53"))
        assertEquals(listOf("Ryczów"), UugClient.addressVariants("Ryczów"))
        // Numer łamany bywa prawdziwym numerem budynku — najpierw próbujemy go bez zmian.
        assertEquals(listOf("Kraków, Długa 10/2", "Kraków, Długa 10"), UugClient.addressVariants("Kraków, Długa 10/2"))
        val http = Fake { if (it.endsWith("address=Kraków, Długa 10")) krakow else none }
        assertTrue(UugClient(http).search("Kraków Długa 10 m. 3") is UugResult.Found)
    }

    @Test
    fun `najbliższy adres - kolejność wschód, północ`() = runTest {
        val http = Fake { krakow }
        UugClient(http).nearest(GeographicCoordinates(50.0669731807666, 19.9387301280825))
        assertTrue(http.urls.single(), Regex("location=POINT\\(567\\d{3}\\.\\d+ 244\\d{3}\\.\\d+\\)&srid=2180").containsMatchIn(http.urls.single()))
    }

    @Test
    fun `powiat po nazwie miejscowości i województwo po nazwie`() = runTest {
        val http = Fake { u ->
            when {
                "uug" in u -> cities
                "539262.7,234796.54" in u -> "0\n1218|powiat wadowicki|małopolskie|POLYGON((0 0,1 0,1 1,0 0))"
                "GetCountyByXY" in u -> "0\n2416|powiat zawierciański|śląskie|POLYGON((0 0,1 0,1 1,0 0))"
                else -> "0\n12|małopolskie|POLYGON((0 0,1 0,1 1,0 0))"
            }
        }
        val search = LocatorSearch(UldkClient(http), UugClient(http))
        val counties = search.search(UldkObjectType.COUNTY, "Ryczów") as UldkResult.Found
        assertEquals(listOf("1218", "2416"), counties.objects.map { it.id })
        http.urls.clear()
        assertTrue(search.search(UldkObjectType.VOIVODESHIP, "Malopolskie") is UldkResult.Found)
        assertTrue(http.urls.single(), "id=12&" in http.urls.single())
        assertEquals("28", LocatorSearch.voivodeshipCode("warmińsko mazurskie"))
        assertNull(LocatorSearch.voivodeshipCode("krakowskie"))
    }
}
