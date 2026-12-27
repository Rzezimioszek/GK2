package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.calc.AreaInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.ContoursInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.Point3Snapshot
import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfOptions
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfPoint
import com.wordpress.swiateklukasz.gk2.core.data.io.ExportPoint
import com.wordpress.swiateklukasz.gk2.core.data.io.dxfContours
import com.wordpress.swiateklukasz.gk2.core.data.io.dxfPolygons
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DxfTest {
    private val points = listOf(
        DxfPoint(ExportPoint("O1", 5540900.0, 7395700.0, 231.204, "osnowa"), isControl = true),
        DxfPoint(ExportPoint("Ł1", 5540880.5, 7395720.25, null, "słup ω")),
    )
    private val square = AreaInput(
        listOf(PointSnapshot("1", 5540880.0, 7395700.0), PointSnapshot("2", 5540880.0, 7395720.0), PointSnapshot("3", 5540900.0, 7395720.0)),
    )
    private val hill = ContoursInput(
        (0 until 5).flatMap { i ->
            (0 until 5).map { j ->
                Point3Snapshot("T$i$j", 5540880.0 + i * 5, 7395700.0 + j * 5, 230 + 2 * kotlin.math.exp(-((i - 2.0) * (i - 2.0) + (j - 2.0) * (j - 2.0)) / 3))
            }
        },
        interval = 0.2,
    )

    private fun pairs(dxf: String) = dxf.trimEnd().split("\r\n").chunked(2).map { it[0].toInt() to it[1] }

    /** Encje jako listy grup, bez sekcji nagłówka i tabel. */
    private fun entities(dxf: String): List<List<Pair<Int, String>>> {
        val p = pairs(dxf)
        val from = p.indexOf(2 to "ENTITIES") + 1
        val result = mutableListOf<MutableList<Pair<Int, String>>>()
        p.drop(from).takeWhile { it != (0 to "ENDSEC") }.forEach { if (it.first == 0) result += mutableListOf(it) else result.last() += it }
        return result
    }

    @Test
    fun `punkt - osie rysunku wschód, północ, H i osobna warstwa osnowy`() {
        val e = entities(DxfExporter.export(points)).filter { it[0].second == "POINT" }.map { it.toMap() }
        assertEquals(listOf("OSNOWA", "PUNKTY"), e.map { it[8] })
        assertEquals("7395700.000", e[0][10])
        assertEquals("5540900.000", e[0][20])
        assertEquals("231.204", e[0][30])
    }

    @Test
    fun `opisy według opcji, wysokość tekstu ze skali`() {
        fun texts(o: DxfOptions) = entities(DxfExporter.export(points, options = o)).filter { it[0].second == "TEXT" }.map { it.toMap() }
        assertEquals(listOf("O1", "231.204", "Ł1"), texts(DxfOptions()).map { it[1] })
        assertEquals(listOf("O1", "osnowa", "Ł1", "słup \\U+03C9"), texts(DxfOptions(heights = false, codes = true)).map { it[1] })
        assertEquals("2.000", texts(DxfOptions(scale = 1000))[0][40])
    }

    @Test
    fun `tekst w Windows-1250`() {
        assertArrayEquals(byteArrayOf(0xA3.toByte(), 0x31), DxfExporter.bytes("Ł1"))
    }

    @Test
    fun `wieloboki bez powtórzeń i warstwice z wysokością`() {
        val polygons = dxfPolygons(listOf(square, hill, square))
        assertEquals(1, polygons.size)
        val contours = dxfContours(hill)
        assertTrue(contours.isNotEmpty())
        val dxf = DxfExporter.export(points, polygons, contours)
        val poly = entities(dxf).filter { it[0].second == "POLYLINE" }.map { it.toMap() }
        assertEquals(1 + contours.size, poly.size)
        assertEquals("1", poly.single { it[8] == "WIELOBOKI" }[70])
        assertTrue(poly.any { it[8] == "WARSTWICE_ZASADNICZE" && it[30] == "231.000" })
        assertEquals(poly.size, entities(dxf).count { it[0].second == "SEQEND" })
        // Do ręcznego sprawdzenia w GDAL/QGIS.
        System.getenv("GK2_DXF_OUT")?.let { File(it).writeBytes(DxfExporter.bytes(DxfExporter.export(points, polygons, contours, options = DxfOptions(codes = true)))) }
    }

    @Test
    fun `pusty rysunek jest kompletny`() {
        assertEquals(0 to "EOF", pairs(DxfExporter.export(emptyList())).last())
    }
}
