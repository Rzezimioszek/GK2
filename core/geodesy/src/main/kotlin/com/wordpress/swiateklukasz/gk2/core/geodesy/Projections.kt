package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.atanh
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

/** Współrzędne geograficzne w stopniach (szerokość φ, długość λ). */
data class GeographicCoordinates(val latitude: Double, val longitude: Double)

/**
 * Państwowe układy współrzędnych płaskich (odwzorowanie Gaussa-Krügera na elipsoidzie GRS80).
 *
 * Konwencja jak w całej aplikacji: X — północ, Y — wschód.
 * Układ odniesienia ETRF2000 utożsamiamy z WGS84 (różnica rzędu kilkudziesięciu cm) —
 * wystarcza do wyświetlania na mapie, nie do prac wymagających transformacji między realizacjami.
 */
enum class CoordinateSystem(
    val epsg: Int,
    val label: String,
    internal val centralMeridian: Double,
    internal val scale: Double,
    internal val falseEasting: Double,
    internal val falseNorthing: Double,
) {
    PL2000_5(2176, "PL-2000 strefa 5 (15°E)", 15.0, 0.999923, 5_500_000.0, 0.0),
    PL2000_6(2177, "PL-2000 strefa 6 (18°E)", 18.0, 0.999923, 6_500_000.0, 0.0),
    PL2000_7(2178, "PL-2000 strefa 7 (21°E)", 21.0, 0.999923, 7_500_000.0, 0.0),
    PL2000_8(2179, "PL-2000 strefa 8 (24°E)", 24.0, 0.999923, 8_500_000.0, 0.0),
    PL1992(2180, "PL-1992", 19.0, 0.9993, 500_000.0, -5_300_000.0),
    ;

    /** Długość geograficzna południka osiowego [°]. */
    val centralMeridianDegrees: Double get() = centralMeridian

    fun toGeographic(c: Coordinates): GeographicCoordinates =
        TransverseMercator.inverse((c.x - falseNorthing) / scale, (c.y - falseEasting) / scale, centralMeridian)

    fun fromGeographic(g: GeographicCoordinates): Coordinates {
        val (northing, easting) = TransverseMercator.forward(g.latitude, g.longitude, centralMeridian)
        return Coordinates(northing * scale + falseNorthing, easting * scale + falseEasting)
    }

    companion object {
        fun fromEpsg(epsg: Int): CoordinateSystem? = entries.firstOrNull { it.epsg == epsg }

        /** Strefa PL-2000 dla długości geograficznej (granice co 3° wokół 15°, 18°, 21°, 24°). */
        fun pl2000ZoneFor(longitude: Double): CoordinateSystem = when {
            longitude < 16.5 -> PL2000_5
            longitude < 19.5 -> PL2000_6
            longitude < 22.5 -> PL2000_7
            else -> PL2000_8
        }

        /**
         * Zgadywanie układu ze współrzędnych punktów (do podpowiedzi w ustawieniach):
         * PL-2000 ma Y = numer strefy × 10⁶ + …, PL-1992 — X i Y w setkach tysięcy metrów.
         * null, gdy współrzędne nie pasują jednoznacznie (np. układ lokalny).
         */
        fun guess(points: List<Coordinates>): CoordinateSystem? {
            if (points.isEmpty()) return null
            val inPoland = points.all { it.x in 5_400_000.0..6_100_000.0 }
            if (inPoland) {
                val zones = points.map { (it.y / 1_000_000).toInt() }.toSet()
                val zone = zones.singleOrNull() ?: return null
                return entries.firstOrNull { it != PL1992 && it.falseEasting.toInt() / 1_000_000 == zone }
                    ?.takeIf { points.all { p -> (p.y % 1_000_000) in 200_000.0..800_000.0 } }
            }
            val pl1992 = points.all { it.x in 120_000.0..790_000.0 && it.y in 140_000.0..900_000.0 }
            return if (pl1992) PL1992 else null
        }
    }
}

/**
 * Odwzorowanie poprzeczne Mercatora (Gaussa-Krügera) — szeregi Krügera 6. rzędu
 * względem trzeciego spłaszczenia n (C. F. F. Karney, „Transverse Mercator with an accuracy of
 * a few nanometers”, J. Geodesy 85, 2011). Dokładność w pasie ±3° — ułamki milimetra.
 */
internal object TransverseMercator {
    private const val A_GRS80 = 6_378_137.0
    private const val F_GRS80 = 1 / 298.257222101

