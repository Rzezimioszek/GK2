package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.sqrt

/**
 * Minimalna algebra liniowa dla wyrównania (małe, gęste macierze symetryczne dodatnio określone).
 * Macierze jako `Array<DoubleArray>` w układzie wierszowym.
 */
internal object LinearAlgebra {

    /** Rozkład Choleskiego N = Rᵀ·R (R górnotrójkątna, jak w skrypcie Garguli); null, gdy N osobliwa. */
    fun cholesky(n: Array<DoubleArray>): Array<DoubleArray>? {
        val size = n.size
        val r = Array(size) { DoubleArray(size) }
        val scale = (0 until size).maxOfOrNull { n[it][it] } ?: return r
        for (i in 0 until size) {
            var diagonal = n[i][i]
            for (k in 0 until i) diagonal -= r[k][i] * r[k][i]
            if (diagonal <= 1e-14 * scale) return null
            r[i][i] = sqrt(diagonal)
            for (j in i + 1 until size) {
                var value = n[i][j]
                for (k in 0 until i) value -= r[k][i] * r[k][j]
                r[i][j] = value / r[i][i]
            }
        }
        return r
    }

    /** Rozwiązanie Rᵀ·R·x = b. */
    fun solveCholesky(r: Array<DoubleArray>, b: DoubleArray): DoubleArray {
        val size = b.size
        val y = DoubleArray(size)
        for (i in 0 until size) {
            var value = b[i]
            for (k in 0 until i) value -= r[k][i] * y[k]
            y[i] = value / r[i][i]
        }
        val x = DoubleArray(size)
        for (i in size - 1 downTo 0) {
            var value = y[i]
            for (k in i + 1 until size) value -= r[i][k] * x[k]
            x[i] = value / r[i][i]
        }
        return x
    }

    fun inverseCholesky(r: Array<DoubleArray>): Array<DoubleArray> {
        val size = r.size
        val columns = (0 until size).map { j -> solveCholesky(r, DoubleArray(size) { if (it == j) 1.0 else 0.0 }) }
        return Array(size) { i -> DoubleArray(size) { j -> columns[j][i] } }
    }
}
