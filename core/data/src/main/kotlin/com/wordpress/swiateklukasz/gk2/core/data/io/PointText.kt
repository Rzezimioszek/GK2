package com.wordpress.swiateklukasz.gk2.core.data.io

import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.model.validate
import java.util.Locale

/** Kolejność kolumn współrzędnych w pliku (X — północ, Y — wschód). */
enum class ColumnOrder { NUMBER_X_Y_H, NUMBER_Y_X_H }

enum class ParseIssueReason {
    /** Mniej niż trzy kolumny (nr X Y). */
    TOO_FEW_COLUMNS,

    /** X, Y lub H nie jest liczbą. */
    INVALID_NUMBER,

    /** Numer punktu powtarza się w pliku. */
    DUPLICATE_NAME,

    /** Niepoprawny numer punktu (np. pusty). */
    INVALID_NAME,
}

data class ParseIssue(val lineNumber: Int, val line: String, val reason: ParseIssueReason)

/** @property lineNumbers numer linii pliku dla każdego punktu z [points] (do raportu importu). */
data class ParsedPoints(val points: List<PointDraft>, val lineNumbers: List<Int>, val issues: List<ParseIssue>)

/**
 * Odczyt plików współrzędnych w formacie „nr X Y [H] [kod]”, jakiego używają programy geodezyjne.
 *
 * - separatory: średnik, tabulator, spacje; przecinek — jako separator kolumn tylko gdy
 *   w linii nie ma innego, w przeciwnym razie przecinek to separator dziesiętny (1234,56);
 * - puste linie i komentarze (`#`, `//`) są pomijane, nagłówek (np. „nr;X;Y;H”) w pierwszej linii też;
 * - czwarta kolumna niebędąca liczbą to kod punktu (H brak);
 * - błędne linie nie przerywają odczytu — trafiają do [ParsedPoints.issues].
 */
object PointTextParser {

    fun parse(text: String, order: ColumnOrder = ColumnOrder.NUMBER_X_Y_H): ParsedPoints {
        val points = ArrayList<PointDraft>()
        val lineNumbers = ArrayList<Int>()
        val issues = ArrayList<ParseIssue>()
        val seen = HashSet<String>()
        var firstDataLine = true

        text.removePrefix("﻿").lineSequence().forEachIndexed { index, raw ->
            val lineNumber = index + 1
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) return@forEachIndexed
            val columns = split(line)
            val isFirst = firstDataLine
            firstDataLine = false
            if (columns.size < 3) {
                issues += ParseIssue(lineNumber, raw, ParseIssueReason.TOO_FEW_COLUMNS)
                return@forEachIndexed
            }
            val first = number(columns[1])
            val second = number(columns[2])
            if (first == null || second == null) {
                // Nagłówek w pierwszej linii pomijamy po cichu.
                if (!isFirst) issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NUMBER)
                return@forEachIndexed
            }
            val h = columns.getOrNull(3)?.let(::number)
            val codeStart = if (h != null) 4 else 3
            val code = columns.drop(codeStart).joinToString(" ").ifBlank { null }
            val (x, y) = if (order == ColumnOrder.NUMBER_X_Y_H) first to second else second to first
            val draft = PointDraft(columns[0], x, y, h, code, origin = PointOrigin.IMPORTED)
            when (draft.validate()) {
                null -> Unit
                PointError.INVALID_COORDINATE -> {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NUMBER)
                    return@forEachIndexed
                }
                else -> {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NAME)
                    return@forEachIndexed
                }
            }
            if (!seen.add(draft.name)) {
                issues += ParseIssue(lineNumber, raw, ParseIssueReason.DUPLICATE_NAME)
                return@forEachIndexed
            }
            points += draft
            lineNumbers += lineNumber
        }
        return ParsedPoints(points, lineNumbers, issues)
    }

    private val whitespace = Regex("\\s+")

    private fun split(line: String): List<String> {
        if (';' in line) return line.split(';').map { it.trim() }.dropLastWhile { it.isEmpty() }
        if ('\t' in line) return line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
        // „P1,100.5,200.3” lub „P1, 100.5, 200.3” — przecinek jako separator kolumn,
        // ale „P1 100,50 200,30” — przecinek dziesiętny.
        val byComma = line.split(',').map { it.trim() }
        if (byComma.size >= 3 && byComma[1].toDoubleOrNull() != null && byComma[2].toDoubleOrNull() != null) {
            return byComma.dropLastWhile { it.isEmpty() }
        }
        return line.split(whitespace)
    }

    /** Liczba z kropką lub przecinkiem dziesiętnym; null, gdy to nie liczba skończona. */
    private fun number(text: String): Double? =
        text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

/** Formaty eksportu punktów. */
enum class PointExportFormat(val extension: String, val mimeType: String) {
    /** „nr X Y H kod”, spacje, kropka dziesiętna — czytają go programy geodezyjne. */
    TXT("txt", "text/plain"),

    /** Nagłówek + średniki, przecinek dziesiętny — otwiera się poprawnie w polskim Excelu. */
    CSV("csv", "text/csv"),

    /** GeoJSON (FeatureCollection punktów; WGS84, gdy projekt ma układ państwowy). */
    GEOJSON("geojson", "application/geo+json"),
}

data class ExportPoint(val name: String, val x: Double, val y: Double, val h: Double?, val code: String?)

object PointTextExporter {

    fun txt(points: List<ExportPoint>, decimals: Int): String = buildString {
        points.forEach { p ->
            append(p.name).append(' ')
            append(format(p.x, decimals)).append(' ')
            append(format(p.y, decimals))
            p.h?.let { append(' ').append(format(it, decimals)) }
            p.code?.let { append(' ').append(it.replace('\n', ' ')) }
            append('\n')
        }
    }

    fun csv(points: List<ExportPoint>, decimals: Int, decimalComma: Boolean = true): String = buildString {
        append("nr;X;Y;H;kod\n")
        points.forEach { p ->
            fun f(v: Double) = format(v, decimals).let { if (decimalComma) it.replace('.', ',') else it }
            append(p.name).append(';')
            append(f(p.x)).append(';')
            append(f(p.y)).append(';')
            append(p.h?.let(::f) ?: "").append(';')
            append(p.code?.replace(';', ',')?.replace('\n', ' ') ?: "")
            append('\n')
        }
    }

    internal fun format(value: Double, decimals: Int) = String.format(Locale.US, "%.${decimals.coerceIn(0, 6)}f", value)
}
