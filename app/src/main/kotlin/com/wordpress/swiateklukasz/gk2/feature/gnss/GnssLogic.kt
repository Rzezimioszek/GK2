package com.wordpress.swiateklukasz.gk2.feature.gnss

import kotlin.math.sqrt

/** Systemy satelitarne (wartości jak GnssStatus.CONSTELLATION_* w Androidzie). */
enum class Constellation(val code: Int, val label: String, val short: String) {
    GPS(1, "GPS", "G"),
    GLONASS(3, "GLONASS", "R"),
    GALILEO(6, "Galileo", "E"),
    BEIDOU(5, "BeiDou", "C"),
    QZSS(4, "QZSS", "J"),
    SBAS(2, "SBAS (EGNOS)", "S"),
    IRNSS(7, "NavIC", "I"),
    UNKNOWN(0, "Inne", "?"),
    ;

    companion object {
        fun of(code: Int) = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

/** Satelita widoczny przez odbiornik. */
data class Satellite(
    val constellation: Constellation,
    val svid: Int,
    val cn0: Float,
    val elevation: Float,
    val azimuth: Float,
    val usedInFix: Boolean,
)

/** Podsumowanie jednego systemu: widoczne, użyte w pozycji, średni sygnał C/N0. */
data class ConstellationSummary(val constellation: Constellation, val visible: Int, val used: Int, val meanCn0: Float?)

fun summarize(sats: List<Satellite>): List<ConstellationSummary> =
    sats.groupBy { it.constellation }
        .map { (c, list) ->
            val cn = list.filter { it.cn0 > 0 }.map { it.cn0 }
            ConstellationSummary(c, list.size, list.count { it.usedInFix }, if (cn.isEmpty()) null else cn.average().toFloat())
        }
        .sortedBy { it.constellation.ordinal }

/** Współczynniki DOP i jakość rozwiązania odczytane z komunikatów NMEA. */
data class NmeaInfo(
    val pdop: Double? = null,
    val hdop: Double? = null,
    val vdop: Double? = null,
    /** GGA: 0 brak, 1 GNSS, 2 DGNSS/SBAS, 4 RTK fixed, 5 RTK float… */
    val fixQuality: Int? = null,
    /** GGA: wysokość n.p.m. podana przez odbiornik. */
    val mslAltitude: Double? = null,
)

object Nmea {
    /** Aktualizuje [info] o dane z jednego zdania NMEA (GSA, GGA); inne zdania bez zmian. */
    fun update(info: NmeaInfo, sentence: String): NmeaInfo {
        val s = sentence.trim()
        if (!s.startsWith("$") || s.length < 7) return info
        val body = s.substringBefore('*')
        val f = body.split(',')
        val type = f[0].drop(3)
        return when (type) {
            "GSA" -> {
                // $xxGSA,mode,fix,sv×12,PDOP,HDOP,VDOP[,systemId]
                if (f.size < 18) return info
                val fix = f[2].toIntOrNull()
                if (fix == null || fix < 2) return info
                info.copy(pdop = f[15].toDoubleOrNull() ?: info.pdop, hdop = f[16].toDoubleOrNull() ?: info.hdop, vdop = f[17].toDoubleOrNull() ?: info.vdop)
            }
            "GGA" -> {
                // $xxGGA,time,lat,N,lon,E,quality,numSV,HDOP,alt,M,sep,M,...
                if (f.size < 10) return info
                val q = f[6].toIntOrNull()
                info.copy(
                    fixQuality = q ?: info.fixQuality,
                    hdop = f[8].toDoubleOrNull() ?: info.hdop,
                    mslAltitude = if (q != null && q > 0) f[9].toDoubleOrNull() else info.mslAltitude,
                )
            }
            else -> info
        }
    }

    fun qualityLabel(q: Int?): String? = when (q) {
        null -> null
        0 -> "brak rozwiązania"
        1 -> "autonomiczne"
        2 -> "DGNSS / SBAS"
        4 -> "RTK fixed"
        5 -> "RTK float"
        6 -> "szacowane (DR)"
        else -> "jakość $q"
    }
}

/** Epoka pomiaru w układzie projektu. */
data class Epoch(val x: Double, val y: Double, val h: Double?, val horizontalAccuracy: Float?, val verticalAccuracy: Float?, val time: Long)

/** Średnia z epok i odchylenia standardowe pojedynczej epoki (σ) oraz średniej (σ/√n). */
data class EpochStats(
    val count: Int,
    val x: Double,
    val y: Double,
    val h: Double?,
    val sx: Double,
    val sy: Double,
    val sh: Double?,
    /** Największe odchylenie epoki od średniej w poziomie. */
    val maxSpread: Double,
) {
    /** Błąd średni położenia średniej w poziomie: √(σx² + σy²)/√n. */
    val meanPositionError: Double get() = if (count > 1) sqrt(sx * sx + sy * sy) / sqrt(count.toDouble()) else 0.0
}

fun epochStats(epochs: List<Epoch>): EpochStats? {
    if (epochs.isEmpty()) return null
    val n = epochs.size
    // Średnia liczona od pierwszej epoki — bez utraty dokładności przy 7-cyfrowych współrzędnych.
    val x0 = epochs[0].x
    val y0 = epochs[0].y
    val dx = epochs.map { it.x - x0 }
    val dy = epochs.map { it.y - y0 }
    val mx = dx.average()
    val my = dy.average()
    val hs = epochs.mapNotNull { it.h }
    val mh = if (hs.size == n) hs.average() else null
    fun sd(values: List<Double>, mean: Double) = if (values.size < 2) 0.0 else sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1))
    val spread = dx.indices.maxOf { i -> sqrt((dx[i] - mx) * (dx[i] - mx) + (dy[i] - my) * (dy[i] - my)) }
    return EpochStats(
        count = n,
        x = x0 + mx,
        y = y0 + my,
        h = mh,
        sx = sd(dx, mx),
        sy = sd(dy, my),
        sh = mh?.let { sd(hs, it) },
        maxSpread = spread,
    )
}

