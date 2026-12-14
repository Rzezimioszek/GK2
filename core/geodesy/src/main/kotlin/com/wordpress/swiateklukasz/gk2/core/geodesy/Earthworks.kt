package com.wordpress.swiateklukasz.gk2.core.geodesy

/** Punkt przestrzenny (X, Y, H). */
data class SpatialPoint(val x: Double, val y: Double, val h: Double)

/**
 * Płaszczyzna aproksymująca wyniki niwelacji siatkowej:
 * H(x, y) = H₀ + z₀ + e_x·(x − X₀) + e_y·(y − Y₀), gdzie (X₀, Y₀, H₀) — średnie z punktów.
 *
 * @property residuals poprawki aproksymacyjne vᵢ = H_płaszczyzny − Hᵢ (dodatnie — nasyp, ujemne — wykop).
 * @property unitError m₀ = √([vv]/(n − 3)).
 */
data class PlaneFit(
    val origin: SpatialPoint,
    val z0: Double,
    val ex: Double,
    val ey: Double,
    val residuals: List<Double>,
    val unitError: Double?,
    val errorZ0: Double?,
    val errorEx: Double?,
    val errorEy: Double?,
) {
    fun heightAt(x: Double, y: Double) = origin.h + z0 + ex * (x - origin.x) + ey * (y - origin.y)
}

/** Aproksymacja płaszczyzną metodą najmniejszych kwadratów (równanie Uᵢ + vᵢ = z₀ + e_x·xᵢ + e_y·yᵢ). */
fun fitPlane(points: List<SpatialPoint>): GeodesyResult<PlaneFit> {
    if (points.size < 3) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    val n = points.size
    val origin = SpatialPoint(points.sumOf { it.x } / n, points.sumOf { it.y } / n, points.sumOf { it.h } / n)
    val design = points.map { listOf(1.0, it.x - origin.x, it.y - origin.y) }
    val l = points.map { it.h - origin.h }
    val ls = when (val r = linearLeastSquares(design, l)) {
        is GeodesyResult.Success -> r.value
        is GeodesyResult.Failure -> return failure(GeodesyError.COLLINEAR_POINTS)
    }
    return success(
        PlaneFit(
            origin = origin,
            z0 = ls.unknowns[0],
            ex = ls.unknowns[1],
            ey = ls.unknowns[2],
            residuals = ls.residuals,
            unitError = ls.unitError,
            errorZ0 = ls.unknownError(0),
            errorEx = ls.unknownError(1),
            errorEy = ls.unknownError(2),
        ),
    )
}

/** Bilans mas ziemnych [m³]. */
data class EarthworkVolumes(val fill: Double, val cut: Double) {
    /** Bilans: nasyp − wykop (dodatni — brakuje ziemi). */
    val balance: Double get() = fill - cut
}

/**
 * Objętości robót ziemnych z siatki kwadratów o boku [cellSize].
 *
 * @param differences różnice wysokości w węzłach siatki (rzędy × kolumny):
 *   projekt − teren, np. [PlaneFit.residuals] ułożone w siatkę. Dodatnie — nasyp.
 *
 * Oczko o jednakowych znakach: V = d²·(v₁+v₂+v₃+v₄)/4. Oczko przecięte linią zerowych robót:
 * V_nasyp = d²/4·(Σv⁺)²/Σ|v|, V_wykop = d²/4·(Σ|v⁻|)²/Σ|v| — suma ze znakiem jest ta sama co d²·v̄.
 */
fun gridEarthworks(differences: List<List<Double>>, cellSize: Double): GeodesyResult<EarthworkVolumes> {
    if (!(cellSize > 0.0)) return failure(GeodesyError.INVALID_DISTANCE)
    if (differences.size < 2 || differences.any { it.size != differences.first().size } || differences.first().size < 2) {
        return failure(GeodesyError.NOT_ENOUGH_POINTS)
    }
    val area = cellSize * cellSize
    var fill = 0.0
    var cut = 0.0
    for (r in 0 until differences.size - 1) {
        for (c in 0 until differences[r].size - 1) {
            val v = listOf(differences[r][c], differences[r][c + 1], differences[r + 1][c], differences[r + 1][c + 1])
            val positive = v.filter { it > 0 }.sum()
            val negative = -v.filter { it < 0 }.sum()
            val total = positive + negative
            if (total == 0.0) continue
            fill += area / 4 * positive * positive / total
            cut += area / 4 * negative * negative / total
        }
    }
    return success(EarthworkVolumes(fill, cut))
}

