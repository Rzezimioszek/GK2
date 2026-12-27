package com.wordpress.swiateklukasz.gk2.feature.calc

import android.content.Context
import androidx.core.content.edit
import com.wordpress.swiateklukasz.gk2.core.data.calc.HeightSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.IntermediateReading
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.LevelingLogStation
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.ui.parseNumber
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs

/** Dziennik w trakcie wypełniania — teksty z pól, dokładnie jak wpisane. */
@Serializable
data class LevelingDraft(
    val startId: Long? = null,
    val endId: Long? = null,
    val millimetres: Boolean = true,
    val twoSetups: Boolean = false,
    val length: String = "",
    val tolerance: String = "20",
    val setupTolerance: String = "4",
    val stations: List<DraftStation> = listOf(DraftStation("PP1")),
) {
    val isBlank: Boolean get() = startId == null && endId == null && stations.all { it.isBlank }

    fun reading(text: String): Double? = parseNumber(text)?.let { if (millimetres) it / 1000 else it }

    fun updateStation(i: Int, change: (DraftStation) -> DraftStation) = copy(stations = stations.mapIndexed { j, s -> if (i == j) change(s) else s })

    /** Nowe stanowisko z kolejną wolną nazwą punktu przejściowego. */
    fun addStation(): LevelingDraft {
        val used = stations.mapTo(HashSet()) { it.fore }
        val name = generateSequence(stations.size + 1) { it + 1 }.map { "PP$it" }.first { it !in used }
        return copy(stations = stations + DraftStation(name))
    }

    /** Zmiana jednostki przelicza wpisane odczyty. */
    fun withUnit(mm: Boolean): LevelingDraft {
        if (mm == millimetres) return this
        fun convert(text: String): String {
            val v = text.trim().replace(',', '.').toBigDecimalOrNull() ?: return text
            return (if (mm) v.movePointRight(3) else v.movePointLeft(3)).stripTrailingZeros().toPlainString()
        }
        return copy(
            millimetres = mm,
            stations = stations.map { s ->
                s.copy(
                    back = convert(s.back), foreReading = convert(s.foreReading), back2 = convert(s.back2), foreReading2 = convert(s.foreReading2),
                    intermediates = s.intermediates.map { it.copy(reading = convert(it.reading)) },
                )
            },
        )
    }
}

@Serializable
data class DraftStation(
    val fore: String = "",
    val back: String = "",
    val foreReading: String = "",
    val back2: String = "",
    val foreReading2: String = "",
    val intermediates: List<DraftIntermediate> = emptyList(),
) {
    val isBlank: Boolean get() = back.isBlank() && foreReading.isBlank() && back2.isBlank() && foreReading2.isBlank() && intermediates.all { it.isBlank }
}

@Serializable
data class DraftIntermediate(val name: String = "", val reading: String = "") {
    val isBlank: Boolean get() = name.isBlank() && reading.isBlank()
}

/** Dane do obliczenia (z kompletnych stanowisk od początku) oraz uwagi dla użytkownika. */
data class LevelingDraftResult(val input: LevelingLogInput?, val errors: List<String>, val hints: List<String>)

/** Odczyt spoza łaty 5 m — najczęściej zła jednostka albo przestawiona cyfra. */
private const val MAX_READING_M = 5.0

private fun LevelingDraft.station(s: DraftStation): LevelingLogStation? {
    val name = s.fore.trim().ifEmpty { return null }
    val second = twoSetups
    return LevelingLogStation(
        foreName = name,
        back = reading(s.back) ?: return null,
        fore = reading(s.foreReading) ?: return null,
        back2 = if (second) reading(s.back2) ?: return null else null,
        fore2 = if (second) reading(s.foreReading2) ?: return null else null,
        intermediates = s.intermediates.filterNot { it.isBlank }.map {
            IntermediateReading(it.name.trim().ifEmpty { return null }, reading(it.reading) ?: return null)
        },
    )
}

/**
 * Liczy tyle, ile się da: wynik obejmuje kompletne stanowiska do pierwszego nieuzupełnionego,
 * więc w terenie widać wysokości na bieżąco.
 */
