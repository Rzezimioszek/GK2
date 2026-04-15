package com.wordpress.swiateklukasz.gk2.domain.math

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Obliczenia geodezyjne.
 */
object GeodesyMath {

    /**
     * Oblicza azymut (kąt kierunkowy) między dwoma punktami.
     * Zgodnie z polską konwencją geodezyjną (np. układ 2000, EPSG:2180):
     * - Oś X skierowana jest na Północ (North).
     * - Oś Y skierowana jest na Wschód (East).
     *
     * Azymut liczony jest od kierunku północnego (oś X) w prawo (zgodnie z ruchem wskazówek zegara).
     *
     * @param from Punkt początkowy.
     * @param to Punkt końcowy.
     * @return Azymut w radianach w zakresie [0, 2π).
     */
    fun azimuth(from: GeoPoint, to: GeoPoint): Double {
        val dX = to.x - from.x // Różnica współrzędnych północnych
        val dY = to.y - from.y // Różnica współrzędnych wschodnich

        // atan2(y, x) zwraca kąt w radianach w przedziale (-π, π].
        // W naszej konwencji (X=N, Y=E) atan2(dY, dX) daje kąt od osi X (N) w stronę osi Y (E).
        var angle = atan2(dY, dX)

        // Normalizacja do zakresu [0, 2π)
        if (angle < 0) {
            angle += 2 * PI
        }

        return angle
    }

    /**
     * Oblicza azymut w gradach [0, 400).
     */
    fun azimuthGrads(from: GeoPoint, to: GeoPoint): Double {
        val rad = azimuth(from, to)
        return rad * 200.0 / PI
    }

    /**
     * Oblicza współrzędne nowego punktu metodą biegunową.
     * Zgodnie z polską konwencją geodezyjną:
     * - Oś X = Północ (North)
     * - Oś Y = Wschód (East)
     * - Azymut liczony od osi X (N) zgodnie z ruchem wskazówek zegara.
     *
     * @param startPoint Punkt stanowiska.
     * @param distance Odległość pozioma [m].
     * @param azimuthGrads Azymut w gradach [0, 400).
     * @param newPointId Identyfikator nowego punktu.
     * @return Nowy punkt o obliczonych współrzędnych.
     */
    fun calculatePolarPoint(
        startPoint: GeoPoint,
        distance: Double,
        azimuthGrads: Double,
        newPointId: String
    ): GeoPoint {
        // Konwersja gradów na radiany: 200g = PI rad
        val azimuthRadians = azimuthGrads * PI / 200.0

        // Obliczenie przyrostów (delta)
        // W geodezji (X=N, Y=E): deltaX = d * cos(az), deltaY = d * sin(az)
        val deltaX = distance * cos(azimuthRadians)
        val deltaY = distance * sin(azimuthRadians)

        return GeoPoint(
            id = newPointId,
            name = newPointId,
            x = startPoint.x + deltaX,
            y = startPoint.y + deltaY,
            z = startPoint.z
        )
    }
}
