package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.abs

/**
 * Stanowisko niwelatora: odczyty z łat [m].
 *
 * @property back odczyt wstecz (na punkt poprzedni).
 * @property fore odczyt w przód (na punkt następny).
 * @property back2 odczyt wstecz po zmianie wysokości instrumentu (razem z [fore2] albo wcale).
 * @property intermediates odczyty pośrednie z pierwszego ustawienia instrumentu.
 */
data class LevelingStation(
    val back: Double,
    val fore: Double,
    val back2: Double? = null,
    val fore2: Double? = null,
    val intermediates: List<Double> = emptyList(),
) {
    val difference1: Double get() = back - fore
    val difference2: Double? get() = if (back2 != null && fore2 != null) back2 - fore2 else null

    /** Przewyższenie stanowiska: średnia z dwóch pomiarów albo jedyny pomiar. */
    val difference: Double get() = difference2?.let { (difference1 + it) / 2 } ?: difference1

    /** Różnica przewyższeń z obu ustawień — kontrola na stanowisku. */
    val setupDiscrepancy: Double? get() = difference2?.let { difference1 - it }
}

/**
 * Obliczony ciąg niwelacyjny.
 *
 * @property foreHeights wysokości punktów „w przód” kolejnych stanowisk (po rozrzuceniu odchyłki).
 * @property intermediateHeights wysokości punktów pośrednich, w kolejności odczytów na stanowiskach.
 * @property misclosure f = ΣΔh − (H_końca − H_początku); null dla ciągu wiszącego.
 * @property corrections poprawki przewyższeń stanowisk (−f/n); zera dla ciągu wiszącego.
 */
data class LevelingRun(
    val foreHeights: List<Double>,
    val intermediateHeights: List<List<Double>>,
    val heightDifference: Double,
    val sumBack: Double,
    val sumFore: Double,
    val misclosure: Double?,
    val corrections: List<Double>,
    val maxSetupDiscrepancy: Double?,
)

/**
 * Dziennik niwelacji geometrycznej: ciąg od [startHeight], opcjonalnie zamknięty na [endHeight].
 * Odchyłka jest rozrzucana równo na stanowiska. Punkty pośrednie liczone są z wysokości osi celowej
 * pierwszego ustawienia (wyrównane H punktu wstecz + odczyt wstecz).
 */
fun levelingRun(startHeight: Double, stations: List<LevelingStation>, endHeight: Double? = null): GeodesyResult<LevelingRun> {
    if (stations.isEmpty()) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    if (stations.any { (it.back2 == null) != (it.fore2 == null) }) return failure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
    val total = stations.sumOf { it.difference }
    val misclosure = endHeight?.let { total - (it - startHeight) }
    val correction = misclosure?.let { -it / stations.size } ?: 0.0
    var h = startHeight
    val fore = ArrayList<Double>()
    val intermediate = ArrayList<List<Double>>()
    stations.forEach { s ->
        intermediate += s.intermediates.map { h + s.back - it }
        h += s.difference + correction
        fore += h
    }
    fun mean(a: Double, b: Double?) = if (b == null) a else (a + b) / 2
    return success(
        LevelingRun(
            foreHeights = fore,
            intermediateHeights = intermediate,
            heightDifference = total,
            sumBack = stations.sumOf { mean(it.back, it.back2) },
            sumFore = stations.sumOf { mean(it.fore, it.fore2) },
            misclosure = misclosure,
            corrections = stations.map { correction },
            maxSetupDiscrepancy = stations.mapNotNull { it.setupDiscrepancy }.maxOfOrNull { abs(it) },
        ),
    )
}
