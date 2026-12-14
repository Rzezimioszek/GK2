package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.feature.map.BaseMap
import com.wordpress.swiateklukasz.gk2.feature.map.MapSources
import com.wordpress.swiateklukasz.gk2.feature.map.attributionText
import com.wordpress.swiateklukasz.gk2.feature.map.boundsOf
import com.wordpress.swiateklukasz.gk2.feature.map.looksLikePoland
import com.wordpress.swiateklukasz.gk2.feature.map.orthophotoStyleJson
import com.wordpress.swiateklukasz.gk2.feature.map.pointsGeoJson
import com.wordpress.swiateklukasz.gk2.feature.map.isWithinSystem
import com.wordpress.swiateklukasz.gk2.feature.map.splitByPoland
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapLogicTest {

    private fun point(id: Long, name: String, x: Double, y: Double, control: Boolean = false) =
        Point(id, 1, name, x, y, null, null, control, PointOrigin.MANUAL, 0, 0)

    // R1 z Ryczowa: współrzędne PL-2000/7 wyliczone w pyproj z φ = 49,9933°, λ = 19,5253°.
    private val r1 = point(1, "R1", 5540717.590, 7394265.734, control = true)
    private val r3 = point(3, "R3", 5540572.305, 7394298.732)

    @Test
    fun `punkty jako GeoJSON w WGS84 z nazwą i rodzajem`() {
        val json = Json.parseToJsonElement(pointsGeoJson(listOf(r1, r3), CoordinateSystem.PL2000_7)).jsonObject
        val features = json.getValue("features").jsonArray
        assertEquals(2, features.size)
        val first = features[0].jsonObject
        val coords = first.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.map { it.jsonPrimitive.double }
        assertEquals(19.5253, coords[0], 1e-8)
        assertEquals(49.9933, coords[1], 1e-8)
        val props = first.getValue("properties").jsonObject
        assertEquals("R1", props.getValue("name").jsonPrimitive.content)
        assertTrue(props.getValue("control").jsonPrimitive.boolean)
        assertEquals(1.0, props.getValue("id").jsonPrimitive.double, 0.0)
    }

    @Test
    fun `zasięg punktów i kontrola, czy leżą w Polsce`() {
        val b = boundsOf(listOf(r1, r3), CoordinateSystem.PL2000_7)!!
        assertTrue(b.south < b.north && b.west < b.east)
        assertTrue(looksLikePoland(b))
        // Te same liczby w złym układzie (PL-1992) wypadają daleko poza Polską.
        assertFalse(looksLikePoland(boundsOf(listOf(r1), CoordinateSystem.PL1992)!!))
        assertNull(boundsOf(emptyList(), CoordinateSystem.PL2000_7))
    }

    @Test
    fun `punkt z innego układu jest pomijany, reszta zostaje na mapie`() {
        val transformed = point(9, "R4_T", 236266.432, 537562.357) // PL-1992 w projekcie PL-2000
        val (shown, outside) = splitByPoland(listOf(r1, r3, transformed), CoordinateSystem.PL2000_7)
        assertEquals(listOf("R1", "R3"), shown.map { it.name })
        assertEquals(listOf("R4_T"), outside.map { it.name })
    }

    @Test
    fun `pozycja GPS poza Polską lub poza strefą nie jest przeliczana`() {
        assertTrue(isWithinSystem(49.9933, 19.5253, CoordinateSystem.PL2000_7))
        assertTrue(isWithinSystem(49.9933, 19.5253, CoordinateSystem.PL1992))
        assertFalse(isWithinSystem(49.9933, 15.0, CoordinateSystem.PL2000_7)) // strefa 5, nie 7
        assertFalse(isWithinSystem(39.24, -123.15, CoordinateSystem.PL1992)) // emulator w Kalifornii
    }

    @Test
    fun `styl ortofotomapy - WMS GUGiK w EPSG 3857 i czcionki do etykiet`() {
        val style = Json.parseToJsonElement(orthophotoStyleJson()).jsonObject
        assertEquals(8.0, style.getValue("version").jsonPrimitive.double, 0.0)
        assertEquals(MapSources.GLYPHS, style.getValue("glyphs").jsonPrimitive.content)
        val tiles = style.getValue("sources").jsonObject.getValue("orto").jsonObject.getValue("tiles").jsonArray
        val url = tiles.single().jsonPrimitive.content
        assertTrue(url.contains("CRS=EPSG:3857") && url.contains("BBOX={bbox-epsg-3857}"))
        assertTrue(MapSources.PARCELS_WMS.contains("LAYERS=dzialki,numery_dzialek"))
    }

    @Test
    fun `podpis źródeł mapy zależy od warstw`() {
        assertEquals("© OpenStreetMap, OpenFreeMap", attributionText(BaseMap.STREETS, false))
        assertEquals("Ortofotomapa © GUGiK · Działki © GUGiK", attributionText(BaseMap.ORTHOPHOTO, true))
    }
}
