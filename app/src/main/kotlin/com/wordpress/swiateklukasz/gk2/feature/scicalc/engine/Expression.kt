package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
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
import kotlin.math.tanh

/**
 * Tokeny wyrażenia w kolejności wpisywania (jak na wyświetlaczu Casio): cyfry osobno,
 * funkcje razem z nawiasem („sin(”), operatory, stałe i zmienne. Wyrażenie to lista tych napisów.
 * Ułamki to szablony ze znacznikami: ⟦licznik‖mianownik⟧, ułamek mieszany ⟪całości‖licznik‖mianownik⟧.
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
    const val PERCENT = "%"
    const val DEG = "°"
    const val GRAD = "ᵍ"
    const val RAD = "ʳ"
    const val PI_ = "π"
    const val E_ = "e"
    const val ANS = "Ans"
    const val RAN = "Ran#"
    const val NCR = "nCr"
    const val NPR = "nPr"
    const val POW10 = "10^("
    const val EXPE = "e^("

    const val FRAC = "⟦"
    const val MIXED = "⟪"
    const val SEP = "‖"
    const val CLOSE = "⟧"

    val VARIABLES = listOf("A", "B", "C", "D", "E", "F", "X", "Y", "M")

    /** Funkcje jednoargumentowe (token zawiera nawias otwierający). */
    val FUNCTIONS = listOf(
        "sin(", "cos(", "tan(", "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
        "sinh(", "cosh(", "tanh(", "sinh⁻¹(", "cosh⁻¹(", "tanh⁻¹(",
        "log(", "ln(", "√(", "∛(", "Abs(", "Rnd(",
    )
    const val LOGAB = "logₐ("
    const val POL = "Pol("
    const val REC = "Rec("

    /** Tokeny, które po „=” kontynuują od wyniku (wstawiają „Ans” przed sobą). */
    val CONTINUES_ANS = setOf(PLUS, MINUS, TIMES, DIVIDE, POW, ROOT, SQUARE, CUBE, INVERSE, FACT, PERCENT, NCR, NPR, DEG, GRAD, RAD)

    fun isDigit(t: String) = t.length == 1 && t[0] in '0'..'9'
    fun isOpen(t: String) = t == FRAC || t == MIXED
}

/** Wynik obliczenia: jedna liczba (z dokładnym ułamkiem, gdy się da) albo para (Pol, Rec). */
sealed interface CalcValue {
    data class Num(val v: Double, val exact: Rational? = null) : CalcValue
    data class Pair(val first: Double, val second: Double, val firstName: String, val secondName: String) : CalcValue
}

/** Błąd obliczenia: składnia (z pozycją tokenu do ustawienia kursora) albo matematyczny. */
sealed class CalcError(message: String) : Exception(message) {
    class Syntax(val position: Int, message: String = "Błąd składni") : CalcError(message)
    class Math(message: String = "Błąd matematyczny") : CalcError(message)
}

/** Kontekst obliczeń: tryb kątów, zmienne (z dokładnymi ułamkami), Ans, format (dla Rnd). */
data class CalcContext(
    val angle: AngleUnit,
    val variables: Map<String, Double>,
    val ans: Double,
    val exact: Map<String, Rational> = emptyMap(),
    val ansExact: Rational? = null,
    val format: DisplayFormat = DisplayFormat.Norm,
    val random: () -> Double = { Math.random() },
)

/** Wartość w trakcie obliczeń: Double i — gdy wynik jest dokładnie wymierny — ułamek. */
private data class V(val d: Double, val q: Rational? = null) {
    companion object {
        fun of(q: Rational?) = if (q != null) V(q.toDouble(), q) else null
    }
}

private sealed interface Lex {
    val pos: Int
    data class Number(val v: V, override val pos: Int) : Lex
    data class Op(val s: String, override val pos: Int) : Lex
    data class Func(val name: String, override val pos: Int) : Lex
    data class Name(val s: String, override val pos: Int) : Lex
}

/** Ewaluator wyrażenia — zejście rekurencyjne z priorytetami jak w kalkulatorach Casio. */
object ExpressionEvaluator {

