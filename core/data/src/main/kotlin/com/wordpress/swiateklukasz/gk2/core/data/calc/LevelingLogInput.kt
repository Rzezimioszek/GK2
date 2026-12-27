package com.wordpress.swiateklukasz.gk2.core.data.calc

import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.LevelingRun
import com.wordpress.swiateklukasz.gk2.core.geodesy.LevelingStation
import com.wordpress.swiateklukasz.gk2.core.geodesy.levelingRun
import com.wordpress.swiateklukasz.gk2.core.geodesy.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.sqrt

/** Odczyt pośredni na punkt [name] [m]. */
@Serializable
data class IntermediateReading(val name: String, val reading: Double)

/** Stanowisko dziennika: punkt w przód [foreName] i odczyty [m]; punkt wstecz to punkt w przód poprzedniego stanowiska. */
@Serializable
data class LevelingLogStation(
    val foreName: String,
    val back: Double,
    val fore: Double,
    val back2: Double? = null,
    val fore2: Double? = null,
    val intermediates: List<IntermediateReading> = emptyList(),
)

/**
 * Dziennik niwelacji: ciąg od repera [start], opcjonalnie zamknięty na [end] (może to być ten sam reper).
 *
 * @property lengthKm długość ciągu — z [toleranceMmPerKm] daje odchyłkę dopuszczalną k·√L.
 * @property setupToleranceMm dopuszczalna różnica przewyższeń z dwóch ustawień na stanowisku.
 */
@Serializable
@SerialName("levelingLog")
data class LevelingLogInput(
    val start: HeightSnapshot,
    val stations: List<LevelingLogStation>,
    val end: HeightSnapshot? = null,
    val lengthKm: Double? = null,
    val toleranceMmPerKm: Double? = null,
    val setupToleranceMm: Double? = null,
) : CalculationInput {
    override val title get() = "Dziennik niwelacji: ${start.name} → ${stations.lastOrNull()?.foreName.orEmpty()}"

    /** Nazwa punktu wstecz na stanowisku [index]. */
    fun backName(index: Int): String = if (index == 0) start.name else stations[index - 1].foreName

    fun run(): GeodesyResult<LevelingRun> = levelingRun(
        start.h,
        stations.map { s -> LevelingStation(s.back, s.fore, s.back2, s.fore2, s.intermediates.map { it.reading }) },
        end?.h,
    )

    override fun compute(): GeodesyResult<CalculationOutput> = run().map { r ->
        val fixed = setOfNotNull(start.name, end?.name)
        val heights = LinkedHashMap<String, Double>()
        stations.forEachIndexed { i, s ->
            s.intermediates.zip(r.intermediateHeights[i]).forEach { (p, h) -> if (p.name !in fixed) heights.getOrPut(p.name) { h } }
            if (s.foreName !in fixed) heights.getOrPut(s.foreName) { r.foreHeights[i] }
        }
        CalculationOutput(
            values = buildMap {
                put(CalculationValue.SUM_BACK, r.sumBack)
                put(CalculationValue.SUM_FORE, r.sumFore)
                put(CalculationValue.HEIGHT_DIFFERENCE, r.heightDifference)
                r.misclosure?.let { f ->
                    put(CalculationValue.LEVELING_MISCLOSURE, f)
                    if (lengthKm != null && toleranceMmPerKm != null) {
                        put(CalculationValue.LEVELING_TOLERANCE, toleranceMmPerKm * sqrt(lengthKm) / 1000)
                    }
                }
                r.maxSetupDiscrepancy?.let { d ->
                    put(CalculationValue.SETUP_DISCREPANCY, d)
                    setupToleranceMm?.let { put(CalculationValue.SETUP_TOLERANCE, it / 1000) }
                }
            },
            heights = heights,
            residuals = if (r.misclosure == null) emptyList() else stations.mapIndexed { i, s ->
                ResidualRow("Δh ${backName(i)}→${s.foreName}", ResidualKind.LENGTH, r.corrections[i])
            },
        )
    }
}
