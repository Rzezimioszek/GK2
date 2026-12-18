package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/** Format wyświetlania wyniku (SETUP w Casio): Norm, Fix n miejsc po przecinku, Sci n cyfr znaczących. */
@Serializable
sealed interface DisplayFormat {
    @Serializable data object Norm : DisplayFormat
    @Serializable data class Fix(val digits: Int) : DisplayFormat
    @Serializable data class Sci(val digits: Int) : DisplayFormat

    val label: String get() = when (this) {
        Norm -> "Norm"
        is Fix -> "Fix $digits"
        is Sci -> "Sci $digits"
    }
}

object NumberDisplay {
    /** Cyfry znaczące w trybie Norm — więcej niż 10 w Casio, bo współrzędne mają 7 cyfr przed przecinkiem. */
    const val NORM_DIGITS = 12

    fun format(v: Double, fmt: DisplayFormat): String {
        if (v == 0.0) return if (fmt is DisplayFormat.Fix) BigDecimal.ZERO.setScale(fmt.digits).toPlainString() else "0"
        val a = abs(v)
        return when (fmt) {
            DisplayFormat.Norm ->
                if (a >= 1e-9 && a < 1e12) plain(BigDecimal(v).round(MathContext(NORM_DIGITS, RoundingMode.HALF_UP)))
                else sci(v, NORM_DIGITS, strip = true)
            is DisplayFormat.Fix ->
                if (a >= 1e12) sci(v, NORM_DIGITS, strip = true)
                else BigDecimal(v).setScale(fmt.digits, RoundingMode.HALF_UP).toPlainString().let { if (it.startsWith("-")) "−" + it.drop(1) else it }
            is DisplayFormat.Sci -> sci(v, fmt.digits, strip = false)
        }
    }

    private fun plain(b: BigDecimal): String {
        val s = b.stripTrailingZeros().toPlainString()
        return if (s.startsWith("-")) "−" + s.drop(1) else s
    }

    private fun sci(v: Double, digits: Int, strip: Boolean): String {
        val s = String.format(Locale.ROOT, "%.${(digits - 1).coerceAtLeast(0)}E", v)
        var mantissa = s.substringBefore('E')
        val exp = s.substringAfter('E').toInt()
        if (strip && mantissa.contains('.')) mantissa = mantissa.trimEnd('0').trimEnd('.')
        if (mantissa.startsWith("-")) mantissa = "−" + mantissa.drop(1)
        return "$mantissa×10${superscript(exp)}"
    }

    private fun superscript(n: Int): String = n.toString().map {
        when (it) {
            '-' -> '⁻'
            '0' -> '⁰'; '1' -> '¹'; '2' -> '²'; '3' -> '³'; '4' -> '⁴'
            '5' -> '⁵'; '6' -> '⁶'; '7' -> '⁷'; '8' -> '⁸'; '9' -> '⁹'
            else -> it
        }
    }.joinToString("")

    /** Zapis inżynierski (ENG): wykładnik podzielny przez 3, mantysa 1…999. */
    fun eng(v: Double): String {
        if (v == 0.0) return "0"
        val a = abs(v)
        var e = floor(kotlin.math.log10(a)).toInt()
        e -= Math.floorMod(e, 3)
        var m = BigDecimal(v).scaleByPowerOfTen(-e).round(MathContext(10, RoundingMode.HALF_UP))
        if (m.abs() >= BigDecimal(1000)) { m = m.scaleByPowerOfTen(-3); e += 3 }
        val text = plain(m)
        return if (e == 0) text else "$text×10${superscript(e)}"
    }

    /** Ułamek do wyświetlenia: znak, licznik, mianownik (niewłaściwy). */
    data class FractionParts(val negative: Boolean, val whole: String?, val numerator: String, val denominator: String)

    fun fraction(q: Rational, mixed: Boolean): FractionParts {
        val neg = q.signum < 0
        val n = q.n.abs()
        if (!mixed || n < q.d) return FractionParts(neg, null, n.toString(), q.d.toString())
        val (w, r) = n.divideAndRemainder(q.d)
        return FractionParts(neg, w.toString(), r.toString(), q.d.toString())
    }

    /** Ułamek w zapisie liniowym (taśma, opisy): −1⌟2⌟3 jak w Casio. */
    fun fractionLinear(q: Rational, mixed: Boolean): String {
        val p = fraction(q, mixed)
        return (if (p.negative) "−" else "") + listOfNotNull(p.whole, p.numerator, p.denominator).joinToString("⌟")
    }

    /** Ułamek jako tokeny szablonu (wstawianie wyniku z taśmy w postaci ułamka). */
    fun fractionTokens(q: Rational): List<String> {
        val body = listOf(Tok.FRAC) + q.n.abs().toString().map { it.toString() } + Tok.SEP + q.d.toString().map { it.toString() } + Tok.CLOSE
        return if (q.signum < 0) listOf(Tok.LPAREN, Tok.MINUS) + body + Tok.RPAREN else body
    }

    /** Stopnie (lub godziny) dziesiętne jako d°m′s″ — klawisz ►DMS. */
    fun dms(v: Double): String {
        val sign = if (v < 0) "−" else ""
        var totalSeconds = BigDecimal(abs(v) * 3600).setScale(2, RoundingMode.HALF_UP).toDouble()
        val d = floor(totalSeconds / 3600).toLong()
        totalSeconds -= d * 3600
        val m = floor(totalSeconds / 60).toLong()
        val s = totalSeconds - m * 60
        val sText = BigDecimal(s).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return "$sign$d°$m′$sText″"
    }

    /** Liczba jako tokeny wyrażenia (do wstawienia wyniku z historii lub współrzędnej punktu); ujemna w nawiasie. */
    fun tokens(v: Double): List<String> {
        val a = abs(v)
        val body: String = if (v == 0.0 || (a >= 1e-9 && a < 1e15)) {
            BigDecimal(a).round(MathContext(15, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
        } else {
            val s = String.format(Locale.ROOT, "%.14E", a)
            val m = s.substringBefore('E').trimEnd('0').trimEnd('.')
            val e = s.substringAfter('E').toInt()
            m + Tok.EXP + (if (e < 0) Tok.MINUS else "") + abs(e)
        }
        val chars = buildList {
            var i = 0
            while (i < body.length) {
                if (body.startsWith(Tok.MINUS, i)) { add(Tok.MINUS); i += Tok.MINUS.length; continue }
                if (body.startsWith(Tok.EXP, i)) { add(Tok.EXP); i += Tok.EXP.length; continue }
                add(body[i].toString()); i++
            }
        }
        return if (v < 0) listOf(Tok.LPAREN, Tok.MINUS) + chars + Tok.RPAREN else chars
    }
}
