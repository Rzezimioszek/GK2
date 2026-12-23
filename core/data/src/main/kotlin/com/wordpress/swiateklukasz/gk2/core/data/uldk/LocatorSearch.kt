package com.wordpress.swiateklukasz.gk2.core.data.uldk

import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wyszukiwanie obiektów ULDK niezależne od projektu (geometrie w PL-1992).
 * ULDK zna gminy, powiaty i województwa tylko po kodzie TERYT — nazwy rozwiązujemy tutaj.
 */
@Singleton
class LocatorSearch @Inject constructor(private val uldk: UldkClient, private val uug: UugClient) {

    suspend fun search(type: UldkObjectType, query: String): UldkResult {
        val q = query.trim()
        val byName = q.isNotEmpty() && !q.first().isDigit()
        return when {
            byName && type == UldkObjectType.VOIVODESHIP -> {
                val code = voivodeshipCode(q) ?: return UldkResult.NotFound("brak województwa „$q”")
                uldk.search(type, code, SYSTEM)
            }
            byName && (type == UldkObjectType.COMMUNE || type == UldkObjectType.COUNTY) -> byTown(type, q)
            else -> uldk.search(type, q, SYSTEM)
        }
    }

    suspend fun at(type: UldkObjectType, position: GeographicCoordinates): UldkResult =
        uldk.at(type, SYSTEM.fromGeographic(position), SYSTEM)

    /** Gmina lub powiat po nazwie miejscowości: współrzędne z UUG → jednostka w tym punkcie z ULDK. */
    private suspend fun byTown(type: UldkObjectType, town: String): UldkResult {
        val places = when (val r = uug.search(town)) {
            is UugResult.Failure -> return UldkResult.Failure(r.message)
            UugResult.NotFound -> return UldkResult.NotFound("brak miejscowości „$town”")
            is UugResult.Found -> r.places
        }
        // „Spytkowice” jako gmina: najpierw miejscowości, od których gmina bierze nazwę.
        val seats = places.filter { type == UldkObjectType.COMMUNE && it.commune.equals(town, ignoreCase = true) }
        val candidates = seats.ifEmpty { places }
            .distinctBy { listOf(it.voivodeship, it.county, if (type == UldkObjectType.COMMUNE) it.commune else null) }
            .take(MAX_UNITS)
        val found = LinkedHashMap<String, UldkObject>()
        var last: UldkResult = UldkResult.NotFound("brak wyników")
        for (p in candidates) {
            last = uldk.at(type, Coordinates(p.x, p.y), SYSTEM)
            (last as? UldkResult.Found)?.objects?.forEach { found[it.id] = it }
        }
        return if (found.isEmpty()) last else UldkResult.Found(found.values.toList())
    }

    companion object {
        val SYSTEM = CoordinateSystem.PL1992
        private const val MAX_UNITS = 6

        private val voivodeships = mapOf(
            "dolnośląskie" to "02", "kujawsko-pomorskie" to "04", "lubelskie" to "06", "lubuskie" to "08",
            "łódzkie" to "10", "małopolskie" to "12", "mazowieckie" to "14", "opolskie" to "16",
            "podkarpackie" to "18", "podlaskie" to "20", "pomorskie" to "22", "śląskie" to "24",
            "świętokrzyskie" to "26", "warmińsko-mazurskie" to "28", "wielkopolskie" to "30", "zachodniopomorskie" to "32",
        )

        private fun plain(s: String) = s.lowercase().map { c ->
            val i = "ąćęłńóśźż".indexOf(c)
            if (i >= 0) "acelnoszz"[i] else c
        }.joinToString("")

        /** Kod TERYT województwa po nazwie (bez polskich znaków też). */
        fun voivodeshipCode(name: String): String? {
            val n = plain(name.trim()).replace(' ', '-')
            return voivodeships.entries.firstOrNull { plain(it.key) == n }?.value
        }
    }
}
