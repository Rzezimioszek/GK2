package com.wordpress.swiateklukasz.gk2.core.geodesy

/** Jednostka kątowa używana na wejściu i wyjściu obliczeń (wewnętrznie zawsze radiany). */
enum class AngleUnit(val label: String) {
    DEG("°"),   // Stopnie
    GRAD("g"),  // Grady
    RAD("rad")  // Radiany
}
