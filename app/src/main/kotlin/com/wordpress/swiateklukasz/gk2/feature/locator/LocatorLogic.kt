package com.wordpress.swiateklukasz.gk2.feature.locator

import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugKind
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugPlace
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.interiorPoint
import com.wordpress.swiateklukasz.gk2.core.geodesy.polygonMeasures
import com.wordpress.swiateklukasz.gk2.feature.map.isWithinSystem
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import kotlinx.serialization.Serializable
import java.net.URLEncoder

/** Czego szukamy: adres (UUG) albo obiekt ULDK. */
@Serializable
enum class LocatorKind(val label: String, val uldk: UldkObjectType?, val field: String, val example: String, val centreLabel: String = "") {
    ADDRESS("Adres", null, "Miejscowość, ulica i numer", "np. Kraków, Długa 10 lub Spytkowice, 10"),
    PARCEL("Działka", UldkObjectType.PARCEL, "Identyfikator albo obręb i numer", "np. Ryczów 844/34 lub 121806_2.0004.844/34", "Środek działki"),
    BUILDING("Budynek", UldkObjectType.BUILDING, "Identyfikator budynku", "np. 146510_8.0309.11_BUD", "Środek budynku"),
    REGION("Obręb", UldkObjectType.REGION, "Nazwa lub identyfikator", "np. Ryczów lub 121806_2.0004", "Środek obrębu"),
    COMMUNE("Gmina", UldkObjectType.COMMUNE, "Miejscowość lub identyfikator", "np. Spytkowice lub 121806_2"),
    COUNTY("Powiat", UldkObjectType.COUNTY, "Miejscowość lub identyfikator", "np. Wadowice lub 1218"),
    VOIVODESHIP("Województwo", UldkObjectType.VOIVODESHIP, "Nazwa lub identyfikator", "np. małopolskie lub 12"),
}

/** Znaleziony obiekt: adres z UUG albo obiekt ULDK z granicami. */
data class LocatorResult(
    val kind: LocatorKind,
    val title: String,
    val place: String,
    /** Identyfikator ULDK; null dla adresu. */
    val id: String?,
    val position: GeographicCoordinates?,
    val address: UugPlace? = null,
    val obj: UldkObject? = null,
    /** Pole [m²] liczone w PL-2000 — w PL-1992 byłoby mniejsze nawet o 0,14%. */
    val area: Double? = null,
) {
    companion object {
        fun of(p: UugPlace) = LocatorResult(LocatorKind.ADDRESS, p.title, p.place, null, p.position, address = p)

        /** Liczy punkt wewnątrz granic — wywoływać poza wątkiem głównym (województwo ma dziesiątki tysięcy punktów). */
        fun of(o: UldkObject): LocatorResult {
            val largest = o.polygons.maxByOrNull { rings -> rings.firstOrNull()?.let { polygonMeasures(it).getOrNull()?.area } ?: 0.0 }
            val inside = largest?.let(::interiorPoint) ?: o.outerVertices.firstOrNull()
            val position = inside?.let(o.system::toGeographic)
            val area = position?.let {
                val zone = CoordinateSystem.pl2000ZoneFor(it.longitude)
                o.copy(
                    polygons = o.polygons.map { rings -> rings.map { ring -> ring.map { c -> zone.fromGeographic(o.system.toGeographic(c)) } } },
                    system = zone,
                ).area
            }
            return LocatorResult(
                kind = LocatorKind.entries.first { it.uldk == o.type },
                title = o.title,
                place = listOf(o.commune, o.county, o.voivodeship).filter { it.isNotBlank() && !o.title.endsWith(it) }.joinToString(", "),
                id = o.id,
                position = position,
                obj = o,
                area = area,
            )
        }
    }
}

enum class TargetType(val label: String) {
    OBJECT("Obiekt"),
    NEAREST_ADDRESS("Najbliższy adres"),
    PICKED("Wskazane na mapie"),
}

/** Cel nawigacji i miejsce zapisywanego punktu. */
data class NavTarget(val type: TargetType, val position: GeographicCoordinates, val label: String)

