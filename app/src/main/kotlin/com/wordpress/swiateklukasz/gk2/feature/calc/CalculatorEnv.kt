package com.wordpress.swiateklukasz.gk2.feature.calc

import com.wordpress.swiateklukasz.gk2.core.data.calc.PointSnapshot
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit

/** Dane projektu potrzebne formularzom kalkulatorów. */
data class CalculatorEnv(val unit: AngleUnit, val precision: Int, val points: List<Point>, val projectId: Long = 0) {
    val names: Set<String> = points.mapTo(HashSet()) { it.name }
    private val byId = points.associateBy { it.id }

    fun point(id: Long?): Point? = id?.let(byId::get)

    /** Propozycja numeru kolejnego punktu: następny po największym numerze w projekcie. */
    fun suggestName(alreadyUsed: Collection<String> = emptyList()): String = nextName(names + alreadyUsed)
}

fun Point.snapshot() = PointSnapshot(name, x, y)

/** „P7” → „P8”, „101” → „102”; bez cyfr na końcu → „1”. Zawsze zwraca nazwę wolną. */
internal fun nextName(taken: Set<String>): String {
    val numbered = taken.mapNotNull { name ->
        Regex("^(.*?)(\\d+)$").find(name)?.destructured?.let { (prefix, digits) -> Triple(prefix, digits.length, digits.toLong()) }
    }
    val best = numbered.maxWithOrNull(compareBy({ it.third }, { it.first }))
    var candidate = if (best == null) 1L else best.third + 1
    val prefix = best?.first ?: ""
    while ("$prefix$candidate" in taken) candidate++
    return "$prefix$candidate"
}
