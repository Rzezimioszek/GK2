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

    /**
     * Oblicza współrzędne nowego punktu metodą ortogonalną (domiaru).
     * Zgodnie z polską konwencją geodezyjną:
     * - Oś X = Północ (North)
     * - Oś Y = Wschód (East)
     * - chainage: odległość od punktu A w kierunku B
     * - offset: dodatni (+) w PRAWO, ujemny (-) w LEWO
     *
     * @param pointA Punkt początkowy linii osnowy.
     * @param pointB Punkt końcowy linii osnowy.
     * @param chainage Bieżąca (odległość wzdłuż linii).
     * @param offset Domiar (odległość prostopadła).
     * @param newPointId Identyfikator nowego punktu.
     * @return Nowy punkt o obliczonych współrzędnych.
     */
    fun calculateOrthogonalPoint(
        pointA: GeoPoint,
        pointB: GeoPoint,
        chainage: Double,
        offset: Double,
        newPointId: String
    ): GeoPoint {
        // 1. Oblicz azymut A->B (w radianach)
        val deltaX = pointB.x - pointA.x
        val deltaY = pointB.y - pointA.y
        val azimuth = atan2(deltaY, deltaX)

        // 2. Przyrosty dla chainage (wzdłuż linii)
        val dX1 = chainage * cos(azimuth)
        val dY1 = chainage * sin(azimuth)

        // 3. Azymut prostopadły (w prawo: +90 stopni = +PI/2)
        val perpendicularAzimuth = azimuth + PI / 2.0

        // 4. Przyrosty dla offset (prostopadle)
        val dX2 = offset * cos(perpendicularAzimuth)
        val dY2 = offset * sin(perpendicularAzimuth)

        // 5. Współrzędne wynikowe
        val x = pointA.x + dX1 + dX2
        val y = pointA.y + dY1 + dY2

        // 6. Wynik
        return GeoPoint(
            id = newPointId,
            name = newPointId,
            x = x,
            y = y,
            z = pointA.z
        )
    }
}
