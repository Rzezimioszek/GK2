package com.wordpress.swiateklukasz.gk2.feature.guide

import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Cel dojścia we współrzędnych płaskich [system]. */
data class GuideTarget(val name: String, val details: String, val at: Coordinates, val system: CoordinateSystem)

/** Położenie celu względem telefonu; azymut topograficzny w stopniach. */
data class Guidance(val distance: Double, val azimuth: Double, val dx: Double, val dy: Double)

fun guidance(from: Coordinates, to: Coordinates): Guidance {
    val dx = to.x - from.x
    val dy = to.y - from.y
    return Guidance(hypot(dx, dy), normalize360(Math.toDegrees(atan2(dy, dx))), dx, dy)
}

fun normalize360(degrees: Double): Double = ((degrees % 360) + 360) % 360

/** Kąt skrętu od kierunku telefonu do celu: −180…180, dodatni w prawo. */
fun turnAngle(azimuth: Double, heading: Double): Double = normalize360(azimuth - heading + 180) - 180

/** Azymut topograficzny północy geograficznej (wpływ zbieżności południków) w miejscu [g], w stopniach. */
fun trueNorthInGrid(system: CoordinateSystem, g: GeographicCoordinates): Double {
    val a = system.fromGeographic(g)
    val b = system.fromGeographic(g.copy(latitude = g.latitude + 0.001))
    return Math.toDegrees(atan2(b.y - a.y, b.x - a.x))
}

/**
 * Kierunek (azymut magnetyczny, stopnie), w który użytkownik kieruje telefon, z macierzy obrotu Androida
 * (urządzenie → wschód, północ, góra; wierszami). Suma kierunku „góry ekranu” i kierunku „za ekran”
 * działa jednakowo dla telefonu trzymanego płasko i pionowo.
 *
 * @param displayRotation obrót ekranu: 0–3 jak Surface.ROTATION_*.
 * @return null, gdy telefon jest ustawiony tak, że kierunku nie ma (np. ekranem w dół).
 */
fun headingOf(r: FloatArray, displayRotation: Int): Double? {
    fun axis(column: Int, sign: Int) = r[column] * sign to r[3 + column] * sign // (wschód, północ)
    val top = when (displayRotation) {
        1 -> axis(0, 1)
        2 -> axis(1, -1)
        3 -> axis(0, -1)
        else -> axis(1, 1)
    }
    val behind = axis(2, -1)
    val east = (top.first + behind.first).toDouble()
    val north = (top.second + behind.second).toDouble()
    if (hypot(east, north) < 0.2) return null
    return normalize360(Math.toDegrees(atan2(east, north)))
}

/** Wygładzanie kierunku najkrótszą drogą przez 0°/360°. */
fun smoothHeading(previous: Double?, next: Double, weight: Double = 0.25): Double =
    if (previous == null) next else normalize360(previous + weight * turnAngle(next, previous))

/** Promień poszukiwań [m]: dokładność pozycji, nie mniej niż 3 m; bez podanej dokładności 10 m. */
fun searchRadius(accuracy: Float?): Int = max(3, ceil((accuracy ?: 10f).toDouble()).roundToInt())

fun directionText(turn: Double): String = when {
    abs(turn) <= 15 -> "na wprost"
    abs(turn) >= 150 -> "za Tobą"
    turn > 0 -> "w prawo"
    else -> "w lewo"
}
