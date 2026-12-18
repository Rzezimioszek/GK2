package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/**
 * Ułamek dokładny n/d (d > 0, skrócony) — do wyników w postaci ułamka jak w Casio (S⇔D).
 * Działania zwracają null, gdy liczby robią się zbyt długie, a wtedy kalkulator liczy dalej na Double.
 */
data class Rational(val n: BigInteger, val d: BigInteger) {

    operator fun plus(o: Rational) = of(n * o.d + o.n * d, d * o.d)
    operator fun minus(o: Rational) = of(n * o.d - o.n * d, d * o.d)
    operator fun times(o: Rational) = of(n * o.n, d * o.d)
    operator fun div(o: Rational) = if (o.n.signum() == 0) null else of(n * o.d, d * o.n)
    operator fun unaryMinus() = Rational(n.negate(), d)

    fun pow(e: Int): Rational? {
        if (e == 0) return ONE
        if (kotlin.math.abs(e) > 64) return null
        val p = of(n.pow(kotlin.math.abs(e)), d.pow(kotlin.math.abs(e))) ?: return null
        return if (e < 0) ONE.div(p) else p
    }

    val isInteger get() = d == BigInteger.ONE
    val signum get() = n.signum()

    fun toDouble(): Double = BigDecimal(n).divide(BigDecimal(d), MathContext.DECIMAL128).toDouble()

    /** Czy ułamek zmieści się na wyświetlaczu (jak w Casio — inaczej zostaje liczba dziesiętna). */
    fun fitsDisplay(): Boolean = n.abs().toString().length + d.toString().length <= 14

    /** Pierwiastek kwadratowy dokładny, gdy licznik i mianownik są kwadratami. */
    fun sqrtExact(): Rational? {
        if (n.signum() < 0) return null
        val rn = isqrt(n)
        val rd = isqrt(d)
        return if (rn * rn == n && rd * rd == d) Rational(rn, rd) else null
    }

    companion object {
        val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Rational(BigInteger.ONE, BigInteger.ONE)
        private const val MAX_BITS = 400

        fun of(n: BigInteger, d: BigInteger): Rational? {
            if (d.signum() == 0) return null
            if (n.bitLength() > MAX_BITS * 2 || d.bitLength() > MAX_BITS * 2) return null
            val g = n.gcd(d).let { if (it.signum() == 0) BigInteger.ONE else it }
            var nn = n / g
            var dd = d / g
            if (dd.signum() < 0) { nn = nn.negate(); dd = dd.negate() }
            if (nn.bitLength() > MAX_BITS || dd.bitLength() > MAX_BITS) return null
            return Rational(nn, dd)
        }

        /** Całkowity pierwiastek (Newton) — BigInteger.sqrt() wymaga nowszego Androida. */
        fun isqrt(x: BigInteger): BigInteger {
            if (x.signum() <= 0) return BigInteger.ZERO
            var r = BigInteger.ONE.shiftLeft((x.bitLength() + 1) / 2)
            while (true) {
                val next = (r + x / r).shiftRight(1)
                if (next >= r) return r
                r = next
            }
        }

        fun of(n: Long, d: Long = 1) = of(BigInteger.valueOf(n), BigInteger.valueOf(d))!!

        /** Liczba dziesiętna wpisana z klawiatury (np. „12.5E−3”) — dokładnie. */
        fun parse(decimal: String): Rational? = runCatching {
            val b = BigDecimal(decimal)
            if (b.scale() > 0) of(b.unscaledValue(), BigInteger.TEN.pow(b.scale()))
            else of(b.toBigIntegerExact(), BigInteger.ONE)
        }.getOrNull()

        /** Zapis „n/d” (pamięć między uruchomieniami). */
        fun decode(s: String?): Rational? = s?.split('/')?.takeIf { it.size == 2 }?.let {
            runCatching { of(BigInteger(it[0]), BigInteger(it[1])) }.getOrNull()
        }
    }

    fun encode() = "$n/$d"
}
