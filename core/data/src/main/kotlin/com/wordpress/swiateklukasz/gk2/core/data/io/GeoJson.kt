package com.wordpress.swiateklukasz.gk2.core.data.io

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Eksport punktów do GeoJSON.
 *
 * Uwaga: RFC 7946 zakłada współrzędne geograficzne WGS84. Aplikacja liczy w układach płaskich
 * (PL-2000, lokalne) i nie przelicza ich (to przyjdzie w fazie 5), dlatego zapisujemy
 * współrzędne płaskie w kolejności GeoJSON [wschód, północ] = [Y, X] oraz — gdy podano [epsg] —
 * informację o układzie w nieoficjalnym polu `crs` (rozumie je QGIS i GDAL).
 */
object GeoJsonExporter {

    private val json = Json { prettyPrint = true }

    fun export(points: List<ExportPoint>, decimals: Int, epsg: Int? = null): String {
        fun rounded(v: Double) = JsonPrimitive(PointTextExporter.format(v, decimals).toBigDecimal())
        val collection = buildJsonObject {
            put("type", "FeatureCollection")
            if (epsg != null) {
                putJsonObject("crs") {
                    put("type", "name")
                    putJsonObject("properties") { put("name", "urn:ogc:def:crs:EPSG::$epsg") }
                }
            }
            putJsonArray("features") {
                points.forEach { p ->
                    addJsonObject {
                        put("type", "Feature")
                        putJsonObject("geometry") {
                            put("type", "Point")
                            putJsonArray("coordinates") {
                                add(rounded(p.y))
                                add(rounded(p.x))
                                p.h?.let { add(rounded(it)) }
                            }
                        }
                        putJsonObject("properties") {
                            put("name", p.name)
                            p.code?.let { put("code", it) }
                        }
                    }
                }
            }
        }
        return json.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), collection) + "\n"
    }
}
