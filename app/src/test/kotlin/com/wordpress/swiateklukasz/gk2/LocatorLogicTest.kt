package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugKind
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugPlace
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.locator.LocatorHistoryEntry
import com.wordpress.swiateklukasz.gk2.feature.locator.LocatorResult
import com.wordpress.swiateklukasz.gk2.feature.locator.NavTarget
import com.wordpress.swiateklukasz.gk2.feature.locator.NavigationLinks
import com.wordpress.swiateklukasz.gk2.feature.locator.TargetType
import com.wordpress.swiateklukasz.gk2.feature.locator.coordinateLines
import com.wordpress.swiateklukasz.gk2.feature.locator.defaultTarget
import com.wordpress.swiateklukasz.gk2.feature.locator.shareText
import com.wordpress.swiateklukasz.gk2.feature.locator.toHistory
import com.wordpress.swiateklukasz.gk2.feature.locator.with
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocatorLogicTest {
    private val p = GeographicCoordinates(50.0669731, 19.9387301)
    private val address = UugPlace(UugKind.ADDRESS, "Kraków", "Długa", "10", "31-146", "małopolskie", "Kraków", "Kraków", 244834.54, 567161.85, 12.0)

    private fun obj(type: UldkObjectType, vararg polygons: List<Coordinates>) = UldkObject(
        type, "121806_2.0004.1", mapOf("region" to "Ryczów", "parcel" to "1", "commune" to "Spytkowice"),
        polygons.map { listOf(it) }, CoordinateSystem.PL1992,
    )
    private fun square(x: Double, y: Double, a: Double) = listOf(Coordinates(x, y), Coordinates(x, y + a), Coordinates(x + a, y + a), Coordinates(x + a, y))

    @Test fun links() {
        assertEquals("google.navigation:q=50.0669731,19.9387301", NavigationLinks.turnByTurn(p))
        assertEquals("geo:50.0669731,19.9387301?q=50.0669731,19.9387301(D%C5%82uga%2010)", NavigationLinks.geo(p, "Długa (10)"))
        assertEquals("https://www.google.com/maps/dir/?api=1&destination=50.0669731%2C19.9387301", NavigationLinks.web(p))
    }

    @Test fun parcelTargetInsideLargestPart() {
        val r = LocatorResult.of(obj(UldkObjectType.PARCEL, square(234000.0, 539000.0, 10.0), square(234100.0, 539100.0, 100.0)))
        val t = defaultTarget(r)!!
        val c = CoordinateSystem.PL1992.fromGeographic(t.position)
        assertEquals(234150.0, c.x, 2.0)
        assertEquals(539150.0, c.y, 2.0)
        assertEquals("Środek działki", t.label)
        // 10 100 m² w PL-1992 to ok. 0,14% więcej w PL-2000 i w terenie (na południku osiowym skala 0,9993).
        assertEquals(10_100 / (0.9993 * 0.9993), r.area!!, 6.0)
    }

    @Test fun largeUnitsNeedPickedTarget() {
        assertNull(defaultTarget(LocatorResult.of(obj(UldkObjectType.COMMUNE, square(234000.0, 539000.0, 9000.0)))))
        assertNull(LocatorResult.of(obj(UldkObjectType.PARCEL)).position) // brak geometrii
    }

    @Test fun coordinates() {
        assertEquals(listOf("PL-2000 strefa 7 (21°E)", "PL-1992", "WGS84"), coordinateLines(p, null).map { it.first })
        assertEquals(listOf("PL-1992", "WGS84"), coordinateLines(p, CoordinateSystem.PL1992).map { it.first })
        assertEquals("X 244834.54  Y 567161.85", coordinateLines(address.position, null)[1].second)
        // Projekt w odległej strefie: bez bezużytecznych X, Y.
        assertEquals(listOf("PL-1992", "WGS84"), coordinateLines(p, CoordinateSystem.PL2000_5).map { it.first })
    }

    @Test fun shareAndHistory() {
        val r = LocatorResult.of(address)
        val text = shareText(r, NavTarget(TargetType.PICKED, p, r.title), null)
        assertTrue(text, text.startsWith("Długa 10, Kraków\n31-146") && "Wskazane na mapie" in text && "destination=50.0669731" in text)
        val entry = r.toHistory()
        assertNull(entry.address!!.distance)
        val list = List(25) { LocatorHistoryEntry(r.kind, "t$it", "") }.fold(emptyList<LocatorHistoryEntry>()) { l, e -> l.with(e) }.with(entry).with(entry)
        assertEquals(20, list.size)
        assertEquals(1, list.count { it == entry })
        assertEquals(list, Json.decodeFromString<List<LocatorHistoryEntry>>(Json.encodeToString(list)))
    }
}
