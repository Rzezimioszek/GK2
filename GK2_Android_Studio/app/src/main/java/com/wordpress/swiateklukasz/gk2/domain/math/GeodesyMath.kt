package com.wordpress.swiateklukasz.gk2.domain.math

import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlin.math.*

/**
 * Obliczenia geodezyjne.
 * ZAWSZE operuje na radianach wewnętrznie.
 * Parametry wejściowe/wyjściowe są konwertowane zgodnie z AngleUnit.
 */
object GeodesyMath {

    /**
     * Oblicza azymut w radianach.
     */
    fun azimuthRad(from: GeoPoint, to: GeoPoint): Double {
        val dX = to.x - from.x
        val dY = to.y - from.y
        var angle = atan2(dY, dX)
        if (angle < 0) angle += 2 * PI
        return angle
    }

    /**
     * Oblicza azymut w określonej jednostce.
     */
    fun azimuth(from: GeoPoint, to: GeoPoint, unit: AngleUnit): Double {
        return AngleConverter.fromRadians(azimuthRad(from, to), unit)
    }

    /**
     * Oblicza współrzędne nowego punktu metodą biegunową.
     */
    fun calculatePolarPoint(
        startPoint: GeoPoint,
        distance: Double,
        angle: Double,
        unit: AngleUnit,
        newPointId: String
    ): GeoPoint {
        val azimuthRadians = AngleConverter.toRadians(angle, unit)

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

    /**
     * Oblicza współrzędne przecięcia dwóch okręgów (wcięcia liniowego).
     * Zgodnie z polską konwencją geodezyjną:
     * - Oś X = Północ (North)
     * - Oś Y = Wschód (East)
     *
     * @param pointA Środek pierwszego okręgu.
     * @param pointB Środek drugiego okręgu.
     * @param distanceA Promień pierwszego okręgu (odległość od A).
     * @param distanceB Promień drugiego okręgu (odległość od B).
     * @return Para punktów (P1, P2) lub null, jeśli okręgi się nie przecinają.
     */
    fun calculateLinearIntersection(
        pointA: GeoPoint,
        pointB: GeoPoint,
        distanceA: Double,
        distanceB: Double
    ): Pair<GeoPoint, GeoPoint>? {
        // 1. Odległość między punktami
        val dx = pointB.x - pointA.x
        val dy = pointB.y - pointA.y
        val d = kotlin.math.sqrt(dx * dx + dy * dy)

        // 2. Sprawdzenie warunku przecięcia
        if (d > distanceA + distanceB) return null
        if (d < kotlin.math.abs(distanceA - distanceB)) return null
        if (d == 0.0) return null

        // 3. Punkt pośredni
        val a = (distanceA * distanceA - distanceB * distanceB + d * d) / (2 * d)
        val h = kotlin.math.sqrt(kotlin.math.max(0.0, distanceA * distanceA - a * a))

        // 4. Punkt bazowy
        val xm = pointA.x + a * dx / d
        val ym = pointA.y + a * dy / d

        // 5. Dwa rozwiązania (przesunięcie prostopadłe)
        val rx = -dy * (h / d)
        val ry = dx * (h / d)

        val p1 = GeoPoint(
            id = java.util.UUID.randomUUID().toString(),
            name = "P1",
            x = xm + rx,
            y = ym + ry,
            z = pointA.z
        )
        val p2 = GeoPoint(
            id = java.util.UUID.randomUUID().toString(),
            name = "P2",
            x = xm - rx,
            y = ym - ry,
            z = pointA.z
        )

        return Pair(p1, p2)
    }

    /**
     * Oblicza kąt poziom mierzony w prawo między lewym a prawym punktem.
     *
     * @param leftPoint Punkt lewy (lewe ramię).
     * @param vertexPoint Punkt wierzchołkowy (stanowisko).
     * @param rightPoint Punkt prawy (prawe ramię).
     * @param unit Jednostka wynikowa.
     * @return Kąt w określonej jednostce.
     */
    fun calculateAngle(
        leftPoint: GeoPoint,
        vertexPoint: GeoPoint,
        rightPoint: GeoPoint,
        unit: AngleUnit
    ): Double {
        val azLeft = azimuthRad(vertexPoint, leftPoint)
        val azRight = azimuthRad(vertexPoint, rightPoint)

        var angle = azRight - azLeft
        if (angle < 0) angle += 2 * PI

        return AngleConverter.fromRadians(angle, unit)
    }

    /**
     * Oblicza współrzędne punktu metodą wcięcia kątowego (wzór cotangensowy Hausbrandta).
     *
     * @param pointA Punkt bazowy A.
     * @param pointB Punkt bazowy B.
     * @param alpha Kąt alfa przy punkcie A.
     * @param beta Kąt beta przy punkcie B.
     * @param unit Jednostka kątów wejściowych.
     * @return Punkt wcięcia lub null w przypadku błędu.
     */
    fun calculateAngularIntersection(
        pointA: GeoPoint,
        pointB: GeoPoint,
        alpha: Double,
        beta: Double,
        unit: AngleUnit
    ): GeoPoint? {
        val alphaRad = AngleConverter.toRadians(alpha, unit)
        val betaRad = AngleConverter.toRadians(beta, unit)

        val ctgA = 1.0 / tan(alphaRad)
        val ctgB = 1.0 / tan(betaRad)

        val denominator = ctgA + ctgB
        if (kotlin.math.abs(denominator) < 1e-12) return null

        val x = (pointA.x * ctgB + pointB.x * ctgA + (pointA.y - pointB.y)) / denominator
        val y = (pointA.y * ctgB + pointB.y * ctgA + (pointB.x - pointA.x)) / denominator

        return GeoPoint(
            id = java.util.UUID.randomUUID().toString(),
            name = "W",
            x = x,
            y = y,
            z = pointA.z
        )
    }

    /**
     * Oblicza współrzędne punktu na prostej wyznaczonej przez dwa punkty.
     */
    fun calculatePointOnLine(
        pointA: GeoPoint,
        pointB: GeoPoint,
        distanceFromA: Double
    ): GeoPoint {
        val az = azimuthRad(pointA, pointB)
        
        val dX = distanceFromA * cos(az)
        val dY = distanceFromA * sin(az)
        
        return GeoPoint(
            id = java.util.UUID.randomUUID().toString(),
            name = "P",
            x = pointA.x + dX,
            y = pointA.y + dY,
            z = pointA.z
        )
    }

    /**
     * Oblicza współrzędne punktu metodą wcięcia wstecz (metoda Tienstra).
     *
     * @param pointL Punkt lewy.
     * @param pointM Punkt środkowy.
     * @param pointR Punkt prawy.
     * @param alpha Kąt alfa (L-P-M).
     * @param beta Kąt beta (M-P-R).
     * @param unit Jednostka kątów wejściowych.
     * @return Punkt wcięcia lub null.
     */
    fun calculateResection(
        pointL: GeoPoint,
        pointM: GeoPoint,
        pointR: GeoPoint,
        alpha: Double,
        beta: Double,
        unit: AngleUnit
    ): GeoPoint? {
        val a1 = AngleConverter.toRadians(alpha, unit)
        val a2 = AngleConverter.toRadians(beta, unit)
        val a3 = 2 * PI - (a1 + a2)

        fun getInteriorAngle(vertex: GeoPoint, p1: GeoPoint, p2: GeoPoint): Double {
            val az1 = azimuthRad(vertex, p1)
            val az2 = azimuthRad(vertex, p2)
            var diff = az2 - az1
            while (diff < 0) diff += 2 * PI
            while (diff >= 2 * PI) diff -= 2 * PI
            return if (diff > PI) 2 * PI - diff else diff
        }

        val angleL = getInteriorAngle(pointL, pointR, pointM)
        val angleM = getInteriorAngle(pointM, pointL, pointR)
        val angleR = getInteriorAngle(pointR, pointM, pointL)

        val wL = 1.0 / (1.0/tan(angleL) - 1.0/tan(a2))
        val wM = 1.0 / (1.0/tan(angleM) - 1.0/tan(a3))
        val wR = 1.0 / (1.0/tan(angleR) - 1.0/tan(a1))

        val sumW = wL + wM + wR
        if (kotlin.math.abs(sumW) < 1e-10 || sumW.isNaN() || sumW.isInfinite()) return null

        val x = (wL * pointL.x + wM * pointM.x + wR * pointR.x) / sumW
        val y = (wL * pointL.y + wM * pointM.y + wR * pointR.y) / sumW

        return GeoPoint(
            id = java.util.UUID.randomUUID().toString(),
            name = "P",
            x = x,
            y = y,
            z = pointM.z
        )
    }

    /**
     * Oblicza pole powierzchni wieloboku wzorem Gaussa.
     *
     * @param points Lista punktów tworzących wielobok (w kolejności obchodu).
     * @return Pole powierzchni w m2.
     */
    fun calculateArea(points: List<GeoPoint>): Double {
        if (points.size < 3) return 0.0
        
        var sum = 0.0
        val n = points.size

        for (i in points.indices) {
            val prev = points[(i - 1 + n) % n]
            val next = points[(i + 1) % n]

            // Wzór Gaussa: 2F = suma(Xi * (Yi+1 - Yi-1))
            sum += points[i].x * (next.y - prev.y)
        }

        return kotlin.math.abs(sum) / 2.0
    }
}
