package com.wordpress.swiateklukasz.gk2.domain.model

enum class CoordinateSystem {
    PL2000,
    PL1992,
    WGS84
}

enum class AngleUnit(val label: String) {
    DEG("°"),   // Stopnie
    GRAD("g"),  // Grady
    RAD("rad")  // Radiany
}

data class ProjectSettings(
    val coordinateSystem: CoordinateSystem = CoordinateSystem.PL2000,
    val angleUnit: AngleUnit = AngleUnit.GRAD,
    val precision: Int = 3
) {
    init {
        require(precision in 0..6) { "Precyzja musi być w zakresie 0-6" }
    }
}
