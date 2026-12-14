package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.sqrt

/**
 * Wynik wyrównania metodą pośredniczącą (najmniejszych kwadratów), konwencja skryptu
 * T. Gargula „Rachunek wyrównawczy”: **V = A·X − L**, X = (AᵀPA)⁻¹·AᵀPL.
 *
 * @property unknowns niewiadome X.
 * @property residuals poprawki V do obserwacji.
 * @property cofactor macierz kowariancyjna (wariancyjno-kowariancyjna) Q = (AᵀPA)⁻¹.
 * @property weightedSquareSum [pvv] = VᵀPV.
 * @property degreesOfFreedom liczba obserwacji nadliczbowych n − k.
 */
data class LeastSquaresResult(
    val unknowns: List<Double>,
    val residuals: List<Double>,
    val cofactor: List<List<Double>>,
    val weightedSquareSum: Double,
    val degreesOfFreedom: Int,
) {
    /** Błąd średni jednostkowy m₀ = √([pvv] / (n − k)); null, gdy brak obserwacji nadliczbowych. */
    val unitError: Double? get() =
        if (degreesOfFreedom > 0) sqrt(weightedSquareSum / degreesOfFreedom) else null

    /** Błąd średni i-tej niewiadomej m₀·√Qᵢᵢ (null, gdy brak m₀). */
    fun unknownError(index: Int): Double? = unitError?.let { it * sqrt(cofactor[index][index]) }
}

/**
 * Liniowe wyrównanie metodą pośredniczącą.
 *
 * @param design macierz współczynników A (wiersz = równanie błędów).
 * @param observations wektor wyrazów L.
 * @param weights wagi obserwacji (macierz diagonalna P); domyślnie jednakowe.
 */
fun linearLeastSquares(
    design: List<List<Double>>,
    observations: List<Double>,
    weights: List<Double> = List(observations.size) { 1.0 },
): GeodesyResult<LeastSquaresResult> {
    val n = observations.size
    if (n == 0 || design.size != n || weights.size != n) return failure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
    val k = design.first().size
    if (k == 0 || design.any { it.size != k }) return failure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
    if (n < k) return failure(GeodesyError.NOT_ENOUGH_POINTS)
    if (weights.any { !(it > 0.0) }) return failure(GeodesyError.INVALID_WEIGHT)

    val normal = Array(k) { DoubleArray(k) }
    val rhs = DoubleArray(k)
    for (row in 0 until n) {
        val a = design[row]
        val p = weights[row]
        for (i in 0 until k) {
            rhs[i] += a[i] * p * observations[row]
            for (j in 0 until k) normal[i][j] += a[i] * p * a[j]
        }
    }
    val r = LinearAlgebra.cholesky(normal) ?: return failure(GeodesyError.SINGULAR_SYSTEM)
    val x = LinearAlgebra.solveCholesky(r, rhs)
    val q = LinearAlgebra.inverseCholesky(r)
    val v = (0 until n).map { row -> design[row].indices.sumOf { design[row][it] * x[it] } - observations[row] }
    val pvv = v.indices.sumOf { weights[it] * v[it] * v[it] }
    return success(
        LeastSquaresResult(
            unknowns = x.toList(),
            residuals = v,
            cofactor = q.map { it.toList() },
            weightedSquareSum = pvv,
            degreesOfFreedom = n - k,
        ),
    )
}

/** Średnia ważona z oceną dokładności (wyrównanie spostrzeżeń bezpośrednich). */
data class WeightedMean(
    val value: Double,
    /** Poprawki vᵢ = x − Lᵢ. */
    val residuals: List<Double>,
    /** m₀ = √([pvv]/(n − 1)); null dla jednej obserwacji. */
    val unitError: Double?,
    /** m_x = m₀ / √[p]. */
    val meanError: Double?,
)

fun weightedMean(values: List<Double>, weights: List<Double> = List(values.size) { 1.0 }): GeodesyResult<WeightedMean> {
    if (values.isEmpty() || values.size != weights.size) return failure(GeodesyError.OBSERVATION_COUNT_MISMATCH)
    if (weights.any { !(it > 0.0) }) return failure(GeodesyError.INVALID_WEIGHT)
    // Liczone względem pierwszej wartości — bez utraty cyfr przy dużych liczbach.
    val origin = values.first()
    val sumP = weights.sum()
    val value = origin + values.indices.sumOf { weights[it] * (values[it] - origin) } / sumP
    val residuals = values.map { value - it }
    val unitError = if (values.size > 1) {
        sqrt(residuals.indices.sumOf { weights[it] * residuals[it] * residuals[it] } / (values.size - 1))
    } else null
    return success(WeightedMean(value, residuals, unitError, unitError?.let { it / sqrt(sumP) }))
}
