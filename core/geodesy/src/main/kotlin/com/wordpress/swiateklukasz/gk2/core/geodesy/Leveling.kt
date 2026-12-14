package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.sqrt

/**
 * Przewyższenie z ciągu niwelacyjnego: [heightDifference] = H(to) − H(from).
 * @property length długość ciągu (np. w km) — waga p = 1/length.
 */
data class LevelingObservation(val from: String, val to: String, val heightDifference: Double, val length: Double)

/**
 * Wynik wyrównania sieci niwelacyjnej.
 * @property unitError m₀ na jednostkę długości ciągu (dla długości w km i przewyższeń w m: m/√km).
 */
data class LevelingAdjustment(
    val heights: Map<String, Double>,
    val residuals: List<Double>,
    val unitError: Double?,
    val degreesOfFreedom: Int,
    val heightErrors: Map<String, Double>,
)

/**
 * Wyrównanie sieci niwelacyjnej metodą pośredniczącą.
 * Wysokości przybliżone wyznaczane są automatycznie od reperów wzdłuż ciągów.
 */
fun adjustLevelingNetwork(
    benchmarks: Map<String, Double>,
    observations: List<LevelingObservation>,
): GeodesyResult<LevelingAdjustment> {
    if (benchmarks.isEmpty()) return failure(GeodesyError.SINGULAR_SYSTEM)
    if (observations.any { !(it.length > 0.0) }) return failure(GeodesyError.INVALID_WEIGHT)

    // Wysokości przybliżone — propagacja od reperów.
    val approx = HashMap(benchmarks)
    var changed = true
    while (changed) {
        changed = false
        for (o in observations) {
            val hf = approx[o.from]
            val ht = approx[o.to]
            if (hf != null && ht == null) { approx[o.to] = hf + o.heightDifference; changed = true }
            if (ht != null && hf == null) { approx[o.from] = ht - o.heightDifference; changed = true }
        }
    }
    val allIds = observations.flatMap { listOf(it.from, it.to) }.distinct()
    if (allIds.any { it !in approx }) return failure(GeodesyError.UNKNOWN_POINT)
    val unknownIds = allIds.filter { it !in benchmarks }
    if (unknownIds.isEmpty()) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    val index = unknownIds.withIndex().associate { it.value to it.index }

    val design = observations.map { o ->
        DoubleArray(unknownIds.size).also { row ->
            index[o.to]?.let { row[it] += 1.0 }
            index[o.from]?.let { row[it] -= 1.0 }
        }.toList()
    }
    val misclosures = observations.map { o ->
        o.heightDifference - (approx.getValue(o.to) - approx.getValue(o.from))
    }
    val solution = when (val r = linearLeastSquares(design, misclosures, observations.map { 1.0 / it.length })) {
        is GeodesyResult.Success -> r.value
        is GeodesyResult.Failure -> return r
    }
    val heights = approx.toMutableMap()
    index.forEach { (id, i) -> heights[id] = approx.getValue(id) + solution.unknowns[i] }
    val m0 = solution.unitError
    return success(
        LevelingAdjustment(
            heights = heights.filterKeys { it in allIds || it in benchmarks },
            residuals = solution.residuals,
            unitError = m0,
            degreesOfFreedom = solution.degreesOfFreedom,
            heightErrors = if (m0 == null) emptyMap() else index.mapValues { (_, i) -> m0 * sqrt(solution.cofactor[i][i]) },
        ),
    )
}
