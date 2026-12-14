package com.wordpress.swiateklukasz.gk2.core.geodesy

import kotlin.math.PI

private const val TWO_PI = 2 * PI

/**
 * Kąt (lub azymut). Wewnętrznie zawsze w radianach — jednostka pojawia się
 * tylko przy tworzeniu ([of], [grad], [deg]) i odczycie ([valueIn]), więc nie da się
 * przypadkiem dodać gradów do stopni.
 *
 * Konwencja geodezyjna: kąty i azymuty rosną zgodnie z ruchem wskazówek zegara,
 * azymut 0 = Północ (oś X).
 */
@JvmInline
value class Angle(val radians: Double) : Comparable<Angle> {

    fun valueIn(unit: AngleUnit): Double = when (unit) {
        AngleUnit.RAD -> radians
        AngleUnit.GRAD -> radians * 200.0 / PI
        AngleUnit.DEG -> radians * 180.0 / PI
    }

    val grads: Double get() = valueIn(AngleUnit.GRAD)
    val degrees: Double get() = valueIn(AngleUnit.DEG)

    /** Sprowadza kąt do przedziału [0, pełny kąt). */
    fun normalized(): Angle {
        val r = radians % TWO_PI
        return Angle(if (r < 0) r + TWO_PI else r)
    }

    operator fun plus(other: Angle) = Angle(radians + other.radians)
    operator fun minus(other: Angle) = Angle(radians - other.radians)
    operator fun unaryMinus() = Angle(-radians)
    operator fun times(factor: Double) = Angle(radians * factor)
    operator fun div(divisor: Double) = Angle(radians / divisor)
    override fun compareTo(other: Angle): Int = radians.compareTo(other.radians)

    /** Np. `Angle.grad(100.0).format(AngleUnit.GRAD, 4)` → "100.0000". */
    fun format(unit: AngleUnit, decimals: Int): String =
        PrecisionFormatter.format(valueIn(unit), decimals)

    override fun toString(): String = "Angle(${PrecisionFormatter.format(grads, 6)}g)"

    companion object {
        val ZERO = Angle(0.0)
        val FULL = Angle(TWO_PI)
        val HALF = Angle(PI)
        val RIGHT = Angle(PI / 2)

        fun of(value: Double, unit: AngleUnit): Angle = when (unit) {
            AngleUnit.RAD -> Angle(value)
            AngleUnit.GRAD -> Angle(value * PI / 200.0)
            AngleUnit.DEG -> Angle(value * PI / 180.0)
        }

        fun grad(value: Double) = of(value, AngleUnit.GRAD)
        fun deg(value: Double) = of(value, AngleUnit.DEG)
        fun rad(value: Double) = Angle(value)
    }
}

/**
 * Najmniejsza odległość kąta od wielokrotności [period] (np. od 0 lub 200g dla period = π).
 * Przydatne do wykrywania sytuacji zdegenerowanych.
 */
internal fun Angle.distanceToMultipleOf(period: Angle): Angle {
    val r = ((radians % period.radians) + period.radians) % period.radians
    return Angle(minOf(r, period.radians - r))
}

/** Sprowadza kąt do przedziału (−pół kąta, +pół kąta] — np. do odchyłek. */
internal fun Angle.signed(): Angle {
    val r = normalized().radians
    return Angle(if (r > PI) r - TWO_PI else r)
}
