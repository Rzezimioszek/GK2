package com.wordpress.swiateklukasz.gk2.core.data.io

import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import java.nio.charset.Charset
import kotlin.math.abs
import kotlin.math.round

/** Wielobok w rysunku: nazwane wierzchołki tylko jako współrzędne geodezyjne (X — północ, Y — wschód). */
data class DxfPolygon(val vertices: List<Pair<Double, Double>>)

/** Warstwica: [height] trafia do rzędnej Z polilinii; [index] — warstwica zasadnicza. */
data class DxfContour(val vertices: List<Pair<Double, Double>>, val height: Double, val closed: Boolean, val index: Boolean)

/** Punkt rysunku; [isControl] — osnowa na osobnej warstwie. */
data class DxfPoint(val point: ExportPoint, val isControl: Boolean = false)

/**
 * Co i jak zapisać. [textHeight] w metrach terenowych: 2 mm na wydruku × mianownik skali.
 */
data class DxfOptions(
    val scale: Int = 500,
    val heights: Boolean = true,
    val codes: Boolean = false,
    val polygons: Boolean = true,
    val contours: Boolean = true,
) {
    val textHeight: Double get() = scale * 0.002
}

/**
 * Rysunek DXF w wersji R12 (AC1009) — najstarszy wspólny format, otwierany przez AutoCAD, C-Geo, MicroStation, QGIS itd.
 *
 * Osie rysunku: X = wschód (geodezyjne Y), Y = północ (geodezyjne X), Z = H.
 * Tekst w kodowaniu Windows-1250 ([bytes]); znaki spoza niego jako \U+XXXX.
 */
object DxfExporter {
    private val cp1250: Charset = Charset.forName("windows-1250")

    /** Nazwy warstw bez polskich znaków i spacji — R12 dopuszcza tylko litery, cyfry, „_”, „-”, „$”. */
    private enum class Layer(val color: Int) {
        PUNKTY(7), OSNOWA(1), NUMERY(7), WYSOKOSCI(3), KODY(8), WIELOBOKI(5), WARSTWICE(33), WARSTWICE_ZASADNICZE(32), WARSTWICE_OPIS(32),
    }

    fun bytes(dxf: String): ByteArray = dxf.toByteArray(cp1250)

