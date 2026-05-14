package com.wordpress.swiateklukasz.gk2.domain.math

import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
import kotlin.math.PI

/**
 * Pomocnik do konwersji jednostek kątowych.
 * Zapewnia spójność obliczeń trygonometrycznych, które zawsze operują na radianach.
 */
object AngleConverter {

    /**
     * Konwertuje wartość w danej jednostce na radiany.
     */
    fun toRadians(value: Double, unit: AngleUnit): Double {
        return when (unit) {
            AngleUnit.DEG -> value * PI / 180.0
            AngleUnit.GRAD -> value * PI / 200.0
            AngleUnit.RAD -> value
        }
    }

    /**
     * Konwertuje wartość z radianów na docelową jednostkę.
     */
    fun fromRadians(value: Double, unit: AngleUnit): Double {
        return when (unit) {
            AngleUnit.DEG -> value * 180.0 / PI
            AngleUnit.GRAD -> value * 200.0 / PI
            AngleUnit.RAD -> value
        }
    }
}
