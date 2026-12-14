package com.wordpress.swiateklukasz.gk2.feature.map

import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Podkłady mapy. */
enum class BaseMap(val label: String) {
    STREETS("Mapa"),
    ORTHOPHOTO("Ortofotomapa"),
}

/** Adresy usług — w jednym miejscu, żeby łatwo je podmienić, gdy dostawca zmieni adres. */
object MapSources {
    /** Styl wektorowy OpenFreeMap (dane © OpenStreetMap), bez klucza API. */
    const val STREETS_STYLE = "https://tiles.openfreemap.org/styles/liberty"

    /** Czcionki do etykiet punktów (format MapLibre glyphs). */
    const val GLYPHS = "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf"
    const val LABEL_FONT = "Noto Sans Regular"

    /** Ortofotomapa standardowej rozdzielczości — WMS GUGiK w EPSG:3857. */
    const val ORTHOPHOTO_WMS =
        "https://mapy.geoportal.gov.pl/wss/service/PZGIK/ORTO/WMS/StandardResolution?SERVICE=WMS&REQUEST=GetMap" +
            "&VERSION=1.3.0&LAYERS=Raster&STYLES=&CRS=EPSG:3857&BBOX={bbox-epsg-3857}&WIDTH=256&HEIGHT=256&FORMAT=image/jpeg"

    /** Działki ewidencyjne z numerami — Krajowa Integracja Ewidencji Gruntów (GUGiK). */
    const val PARCELS_WMS =
        "https://integracja.gugik.gov.pl/cgi-bin/KrajowaIntegracjaEwidencjiGruntow?SERVICE=WMS&REQUEST=GetMap" +
            "&VERSION=1.3.0&LAYERS=dzialki,numery_dzialek&STYLES=&CRS=EPSG:3857&BBOX={bbox-epsg-3857}" +
            "&WIDTH=512&HEIGHT=512&FORMAT=image/png&TRANSPARENT=TRUE"

    /** Działki są czytelne dopiero z bliska; wcześniej serwer i tak nic nie pokazuje. */
    const val PARCELS_MIN_ZOOM = 15f
}

/** Styl z samą ortofotomapą (MapLibre style spec v8). */
fun orthophotoStyleJson(): String = buildJsonObject {
    put("version", 8)
    put("glyphs", MapSources.GLYPHS)
    putJsonObject("sources") {
        putJsonObject("orto") {
            put("type", "raster")
            putJsonArray("tiles") { add(MapSources.ORTHOPHOTO_WMS) }
            put("tileSize", 256)
            put("maxzoom", 20)
            put("attribution", "Ortofotomapa © GUGiK")
        }
    }
    putJsonArray("layers") {
        addJsonObject {
            put("id", "background")
            put("type", "background")
            putJsonObject("paint") { put("background-color", "#d9d9d9") }
        }
        addJsonObject {
            put("id", "orto")
            put("type", "raster")
            put("source", "orto")
        }
    }
}.toString()

/** Punkty projektu jako GeoJSON (WGS84) dla warstwy mapy. */
fun pointsGeoJson(points: List<Point>, system: CoordinateSystem): String = buildJsonObject {
    put("type", "FeatureCollection")
    putJsonArray("features") {
        points.forEach { p ->
            val g = system.toGeographic(Coordinates(p.x, p.y))
            addJsonObject {
                put("type", "Feature")
                put("id", p.id)
                putJsonObject("geometry") {
                    put("type", "Point")
                    putJsonArray("coordinates") {
                        add(g.longitude)
                        add(g.latitude)
                    }
                }
                putJsonObject("properties") {
                    put("id", p.id)
                    put("name", p.name)
                    put("control", p.isControl)
                }
            }
        }
    }
}.toString()

/** Zasięg punktów (do wycentrowania mapy): min/max szerokości i długości. */
data class GeoBounds(val south: Double, val west: Double, val north: Double, val east: Double)

fun boundsOf(points: List<Point>, system: CoordinateSystem): GeoBounds? {
    if (points.isEmpty()) return null
    val geo = points.map { system.toGeographic(Coordinates(it.x, it.y)) }
    return GeoBounds(geo.minOf { it.latitude }, geo.minOf { it.longitude }, geo.maxOf { it.latitude }, geo.maxOf { it.longitude })
}

/**
 * Podział punktów na leżące w okolicach Polski i pozostałe (np. punkt z innego układu w tym samym
 * projekcie, po transformacji). Mapa pokazuje pierwsze i ostrzega o drugich.
 */
fun splitByPoland(points: List<Point>, system: CoordinateSystem): Pair<List<Point>, List<Point>> =
    points.partition { p ->
        val g = system.toGeographic(Coordinates(p.x, p.y))
        g.latitude in 48.5..55.5 && g.longitude in 13.5..24.8
    }

/** Czy punkty w ogóle leżą w okolicach Polski — chroni przed mapą „w oceanie” przy złym układzie. */
fun looksLikePoland(bounds: GeoBounds): Boolean =
    bounds.south > 48.5 && bounds.north < 55.5 && bounds.west > 13.5 && bounds.east < 24.8


/**
 * Czy pozycję da się sensownie wyrazić w układzie: musi leżeć w Polsce, a dla PL-2000 także
 * w pasie swojej strefy (±2° od południka osiowego — strefy mają 3°, zostawiamy zapas na granice).
 */
fun isWithinSystem(latitude: Double, longitude: Double, system: CoordinateSystem): Boolean {
    val inPoland = latitude in 48.5..55.5 && longitude in 13.5..24.8
    if (!inPoland) return false
    return system == CoordinateSystem.PL1992 || kotlin.math.abs(longitude - system.centralMeridianDegrees) <= 2.0
}

/** Obrys obiektu z ULDK (wielokąty z otworami) jako GeoJSON w WGS84. */
fun uldkGeoJson(obj: com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject): String = buildJsonObject {
    put("type", "FeatureCollection")
    putJsonArray("features") {
        addJsonObject {
            put("type", "Feature")
            putJsonObject("geometry") {
                put("type", "MultiPolygon")
                putJsonArray("coordinates") {
                    obj.polygons.forEach { rings ->
                        addJsonArray {
                            rings.forEach { ring ->
                                addJsonArray {
                                    (ring + ring.take(1)).forEach { c ->
                                        val g = obj.system.toGeographic(c)
                                        addJsonArray { add(g.longitude); add(g.latitude) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            putJsonObject("properties") { put("id", obj.id) }
        }
    }
}.toString()

/** Zasięg obiektu ULDK do ustawienia kamery. */
fun boundsOf(obj: com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject): GeoBounds? {
    val all = obj.polygons.flatten().flatten()
    if (all.isEmpty()) return null
    val geo = all.map { obj.system.toGeographic(it) }
    return GeoBounds(geo.minOf { it.latitude }, geo.minOf { it.longitude }, geo.maxOf { it.latitude }, geo.maxOf { it.longitude })
}
