package com.wordpress.swiateklukasz.gk2.core.data

import com.wordpress.swiateklukasz.gk2.core.data.io.ColumnOrder
import com.wordpress.swiateklukasz.gk2.core.data.io.ExportPoint
import com.wordpress.swiateklukasz.gk2.core.data.io.GeoJsonExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.ParseIssueReason
import com.wordpress.swiateklukasz.gk2.core.data.io.PointTextExporter
import com.wordpress.swiateklukasz.gk2.core.data.io.PointTextParser
import com.wordpress.swiateklukasz.gk2.core.data.model.NaturalOrder
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PointTextTest {

    @Test
    fun `spacje, kropka dziesiętna, wysokość i kod`() {
        val parsed = PointTextParser.parse("101 5812345.678 7512345.123 210.45 słup\n102 5812350.000 7512350.000\n")
        assertEquals(listOf("101", "102"), parsed.points.map { it.name })
        val p = parsed.points[0]
        assertEquals(5812345.678, p.x, 0.0)
        assertEquals(7512345.123, p.y, 0.0)
        assertEquals(210.45, p.h!!, 0.0)
        assertEquals("słup", p.code)
        assertEquals(PointOrigin.IMPORTED, p.origin)
        assertNull(parsed.points[1].h)
        assertTrue(parsed.issues.isEmpty())
    }

    @Test
    fun `średniki i przecinek dziesiętny (CSV z polskiego Excela) z nagłówkiem`() {
        val parsed = PointTextParser.parse("nr;X;Y;H;kod\r\nA1;1000,50;2000,25;;\r\nA2;1001,5;2001,5;150,1;pikieta\r\n")
        assertEquals(2, parsed.points.size)
        assertEquals(1000.50, parsed.points[0].x, 0.0)
        assertNull(parsed.points[0].h)
        assertNull(parsed.points[0].code)
        assertEquals(150.1, parsed.points[1].h!!, 0.0)
        assertEquals("pikieta", parsed.points[1].code)
        assertTrue(parsed.issues.isEmpty())
    }

    @Test
    fun `przecinek jako separator kolumn, tabulatory, przecinek dziesiętny ze spacjami`() {
        assertEquals(100.5, PointTextParser.parse("P1,100.5,200.25").points.single().x, 0.0)
        assertEquals(200.25, PointTextParser.parse("P1, 100.5, 200.25, 3").points.single().y, 0.0)
        assertEquals(3.0, PointTextParser.parse("P1\t100.5\t200.25\t3").points.single().h!!, 0.0)
        val decimalComma = PointTextParser.parse("P1 100,5 200,25 3,75").points.single()
        assertEquals(100.5, decimalComma.x, 0.0)
        assertEquals(3.75, decimalComma.h!!, 0.0)
    }

    @Test
    fun `kod bez wysokości i kod ze spacjami`() {
        val p = PointTextParser.parse("7 10 20 róg budynku").points.single()
        assertNull(p.h)
        assertEquals("róg budynku", p.code)
    }

    @Test
    fun `kolejność nr Y X`() {
        val p = PointTextParser.parse("1 7512345.0 5812345.0", ColumnOrder.NUMBER_Y_X_H).points.single()
        assertEquals(5812345.0, p.x, 0.0)
        assertEquals(7512345.0, p.y, 0.0)
    }

    @Test
    fun `komentarze, puste linie i BOM są pomijane`() {
        val parsed = PointTextParser.parse("﻿# eksport z tachimetru\n\n// osnowa\n1 1 2\n")
        assertEquals(listOf("1"), parsed.points.map { it.name })
        assertTrue(parsed.issues.isEmpty())
    }

    @Test
    fun `błędne linie trafiają do raportu z numerem linii, reszta się wczytuje`() {
        val parsed = PointTextParser.parse("1 10 20\n2 abc 20\n3 10\n1 11 21\n4 10 20 x 5\n4b 1e999 2\n")
        assertEquals(listOf("1", "4"), parsed.points.map { it.name })
        assertEquals(listOf(1, 5), parsed.lineNumbers)
        assertEquals(
            listOf(
                2 to ParseIssueReason.INVALID_NUMBER,
                3 to ParseIssueReason.TOO_FEW_COLUMNS,
                4 to ParseIssueReason.DUPLICATE_NAME,
                6 to ParseIssueReason.INVALID_NUMBER,
            ),
            parsed.issues.map { it.lineNumber to it.reason },
        )
        assertEquals("x 5", parsed.points[1].code) // „x” nie jest wysokością → kod
    }

    @Test
    fun `nagłówek tylko w pierwszej linii jest pomijany po cichu`() {
        assertTrue(PointTextParser.parse("nr X Y\n1 1 1").issues.isEmpty())
        assertEquals(1, PointTextParser.parse("1 1 1\nnr X Y").issues.size)
    }

    private val sample = listOf(
        ExportPoint("P2", 5812345.6789, 7512345.1234, 210.4567, "słup"),
        ExportPoint("P10", 5812350.0, 7512350.0, null, null),
    )

    @Test
    fun `eksport TXT i CSV - format i powrót przez parser`() {
        val txt = PointTextExporter.txt(sample, 3)
        assertEquals("P2 5812345.679 7512345.123 210.457 słup\nP10 5812350.000 7512350.000\n", txt)
        val csv = PointTextExporter.csv(sample, 3)
        assertEquals("nr;X;Y;H;kod\nP2;5812345,679;7512345,123;210,457;słup\nP10;5812350,000;7512350,000;;\n", csv)
        listOf(txt, csv).forEach { text ->
            val back = PointTextParser.parse(text)
            assertTrue(back.issues.isEmpty())
            assertEquals(listOf("P2", "P10"), back.points.map { it.name })
            assertEquals(5812345.679, back.points[0].x, 1e-9)
            assertEquals(210.457, back.points[0].h!!, 1e-9)
            assertEquals("słup", back.points[0].code)
            assertNull(back.points[1].h)
        }
    }

    @Test
    fun `eksport GeoJSON w układzie lokalnym - współrzędne płaskie jako Y, X, H`() {
        val json = Json.parseToJsonElement(GeoJsonExporter.export(sample, 3)).jsonObject
        assertEquals("FeatureCollection", json.getValue("type").jsonPrimitive.content)
        assertNull(json["crs"])
        val features = json.getValue("features").jsonArray
        val first = features[0].jsonObject
        val coords = first.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.map { it.jsonPrimitive.double }
        assertEquals(listOf(7512345.123, 5812345.679, 210.457), coords)
        assertEquals("P2", first.getValue("properties").jsonObject.getValue("name").jsonPrimitive.content)
        assertEquals(2, features[1].jsonObject.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.size)
    }

    @Test
    fun `eksport GeoJSON w PL-2000 - WGS84 lon, lat zgodnie z RFC 7946 (wartość z PROJ)`() {
        val point = listOf(ExportPoint("1", 5812345.678, 7512345.678, 100.0, null))
        val json = Json.parseToJsonElement(GeoJsonExporter.export(point, 3, CoordinateSystem.PL2000_7)).jsonObject
        assertNull(json["crs"])
        val feature = json.getValue("features").jsonArray.single().jsonObject
        val coords = feature.getValue("geometry").jsonObject.getValue("coordinates").jsonArray.map { it.jsonPrimitive.double }
        assertEquals(21.181578624946, coords[0], 1e-8) // λ
        assertEquals(52.444266259105, coords[1], 1e-8) // φ
        assertEquals(100.0, coords[2], 0.0)
        val props = feature.getValue("properties").jsonObject
        assertEquals(5812345.678, props.getValue("x").jsonPrimitive.double, 0.0)
        assertEquals("2178", props.getValue("epsg").jsonPrimitive.content)
    }

    @Test
    fun `porządek naturalny numerów punktów`() {
        val names = listOf("P10", "p2", "1000", "P2a", "100", "P1", "A", "P02")
        // „P02” i „p2” są naturalnie równe — remis rozstrzyga zwykłe porównanie znaków (stała kolejność).
        assertEquals(listOf("100", "1000", "A", "P1", "P02", "p2", "P2a", "P10"), names.sortedWith(NaturalOrder))
    }
}
