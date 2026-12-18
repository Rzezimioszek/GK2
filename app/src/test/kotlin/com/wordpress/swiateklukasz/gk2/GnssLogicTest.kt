package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.feature.gnss.Constellation
import com.wordpress.swiateklukasz.gk2.feature.gnss.Epoch
import com.wordpress.swiateklukasz.gk2.feature.gnss.Nmea
import com.wordpress.swiateklukasz.gk2.feature.gnss.NmeaInfo
import com.wordpress.swiateklukasz.gk2.feature.gnss.Satellite
import com.wordpress.swiateklukasz.gk2.feature.gnss.epochStats
import com.wordpress.swiateklukasz.gk2.feature.gnss.nextPointName
import com.wordpress.swiateklukasz.gk2.feature.gnss.recentCodes
import com.wordpress.swiateklukasz.gk2.feature.gnss.summarize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.sqrt

class GnssLogicTest {

    @Test fun pointNames() {
        assertEquals("P010", nextPointName("P009"))
        assertEquals("13", nextPointName("12"))
        assertEquals("845/2", nextPointName("845/1"))
        assertEquals("A1", nextPointName("A"))
        assertEquals("P100", nextPointName("P99"))
        // Zajęte numery są pomijane.
        assertEquals("P4", nextPointName("P1", setOf("P2", "P3")))
        assertEquals("1", nextPointName(""))
    }

    @Test fun averaging() {
        val e = listOf(
            Epoch(5540900.10, 7395700.00, 230.0, 2f, 3f, 1),
            Epoch(5540900.30, 7395700.20, 232.0, 2f, 3f, 2),
            Epoch(5540900.20, 7395700.10, 231.0, 2f, 3f, 3),
        )
        val s = epochStats(e)!!
        assertEquals(5540900.20, s.x, 1e-9)
        assertEquals(7395700.10, s.y, 1e-9)
        assertEquals(231.0, s.h!!, 1e-9)
        assertEquals(0.1, s.sx, 1e-9)
        assertEquals(1.0, s.sh!!, 1e-9)
        assertEquals(sqrt(0.02), s.maxSpread, 1e-9)
        // Brak H w którejkolwiek epoce — średnia H nieznana.
        assertNull(epochStats(e + Epoch(5540900.2, 7395700.1, null, 2f, 3f, 4))!!.h)
        assertEquals(1, epochStats(e.take(1))!!.count)
        assertNull(epochStats(emptyList()))
    }

    @Test fun nmeaParsing() {
        var info = NmeaInfo()
        info = Nmea.update(info, "\$GNGSA,A,3,01,02,03,04,05,06,07,08,09,10,11,12,1.5,0.8,1.2,1*0B")
        assertEquals(1.5, info.pdop!!, 0.0)
        assertEquals(0.8, info.hdop!!, 0.0)
        assertEquals(1.2, info.vdop!!, 0.0)
        info = Nmea.update(info, "\$GPGGA,123519,5009.123,N,02103.456,E,1,12,0.9,231.4,M,40.1,M,,*47")
        assertEquals(1, info.fixQuality)
        assertEquals(231.4, info.mslAltitude!!, 0.0)
        assertEquals(0.9, info.hdop!!, 0.0)
        // Zdania bez rozwiązania i inne typy nie psują stanu.
        assertEquals(info, Nmea.update(info, "\$GNGSA,A,1,,,,,,,,,,,,,99.9,99.9,99.9*2E"))
        assertEquals(info, Nmea.update(info, "\$GPRMC,123519,A,5009.123,N*00"))
    }

    @Test fun constellationsAndCodes() {
        val sats = listOf(
            Satellite(Constellation.GPS, 1, 40f, 50f, 10f, true),
            Satellite(Constellation.GPS, 2, 30f, 20f, 100f, false),
            Satellite(Constellation.GALILEO, 3, 35f, 60f, 200f, true),
        )
        val s = summarize(sats)
        assertEquals(Constellation.GPS, s[0].constellation)
        assertEquals(2, s[0].visible)
        assertEquals(1, s[0].used)
        assertEquals(35f, s[0].meanCn0!!, 0f)
        assertEquals(Constellation.GALILEO, s[1].constellation)
        assertEquals(listOf("słup", "drzewo"), recentCodes(listOf("słup", null, " ", "drzewo", "słup")))
    }
}