/** Środek gminy, powiatu czy województwa ani środek ulicy/wsi nie jest celem dojazdu — wtedy trzeba wskazać miejsce na mapie. */
fun defaultTarget(r: LocatorResult): NavTarget? {
    val p = r.position ?: return null
    if (r.kind in listOf(LocatorKind.COMMUNE, LocatorKind.COUNTY, LocatorKind.VOIVODESHIP)) return null
    return NavTarget(TargetType.OBJECT, p, objectTargetLabel(r))
}

fun objectTargetLabel(r: LocatorResult): String = when {
    r.address?.kind == UugKind.ADDRESS -> "Adres"
    r.address?.kind == UugKind.STREET -> "Punkt na ulicy"
    r.address != null -> "Miejscowość"
    else -> r.kind.centreLabel
}

/** Wpis historii wyszukiwań; adres przechowujemy w całości, obiekty ULDK pobieramy ponownie po identyfikatorze. */
@Serializable
data class LocatorHistoryEntry(val kind: LocatorKind, val title: String, val place: String, val id: String? = null, val address: UugPlace? = null) {
    val key: String get() = "$kind|" + (id ?: "$title|$place")
}

fun LocatorResult.toHistory() = LocatorHistoryEntry(kind, title, place, id, address?.copy(distance = null))

/** Najnowszy wpis na początku, bez powtórzeń. */
fun List<LocatorHistoryEntry>.with(entry: LocatorHistoryEntry, limit: Int = 20): List<LocatorHistoryEntry> =
    (listOf(entry) + filter { it.key != entry.key }).take(limit)

/** Adresy przekazywane aplikacjom map (WGS84, kropka dziesiętna). */
object NavigationLinks {
    private fun pair(p: GeographicCoordinates) = "${formatFixed(p.latitude, 7)},${formatFixed(p.longitude, 7)}"

    /** Od razu nawigacja (Google Maps i zgodne). */
    fun turnByTurn(p: GeographicCoordinates) = "google.navigation:q=" + pair(p)

    /** Dowolna aplikacja map — miejsce z podpisem. */
    fun geo(p: GeographicCoordinates, label: String) =
        "geo:${pair(p)}?q=${pair(p)}(" + URLEncoder.encode(label.replace("(", "").replace(")", ""), "UTF-8").replace("+", "%20") + ")"

    /** Trasa w przeglądarce, gdy nie ma żadnej aplikacji map. */
    fun web(p: GeographicCoordinates) = "https://www.google.com/maps/dir/?api=1&destination=" + pair(p).replace(",", "%2C")
}

/** Wiersze współrzędnych: układ projektu (jeśli jest) albo właściwa strefa PL-2000, PL-1992 i WGS84. */
fun coordinateLines(p: GeographicCoordinates, projectSystem: CoordinateSystem?): List<Pair<String, String>> = buildList {
    val systems = listOf(projectSystem ?: CoordinateSystem.pl2000ZoneFor(p.longitude), CoordinateSystem.PL1992).distinct()
    systems.filter { isWithinSystem(p.latitude, p.longitude, it) }.forEach { s ->
        val c = s.fromGeographic(p)
        add(s.label to "X ${formatFixed(c.x, 2)}  Y ${formatFixed(c.y, 2)}")
    }
    add("WGS84" to "${formatFixed(p.latitude, 6)}, ${formatFixed(p.longitude, 6)}")
}

/** Tekst do skopiowania lub wysłania (SMS, e-mail). */
fun shareText(r: LocatorResult, target: NavTarget?, projectSystem: CoordinateSystem?): String = buildList {
    add(r.title)
    if (r.place.isNotBlank()) add(r.place)
    r.id?.let { add("Id: $it") }
    val p = target?.position ?: r.position
    if (p != null) {
        if (target != null && target.type != TargetType.OBJECT) add("${target.type.label}: ${target.label}")
        coordinateLines(p, projectSystem).forEach { (name, value) -> add("$name: $value") }
        add(NavigationLinks.web(p))
    }
}.joinToString("\n")
