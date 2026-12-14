package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Elipsa błędu średniego punktu.
 *
 * @property semiMajor dłuższa półoś a.
 * @property semiMinor krótsza półoś b.
 * @property azimuth azymut dłuższej półosi w przedziale [0, 200g) (oś elipsy nie ma zwrotu).
 */
data class ErrorEllipse(val semiMajor: Double, val semiMinor: Double, val azimuth: Angle)

/**
 * Elipsa z elementów macierzy kowariancyjnej punktu (Q_xx, Q_yy, Q_xy) i błędu m₀:
 * tg 2α = 2Q_xy / (Q_xx − Q_yy).
 */
fun errorEllipse(qxx: Double, qyy: Double, qxy: Double, m0: Double): ErrorEllipse {
    var alpha = 0.5 * atan2(2 * qxy, qxx - qyy)
    if (alpha < 0) alpha += PI
    val c = cos(alpha)
    val s = sin(alpha)
    val a2 = qxx * c * c + qyy * s * s + 2 * qxy * s * c
    val b2 = qyy * c * c + qxx * s * s - 2 * qxy * s * c
    return ErrorEllipse(m0 * sqrt(max(a2, 0.0)), m0 * sqrt(max(b2, 0.0)), Angle(alpha))
}