    fun evaluate(tokens: List<String>, ctx: CalcContext): CalcValue {
        if (tokens.isEmpty()) throw CalcError.Syntax(0, "Puste wyrażenie")
        return Parser(lex(tokens), tokens.size, ctx).top()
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
                var text = if (mantissa.isEmpty()) "1" else mantissa.toString()
                if (i < tokens.size && tokens[i] == Tok.EXP) {
                    i++
                    var negative = false
                    if (i < tokens.size && (tokens[i] == Tok.MINUS || tokens[i] == Tok.PLUS)) {
                        negative = tokens[i] == Tok.MINUS; i++
                    }
                    val exp = StringBuilder()
                    while (i < tokens.size && Tok.isDigit(tokens[i])) { exp.append(tokens[i]); i++ }
                    if (exp.isEmpty() || exp.length > 4) throw CalcError.Syntax(i.coerceAtMost(tokens.size))
                    text += "E" + (if (negative) "-" else "") + exp
                }
                if (text.startsWith(".")) text = "0$text"
                val d = text.toDouble()
                out += Lex.Number(V(d, Rational.parse(text)), start)
                continue
            }
            when (t) {
                Tok.POW10 -> { out += Lex.Number(V(10.0, Rational.of(10)), i); out += Lex.Op(Tok.POW, i); out += Lex.Op(Tok.LPAREN, i) }
                Tok.EXPE -> { out += Lex.Name(Tok.E_, i); out += Lex.Op(Tok.POW, i); out += Lex.Op(Tok.LPAREN, i) }
                in Tok.FUNCTIONS, Tok.POL, Tok.REC, Tok.LOGAB -> out += Lex.Func(t.removeSuffix("("), i)
                Tok.PI_, Tok.E_, Tok.ANS, Tok.RAN, in Tok.VARIABLES -> out += Lex.Name(t, i)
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
                val a = expr().d
                if (!peekOp(Tok.COMMA)) throw CalcError.Syntax(pos(), "${first.name} wymaga dwóch wartości: ${first.name}(a,b)")
                i++
                val b = expr().d
                if (peekOp(Tok.RPAREN)) i++
                if (peek() != null) throw CalcError.Syntax(pos(), "${first.name} musi być całym wyrażeniem")
                return if (first.name == "Pol") {
                    val r = hypot(a, b)
                    if (r == 0.0) throw CalcError.Math("Pol(0,0): kierunek nieokreślony")
                    // Kąt od osi pierwszej współrzędnej w stronę drugiej, sprowadzony do [0, pełny kąt) —
                    // dla Pol(ΔX,ΔY) w układzie geodezyjnym to azymut.
                    var th = atan2(b, a)
                    if (th < 0) th += 2 * PI
                    CalcValue.Pair(check(r), check(fromRad(th)), "r", "θ")
                } else {
                    val th = toRad(b)
                    CalcValue.Pair(check(a * trigCos(b, th)), check(a * trigSin(b, th)), "x", "y")
                }
            }
            val v = expr()
            peek()?.let { l ->
                if (l is Lex.Op && l.s == Tok.RPAREN) throw CalcError.Syntax(l.pos, "Nadmiarowy nawias „)”")
                if (l is Lex.Op && l.s == Tok.COMMA) throw CalcError.Syntax(l.pos, "Przecinek tylko w Pol(, Rec( i logₐ(")
                throw CalcError.Syntax(l.pos)
            }
            check(v.d)
            return CalcValue.Num(v.d, v.q)
        }

        fun expr(): V {
            var v = term()
            while (true) {
                v = when {
                    peekOp(Tok.PLUS) -> { i++; val b = term(); V.of(v.q?.let { a -> b.q?.let { a + it } }) ?: V(snap(v.d + b.d, v.d, b.d)) }
                    peekOp(Tok.MINUS) -> { i++; val b = term(); V.of(v.q?.let { a -> b.q?.let { a - it } }) ?: V(snap(v.d - b.d, v.d, b.d)) }
                    else -> return v
                }
            }
        }

        fun term(): V {
            var v = comb()
            while (true) {
                v = when {
                    peekOp(Tok.TIMES) -> { i++; mul(v, comb()) }
                    peekOp(Tok.DIVIDE) -> { i++; div(v, comb()) }
                    else -> return v
                }
            }
        }

        fun mul(a: V, b: V) = V.of(a.q?.let { x -> b.q?.let { x * it } }) ?: V(a.d * b.d)
        fun div(a: V, b: V): V {
            if (b.d == 0.0) throw CalcError.Math("Dzielenie przez zero")
            return V.of(a.q?.let { x -> b.q?.let { x / it } }) ?: V(a.d / b.d)
        }

        /** nCr, nPr — wyżej niż mnożenie (jak w Casio). */
        fun comb(): V {
            var v = implicit()
            while (true) {
                v = when {
                    peekOp(Tok.NCR) -> { i++; combinations(v.d, implicit().d, false) }
                    peekOp(Tok.NPR) -> { i++; combinations(v.d, implicit().d, true) }
                    else -> return v
                }
            }
        }

        /** Mnożenie domyślne („2π”, „3(4+1)”, „2sin(30)”) — wiąże mocniej niż × i ÷, jak w Casio: 1÷2π = 1÷(2π). */
        fun implicit(): V {
            var v = unary()
            while (startsPrimary(peek())) v = mul(v, power())
            return v
        }

        fun startsPrimary(l: Lex?): Boolean = when (l) {
            is Lex.Number, is Lex.Name -> true
            is Lex.Func -> l.name != "Pol" && l.name != "Rec"
            is Lex.Op -> l.s == Tok.LPAREN || Tok.isOpen(l.s)
            null -> false
        }

        fun unary(): V = when {
            peekOp(Tok.MINUS) -> { i++; val v = unary(); V(-v.d, v.q?.let { -it }) }
            peekOp(Tok.PLUS) -> { i++; unary() }
            else -> power()
        }

        /** Potęga i pierwiastek stopnia x — prawostronnie łączne, wykładnik może mieć znak. */
        fun power(): V {
            val base = postfix()
            return when {
                peekOp(Tok.POW) -> { i++; pow(base, unary()) }
                peekOp(Tok.ROOT) -> { i++; V(root(base.d, unary().d)) }
                else -> base
            }
        }

        fun postfix(): V {
            val startIsNumber = peek() is Lex.Number
            var v = primary()
            while (true) {
                val op = (peek() as? Lex.Op)?.s ?: return v
                if (op == Tok.DEG) { i++; v = dmsTail(v, startIsNumber); continue }
                v = postfixOp(op, v) ?: return v
                i++
            }
        }

        fun postfixOp(op: String, v: V): V? = when (op) {
            Tok.SQUARE -> pow(v, V(2.0, Rational.of(2)))
            Tok.CUBE -> pow(v, V(3.0, Rational.of(3)))
            Tok.INVERSE -> { if (v.d == 0.0) throw CalcError.Math("Odwrotność zera"); V.of(v.q?.let { Rational.ONE / it }) ?: V(1 / v.d) }
            Tok.FACT -> factorial(v.d)
            Tok.PERCENT -> div(v, V(100.0, Rational.of(100)))
            Tok.GRAD -> angleFrom(v, AngleUnit.GRAD)
            Tok.RAD -> angleFrom(v, AngleUnit.RAD)
            else -> null
        }

        /**
         * Kąt w stopniach „12°30°15°” (stopnie, minuty, sekundy — jak klawisz °′″ w Casio),
         * przeliczony na bieżący tryb kątów. Wywoływane po zjedzeniu pierwszego „°”.
         */
        fun dmsTail(degrees: V, literal: Boolean): V {
            var deg = degrees
            if (literal) {
                var scale = 60L
                repeat(2) {
                    val n = peek() as? Lex.Number ?: return@repeat
                    val after = lex.getOrNull(i + 1) as? Lex.Op
                    if (after?.s != Tok.DEG) return@repeat
                    val part = div(n.v, V(scale.toDouble(), Rational.of(scale)))
                    deg = if (deg.d < 0) V(deg.d - part.d, deg.q?.let { a -> part.q?.let { a - it } }) else V(deg.d + part.d, deg.q?.let { a -> part.q?.let { a + it } })
                    scale *= 60
                    i += 2
                }
            }
            return angleFrom(deg, AngleUnit.DEG)
        }

        /** Przeliczenie kąta z jednostki [from] na bieżący tryb; DEG↔GRA dokładnie (ułamek). */
        fun angleFrom(v: V, from: AngleUnit): V {
            if (from == ctx.angle) return v
            val ratio: Rational? = when {
                from == AngleUnit.DEG && ctx.angle == AngleUnit.GRAD -> Rational.of(10, 9)
                from == AngleUnit.GRAD && ctx.angle == AngleUnit.DEG -> Rational.of(9, 10)
                else -> null
            }
            if (ratio != null) return mul(v, V(ratio.toDouble(), ratio))
            val rad = when (from) { AngleUnit.DEG -> v.d * PI / 180; AngleUnit.GRAD -> v.d * PI / 200; AngleUnit.RAD -> v.d }
            return V(fromRad(rad))
        }

        fun primary(): V {
            val l = peek() ?: throw CalcError.Syntax(end, "Niedokończone wyrażenie")
            i++
            return when (l) {
                is Lex.Number -> l.v
                is Lex.Name -> when (l.s) {
                    Tok.PI_ -> V(PI)
                    Tok.E_ -> V(kotlin.math.E)
                    Tok.ANS -> V(ctx.ans, ctx.ansExact)
                    Tok.RAN -> {
                        // Jak Ran# w Casio: liczba losowa 0.000…0.999.
                        val k = (ctx.random() * 1000).toLong().coerceIn(0, 999)
                        V(k / 1000.0, Rational.of(k, 1000))
                    }
                    else -> V(ctx.variables[l.s] ?: 0.0, ctx.exact[l.s] ?: if (ctx.variables[l.s] == null) Rational.ZERO else null)
                }
                is Lex.Func -> when (l.name) {
                    "Pol", "Rec" -> throw CalcError.Syntax(l.pos, "${l.name} musi być całym wyrażeniem")
                    "logₐ" -> {
                        val base = expr().d
                        if (!peekOp(Tok.COMMA)) throw CalcError.Syntax(pos(), "logₐ(podstawa,liczba)")
                        i++
                        val x = group(l.pos).d
                        if (base <= 0 || base == 1.0 || x <= 0) throw CalcError.Math("Argument poza dziedziną funkcji")
                        V(ln(x) / ln(base))
                    }
                    else -> function(l.name, group(l.pos))
                }
                is Lex.Op -> when (l.s) {
                    Tok.LPAREN -> group(l.pos)
                    Tok.FRAC -> fraction(l.pos)
                    Tok.MIXED -> mixed(l.pos)
                    else -> throw CalcError.Syntax(l.pos)
                }
            }
        }

        /** Zawartość nawiasu; brakujące nawiasy zamykające na końcu są dopisywane (jak w Casio). */
        fun group(openPos: Int): V {
            if (peek() == null) throw CalcError.Syntax(end, "Pusty nawias")
            val v = expr()
            when {
                peekOp(Tok.RPAREN) -> i++
                peek() == null -> Unit
                peekOp(Tok.COMMA) -> throw CalcError.Syntax(pos(), "Przecinek tylko w Pol(, Rec( i logₐ(")
                else -> throw CalcError.Syntax(pos())
            }
            return v
        }

        /** Pole szablonu ułamka: wyrażenie do „‖” albo „⟧”; puste pole to błąd w tym miejscu. */
        fun slot(): V {
            if (peekOp(Tok.SEP) || peekOp(Tok.CLOSE) || peek() == null) throw CalcError.Syntax(pos(), "Uzupełnij pole ułamka")
            return expr()
        }

        fun expect(s: String) {
            when {
                peekOp(s) -> i++
                peek() == null && s == Tok.CLOSE -> Unit
                else -> throw CalcError.Syntax(pos(), if (s == Tok.SEP) "Uzupełnij pole ułamka" else "Błąd składni")
            }
        }

        fun fraction(openPos: Int): V {
            val num = slot(); expect(Tok.SEP)
            val den = slot(); expect(Tok.CLOSE)
            return div(num, den)
        }

        fun mixed(openPos: Int): V {
            val whole = slot(); expect(Tok.SEP)
            val num = slot(); expect(Tok.SEP)
            val den = slot(); expect(Tok.CLOSE)
            val f = div(num, den)
            val add = if (whole.d < 0) V(-f.d, f.q?.let { -it }) else f
            return V(whole.d + add.d, whole.q?.let { a -> add.q?.let { a + it } })
        }

        fun function(name: String, v: V): V {
            val x = v.d
            return when (name) {
                "sin" -> exactUnit(trigSin(x, toRad(x)))
                "cos" -> exactUnit(trigCos(x, toRad(x)))
                "tan" -> {
                    val c = trigCos(x, toRad(x))
                    if (c == 0.0) throw CalcError.Math("tan nieokreślony dla tego kąta")
                    exactUnit(trigSin(x, toRad(x)) / c)
                }
                "sin⁻¹" -> { domain(x in -1.0..1.0); V(fromRad(asin(x))) }
                "cos⁻¹" -> { domain(x in -1.0..1.0); V(fromRad(acos(x))) }
                "tan⁻¹" -> V(fromRad(atan(x)))
                "sinh" -> V(sinh(x))
                "cosh" -> V(cosh(x))
                "tanh" -> V(tanh(x))
                "sinh⁻¹" -> V(ln(x + sqrt(x * x + 1)))
                "cosh⁻¹" -> { domain(x >= 1); V(ln(x + sqrt(x * x - 1))) }
                "tanh⁻¹" -> { domain(x > -1 && x < 1); V(0.5 * ln((1 + x) / (1 - x))) }
                "log" -> { domain(x > 0); V(log10(x)) }
                "ln" -> { domain(x > 0); V(ln(x)) }
                "√" -> { domain(x >= 0); V.of(v.q?.sqrtExact()) ?: V(sqrt(x)) }
                "∛" -> V(cbrt(x))
                "Abs" -> V(abs(x), v.q?.let { if (it.signum < 0) -it else it })
                "Rnd" -> rnd(v)
                else -> throw CalcError.Syntax(pos())
            }
        }

        /** Wyniki dokładne 0, ±1 (ćwiartki kąta) zachowują postać ułamka. */
        fun exactUnit(d: Double) = when (d) {
            0.0 -> V(0.0, Rational.ZERO)
            1.0 -> V(1.0, Rational.ONE)
            -1.0 -> V(-1.0, -Rational.ONE)
            else -> V(d)
        }

        /** Rnd — zaokrąglenie do bieżącego formatu wyświetlania (Fix n, Sci n, Norm: 10 cyfr). */
        fun rnd(v: V): V {
            if (v.d == 0.0) return v
            val b = BigDecimal(v.d)
            val r = when (val f = ctx.format) {
                is DisplayFormat.Fix -> b.setScale(f.digits, RoundingMode.HALF_UP)
                is DisplayFormat.Sci -> b.round(MathContext(f.digits, RoundingMode.HALF_UP))
                DisplayFormat.Norm -> b.round(MathContext(10, RoundingMode.HALF_UP))
            }
            return V(r.toDouble(), Rational.parse(r.toPlainString()))
        }

        fun domain(ok: Boolean) { if (!ok) throw CalcError.Math("Argument poza dziedziną funkcji") }

        fun fullCircle() = when (ctx.angle) { AngleUnit.DEG -> 360.0; AngleUnit.GRAD -> 400.0; AngleUnit.RAD -> 2 * PI }
        fun toRad(x: Double) = when (ctx.angle) { AngleUnit.DEG -> x * PI / 180; AngleUnit.GRAD -> x * PI / 200; AngleUnit.RAD -> x }
        fun fromRad(r: Double) = when (ctx.angle) { AngleUnit.DEG -> r * 180 / PI; AngleUnit.GRAD -> r * 200 / PI; AngleUnit.RAD -> r }

        /** Ćwiartki kąta (0, 90°, 180°…) w DEG i GRA liczone dokładnie — sin(180°) = 0, nie 1,2·10⁻¹⁶. */
        fun quarter(x: Double): Int? {
            if (ctx.angle == AngleUnit.RAD) return null
            val k = x / (fullCircle() / 4)
            if (k != floor(k) || abs(k) > 1e15) return null
            return Math.floorMod(k.toLong(), 4L).toInt()
        }
        fun trigSin(x: Double, rad: Double) = when (quarter(x)) { 0 -> 0.0; 1 -> 1.0; 2 -> 0.0; 3 -> -1.0; else -> sin(rad) }
        fun trigCos(x: Double, rad: Double) = when (quarter(x)) { 0 -> 1.0; 1 -> 0.0; 2 -> -1.0; 3 -> 0.0; else -> cos(rad) }

        fun pow(base: V, exp: V): V {
            val b = base.d
            val e = exp.d
            if (b == 0.0 && e < 0) throw CalcError.Math("Zero do potęgi ujemnej")
            // Potęga całkowita ułamka — dokładnie.
            if (base.q != null && exp.q != null && exp.q.isInteger && exp.q.n.abs() <= BigInteger.valueOf(64)) {
                V.of(base.q.pow(exp.q.n.toInt()))?.let { return it }
            }
            if (b < 0 && e != floor(e)) {
                // Pierwiastek nieparzystego stopnia z liczby ujemnej, np. (−8)^(1÷3).
                val inv = 1 / e
                if (abs(inv - round(inv)) < 1e-9 && round(inv).toLong() % 2L != 0L) return V(-(-b).pow(e))
                throw CalcError.Math("Potęga ułamkowa liczby ujemnej")
            }
            return V(b.pow(e))
        }

        fun root(n: Double, x: Double): Double {
            if (n == 0.0) throw CalcError.Math("Pierwiastek stopnia 0")
            if (x < 0) {
                if (n == floor(n) && n.toLong() % 2L != 0L) return -(-x).pow(1 / n)
                throw CalcError.Math("Pierwiastek parzystego stopnia z liczby ujemnej")
            }
            return x.pow(1 / n)
        }

        fun factorial(v: Double): V {
            if (v < 0 || v != floor(v) || v > 170) throw CalcError.Math("Silnia tylko dla liczb całkowitych 0…170")
            var r = BigInteger.ONE
            for (k in 2..v.toInt()) r *= BigInteger.valueOf(k.toLong())
            return V(r.toDouble(), Rational.of(r, BigInteger.ONE))
        }

        fun combinations(n: Double, r: Double, ordered: Boolean): V {
            if (n != floor(n) || r != floor(r) || n < 0 || r < 0 || r > n || n > 1e9) {
                throw CalcError.Math("n i r: liczby całkowite, 0 ≤ r ≤ n")
            }
            var v = BigInteger.ONE
            val k = r.toLong()
            for (j in 0 until k) {
                v *= BigInteger.valueOf(n.toLong() - j)
                if (!ordered) v /= BigInteger.valueOf(j + 1)
            }
            return V(v.toDouble(), Rational.of(v, BigInteger.ONE))
        }

        /**
         * Dodawanie i odejmowanie liczb dziesiętnych w Double zostawia szum binarny
         * (5540837.72 − 5540830.5 = 7.21999999974). Jak kalkulator dziesiętny: wynik zaokrąglony
         * do 14 cyfr znaczących względem większego argumentu. (Gdy znany jest ułamek, liczony jest dokładnie.)
         */
        fun snap(r: Double, a: Double, b: Double): Double {
            val m = maxOf(abs(a), abs(b))
            if (m == 0.0 || r == 0.0 || r.isNaN() || r.isInfinite()) return r
            val scale = 14 - floor(log10(m)).toInt()
            if (scale !in -300..300) return r
            return BigDecimal(r).setScale(scale, RoundingMode.HALF_EVEN).toDouble()
        }

        fun check(v: Double): Double {
            if (v.isNaN() || v.isInfinite()) throw CalcError.Math("Wynik poza zakresem")
            return v
        }
    }
}
