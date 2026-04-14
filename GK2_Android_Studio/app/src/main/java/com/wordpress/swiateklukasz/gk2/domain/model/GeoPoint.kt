package com.wordpress.swiateklukasz.gk2.domain.model

import kotlin.math.sqrt

/**
 * Klasa reprezentująca punkt geodezyjny w układzie współrzędnych płaskich prostokątnych.
 * Zgodnie z konwencją polską (np. EPSG:2180), oś X skierowana jest na północ, a oś Y na wschód.
 *
 * @property x Współrzędna na osi Północ (North).
 * @property y Współrzędna na osi Wschód (East).
 * @property z Wysokość punktu (domyślnie 0.0).
 * @property id Identyfikator punktu (domyślnie pusty ciąg znaków).
 * @property name Nazwa punktu (domyślnie pusty ciąg znaków).
 */
data class GeoPoint(
    val x: Double,
    val y: Double,
    val z: Double = 0.0,
    val id: String = "",
    val name: String = ""
)

/**
 * Oblicza odległość płaską (2D) między bieżącym punktem a innym punktem [other].
 * Obliczenia nie uwzględniają współrzędnej wysokościowej Z.
 *
 * @param other Punkt docelowy, do którego liczona jest odległość.
 * @return Odległość płasaka wyrażona w jednostkach współrzędnych (zazwyczaj metrach).
 */
fun GeoPoint.distanceTo2D(other: GeoPoint): Double {
    val dx = other.x - this.x
    val dy = other.y - this.y
    return sqrt(dx * dx + dy * dy)
}

/**
 * Oblicza odległość przestrzenną (3D) między bieżącym punktem a innym punktem [other].
 * Obliczenia uwzględniają różnicę współrzędnych X, Y oraz Z.
 *
 * @param other Punkt docelowy.
 * @return Odległość przestrzenna.
 */
fun GeoPoint.distanceTo3D(other: GeoPoint): Double {
    val dx = other.x - this.x
    val dy = other.y - this.y
    val dz = other.z - this.z
    return sqrt(dx * dx + dy * dy + dz * dz)
}
