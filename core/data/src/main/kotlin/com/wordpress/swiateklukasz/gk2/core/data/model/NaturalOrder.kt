package com.wordpress.swiateklukasz.gk2.core.data.model

/**
 * Porządek „naturalny” numerów punktów: P2 < P10 < P10a, 100 < 1000.
 * Fragmenty cyfrowe porównywane liczbowo, pozostałe — bez rozróżniania wielkości liter.
 */
object NaturalOrder : Comparator<String> {
    private val chunk = Regex("\\d+|\\D+")

    override fun compare(a: String, b: String): Int {
        val ca = chunk.findAll(a).map { it.value }.toList()
        val cb = chunk.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(ca.size, cb.size)) {
            val x = ca[i]
            val y = cb[i]
            val result = if (x[0].isDigit() && y[0].isDigit()) {
                val nx = x.trimStart('0')
                val ny = y.trimStart('0')
                if (nx.length != ny.length) nx.length.compareTo(ny.length) else nx.compareTo(ny)
            } else {
                x.compareTo(y, ignoreCase = true)
            }
            if (result != 0) return result
        }
        return if (ca.size != cb.size) ca.size.compareTo(cb.size) else a.compareTo(b)
    }
}
