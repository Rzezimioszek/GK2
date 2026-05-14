package com.wordpress.swiateklukasz.gk2.presentation.common

import java.util.Locale

/**
 * Globalny pomocnik do formatowania liczb zmiennoprzecinkowych zgodnie z ustawieniami precyzji projektu.
 */
object PrecisionFormatter {

    /**
     * Formatuje liczbę do określonej liczby miejsc po przecinku.
     * Zawsze używa kropki jako separatora (Locale.US) dla spójności technicznej.
     */
    fun format(value: Double, precision: Int): String {
        val safePrecision = precision.coerceIn(0, 6)
        return String.format(Locale.US, "%.${safePrecision}f", value)
    }
}