/**
 * Następny numer punktu: zwiększa liczbę na końcu nazwy z zachowaniem zer wiodących
 * (P009 → P010, 12 → 13, 845/1 → 845/2); bez liczby dopisuje 1 (A → A1). Pomija nazwy zajęte.
 */
fun nextPointName(name: String, taken: Set<String> = emptySet()): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return if ("1" !in taken) "1" else nextPointName("1", taken)
    val match = Regex("^(.*?)(\\d+)$").find(trimmed)
    var prefix: String
    var number: Long
    var width: Int
    if (match == null) {
        prefix = trimmed
        number = 0
        width = 1
    } else {
        prefix = match.groupValues[1]
        val digits = match.groupValues[2]
        number = digits.toLongOrNull() ?: 0
        width = digits.length
    }
    var candidate: String
    var guard = 0
    do {
        number++
        candidate = prefix + number.toString().padStart(width, '0')
        guard++
    } while (candidate in taken && guard < 100_000)
    return candidate
}

/**
 * Czy pozycja leży w zasięgu układu projektu: Polska (φ 48–56°) i — dla PL-2000 —
 * nie dalej niż 2° od południka osiowego strefy (strefa ma ±1,5°). Poza nim X, Y są bezużyteczne.
 */
fun inZone(crs: com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem, latitude: Double, longitude: Double): Boolean {
    if (latitude !in 48.0..56.0) return false
    return if (crs == com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem.PL1992) longitude in 13.0..25.0
    else kotlin.math.abs(longitude - crs.centralMeridianDegrees) <= 2.0
}

/** Kody ostatnio używane w projekcie (najnowsze pierwsze, bez powtórzeń). */
fun recentCodes(codesNewestFirst: List<String?>, limit: Int = 8): List<String> =
    codesNewestFirst.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.distinct().take(limit)
