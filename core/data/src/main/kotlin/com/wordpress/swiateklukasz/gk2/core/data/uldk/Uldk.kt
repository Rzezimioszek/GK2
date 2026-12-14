package com.wordpress.swiateklukasz.gk2.core.data.uldk

import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.polygonMeasures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rodzaje obiektów usługi ULDK (GUGiK): działki i budynki z EGiB, jednostki PRG.
 * Dokumentacja: https://uldk.gugik.gov.pl/
 */
enum class UldkObjectType(
    val label: String,
    internal val byId: String,
    internal val byXy: String,
    internal val fields: List<String>,
) {
    PARCEL("Działka", "GetParcelByIdOrNr", "GetParcelByXY", listOf("id", "voivodeship", "county", "commune", "region", "parcel")),
    BUILDING("Budynek", "GetBuildingById", "GetBuildingByXY", listOf("id", "function", "voivodeship", "county", "commune", "region")),
    REGION("Obręb", "GetRegionByNameOrId", "GetRegionByXY", listOf("id", "region", "commune", "county", "voivodeship")),
    COMMUNE("Gmina", "GetCommuneById", "GetCommuneByXY", listOf("id", "commune", "county", "voivodeship")),
    COUNTY("Powiat", "GetCountyById", "GetCountyByXY", listOf("id", "county", "voivodeship")),
    VOIVODESHIP("Województwo", "GetVoivodeshipById", "GetVoivodeshipByXY", listOf("id", "voivodeship")),
    ;

    /** Przykład zapytania do podpowiedzi w polu wyszukiwania. */
    val example: String
        get() = when (this) {
            PARCEL -> "121806_2.0004.844/34 lub Ryczów 844/34"
            BUILDING -> "146510_8.0309.11_BUD"
            REGION -> "121806_2.0004 lub Ryczów"
            COMMUNE -> "121806_2"
            COUNTY -> "1218"
            VOIVODESHIP -> "12"
        }
}

/**
 * Obiekt z ULDK. [rings] — pierścienie wielokątów (pierwszy zewnętrzny) we współrzędnych płaskich
 * układu [system] w konwencji X = północ, Y = wschód (ULDK w WKT podaje wschód, północ).
 */
data class UldkObject(
    val type: UldkObjectType,
    val id: String,
    val attributes: Map<String, String>,
    val polygons: List<List<List<Coordinates>>>,
    val system: CoordinateSystem,
) {
    val voivodeship get() = attributes["voivodeship"].orEmpty()
    val county get() = attributes["county"].orEmpty()
    val commune get() = attributes["commune"].orEmpty()
    val region get() = attributes["region"].orEmpty()
    val parcel get() = attributes["parcel"].orEmpty()
    val function get() = attributes["function"].orEmpty()

    /** Krótka nazwa: numer działki z obrębem, nazwa jednostki albo identyfikator. */
    val title: String
        get() = when (type) {
            UldkObjectType.PARCEL -> listOf("Działka ${parcel.ifEmpty { id.substringAfterLast('.') }}", region).filter { it.isNotBlank() }.joinToString(", ")
            UldkObjectType.BUILDING -> "Budynek ${id.substringAfterLast('.').removeSuffix("_BUD")}"
            UldkObjectType.REGION -> "Obręb ${region.ifEmpty { id }}"
            UldkObjectType.COMMUNE -> "Gmina ${commune.ifEmpty { id }}"
            UldkObjectType.COUNTY -> county.ifEmpty { "Powiat $id" }
            UldkObjectType.VOIVODESHIP -> "Województwo ${voivodeship.ifEmpty { id }}"
        }

    /** Pole [m²]: zewnętrzne pierścienie minus otwory (metoda Gaussa). */
    val area: Double
        get() = polygons.sumOf { rings ->
            rings.mapIndexed { i, ring ->
                val a = polygonMeasures(ring).getOrNull()?.area ?: 0.0
                if (i == 0) a else -a
            }.sum()
        }

    /** Punkty załamania granicy (pierścień zewnętrzny pierwszego wielokąta, bez powtórzonego końca). */
    val outerVertices: List<Coordinates>
        get() = polygons.firstOrNull()?.firstOrNull().orEmpty()
}

sealed interface UldkResult {
    data class Found(val objects: List<UldkObject>) : UldkResult
    data class NotFound(val message: String) : UldkResult
    data class Failure(val message: String) : UldkResult
}

/** Punkt przyciągnięty do najbliższego załamania granicy działki ([distance] — przesunięcie [m]). */
data class SnappedPoint(val point: Coordinates, val distance: Double)

/** Parsowanie odpowiedzi ULDK (tekst: linia statusu, potem rekordy rozdzielone „|”). */
object UldkParser {

    fun parse(
        text: String,
        type: UldkObjectType,
        fields: List<String>,
        system: CoordinateSystem,
        countLine: Boolean,
    ): UldkResult {
        val lines = text.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return UldkResult.Failure("Pusta odpowiedź usługi ULDK")
        val status = lines.first()
        if (status.startsWith("-1")) return UldkResult.NotFound(status.removePrefix("-1").trim().ifEmpty { "brak wyników" })
        val first = status.toIntOrNull() ?: return UldkResult.Failure(status)
        if (countLine && first == 0) return UldkResult.NotFound("brak wyników")
        if (!countLine && first != 0) return UldkResult.Failure(status)
        val objects = lines.drop(1).mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < fields.size) return@mapNotNull null
            val attrs = fields.zip(parts).toMap()
            val wkt = attrs["geom_wkt"]
            UldkObject(
                type = type,
                id = attrs["id"].orEmpty(),
                attributes = attrs - "geom_wkt",
                polygons = wkt?.let(Wkt::polygons).orEmpty(),
                system = system,
            )
        }
        return if (objects.isEmpty()) UldkResult.NotFound("brak wyników") else UldkResult.Found(objects)
    }

    /** SnapToPoint: „0”, „POINT(e n)”, odległość. */
    fun parseSnap(text: String): SnappedPoint? {
        val lines = text.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size < 3 || lines[0] != "0") return null
        val point = Wkt.points(lines[1]).firstOrNull() ?: return null
        return SnappedPoint(point, lines[2].toDoubleOrNull() ?: return null)
    }
}

