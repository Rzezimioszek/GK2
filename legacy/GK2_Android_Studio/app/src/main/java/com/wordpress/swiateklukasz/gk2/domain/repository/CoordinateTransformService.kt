package com.wordpress.swiateklukasz.gk2.domain.repository

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.*

/**
 * Serwis obsługujący transformację współrzędnych między układem PL-2000 a WGS84.
 * Układ PL-2000 (ETRF2000) jest standardem geodezyjnym w Polsce.
 * MapLibre / GPS używają WGS84 (EPSG:4326).
 */
class CoordinateTransformService {

    companion object {
        // Parametry elipsoidy GRS80 (używanej w PL-2000)
        private const val a = 6378137.0
        private const val f = 1 / 298.257222101
        private const val b = a * (1 - f)
        private const val e2 = (a * a - b * b) / (a * a)
        
        // Stałe układu 2000
        private const val k0 = 0.999923
        private const val R0 = 180.0 / PI
    }

    /**
     * Transformuje punkt z PL-2000 na WGS84 (uproszczony algorytm Gaussa-Krügera).
     * PL-2000: X (Północ), Y (Wschód)
     * WGS84: Latitude, Longitude
     */
    fun pl2000ToWgs84(x: Double, y: Double): Pair<Double, Double> {
        // 1. Określenie południka osiowego (L0) na podstawie współrzędnej Y
        // Y w PL-2000: [strefa]*1000000 + 500000 + dY
        val strefa = (y / 1000000.0).toInt()
        val L0 = strefa * 3.0
        val lambda0 = L0 * PI / 180.0

        // 2. Przeliczenie na układ Gaussa-Krugera
        val yGK = (y - (strefa * 1000000.0 + 500000.0)) / k0
        val xGK = x / k0

        // 3. Algorytm odwrotny (uproszczony)
        val ei = (1 - sqrt(1 - e2)) / (1 + sqrt(1 - e2))
        val M = xGK
        val mu = M / (a * (1 - e2 / 4.0 - 3.0 * e2 * e2 / 64.0 - 5.0 * e2 * e2 * e2 / 256.0))
        
        val phi1 = mu + (3.0 * ei / 2.0 - 27.0 * ei * ei * ei / 32.0) * sin(2.0 * mu) +
                (21.0 * ei * ei / 16.0 - 55.0 * ei * ei * ei * ei / 32.0) * sin(4.0 * mu) +
                (151.0 * ei * ei * ei / 96.0) * sin(6.0 * mu)

        val R1 = a * (1 - e2) / (1 - e2 * sin(phi1) * sin(phi1)).pow(1.5)
        val N1 = a / sqrt(1 - e2 * sin(phi1) * sin(phi1))
        val T1 = tan(phi1) * tan(phi1)
        val C1 = e2 / (1 - e2) * cos(phi1) * cos(phi1)
        val D = yGK / N1

        val lat = phi1 - (N1 * tan(phi1) / R1) * (D * D / 2.0 - (5.0 + 3.0 * T1 + 10.0 * C1 - 4.0 * C1 * C1 - 9.0 * e2 / (1 - e2)) * D.pow(4.0) / 24.0)
        val lon = lambda0 + (D - (1.0 + 2.0 * T1 + C1) * D.pow(3.0) / 6.0 + 
                (5.0 - 2.0 * C1 + 28.0 * T1 - 3.0 * C1 * C1 + 8.0 * e2 / (1 - e2) + 24.0 * T1 * T1) * D.pow(5.0) / 120.0) / cos(phi1)

        return Pair(lat * R0, lon * R0)
    }

    /**
     * Transformuje punkt z WGS84 na PL-2000.
     */
    fun wgs84ToPl2000(lat: Double, lon: Double): Pair<Double, Double> {
        val phi = lat * PI / 180.0
        val lambda = lon * PI / 180.0

        // 1. Wybór strefy (południk osiowy co 3 stopnie)
        val strefa = round(lon / 3.0).toInt()
        val L0 = strefa * 3.0
        val lambda0 = L0 * PI / 180.0
        val dL = lambda - lambda0

        // 2. Parametry pomocnicze
        val N = a / sqrt(1 - e2 * sin(phi) * sin(phi))
        val T = tan(phi) * tan(phi)
        val C = e2 / (1 - e2) * cos(phi) * cos(phi)
        val A = dL * cos(phi)

        // 3. Łuk południka (M)
        val M = a * ((1 - e2 / 4.0 - 3.0 * e2 * e2 / 64.0 - 5.0 * e2 * e2 * e2 / 256.0) * phi -
                (3.0 * e2 / 8.0 + 3.0 * e2 * e2 / 32.0 + 45.0 * e2 * e2 * e2 / 1024.0) * sin(2.0 * phi) +
                (15.0 * e2 * e2 / 256.0 + 45.0 * e2 * e2 * e2 / 1024.0) * sin(4.0 * phi) -
                (35.0 * e2 * e2 * e2 / 3072.0) * sin(6.0 * phi))

        // 4. Współrzędne Gaussa-Krugera
        val xGK = M + N * tan(phi) * (A * A / 2.0 + (5.0 - T + 9.0 * C + 4.0 * C * C) * A.pow(4.0) / 24.0)
        val yGK = N * (A + (1.0 - T + C) * A.pow(3.0) / 6.0 + (5.0 - 18.0 * T + T * T + 72.0 * C - 58.0 * e2 / (1 - e2)) * A.pow(5.0) / 120.0)

        // 5. Przeliczenie na układ 2000
        val x2000 = xGK * k0
        val y2000 = yGK * k0 + strefa * 1000000.0 + 500000.0

        return Pair(x2000, y2000)
    }

    /**
     * Mapuje listę punktów domenowych na format gotowy dla MapLibre (WGS84).
     */
    fun transformPointsToWgs84(points: List<GeoPoint>): List<GeoPoint> {
        return points.map { point ->
            val (lat, lon) = pl2000ToWgs84(point.x, point.y)
            point.copy(x = lat, y = lon) // W MapLibre: X=Lat, Y=Lon
        }
    }
}