    private val n = F_GRS80 / (2 - F_GRS80)
    private val e = sqrt(F_GRS80 * (2 - F_GRS80))
    private val e2 = e * e

    /** Promień prostujący A. */
    private val rectifying = A_GRS80 / (1 + n) * (1 + n * n / 4 + n * n * n * n / 64 + n * n * n * n * n * n / 256)

    private val alpha: DoubleArray
    private val beta: DoubleArray

    init {
        val n2 = n * n
        val n3 = n2 * n
        val n4 = n3 * n
        val n5 = n4 * n
        val n6 = n5 * n
        alpha = doubleArrayOf(
            n / 2 - 2 * n2 / 3 + 5 * n3 / 16 + 41 * n4 / 180 - 127 * n5 / 288 + 7891 * n6 / 37800,
            13 * n2 / 48 - 3 * n3 / 5 + 557 * n4 / 1440 + 281 * n5 / 630 - 1983433 * n6 / 1935360,
            61 * n3 / 240 - 103 * n4 / 140 + 15061 * n5 / 26880 + 167603 * n6 / 181440,
            49561 * n4 / 161280 - 179 * n5 / 168 + 6601661 * n6 / 7257600,
            34729 * n5 / 80640 - 3418889 * n6 / 1995840,
            212378941 * n6 / 319334400,
        )
        beta = doubleArrayOf(
            n / 2 - 2 * n2 / 3 + 37 * n3 / 96 - n4 / 360 - 81 * n5 / 512 + 96199 * n6 / 604800,
            n2 / 48 + n3 / 15 - 437 * n4 / 1440 + 46 * n5 / 105 - 1118711 * n6 / 3870720,
            17 * n3 / 480 - 37 * n4 / 840 - 209 * n5 / 4480 + 5569 * n6 / 90720,
            4397 * n4 / 161280 - 11 * n5 / 504 - 830251 * n6 / 7257600,
            4583 * n5 / 161280 - 108847 * n6 / 3991680,
            20648693 * n6 / 638668800,
        )
    }

    /** τ' (tangens szerokości konforemnej) z τ = tg φ. */
    private fun conformalTau(tau: Double): Double {
        val sigma = sinh(e * atanh(e * tau / hypot(1.0, tau)))
        return tau * hypot(1.0, sigma) - sigma * hypot(1.0, tau)
    }

    /** @return (northing, easting) w metrach na elipsoidzie, przed skalą i przesunięciem układu. */
    fun forward(latitudeDeg: Double, longitudeDeg: Double, centralMeridianDeg: Double): Pair<Double, Double> {
        val phi = Math.toRadians(latitudeDeg)
        val lambda = Math.toRadians(longitudeDeg - centralMeridianDeg)
        val tauPrime = conformalTau(tan(phi))
        val xiPrime = atan2(tauPrime, cos(lambda))
        val etaPrime = asinh(sin(lambda) / hypot(tauPrime, cos(lambda)))
        var xi = xiPrime
        var eta = etaPrime
        for (j in 1..6) {
            xi += alpha[j - 1] * sin(2 * j * xiPrime) * cosh(2 * j * etaPrime)
            eta += alpha[j - 1] * cos(2 * j * xiPrime) * sinh(2 * j * etaPrime)
        }
        return rectifying * xi to rectifying * eta
    }

    fun inverse(northing: Double, easting: Double, centralMeridianDeg: Double): GeographicCoordinates {
        val xi = northing / rectifying
        val eta = easting / rectifying
        var xiPrime = xi
        var etaPrime = eta
        for (j in 1..6) {
            xiPrime -= beta[j - 1] * sin(2 * j * xi) * cosh(2 * j * eta)
            etaPrime -= beta[j - 1] * cos(2 * j * xi) * sinh(2 * j * eta)
        }
        val tauPrime = sin(xiPrime) / hypot(sinh(etaPrime), cos(xiPrime))
        val lambda = atan2(sinh(etaPrime), cos(xiPrime))
        // τ z τ' metodą Newtona (zbieżność w 2–3 krokach).
        var tau = tauPrime
        repeat(5) {
            val tp = conformalTau(tau)
            val delta = (tauPrime - tp) / hypot(1.0, tp) * (1 + (1 - e2) * tau * tau) / ((1 - e2) * hypot(1.0, tau))
            tau += delta
            if (abs(delta) < 1e-15) return@repeat
        }
        return GeographicCoordinates(Math.toDegrees(atan(tau)), centralMeridianDeg + Math.toDegrees(lambda))
    }
}
