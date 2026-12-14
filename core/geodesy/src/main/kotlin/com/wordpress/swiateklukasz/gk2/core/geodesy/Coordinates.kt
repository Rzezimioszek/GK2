package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.hypot

/**
 * Współrzędne płaskie prostokątne w konwencji polskiej: **X = Północ, Y = Wschód** (metry).
 *
 * Celowo bez identyfikatora i nazwy — tożsamość punktu należy do warstwy danych,
 * a obliczenia operują wyłącznie na geometrii.
 */
data class Coordinates(val x: Double, val y: Double) {

    fun distanceTo(other: Coordinates): Double = hypot(other.x - x, other.y - y)

    operator fun plus(other: Coordinates) = Coordinates(x + other.x, y + other.y)
    operator fun minus(other: Coordinates) = Coordinates(x - other.x, y - other.y)
}
