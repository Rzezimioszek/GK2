package com.wordpress.swiateklukasz.gk2.core.data.uldk

import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
enum class UugKind { ADDRESS, STREET, CITY }

/** Miejsce z UUG (adresy PRG). [x], [y] w PL-1992, konwencja aplikacji: X = północ, Y = wschód. */
@Serializable
data class UugPlace(
    val kind: UugKind,
    val city: String,
    val street: String? = null,
    val number: String? = null,
    val postalCode: String? = null,
    val voivodeship: String? = null,
    val county: String? = null,
    val commune: String? = null,
    val x: Double,
    val y: Double,
    /** Odległość od punktu zapytania [m] — tylko przy szukaniu po współrzędnych. */
    val distance: Double? = null,
) {
    val title: String
        get() = when (kind) {
            UugKind.ADDRESS -> if (street != null) "$street $number, $city" else "$city $number"
            UugKind.STREET -> "$street, $city"
            UugKind.CITY -> city
        }

    val place: String
        get() = listOfNotNull(
            postalCode,
            commune?.let { "gm. $it" },
            county?.let { "pow. $it" },
            voivodeship?.let { "woj. $it" },
        ).joinToString(", ")

    val position: GeographicCoordinates get() = CoordinateSystem.PL1992.toGeographic(Coordinates(x, y))
}

sealed interface UugResult {
    data class Found(val places: List<UugPlace>) : UugResult
    data object NotFound : UugResult
    data class Failure(val message: String) : UugResult
}

object UugParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): UugResult {
        val root = runCatching { json.parseToJsonElement(text) as JsonObject }.getOrNull()
            ?: return UugResult.Failure("Niezrozumiała odpowiedź usługi UUG")
        val kind = when (root.text("type")) {
            "street" -> UugKind.STREET
            "city" -> UugKind.CITY
            else -> UugKind.ADDRESS
        }
        val results = root["results"] as? JsonObject ?: return UugResult.NotFound
        val places = results.values.mapNotNull { (it as? JsonObject)?.let { o -> place(o, kind) } }
        return if (places.isEmpty()) UugResult.NotFound else UugResult.Found(places)
    }

    private fun place(o: JsonObject, kind: UugKind): UugPlace? {
        val city = o.text("city") ?: return null
        val street = o.text("street")?.let { if (it.startsWith("ulica ")) "ul. " + it.removePrefix("ulica ") else it }
        val number = o.text("number")
        if (kind == UugKind.ADDRESS && number == null || kind == UugKind.STREET && street == null) return null
        val units = units(o.text("jednostka"))
        return UugPlace(
            kind = kind,
            city = city,
            street = street,
            number = number,
            postalCode = o.text("code"),
            voivodeship = o.text("voivodeship") ?: units.getOrNull(0),
            county = o.text("county") ?: units.getOrNull(1),
            commune = o.text("commune") ?: units.getOrNull(2),
            // UUG podaje x = wschód, y = północ.
            x = o.text("y")?.toDoubleOrNull() ?: return null,
            y = o.text("x")?.toDoubleOrNull() ?: return null,
            distance = o.text("distance")?.toDoubleOrNull(),
        )
    }

    private fun JsonObject.text(key: String): String? =
        runCatching { get(key)?.jsonPrimitive?.contentOrNull }.getOrNull()?.trim()?.ifEmpty { null }

    /** „{Polska,mazowieckie,grójecki,"Belsk Duży"}” → [mazowieckie, grójecki, Belsk Duży]; inny układ pól → pusta lista. */
    private fun units(text: String?): List<String> {
        val parts = text?.removeSurrounding("{", "}")?.split(',')?.map { it.trim().trim('"') } ?: return emptyList()
        return if (parts.size == 4 && parts[0] == "Polska") parts.drop(1) else emptyList()
    }
}

/** Klient Usługi Uniwersalnego Geokodowania GUGiK (https://services.gugik.gov.pl/uug/). */
@Singleton
class UugClient @Inject constructor(private val http: HttpText) {

    /** Adres „miejscowość, ulica numer”, ulica albo sama miejscowość. */
    suspend fun search(address: String): UugResult {
        var last: UugResult = UugResult.NotFound
        for (variant in addressVariants(address)) {
            last = call("GetAddress", "address" to variant)
            if (last !is UugResult.NotFound) return last
        }
        return last
    }

    /** Najbliższy adres w promieniu 100 m (ograniczenie usługi). */
    suspend fun nearest(position: GeographicCoordinates): UugResult {
        val c = CoordinateSystem.PL1992.fromGeographic(position)
        return call("GetAddressReverse", "location" to "POINT(${c.y} ${c.x})", "srid" to "2180")
    }

    private suspend fun call(request: String, vararg params: Pair<String, String>): UugResult = try {
        val query = (listOf("request" to request) + params)
            .joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8").replace("+", "%20") }
        UugParser.parse(http.get("$BASE_URL?$query"))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        UugResult.Failure("Brak połączenia z usługą UUG (${e.message ?: e.javaClass.simpleName})")
    }

    companion object {
        const val BASE_URL = "https://services.gugik.gov.pl/uug/"
        const val ATTRIBUTION = "UUG © GUGiK"

        /**
         * Usługa wymaga przecinka po miejscowości i nie zna numerów lokali. Zapis użytkownika próbujemy
         * najpierw bez zmian, potem z przecinkiem po 1–3 pierwszych słowach i bez numeru lokalu.
         */
        fun addressVariants(address: String): List<String> {
            val q = address.trim().replace(Regex("\\s+"), " ")
            if (q.isEmpty()) return emptyList()
            val spellings = buildList {
                add(q)
                if (',' !in q && q.any(Char::isDigit)) {
                    val words = q.split(' ')
                    val start = if (words[0].matches(Regex("\\d{2}-\\d{3}"))) 2 else 1
                    for (n in start..minOf(start + 2, words.size - 1)) {
                        add(words.take(n).joinToString(" ") + ", " + words.drop(n).joinToString(" "))
                    }
                }
            }
            val flat = Regex("^(.*\\d+\\s?[A-Za-z]?)\\s*(/|m\\.?|lok\\.?)\\s*\\d+[A-Za-z]?$")
            return (spellings + spellings.mapNotNull { flat.find(it)?.groupValues?.get(1)?.trim() }).distinct()
        }
    }
}
