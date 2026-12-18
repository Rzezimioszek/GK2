package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Tokeny wyrażenia w kolejności wpisywania (jak na wyświetlaczu Casio): cyfry osobno,
 * funkcje razem z nawiasem („sin(”), operatory, stałe i zmienne. Wyrażenie to lista tych napisów.
 */
object Tok {
    const val POINT = "."
    const val EXP = "ᴇ"
    const val PLUS = "+"
    const val MINUS = "−"
    const val TIMES = "×"
    const val DIVIDE = "÷"
    const val POW = "^"
    const val ROOT = "ˣ√"
    const val LPAREN = "("
    const val RPAREN = ")"
    const val COMMA = ","
    const val SQUARE = "²"
    const val CUBE = "³"
    const val INVERSE = "⁻¹"
    const val FACT = "!"
    const val DEG = "°"
    const val GRAD = "ᵍ"
    const val RAD = "ʳ"
    const val PI_ = "π"
    const val E_ = "e"
    const val ANS = "Ans"
    const val NCR = "nCr"
    const val NPR = "nPr"
    const val POW10 = "10^("
    const val EXPE = "e^("

    val VARIABLES = listOf("A", "B", "C", "D", "E", "F", "X", "Y", "M")

    /** Funkcje jednoargumentowe (token zawiera nawias otwierający). */
    val FUNCTIONS = listOf(
        "sin(", "cos(", "tan(", "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "sinh(", "cosh(", "tanh(", "sinh⁻¹(", "cosh⁻¹(", "tanh⁻¹(",
        "log(", "ln(", "√(", "∛(", "Abs(",
    )
    const val POL = "Pol("
    const val REC = "Rec("

    /** Tokeny, które po „=” kontynuują od wyniku (wstawiają „Ans” przed sobą). */
    val CONTINUES_ANS = setOf(PLUS, MINUS, TIMES, DIVIDE, POW, ROOT, SQUARE, CUBE, INVERSE, FACT, NCR, NPR, DEG, GRAD, RAD)

    fun isDigit(t: String) = t.length == 1 && t[0] in '0'..'9'
}

/** Wynik obliczenia: jedna liczba albo para (Pol, Rec). */
sealed interface CalcValue {
    data class Num(val v: Double) : CalcValue
    data class Pair(val first: Double, val second: Double, val firstName: String, val secondName: String) : CalcValue
}

/** Błąd obliczenia: składnia (z pozycją tokenu do ustawienia kursora) albo matematyczny. */
sealed class CalcError(message: String) : Exception(message) {
    class Syntax(val position: Int, message: String = "Błąd składni") : CalcError(message)
    class Math(message: String = "Błąd matematyczny") : CalcError(message)
}

/** Kontekst obliczeń: jednostka kątów (tryb DEG/RAD/GRA), zmienne i Ans. */
data class CalcContext(val angle: AngleUnit, val variables: Map<String, Double>, val ans: Double)

private sealed interface Lex {
    val pos: Int
    data class Number(val v: Double, override val pos: Int) : Lex
    data class Op(val s: String, override val pos: Int) : Lex
    data class Func(val name: String, override val pos: Int) : Lex
    data class Name(val s: String, override val pos: Int) : Lex
}

/** Ewaluator wyrażenia — zejście rekurencyjne z priorytetami jak w kalkulatorach Casio. */
object ExpressionEvaluator {

    fun evaluate(tokens: List<String>, ctx: CalcContext): CalcValue {
        if (tokens.isEmpty()) throw CalcError.Syntax(0, "Puste wyrażenie")
        val lex = lex(tokens)
        val p = Parser(lex, tokens.size, ctx)
        return p.top()
    }

    private fun lex(tokens: List<String>): List<Lex> {
        val out = mutableListOf<Lex>()
        var i = 0
        while (i < tokens.size) {
            val t = tokens[i]
            if (Tok.isDigit(t) || t == Tok.POINT || t == Tok.EXP) {
                val start = i
                val mantissa = StringBuilder()
                while (i < tokens.size && (Tok.isDigit(tokens[i]) || tokens[i] == Tok.POINT)) {
                    mantissa.append(tokens[i]); i++
                }
                if (mantissa.count { it == '.' } > 1) throw CalcError.Syntax(start)
                if (mantissa.toString() == ".") throw CalcError.Syntax(start)
                var value = if (mantissa.isEmpty()) 1.0 else mantissa.toString().toDouble()
                if (i < tokens.size && tokens[i] == Tok.EXP) {
                    i++
                    var negative = false
                    if (i < tokens.size && (tokens[i] == Tok.MINUS || tokens[i] == Tok.PLUS)) {
                        negative = tokens[i] == Tok.MINUS; i++
                    }
                    val exp = StringBuilder()
                    while (i < tokens.size && Tok.isDigit(tokens[i])) { exp.append(tokens[i]); i++ }
                    if (exp.isEmpty()) throw CalcError.Syntax(i.coerceAtMost(tokens.size))
                    val e = exp.toString().toInt().let { if (negative) -it else it }
                    value = "${if (mantissa.isEmpty()) "1" else mantissa}E$e".toDouble()
                }
                out += Lex.Number(value, start)
                continue
            }
            when (t) {
                Tok.POW10 -> { out += Lex.Number(10.0, i); out += Lex.Op(Tok.POW, i); out += Lex.Op(Tok.LPAREN, i) }
                Tok.EXPE -> { out += Lex.Name(Tok.E_, i); out += Lex.Op(Tok.POW, i); out += Lex.Op(Tok.LPAREN, i) }
                in Tok.FUNCTIONS, Tok.POL, Tok.REC -> out += Lex.Func(t.removeSuffix("("), i)
                Tok.PI_, Tok.E_, Tok.ANS, in Tok.VARIABLES -> out += Lex.Name(t, i)
                else -> out += Lex.Op(t, i)
            }
            i++
        }
        return out
    }

    private class Parser(val lex: List<Lex>, val end: Int, val ctx: CalcContext) {
        var i = 0
        fun peek(): Lex? = lex.getOrNull(i)
        fun peekOp(s: String) = (peek() as? Lex.Op)?.s == s
        fun pos() = peek()?.pos ?: end

        fun top(): CalcValue {
            val first = peek()
            if (first is Lex.Func && (first.name == "Pol" || first.name == "Rec")) {
                i++
                val a = num(expr())
                if (!peekOp(Tok.COMMA)) throw CalcError.Syntax(pos(), "${first.name} wymaga dwóch wartości: ${first.name}(a,b)")
                i++
                val b = num(expr())
                if (peekOp(Tok.RPAREN)) i++
                if (peek() != null) throw CalcError.Syntax(pos(), "${first.name} musi być całym wyrażeniem")
                return if (first.name == "Pol") {
                    val r = hypot(a, b)
                    if (r == 0.0) throw CalcError.Math("Pol(0,0): kierunek nieokreślony")
                    // Kąt od osi pierwszej współrzędnej w stronę drugiej, sprowadzony do [0, pełny kąt) —
                    // dla Pol(ΔX,ΔY) w układzie geodezyjnym to azymut.
                    var th = atan2(b, a)
                    if (th < 0) th += 2 * PI
                    CalcValue.Pair(r, fromRad(th), "r", "θ")
                } else {
                    val th = toRad(b)
                    CalcValue.Pair(a * trigCos(b, th), a * trigSin(b, th), "x", "y")
                }
            }
            val v = expr()
            if (peek() != null) {
                val l = peek()!!
                if (l is Lex.Op && l.s == Tok.RPAREN) throw CalcError.Syntax(l.pos, "Nadmiarowy nawias „)”")
                if (l is Lex.Op && l.s == Tok.COMMA) throw CalcError.Syntax(l.pos, "Przecinek tylko w Pol( i Rec(")
                throw CalcError.Syntax(l.pos)
            }
            return CalcValue.Num(check(v))
        }

        fun num(v: Double) = check(v)

        fun expr(): Double {
            var v = term()
            while (true) {
                v = when {
                    peekOp(Tok.PLUS) -> { i++; val b = term(); snap(v + b, v, b) }
                    peekOp(Tok.MINUS) -> { i++; val b = term(); snap(v - b, v, b) }
                    else -> return v
                }
            }
        }

        fun term(): Double {
            var v = comb()
            while (true) {
                v = when {
                    peekOp(Tok.TIMES) -> { i++; v * comb() }
                    peekOp(Tok.DIVIDE) -> {
                        i++
                        val d = comb()
                        if (d == 0.0) throw CalcError.Math("Dzielenie przez zero")
                        v / d
                    }
                    else -> return v
                }
            }
        }

        /** nCr, nPr — wyżej niż mnożenie (jak w Casio). */
        fun comb(): Double {
            var v = implicit()
            while (true) {
                v = when {
                    peekOp(Tok.NCR) -> { i++; combinations(v, implicit(), false) }
                    peekOp(Tok.NPR) -> { i++; combinations(v, implicit(), true) }
                    else -> return v
                }
            }
        }

        /** Mnożenie domyślne („2π”, „3(4+1)”, „2sin(30)”) — wiąże mocniej niż × i ÷, jak w Casio: 1÷2π = 1÷(2π). */
        fun implicit(): Double {
            var v = unary()
            while (startsPrimary(peek())) v *= power()
            return v
        }

        fun startsPrimary(l: Lex?): Boolean = when (l) {
            is Lex.Number, is Lex.Name -> true
            is Lex.Func -> l.name != "Pol" && l.name != "Rec"
            is Lex.Op -> l.s == Tok.LPAREN
            null -> false
        }

        fun unary(): Double = when {
            peekOp(Tok.MINUS) -> { i++; -unary() }
            peekOp(Tok.PLUS) -> { i++; unary() }
            else -> power()
        }

        /** Potęga i pierwiastek stopnia x — prawostronnie łączne, wykładnik może mieć znak. */
        fun power(): Double {
            val base = postfix()
            return when {
                peekOp(Tok.POW) -> { i++; pow(base, unary()) }
                peekOp(Tok.ROOT) -> { i++; root(base, unary()) }
                else -> base
            }
        }

        fun postfix(): Double {
            val startIsNumber = peek() is Lex.Number
            var v = primary()
            while (true) {
                val op = (peek() as? Lex.Op)?.s ?: return v
                v = when (op) {
                    Tok.SQUARE -> v * v
                    Tok.CUBE -> v * v * v
                    Tok.INVERSE -> { if (v == 0.0) throw CalcError.Math("Odwrotność zera"); 1 / v }
                    Tok.FACT -> factorial(v)
                    Tok.DEG -> { i++; return postfix2(dmsTail(v, startIsNumber)) }
                    Tok.GRAD -> fromRad(v * PI / 200)
                    Tok.RAD -> fromRad(v)
                    else -> return v
                }
                i++
            }
        }

        /** Dalsze przyrostki po kącie w stopniach (np. 30°²). */
        fun postfix2(v0: Double): Double {
            var v = v0
            while (true) {
                val op = (peek() as? Lex.Op)?.s ?: return v
                v = when (op) {
                    Tok.SQUARE -> v * v
                    Tok.CUBE -> v * v * v
                    Tok.INVERSE -> { if (v == 0.0) throw CalcError.Math("Odwrotność zera"); 1 / v }
                    Tok.FACT -> factorial(v)
                    else -> return v
                }
                i++
            }
        }

        /**
         * Kąt w stopniach „12°30°15°” (stopnie, minuty, sekundy — jak klawisz °'″ w Casio),
         * przeliczony na bieżący tryb kątów. Wywoływane po zjedzeniu pierwszego „°”.
         */
        fun dmsTail(degrees: Double, literal: Boolean): Double {
            var deg = degrees
            if (literal) {
                var scale = 60.0
                repeat(2) {
                    val n = peek() as? Lex.Number ?: return@repeat
                    val after = lex.getOrNull(i + 1) as? Lex.Op
                    if (after?.s != Tok.DEG) return@repeat
                    deg += (if (deg < 0) -1 else 1) * n.v / scale
                    scale *= 60
                    i += 2
                }
            }
            return fromRad(deg * PI / 180)
        }

        fun primary(): Double {
            val l = peek() ?: throw CalcError.Syntax(end, "Niedokończone wyrażenie")
            i++
            return when (l) {
                is Lex.Number -> l.v
                is Lex.Name -> when (l.s) {
                    Tok.PI_ -> PI
                    Tok.E_ -> kotlin.math.E
                    Tok.ANS -> ctx.ans
                    else -> ctx.variables[l.s] ?: 0.0
                }
                is Lex.Func -> {
                    if (l.name == "Pol" || l.name == "Rec") throw CalcError.Syntax(l.pos, "${l.name} musi być całym wyrażeniem")
                    val arg = group(l.pos)
                    function(l.name, arg)
                }
                is Lex.Op -> when (l.s) {
                    Tok.LPAREN -> group(l.pos)
                    else -> throw CalcError.Syntax(l.pos)
                }
            }
        }

        /** Zawartość nawiasu; brakujące nawiasy zamykające na końcu są dopisywane (jak w Casio). */
        fun group(openPos: Int): Double {
            if (peek() == null) throw CalcError.Syntax(end, "Pusty nawias")
            val v = expr()
            when {
                peekOp(Tok.RPAREN) -> i++
                peek() == null -> Unit
                peekOp(Tok.COMMA) -> throw CalcError.Syntax(pos(), "Przecinek tylko w Pol( i Rec(")
                else -> throw CalcError.Syntax(pos())
            }
            return v
        }

        fun function(name: String, x: Double): Double = when (name) {
            "sin" -> trigSin(x, toRad(x))
            "cos" -> trigCos(x, toRad(x))
            "tan" -> {
                val c = trigCos(x, toRad(x))
                if (c == 0.0) throw CalcError.Math("tan nieokreślony dla tego kąta")
                trigSin(x, toRad(x)) / c
            }
            "sin⁻¹" -> { domain(x in -1.0..1.0); fromRad(asin(x)) }
            "cos⁻¹" -> { domain(x in -1.0..1.0); fromRad(acos(x)) }
            "tan⁻¹" -> fromRad(atan(x))
            "sinh" -> sinh(x)
            "cosh" -> cosh(x)
            "tanh" -> tanh(x)
            "sinh⁻¹" -> ln(x + sqrt(x * x + 1))
            "cosh⁻¹" -> { domain(x >= 1); ln(x + sqrt(x * x - 1)) }
            "tanh⁻¹" -> { domain(x > -1 && x < 1); 0.5 * ln((1 + x) / (1 - x)) }
            "log" -> { domain(x > 0); log10(x) }
            "ln" -> { domain(x > 0); ln(x) }
            "√" -> { domain(x >= 0); sqrt(x) }
            "∛" -> cbrt(x)
            "Abs" -> abs(x)
            else -> throw CalcError.Syntax(pos())
        }

        fun domain(ok: Boolean) { if (!ok) throw CalcError.Math("Argument poza dziedziną funkcji") }

        fun fullCircle() = when (ctx.angle) { AngleUnit.DEG -> 360.0; AngleUnit.GRAD -> 400.0; AngleUnit.RAD -> 2 * PI }
        fun toRad(x: Double) = when (ctx.angle) { AngleUnit.DEG -> x * PI / 180; AngleUnit.GRAD -> x * PI / 200; AngleUnit.RAD -> x }
        fun fromRad(r: Double) = when (ctx.angle) { AngleUnit.DEG -> r * 180 / PI; AngleUnit.GRAD -> r * 200 / PI; AngleUnit.RAD -> r }

        /** Ćwiartki kąta (0, 90°, 180°…) w DEG i GRA liczone dokładnie — sin(180°) = 0, nie 1,2·10⁻¹⁶. */
        fun quarter(x: Double): Int? {
            if (ctx.angle == AngleUnit.RAD) return null
            val q = fullCircle() / 4
            val k = x / q
            if (k != floor(k) || abs(k) > 1e15) return null
            return Math.floorMod(k.toLong(), 4L).toInt()
        }
        fun trigSin(x: Double, rad: Double) = when (quarter(x)) { 0 -> 0.0; 1 -> 1.0; 2 -> 0.0; 3 -> -1.0; else -> sin(rad) }
        fun trigCos(x: Double, rad: Double) = when (quarter(x)) { 0 -> 1.0; 1 -> 0.0; 2 -> -1.0; 3 -> 0.0; else -> cos(rad) }

        fun pow(b: Double, e: Double): Double {
            if (b == 0.0 && e < 0) throw CalcError.Math("Zero do potęgi ujemnej")
            if (b < 0 && e != floor(e)) {
                // Pierwiastek nieparzystego stopnia z liczby ujemnej, np. (−8)^(1÷3).
                val inv = 1 / e
                if (abs(inv - round(inv)) < 1e-9 && round(inv).toLong() % 2L != 0L) return -(-b).pow(e)
                throw CalcError.Math("Potęga ułamkowa liczby ujemnej")
            }
            return b.pow(e)
        }

        fun root(n: Double, x: Double): Double {
            if (n == 0.0) throw CalcError.Math("Pierwiastek stopnia 0")
            if (x < 0) {
                if (n == floor(n) && n.toLong() % 2L != 0L) return -(-x).pow(1 / n)
                throw CalcError.Math("Pierwiastek parzystego stopnia z liczby ujemnej")
            }
            return x.pow(1 / n)
        }

        fun factorial(v: Double): Double {
            if (v < 0 || v != floor(v) || v > 170) throw CalcError.Math("Silnia tylko dla liczb całkowitych 0…170")
            var r = 1.0
            for (k in 2..v.toInt()) r *= k
            return r
        }

        fun combinations(n: Double, r: Double, ordered: Boolean): Double {
            if (n != floor(n) || r != floor(r) || n < 0 || r < 0 || r > n || n > 1e9) {
                throw CalcError.Math("n i r: liczby całkowite, 0 ≤ r ≤ n")
            }
            var v = 1.0
            val k = r.toLong()
            for (j in 0 until k) {
                v *= (n - j)
                if (!ordered) v /= (j + 1)
            }
            return round(v)
        }

        /**
         * Dodawanie i odejmowanie liczb dziesiętnych w Double zostawia szum binarny
         * (5540837.72 − 5540830.5 = 7.21999999974). Jak kalkulator dziesiętny: wynik zaokrąglony
         * do 14 cyfr znaczących względem większego argumentu.
         */
        fun snap(r: Double, a: Double, b: Double): Double {
            val m = maxOf(abs(a), abs(b))
            if (m == 0.0 || r == 0.0 || r.isNaN() || r.isInfinite()) return r
            val scale = 14 - floor(log10(m)).toInt()
            if (scale !in -300..300) return r
            return java.math.BigDecimal(r).setScale(scale, java.math.RoundingMode.HALF_EVEN).toDouble()
        }

        fun check(v: Double): Double {
            if (v.isNaN() || v.isInfinite()) throw CalcError.Math("Wynik poza zakresem")
            return v
        }
    }
}
