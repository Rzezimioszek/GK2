package com.wordpress.swiateklukasz.gk2.ui

import com.wordpress.swiateklukasz.gk2.core.geodesy.Angle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit

/**
 * Liczba wpisana przez użytkownika: kropka lub przecinek dziesiętny, spacje tysięcy ignorowane.
 * null — puste lub niepoprawne.
 */
fun parseNumber(text: String): Double? {
    val cleaned = text.trim().replace(" ", "").replace(' '.toString(), "").replace(',', '.')
    if (cleaned.isEmpty()) return null
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
}

private val angleSeparators = Regex("[\\s°'′\"″gcC:-]+")

/**
 * Kąt w jednostce projektu. Poza zapisem dziesiętnym przyjmuje zapis trzyczęściowy:
 * - stopnie: „54 26 55,5”, „54°26′55.5″”, „54-26-55” → stopnie, minuty, sekundy;
 * - grady: „245 57 20” → 245g 57c 20cc = 245,5720g (jak w tabelach obliczeniowych).
 * Ujemny znak dozwolony tylko na początku.
 */
fun parseAngle(text: String, unit: AngleUnit): Angle? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val negative = trimmed.startsWith("-")
    val body = trimmed.removePrefix("-").trim()
    val parts = body.split(angleSeparators).filter { it.isNotEmpty() }
    val value = when {
        parts.size == 1 -> parseNumber(parts[0])
        unit == AngleUnit.RAD -> null
        parts.size in 2..3 -> {
            val numbers = parts.map { parseNumber(it) ?: return null }
            // Części poza pierwszą: całkowite minuty/centygrady i sekundy/centycentygrady < 60 lub < 100.
            val limit = if (unit == AngleUnit.DEG) 60.0 else 100.0
            if (numbers.drop(1).any { it < 0 || it >= limit }) return null
            if (numbers.size == 3 && numbers[1] % 1.0 != 0.0) return null
            if (unit == AngleUnit.DEG) {
                numbers[0] + numbers[1] / 60 + numbers.getOrElse(2) { 0.0 } / 3600
            } else {
                numbers[0] + numbers[1] / 100 + numbers.getOrElse(2) { 0.0 } / 10_000
            }
        }
        else -> null
    } ?: return null
    return Angle.of(if (negative) -value else value, unit)
}

/** Podpowiedź formatu pod polem kąta. */
fun angleHint(unit: AngleUnit): String = when (unit) {
    AngleUnit.GRAD -> "np. 245.5720 lub 245 57 20 (g c cc)"
    AngleUnit.DEG -> "np. 54.4486 lub 54 26 55 (° ′ ″)"
    AngleUnit.RAD -> "radiany, np. 0.7854"
}