/** Minimalny parser WKT (POLYGON, MULTIPOLYGON, POINT) z ULDK; zamiana kolejności osi na X=N, Y=E. */
object Wkt {
    private val numberPair = Regex("(-?\\d+(?:\\.\\d+)?)\\s+(-?\\d+(?:\\.\\d+)?)")

    private fun ring(text: String): List<Coordinates> {
        val pts = numberPair.findAll(text).map { m ->
            val (e, n) = m.destructured
            Coordinates(n.toDouble(), e.toDouble())
        }.toList()
        // WKT powtarza pierwszy punkt na końcu — punkty załamania bez duplikatu.
        return if (pts.size > 1 && pts.first() == pts.last()) pts.dropLast(1) else pts
    }

    fun polygons(wkt: String): List<List<List<Coordinates>>> {
        val body = wkt.substringAfter(';').trim()
        return when {
            body.startsWith("MULTIPOLYGON", ignoreCase = true) ->
                body.substringAfter("(").substringBeforeLast(")")
                    .split(Regex("\\)\\)\\s*,\\s*\\(\\(")).map { poly ->
                        poly.split(Regex("\\)\\s*,\\s*\\(")).map(::ring)
                    }
            body.startsWith("POLYGON", ignoreCase = true) ->
                listOf(body.substringAfter("(").substringBeforeLast(")").split(Regex("\\)\\s*,\\s*\\(")).map(::ring))
            else -> emptyList()
        }
    }

    fun points(wkt: String): List<Coordinates> = numberPair.findAll(wkt.substringAfter(';')).map { m ->
        val (e, n) = m.destructured
        Coordinates(n.toDouble(), e.toDouble())
    }.toList()
}

/** Pobieranie tekstu z adresu — podmieniane w testach. */
fun interface HttpText {
    suspend fun get(url: String): String
}

class DefaultHttpText @Inject constructor() : HttpText {
    override suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000 // wyszukiwanie po nazwie obrębu obsługują wszystkie powiaty — bywa wolne
        connection.setRequestProperty("User-Agent", "GK2-Geodezyjny-Kalkulator/2.0 (Android)")
        try {
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            stream?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
        } finally {
            connection.disconnect()
        }
    }
}

/** Klient usługi ULDK. Geometrie w układzie projektu (EPSG 2176–2180). */
@Singleton
class UldkClient @Inject constructor(private val http: HttpText) {

    private fun url(params: List<Pair<String, String>>) =
        BASE_URL + "?" + params.joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8").replace("+", "%20") }

    private suspend fun call(type: UldkObjectType, request: String, key: String, value: String, system: CoordinateSystem, countLine: Boolean): UldkResult {
        val fields = type.fields + "geom_wkt"
        return runCatching {
            val text = http.get(url(listOf("request" to request, key to value, "result" to fields.joinToString(","), "srid" to system.epsg.toString())))
            UldkParser.parse(text, type, fields, system, countLine)
        }.getOrElse { UldkResult.Failure("Brak połączenia z usługą ULDK (${it.message ?: it.javaClass.simpleName})") }
    }

    /** Wyszukiwanie po identyfikatorze (działka: także „obręb numer”, obręb: także nazwa). */
    suspend fun search(type: UldkObjectType, query: String, system: CoordinateSystem): UldkResult {
        val q = query.trim()
        if (q.isEmpty()) return UldkResult.NotFound("Podaj identyfikator")
        val countLine = type == UldkObjectType.PARCEL // GetParcelByIdOrNr: 1. linia = liczba wyników
        return call(type, type.byId, "id", q, system, countLine)
    }

    /** Obiekt zawierający punkt [point] (współrzędne płaskie układu [system]). */
    suspend fun at(type: UldkObjectType, point: Coordinates, system: CoordinateSystem): UldkResult =
        call(type, type.byXy, "xy", "${point.y},${point.x},${system.epsg}", system, countLine = false)

    /**
     * Najbliższy punkt załamania granicy działki w promieniu [radius] m.
     * Usługa przyjmuje tu tylko PL-1992 — przeliczamy tam i z powrotem przez WGS84.
     */
    suspend fun snap(point: Coordinates, system: CoordinateSystem, radius: Double): SnappedPoint? = runCatching {
        val pl1992 = CoordinateSystem.PL1992
        val p92 = if (system == pl1992) point else pl1992.fromGeographic(system.toGeographic(point))
        val text = http.get(url(listOf("request" to "SnapToPoint", "xy" to "${p92.y},${p92.x}", "radius" to radius.toString(), "result" to "geom_wkt")))
        val snapped = UldkParser.parseSnap(text) ?: return@runCatching null
        val back = if (system == pl1992) snapped.point else system.fromGeographic(pl1992.toGeographic(snapped.point))
        snapped.copy(point = back)
    }.getOrNull()

    companion object {
        const val BASE_URL = "https://uldk.gugik.gov.pl/"
        const val ATTRIBUTION = "ULDK © GUGiK"
    }
}
