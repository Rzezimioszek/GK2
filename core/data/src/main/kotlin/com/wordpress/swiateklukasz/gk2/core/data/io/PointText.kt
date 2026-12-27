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

/**
 * Kolumny pliku (indeksy od 0) odczytane z nagłówka, np. „Nazwa,Y,X,Z,Opis”.
 * [h] i [code] — null, gdy pliku nie ma takiej kolumny.
 */
data class ColumnMapping(val name: Int, val x: Int, val y: Int, val h: Int?, val code: Int?) {
    /** Opis do podglądu importu, np. „nr, Y, X, H, kod”. */
    fun describe(): String {
        val cols = listOfNotNull(name to "nr", x to "X", y to "Y", h?.let { it to "H" }, code?.let { it to "kod" })
        return cols.sortedBy { it.first }.joinToString(", ") { it.second }
    }
}

/**
 * @property lineNumbers numer linii pliku dla każdego punktu z [points] (do raportu importu).
 * @property header kolumny rozpoznane z nagłówka; null — kolumny według wybranej kolejności.
 */
data class ParsedPoints(
    val points: List<PointDraft>,
    val lineNumbers: List<Int>,
    val issues: List<ParseIssue>,
    val header: ColumnMapping? = null,
)

/**
 * Odczyt plików współrzędnych TXT i CSV w formacie „nr X Y [H] [kod]”, jakiego używają programy geodezyjne.
 *
 * - separatory: średnik, tabulator, spacje; przecinek — jako separator kolumn tylko gdy
 *   w linii nie ma innego, w przeciwnym razie przecinek to separator dziesiętny (1234,56);
 * - pola w cudzysłowach (CSV z arkuszy): „"P 1";"1000,5"”, podwójny cudzysłów wewnątrz pola;
 * - nagłówek w pierwszej linii z nazwami kolumn (nr/numer/nazwa/id, X/N, Y/E, H/Z/wysokość,
 *   kod/opis) wyznacza kolumny w dowolnej kolejności — wtedy [ColumnOrder] nie ma znaczenia;
 *   nagłówek nierozpoznany jest pomijany;
 * - puste linie i komentarze (`#`, `//`) są pomijane;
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
        var header: ColumnMapping? = null
        var headerSeparator = ' '

        text.removePrefix("\uFEFF").lineSequence().forEachIndexed { index, raw ->
            val lineNumber = index + 1
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) return@forEachIndexed
            val isFirst = firstDataLine
            firstDataLine = false
            // Po nagłówku linie dzielimy tym samym separatorem (puste pola H i kodu zostają na miejscu).
            val columns = if (header != null) splitQuoted(line, headerSeparator) else split(line)
            if (isFirst) {
                detectHeader(columns)?.let {
                    header = it
                    headerSeparator = separatorOf(line)
                    return@forEachIndexed
                }
            }
            val mapping = header
            val draft = if (mapping != null) {
                val name = columns.getOrNull(mapping.name)
                val x = columns.getOrNull(mapping.x)?.let(::number)
                val y = columns.getOrNull(mapping.y)?.let(::number)
                if (name == null || columns.getOrNull(mapping.x) == null || columns.getOrNull(mapping.y) == null) {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.TOO_FEW_COLUMNS)
                    return@forEachIndexed
                }
                if (x == null || y == null) {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NUMBER)
                    return@forEachIndexed
                }
                val hText = mapping.h?.let { columns.getOrNull(it) }?.takeIf { it.isNotBlank() }
                val h = hText?.let(::number)
                if (hText != null && h == null) {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NUMBER)
                    return@forEachIndexed
                }
                // Kod w ostatniej kolumnie pliku rozdzielanego spacjami może mieć spacje („róg budynku”).
                val lastCode = mapping.code != null && headerSeparator == ' ' &&
                    mapping.code == maxOf(mapping.name, mapping.x, mapping.y, mapping.h ?: -1, mapping.code)
                val code = mapping.code?.let { i ->
                    if (lastCode) columns.drop(i).joinToString(" ") else columns.getOrNull(i)
                }?.ifBlank { null }
                PointDraft(name, x, y, h, code, origin = PointOrigin.IMPORTED)
            } else {
                if (columns.size < 3) {
                    issues += ParseIssue(lineNumber, raw, ParseIssueReason.TOO_FEW_COLUMNS)
                    return@forEachIndexed
                }
                val first = number(columns[1])
                val second = number(columns[2])
                if (first == null || second == null) {
                    // Nierozpoznany nagłówek w pierwszej linii pomijamy po cichu.
                    if (!isFirst) issues += ParseIssue(lineNumber, raw, ParseIssueReason.INVALID_NUMBER)
                    return@forEachIndexed
                }
                val h = columns.getOrNull(3)?.let(::number)
                val codeStart = if (h != null) 4 else 3
                val code = columns.drop(codeStart).joinToString(" ").ifBlank { null }
                val (x, y) = if (order == ColumnOrder.NUMBER_X_Y_H) first to second else second to first
                PointDraft(columns[0], x, y, h, code, origin = PointOrigin.IMPORTED)
            }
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
        return ParsedPoints(points, lineNumbers, issues, header)
    }

    private val nameHeaders = setOf("nr", "numer", "nazwa", "name", "id", "punkt", "pkt", "point", "pt", "no")
    private val xHeaders = setOf("x", "n", "northing", "north")
    private val yHeaders = setOf("y", "e", "easting", "east")
    private val hHeaders = setOf("h", "z", "wys", "wysokosc", "height", "elev", "elevation", "hn", "rzedna")
    private val codeHeaders = setOf("kod", "code", "opis", "description", "desc", "atrybut", "uwagi", "typ")

    /** Pierwsze słowo nazwy kolumny bez polskich znaków: „Wysokość [m]” → „wysokosc”. */
    private fun headerKey(column: String): String {
        val plain = java.text.Normalizer.normalize(column.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace('ł', 'l')
        return Regex("[a-z]+").find(plain)?.value ?: ""
    }

    /** Kolumny z nagłówka albo null, gdy linia nie jest rozpoznanym nagłówkiem (brak nr, X lub Y). */
    internal fun detectHeader(columns: List<String>): ColumnMapping? {
        if (columns.any { number(it) != null }) return null
        val keys = columns.map(::headerKey)
        fun index(names: Set<String>) = keys.indexOfFirst { it in names }.takeIf { it >= 0 }
        val name = index(nameHeaders) ?: return null
        val x = index(xHeaders) ?: return null
        val y = index(yHeaders) ?: return null
        return ColumnMapping(name, x, y, index(hHeaders), index(codeHeaders))
    }

    private val whitespace = Regex("\\s+")

    private fun split(line: String): List<String> {
        if ('"' in line) return splitQuoted(line)
        if (';' in line) return line.split(';').map { it.trim() }.dropLastWhile { it.isEmpty() }
        if ('\t' in line) return line.split('\t').map { it.trim() }.filter { it.isNotEmpty() }
        // „P1,100.5,200.3” lub „P1, 100.5, 200.3” — przecinek jako separator kolumn,
        // ale „P1 100,50 200,30” — przecinek dziesiętny.
        val byComma = line.split(',').map { it.trim() }
        if (byComma.size >= 3 && byComma[1].toDoubleOrNull() != null && byComma[2].toDoubleOrNull() != null) {
            return byComma.dropLastWhile { it.isEmpty() }
        }
        // Nagłówek „nr,X,Y,H” — same słowa rozdzielone przecinkami.
        if (byComma.size >= 3 && byComma.all { it.isNotEmpty() && number(it) == null }) return byComma
        return line.split(whitespace)
    }

    /** Separator kolumn linii (poza cudzysłowami): średnik, tabulator, przecinek, a bez nich — spacje. */
    private fun separatorOf(line: String): Char {
        var inQuotes = false
        val outside = StringBuilder()
        line.forEach { ch -> if (ch == '"') inQuotes = !inQuotes else if (!inQuotes) outside.append(ch) }
        return when {
            ';' in outside -> ';'
            '\t' in outside -> '\t'
            ',' in outside -> ','
            else -> ' '
        }
    }

    /** Linia z polami w cudzysłowach (CSV); separator wykrywany albo podany ([separatorOf]). */
    private fun splitQuoted(line: String, separator: Char = separatorOf(line)): List<String> {
        val fields = ArrayList<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { current.append('"'); i++ }
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && (ch == separator || separator == ' ' && ch.isWhitespace()) -> {
                    fields += current.toString().trim()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        fields += current.toString().trim()
        return if (separator == ' ') fields.filter { it.isNotEmpty() } else fields.dropLastWhile { it.isEmpty() }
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

    /** Rysunek CAD (R12) — punkty z opisami, wieloboki i warstwice; tekst w Windows-1250. */
    DXF("dxf", "application/dxf"),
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
