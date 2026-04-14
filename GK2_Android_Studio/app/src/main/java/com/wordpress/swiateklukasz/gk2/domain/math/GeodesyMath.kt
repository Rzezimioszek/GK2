package com.wordpress.swiateklukasz.gk2.domain.math

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.PI
import kotlin.math.atan2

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
}
