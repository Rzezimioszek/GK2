package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationValue
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyError
import com.wordpress.swiateklukasz.gk2.feature.calc.describeValues
import com.wordpress.swiateklukasz.gk2.feature.calc.nextName
import com.wordpress.swiateklukasz.gk2.feature.calc.saveSummary
import com.wordpress.swiateklukasz.gk2.feature.points.FileGateway
import com.wordpress.swiateklukasz.gk2.feature.points.editableNumber
import com.wordpress.swiateklukasz.gk2.feature.sketch.niceScaleLength
import com.wordpress.swiateklukasz.gk2.ui.components.filterPoints
import com.wordpress.swiateklukasz.gk2.ui.components.toggleSign
import com.wordpress.swiateklukasz.gk2.ui.formatAngle
import com.wordpress.swiateklukasz.gk2.ui.formatArea
import com.wordpress.swiateklukasz.gk2.ui.formatDate
import com.wordpress.swiateklukasz.gk2.ui.formatDms
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.ui.formatSmallAngle
import com.wordpress.swiateklukasz.gk2.ui.message
import com.wordpress.swiateklukasz.gk2.ui.parseAngle
import com.wordpress.swiateklukasz.gk2.ui.parseNumber
import com.wordpress.swiateklukasz.gk2.ui.pointsCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class UiLogicTest {

    @Test
    fun `liczby - kropka, przecinek, spacje tysięcy`() {
        assertEquals(5812345.678, parseNumber("5 812 345,678")!!, 0.0)
        assertEquals(-12.5, parseNumber(" -12.5 ")!!, 0.0)
        assertNull(parseNumber(""))
        assertNull(parseNumber("12,3,4"))
        assertNull(parseNumber("abc"))
        assertNull(parseNumber("NaN"))
    }

    @Test
    fun `kąty - dziesiętnie i w zapisie trzyczęściowym`() {
        fun g(text: String) = parseAngle(text, AngleUnit.GRAD)!!.grads
        fun d(text: String) = parseAngle(text, AngleUnit.DEG)!!.degrees
        assertEquals(245.5720, g("245.5720"), 1e-12)
        assertEquals(245.5720, g("245,5720"), 1e-12)
        assertEquals(245.5720, g("245 57 20"), 1e-12) // g c cc z tabeli Jagielskiego
        assertEquals(245.5720, g("245g57c20cc"), 1e-12)
        assertEquals(54 + 26 / 60.0 + 55 / 3600.0, d("54 26 55"), 1e-12)
        assertEquals(54 + 26 / 60.0 + 55.5 / 3600.0, d("54°26′55,5″"), 1e-12)
        assertEquals(54 + 26 / 60.0 + 55.5 / 3600.0, d("54°26'55.5\""), 1e-12)
        assertEquals(-(10 + 30 / 60.0), d("-10 30"), 1e-12)
        assertNull(parseAngle("54 61 00", AngleUnit.DEG)) // minuty ≥ 60
        assertNull(parseAngle("54 26.5 10", AngleUnit.DEG)) // ułamkowe minuty przy sekundach
        assertNull(parseAngle("1 2", AngleUnit.RAD))
        assertNull(parseAngle("", AngleUnit.GRAD))
    }

    @Test
    fun `formatowanie kątów i liczb`() {
        assertEquals("100.0000g", formatAngle(Angle.grad(100.0), AngleUnit.GRAD))
        assertEquals("54°26′55.0″", formatDms(54 + 26 / 60.0 + 55 / 3600.0))
        assertEquals("1°00′00.0″", formatDms(0.99999999)) // przeniesienie 59.99…″ → 1°
        assertEquals("-12°30′00.0″", formatDms(-12.5))
        assertEquals("-123cc", formatSmallAngle(Angle.grad(-0.0123), AngleUnit.GRAD))
        assertEquals("0.000", formatFixed(-0.0001, 3)) // bez „-0.000”
        assertEquals("1234.57", formatFixed(1234.5678, 2))
        assertEquals("10000.00 m² (1.0000 ha)", formatArea(10_000.0, 3))
        assertEquals("14 gru 2026", formatDate(1_797_249_600_000, ZoneOffset.UTC))
    }

    @Test
    fun `odmiana liczby punktów`() {
        assertEquals("1 punkt", pointsCount(1))
        assertEquals("2 punkty", pointsCount(2))
        assertEquals("5 punktów", pointsCount(5))
        assertEquals("12 punktów", pointsCount(12))
        assertEquals("22 punkty", pointsCount(22))
        assertEquals("0 punktów", pointsCount(0))
    }

    @Test
    fun `propozycja numeru kolejnego punktu`() {
        assertEquals("1", nextName(emptySet()))
        assertEquals("102", nextName(setOf("100", "101", "A")))
        assertEquals("P11", nextName(setOf("P2", "P10")))
        assertEquals("P12", nextName(setOf("P2", "P10", "P11")))
        assertEquals("1", nextName(setOf("A", "B")))
    }

    @Test
    fun `wyszukiwanie punktów - najpierw początek numeru, potem fragment i kod`() {
        fun p(id: Long, name: String, code: String? = null) =
            Point(id, 1, name, 0.0, 0.0, null, code, false, PointOrigin.MANUAL, 0, 0)
        val points = listOf(p(1, "101"), p(2, "1001"), p(3, "210", "słup"), p(4, "S10"))
        assertEquals(listOf("101", "1001", "210", "S10"), filterPoints(points, "10").map { it.name })
        assertEquals(listOf("210"), filterPoints(points, "SŁUP").map { it.name })
        assertEquals(points, filterPoints(points, "  "))
    }

    @Test
    fun `zmiana znaku i pełna wartość do edycji`() {
        assertEquals("-12.5", toggleSign("12.5"))
        assertEquals("12.5", toggleSign("-12.5"))
        assertEquals("5812345.6789", editableNumber(5812345.6789))
        assertEquals("100", editableNumber(100.0))
    }

    @Test
    fun `kodowanie pliku - UTF-8 albo Windows-1250`() {
        val text = "1 100 200 słup żółty"
        assertEquals(text, FileGateway.decode(text.toByteArray(Charsets.UTF_8)))
        assertEquals(text, FileGateway.decode(text.toByteArray(charset("windows-1250"))))
    }

    @Test
    fun `opis wyników obliczenia`() {
        val values = mapOf(
            CalculationValue.AZIMUTH to Angle.grad(50.0).radians,
            CalculationValue.DISTANCE to 7.0710678,
            CalculationValue.ANGULAR_MISCLOSURE to Angle.grad(-0.0123).radians,
        )
        assertEquals(
            listOf("Azymut" to "50.0000g", "Odległość" to "7.071 m", "Odchyłka kątowa" to "-123cc"),
            describeValues(values, AngleUnit.GRAD, 3),
        )
    }

    @Test
    fun `komunikaty po zapisie i błędów`() {
        assertEquals("Zapisano w historii. Dodano 2 punkty, pominięto istniejące: 101", saveSummary(2, 0, listOf("101")))
        assertEquals("Zapisano w historii", saveSummary(0, 0, emptyList()))
        GeodesyError.entries.forEach { assertTrue(it.message().isNotBlank()) }
    }

    @Test
    fun `podziałka szkicu`() {
        assertEquals(50.0, niceScaleLength(73.0), 1e-12)
        assertEquals(2.0, niceScaleLength(2.5), 1e-12)
        assertEquals(0.1, niceScaleLength(0.17), 1e-12)
    }
}
