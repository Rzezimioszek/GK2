package com.wordpress.swiateklukasz.gk2.core.data.io

import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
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
 * - Projekt z państwowym układem ([coordinateSystem] ≠ null): współrzędne geograficzne WGS84
 *   [λ, φ, H] zgodnie z RFC 7946 (8 miejsc po przecinku ≈ 1 mm), bez pola `crs` — plik otworzy się
 *   poprawnie w każdym GIS-ie i na mapach internetowych.
 * - Układ lokalny: współrzędne płaskie [Y, X, H] (wschód, północ) — poza standardem, bo innych nie ma.
 */
object GeoJsonExporter {

    private val json = Json { prettyPrint = true }

    fun export(points: List<ExportPoint>, decimals: Int, coordinateSystem: CoordinateSystem? = null): String {
        fun rounded(v: Double) = JsonPrimitive(PointTextExporter.format(v, decimals).toBigDecimal())
        // Stopnie: 8 miejsc ≈ 1 mm (format współrzędnych płaskich ogranicza się do 6).
        fun degrees(v: Double) = JsonPrimitive(String.format(java.util.Locale.US, "%.8f", v).toBigDecimal())
        val collection = buildJsonObject {
            put("type", "FeatureCollection")
            putJsonArray("features") {
                points.forEach { p ->
                    addJsonObject {
                        put("type", "Feature")
                        putJsonObject("geometry") {
                            put("type", "Point")
                            putJsonArray("coordinates") {
                                if (coordinateSystem != null) {
                                    val g = coordinateSystem.toGeographic(Coordinates(p.x, p.y))
                                    add(degrees(g.longitude))
                                    add(degrees(g.latitude))
                                } else {
                                    add(rounded(p.y))
                                    add(rounded(p.x))
                                }
                                p.h?.let { add(rounded(it)) }
                            }
                        }
                        putJsonObject("properties") {
                            put("name", p.name)
                            if (coordinateSystem != null) {
                                // Oryginalne współrzędne płaskie — żeby nie tracić precyzji przy powrocie.
                                put("x", rounded(p.x))
                                put("y", rounded(p.y))
                                put("epsg", coordinateSystem.epsg)
                            }
                            p.code?.let { put("code", it) }
                        }
                    }
                }
            }
        }
        return json.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), collection) + "\n"
    }
}