    fun export(
        points: List<DxfPoint>,
        polygons: List<DxfPolygon> = emptyList(),
        contours: List<DxfContour> = emptyList(),
        decimals: Int = 3,
        options: DxfOptions = DxfOptions(),
    ): String {
        val out = StringBuilder()
        fun g(code: Int, value: String) { out.append(code).append("\r\n").append(value).append("\r\n") }
        fun n(v: Double) = PointTextExporter.format(v, maxOf(decimals, 3))
        fun at(x: Double, y: Double, z: Double, base: Int = 0) { g(10 + base, n(y)); g(20 + base, n(x)); g(30 + base, n(z)) }

        val usedPolygons = if (options.polygons) polygons.filter { it.vertices.size >= 3 } else emptyList()
        val usedContours = if (options.contours) contours.filter { it.vertices.size >= 2 } else emptyList()
        val all = points.map { it.point.x to it.point.y } + usedPolygons.flatMap { it.vertices } + usedContours.flatMap { it.vertices }
        val h = options.textHeight

        g(0, "SECTION"); g(2, "HEADER")
        g(9, "\$ACADVER"); g(1, "AC1009")
        g(9, "\$DWGCODEPAGE"); g(3, "ANSI_1250")
        if (all.isNotEmpty()) {
            g(9, "\$EXTMIN"); at(all.minOf { it.first }, all.minOf { it.second }, 0.0)
            g(9, "\$EXTMAX"); at(all.maxOf { it.first }, all.maxOf { it.second }, 0.0)
        }
        // Punkty jako kółko z krzyżykiem — domyślna kropka jest niewidoczna.
        g(9, "\$PDMODE"); g(70, "34")
        g(9, "\$PDSIZE"); g(40, n(h / 2))
        g(0, "ENDSEC")

        g(0, "SECTION"); g(2, "TABLES")
        g(0, "TABLE"); g(2, "LTYPE"); g(70, "1")
        g(0, "LTYPE"); g(2, "CONTINUOUS"); g(70, "0"); g(3, "Solid line"); g(72, "65"); g(73, "0"); g(40, "0.0")
        g(0, "ENDTAB")
        g(0, "TABLE"); g(2, "LAYER"); g(70, (Layer.entries.size + 1).toString())
        fun layer(name: String, color: Int) { g(0, "LAYER"); g(2, name); g(70, "0"); g(62, color.toString()); g(6, "CONTINUOUS") }
        layer("0", 7)
        Layer.entries.forEach { layer(it.name, it.color) }
        g(0, "ENDTAB")
        g(0, "TABLE"); g(2, "STYLE"); g(70, "1")
        g(0, "STYLE"); g(2, "STANDARD"); g(70, "0"); g(40, "0.0"); g(41, "1.0"); g(50, "0.0"); g(71, "0"); g(42, n(h)); g(3, "arial.ttf"); g(4, "")
        g(0, "ENDTAB")
        g(0, "ENDSEC")

        g(0, "SECTION"); g(2, "ENTITIES")
        fun text(layer: Layer, x: Double, y: Double, z: Double, value: String) {
            g(0, "TEXT"); g(8, layer.name); at(x, y, z); g(40, n(h)); g(1, escape(value)); g(7, "STANDARD")
        }
        fun polyline(layer: Layer, vertices: List<Pair<Double, Double>>, z: Double, closed: Boolean) {
            g(0, "POLYLINE"); g(8, layer.name); g(66, "1"); at(0.0, 0.0, z); g(70, if (closed) "1" else "0")
            vertices.forEach { (x, y) -> g(0, "VERTEX"); g(8, layer.name); at(x, y, z) }
            g(0, "SEQEND"); g(8, layer.name)
        }
        usedContours.forEach { c ->
            // Zamknięta warstwica bez powtórzonego pierwszego wierzchołka — zamyka ją flaga polilinii.
            val v = if (c.closed && c.vertices.size > 2 && c.vertices.first() == c.vertices.last()) c.vertices.dropLast(1) else c.vertices
            polyline(if (c.index) Layer.WARSTWICE_ZASADNICZE else Layer.WARSTWICE, v, c.height, c.closed)
            if (c.index) v[v.size / 2].let { (x, y) -> text(Layer.WARSTWICE_OPIS, x, y, c.height, PointTextExporter.format(c.height, 2)) }
        }
        usedPolygons.forEach { polyline(Layer.WIELOBOKI, it.vertices, 0.0, closed = true) }
        points.forEach { (p, control) ->
            val z = p.h ?: 0.0
            g(0, "POINT"); g(8, (if (control) Layer.OSNOWA else Layer.PUNKTY).name); at(p.x, p.y, z)
            var row = p.x + h * 0.4
            text(Layer.NUMERY, row, p.y + h * 0.6, z, p.name)
            if (options.heights && p.h != null) { row -= h * 1.4; text(Layer.WYSOKOSCI, row, p.y + h * 0.6, z, PointTextExporter.format(p.h, decimals)) }
            if (options.codes && p.code != null) { row -= h * 1.4; text(Layer.KODY, row, p.y + h * 0.6, z, p.code) }
        }
        g(0, "ENDSEC")
        g(0, "EOF")
        return out.toString()
    }

    /** Jeden wiersz tekstu: bez znaków sterujących, „%%” i „^” nie są kodami AutoCAD-a, a znaki spoza Windows-1250 zapisane jako \U+XXXX. */
    internal fun escape(text: String): String = buildString {
        val encoder = cp1250.newEncoder()
        text.replace("%%", "%%%%%%").replace("^", "^ ").forEach { ch ->
            when {
                ch < ' ' -> append(' ')
                encoder.canEncode(ch) -> append(ch)
                else -> append("\\U+").append("%04X".format(ch.code))
            }
        }
    }
}

/** Wieloboki z obliczeń pola powierzchni; ten sam wielobok policzony dwa razy trafia do rysunku raz. */
fun dxfPolygons(inputs: List<CalculationInput>): List<DxfPolygon> =
    inputs.filterIsInstance<AreaInput>().map { a -> DxfPolygon(a.vertices.map { it.x to it.y }) }.distinctBy { it.vertices.toSet() }

/** Warstwice obliczenia; co piąta jest zasadnicza, jak na szkicu. */
fun dxfContours(input: ContoursInput): List<DxfContour> {
    val lines = input.model()?.second ?: return emptyList()
    val index = input.interval * 5
    return lines.map { l ->
        DxfContour(l.points.map { it.x to it.y }, l.level, l.closed, index = abs(l.level / index - round(l.level / index)) < 1e-6)
    }
}