fun LevelingDraft.evaluate(points: List<Point>): LevelingDraftResult {
    val errors = mutableListOf<String>()
    val hints = mutableListOf<String>()
    val start = points.firstOrNull { it.id == startId }?.let { p -> p.h?.let { HeightSnapshot(p.name, it) } }
        ?: return LevelingDraftResult(null, errors, hints)
    val parsed = stations.map { station(it) }
    val complete = parsed.takeWhile { it != null }.filterNotNull()
    if (complete.isEmpty()) return LevelingDraftResult(null, errors, hints)
    val allComplete = complete.size == stations.size
    if (!allComplete) hints += "Stanowisko ${complete.size + 1} jest nieuzupełnione — wynik obejmuje wcześniejsze."

    val chosenEnd = points.firstOrNull { it.id == endId }?.let { p -> p.h?.let { HeightSnapshot(p.name, it) } }
    val last = complete.last().foreName
    // Powrót na reper początkowy to ciąg zamknięty, nawet gdy końca nie wybrano.
    val end = when {
        !allComplete -> null
        chosenEnd?.name == last -> chosenEnd
        chosenEnd == null && last == start.name -> start
        else -> null
    }
    if (allComplete && chosenEnd != null && end == null) {
        hints += "Ostatni punkt to $last, a reper końcowy to ${chosenEnd.name} — odchyłka pojawi się po dojściu do repera."
    }

    val names = complete.flatMap { s -> s.intermediates.map { it.name } + s.foreName }
    val repeated = names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    if (repeated.isNotEmpty()) errors += "Powtórzone numery punktów: ${repeated.joinToString()}. Każdy punkt może wystąpić raz."
    val startInside = names.dropLast(1).contains(start.name) || (last == start.name && end?.name != start.name)
    if (startInside) errors += "Reper początkowy ${start.name} może wystąpić tylko na końcu ciągu."

    complete.forEachIndexed { i, s ->
        val readings = listOfNotNull(s.back, s.fore, s.back2, s.fore2) + s.intermediates.map { it.reading }
        if (readings.any { abs(it) > MAX_READING_M }) hints += "Stanowisko ${i + 1}: odczyt większy niż 5 m — sprawdź jednostkę (mm lub m)."
    }
    if (errors.isNotEmpty()) return LevelingDraftResult(null, errors, hints)

    val fixed = setOfNotNull(start.name, end?.name)
    val replaced = points.filter { it.h != null && it.name in names && it.name !in fixed }.map { it.name }
    if (replaced.isNotEmpty()) hints += "Zapis zastąpi dotychczasowe H punktów: ${replaced.joinToString()}."
    val known = points.mapTo(HashSet()) { it.name }
    val missing = names.filter { it !in known }
    if (missing.isNotEmpty()) hints += "Tylko w historii (brak takich punktów w projekcie): ${missing.joinToString()}."

    return LevelingDraftResult(
        LevelingLogInput(
            start = start,
            stations = complete,
            end = end,
            lengthKm = parseNumber(length)?.takeIf { it > 0 },
            toleranceMmPerKm = parseNumber(tolerance)?.takeIf { it > 0 },
            setupToleranceMm = if (twoSetups) parseNumber(setupTolerance)?.takeIf { it > 0 } else null,
        ),
        errors, hints,
    )
}

/** Szkic dziennika na dysku, osobny dla projektu — wyjście z ekranu ani zamknięcie aplikacji nie kasuje odczytów. */
class LevelingDraftStore(context: Context) {
    private val prefs = context.getSharedPreferences("leveling_log", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(projectId: Long): LevelingDraft =
        prefs.getString("draft_$projectId", null)?.let { runCatching { json.decodeFromString<LevelingDraft>(it) }.getOrNull() } ?: LevelingDraft()

    fun save(projectId: Long, draft: LevelingDraft) = prefs.edit {
        if (draft == LevelingDraft()) remove("draft_$projectId") else putString("draft_$projectId", json.encodeToString(draft))
    }
}
