package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import kotlinx.serialization.Serializable

/** Działanie klawisza w danej warstwie (zwykłej lub SHIFT). */
sealed interface KeyFn {
    data class Ins(val token: String) : KeyFn
    /** sin/cos/tan: z HYP — hiperboliczne, z SHIFT — odwrotne. */
    data class Trig(val base: String) : KeyFn
    data object Shift : KeyFn
    data object Alpha : KeyFn
    data object Hyp : KeyFn
    data object Left : KeyFn
    data object Right : KeyFn
    data object Del : KeyFn
    data object Ac : KeyFn
    data object ClearAll : KeyFn
    data object Equals : KeyFn
    data object Sto : KeyFn
    data object Rcl : KeyFn
    data object MPlus : KeyFn
    data object MMinus : KeyFn
    data object ToDms : KeyFn
}

/** Rodzaj klawisza — decyduje o kolorze i wielkości. */
enum class KeyKind { MODIFIER, NAV, FUNCTION, DIGIT, OPERATOR, CLEAR, EQUALS }

/**
 * Klawiatura w układzie zbliżonym do Casio fx: cztery rzędy funkcyjne (6 kolumn) i cztery rzędy
 * cyfr i działań (5 kolumn). Etykieta SHIFT nad klawiszem po lewej, zmienna ALPHA po prawej.
 */
enum class CalcKey(
    val label: String,
    val fn: KeyFn,
    val kind: KeyKind,
    val shiftLabel: String? = null,
    val shiftFn: KeyFn? = null,
    val alphaVar: String? = null,
    val description: String = label,
) {
    SHIFT("SHIFT", KeyFn.Shift, KeyKind.MODIFIER),
    ALPHA("ALPHA", KeyFn.Alpha, KeyKind.MODIFIER),
    LEFT("◀", KeyFn.Left, KeyKind.NAV, description = "Kursor w lewo"),
    RIGHT("▶", KeyFn.Right, KeyKind.NAV, description = "Kursor w prawo"),
    POL("Pol", KeyFn.Ins(Tok.POL), KeyKind.FUNCTION, "Rec", KeyFn.Ins(Tok.REC)),
    COMMA(",", KeyFn.Ins(Tok.COMMA), KeyKind.FUNCTION, description = "Przecinek"),

    INV("x⁻¹", KeyFn.Ins(Tok.INVERSE), KeyKind.FUNCTION, "x!", KeyFn.Ins(Tok.FACT)),
    SQRT("√", KeyFn.Ins("√("), KeyKind.FUNCTION, "∛", KeyFn.Ins("∛(")),
    SQUARE("x²", KeyFn.Ins(Tok.SQUARE), KeyKind.FUNCTION, "x³", KeyFn.Ins(Tok.CUBE)),
    POW("xʸ", KeyFn.Ins(Tok.POW), KeyKind.FUNCTION, "ˣ√", KeyFn.Ins(Tok.ROOT)),
    LOG("log", KeyFn.Ins("log("), KeyKind.FUNCTION, "10ˣ", KeyFn.Ins(Tok.POW10)),
    LN("ln", KeyFn.Ins("ln("), KeyKind.FUNCTION, "eˣ", KeyFn.Ins(Tok.EXPE)),

    NEG("(−)", KeyFn.Ins(Tok.MINUS), KeyKind.FUNCTION, alphaVar = "A", description = "Znak minus"),
    DMS("°′″", KeyFn.Ins(Tok.DEG), KeyKind.FUNCTION, "►DMS", KeyFn.ToDms, alphaVar = "B", description = "Stopnie, minuty, sekundy"),
    HYP("hyp", KeyFn.Hyp, KeyKind.FUNCTION, "Abs", KeyFn.Ins("Abs("), alphaVar = "C"),
    SIN("sin", KeyFn.Trig("sin"), KeyKind.FUNCTION, "sin⁻¹", null, alphaVar = "D"),
    COS("cos", KeyFn.Trig("cos"), KeyKind.FUNCTION, "cos⁻¹", null, alphaVar = "E"),
    TAN("tan", KeyFn.Trig("tan"), KeyKind.FUNCTION, "tan⁻¹", null, alphaVar = "F"),

    RCL("RCL", KeyFn.Rcl, KeyKind.FUNCTION, "STO", KeyFn.Sto, description = "Zmienne"),
    GRAD("g", KeyFn.Ins(Tok.GRAD), KeyKind.FUNCTION, "r", KeyFn.Ins(Tok.RAD), description = "Kąt w gradach"),
    LPAREN("(", KeyFn.Ins(Tok.LPAREN), KeyKind.FUNCTION),
    RPAREN(")", KeyFn.Ins(Tok.RPAREN), KeyKind.FUNCTION, alphaVar = "X"),
    NCR("nCr", KeyFn.Ins(Tok.NCR), KeyKind.FUNCTION, "nPr", KeyFn.Ins(Tok.NPR), alphaVar = "Y"),
    MPLUS("M+", KeyFn.MPlus, KeyKind.FUNCTION, "M−", KeyFn.MMinus, alphaVar = "M"),

    D7("7", KeyFn.Ins("7"), KeyKind.DIGIT), D8("8", KeyFn.Ins("8"), KeyKind.DIGIT), D9("9", KeyFn.Ins("9"), KeyKind.DIGIT),
    DEL("DEL", KeyFn.Del, KeyKind.CLEAR, description = "Usuń"),
    AC("AC", KeyFn.Ac, KeyKind.CLEAR, "CLR", KeyFn.ClearAll, description = "Wyczyść"),
    D4("4", KeyFn.Ins("4"), KeyKind.DIGIT), D5("5", KeyFn.Ins("5"), KeyKind.DIGIT), D6("6", KeyFn.Ins("6"), KeyKind.DIGIT),
    TIMES("×", KeyFn.Ins(Tok.TIMES), KeyKind.OPERATOR, description = "Razy"),
    DIVIDE("÷", KeyFn.Ins(Tok.DIVIDE), KeyKind.OPERATOR, description = "Podzielić"),
    D1("1", KeyFn.Ins("1"), KeyKind.DIGIT), D2("2", KeyFn.Ins("2"), KeyKind.DIGIT), D3("3", KeyFn.Ins("3"), KeyKind.DIGIT),
    PLUS("+", KeyFn.Ins(Tok.PLUS), KeyKind.OPERATOR, description = "Plus"),
    MINUS("−", KeyFn.Ins(Tok.MINUS), KeyKind.OPERATOR, description = "Minus"),
    D0("0", KeyFn.Ins("0"), KeyKind.DIGIT),
    POINT(".", KeyFn.Ins(Tok.POINT), KeyKind.DIGIT, description = "Przecinek dziesiętny"),
    EXP("×10ˣ", KeyFn.Ins(Tok.EXP), KeyKind.DIGIT, "π", KeyFn.Ins(Tok.PI_)),
    ANS("Ans", KeyFn.Ins(Tok.ANS), KeyKind.DIGIT, "e", KeyFn.Ins(Tok.E_)),
    EQUALS("=", KeyFn.Equals, KeyKind.EQUALS, description = "Równa się");

    companion object {
        val FUNCTION_ROWS = listOf(
            listOf(SHIFT, ALPHA, LEFT, RIGHT, POL, COMMA),
            listOf(INV, SQRT, SQUARE, POW, LOG, LN),
            listOf(NEG, DMS, HYP, SIN, COS, TAN),
            listOf(RCL, GRAD, LPAREN, RPAREN, NCR, MPLUS),
        )
        val MAIN_ROWS = listOf(
            listOf(D7, D8, D9, DEL, AC),
            listOf(D4, D5, D6, TIMES, DIVIDE),
            listOf(D1, D2, D3, PLUS, MINUS),
            listOf(D0, POINT, EXP, ANS, EQUALS),
        )
    }
}

/** Wpis taśmy obliczeń. */
@Serializable
data class TapeEntry(
    val tokens: List<String>,
    val first: Double,
    val second: Double? = null,
    val firstName: String = "",
    val secondName: String = "",
    /** Np. „→A”, „M+” — co zrobiono z wynikiem. */
    val note: String? = null,
) {
    val value: CalcValue
        get() = if (second != null) CalcValue.Pair(first, second, firstName, secondName) else CalcValue.Num(first)
}

/** Stan zapisywany między uruchomieniami (pamięć kalkulatora, jak w prawdziwym urządzeniu). */
@Serializable
data class SciCalcMemory(
    val angle: AngleUnit = AngleUnit.GRAD,
    val format: DisplayFormat = DisplayFormat.Norm,
    val variables: Map<String, Double> = emptyMap(),
    val ans: Double = 0.0,
    val tape: List<TapeEntry> = emptyList(),
)

/**
 * Pełny stan kalkulatora. Czysta maszyna stanów: [press] zwraca nowy stan — testowalna bez Androida.
 */
data class SciCalcState(
    val memory: SciCalcMemory = SciCalcMemory(),
    val tokens: List<String> = emptyList(),
    val cursor: Int = 0,
    val shift: Boolean = false,
    val alpha: Boolean = false,
    val hyp: Boolean = false,
    val storing: Boolean = false,
    /** Wyrażenie właśnie obliczone — kolejny klawisz zaczyna nowe (operator: od Ans). */
    val evaluated: Boolean = false,
    val result: CalcValue? = null,
    val resultNote: String? = null,
    val error: String? = null,
    val showDms: Boolean = false,
    /** Prośby do interfejsu: arkusz zmiennych (RCL), potwierdzenie CLR. */
    val variablesRequested: Boolean = false,
    val clearAllRequested: Boolean = false,
) {
    val ctx get() = CalcContext(memory.angle, memory.variables, memory.ans)

    fun press(key: CalcKey): SciCalcState {
        val fn = if (shift && key.shiftLabel != null) key.shiftFn ?: (key.fn as? KeyFn.Trig)?.let { KeyFn.Trig(it.base) } else key.fn
        // Zmienna: z ALPHA wstawiana, przy STO — zapis wyniku.
        if (storing) {
            val v = key.alphaVar
            return if (v != null) store(v) else copy(storing = false, shift = false, alpha = false)
        }
        if (alpha && key.alphaVar != null) return reset().insert(key.alphaVar)
        return when (fn) {
            null -> reset()
            KeyFn.Shift -> copy(shift = !shift, alpha = false)
            KeyFn.Alpha -> copy(alpha = !alpha, shift = false)
            KeyFn.Hyp -> copy(hyp = !hyp, shift = false, alpha = false)
            is KeyFn.Ins -> reset().insert(fn.token)
            is KeyFn.Trig -> {
                val inverse = shift
                val name = fn.base + (if (hyp) "h" else "") + (if (inverse) "⁻¹" else "") + "("
                reset().copy(hyp = false).insert(name)
            }
            KeyFn.Left -> reset().moveCursor(-1)
            KeyFn.Right -> reset().moveCursor(+1)
            KeyFn.Del -> reset().delete()
            KeyFn.Ac -> reset().copy(tokens = emptyList(), cursor = 0, result = null, resultNote = null, error = null, evaluated = false, showDms = false)
            KeyFn.ClearAll -> reset().copy(clearAllRequested = true)
            KeyFn.Equals -> reset().equals()
            KeyFn.Sto -> reset().copy(storing = true)
            KeyFn.Rcl -> reset().copy(variablesRequested = true)
            KeyFn.MPlus -> reset().memoryAdd(+1)
            KeyFn.MMinus -> reset().memoryAdd(-1)
            KeyFn.ToDms -> reset().copy(showDms = result is CalcValue.Num && !showDms)
        }
    }

    private fun reset() = copy(shift = false, alpha = false, storing = false)

    /** Wstawia token w miejscu kursora; po „=” zaczyna nowe wyrażenie (operator kontynuuje od Ans). */
    fun insert(token: String): SciCalcState = insertAll(listOf(token))

    fun insertAll(new: List<String>): SciCalcState {
        if (evaluated || error != null && tokens.isEmpty()) {
            val base = if (evaluated && new.firstOrNull() in Tok.CONTINUES_ANS) listOf(Tok.ANS) else emptyList()
            val t = base + new
            return copy(tokens = t, cursor = t.size, evaluated = false, error = null, showDms = false)
        }
        val t = tokens.toMutableList().apply { addAll(cursor, new) }
        return copy(tokens = t, cursor = cursor + new.size, error = null)
    }

    private fun moveCursor(d: Int): SciCalcState {
        if (evaluated) {
            // Jak w Casio: ◀ — edycja od końca, ▶ — od początku poprzedniego wyrażenia.
            return copy(evaluated = false, error = null, cursor = if (d < 0) tokens.size else 0)
        }
        return copy(cursor = (cursor + d).coerceIn(0, tokens.size), error = null)
    }

    private fun delete(): SciCalcState {
        if (evaluated) return copy(evaluated = false, tokens = tokens.dropLast(1), cursor = (tokens.size - 1).coerceAtLeast(0), error = null)
        if (cursor == 0) return copy(error = null)
        val t = tokens.toMutableList().apply { removeAt(cursor - 1) }
        return copy(tokens = t, cursor = cursor - 1, error = null)
    }

    private fun evaluate(): Result<CalcValue> = runCatching { ExpressionEvaluator.evaluate(tokens, ctx) }

    private fun fail(e: Throwable): SciCalcState {
        val pos = (e as? CalcError.Syntax)?.position
        return copy(
            error = e.message ?: "Błąd",
            evaluated = false,
            cursor = pos?.coerceIn(0, tokens.size) ?: cursor,
        )
    }

    private fun withTape(entry: TapeEntry, mem: SciCalcMemory) =
        mem.copy(tape = (mem.tape + entry).takeLast(MAX_TAPE))

    private fun equals(): SciCalcState {
        if (tokens.isEmpty()) return this
        val v = evaluate().getOrElse { return fail(it) }
        var mem = memory
        when (v) {
            is CalcValue.Num -> mem = mem.copy(ans = v.v)
            is CalcValue.Pair -> mem = mem.copy(
                ans = v.first,
                // Jak w Casio: Pol/Rec zapisują wyniki do X i Y.
                variables = mem.variables + ("X" to v.first) + ("Y" to v.second),
            )
        }
        val entry = when (v) {
            is CalcValue.Num -> TapeEntry(tokens, v.v)
            is CalcValue.Pair -> TapeEntry(tokens, v.first, v.second, v.firstName, v.secondName)
        }
        return copy(memory = withTape(entry, mem), result = v, resultNote = null, error = null, evaluated = true, showDms = false, cursor = tokens.size)
    }

    /** Wartość bieżącego wyrażenia albo — gdy puste lub już obliczone — Ans. */
    private fun currentValue(): Result<Double> = when {
        tokens.isEmpty() -> Result.success(memory.ans)
        evaluated && result != null -> Result.success(memory.ans)
        else -> evaluate().map {
            when (it) {
                is CalcValue.Num -> it.v
                is CalcValue.Pair -> it.first
            }
        }
    }

    private fun store(name: String): SciCalcState {
        val v = currentValue().getOrElse { return copy(storing = false).fail(it) }
        val note = "→$name"
        val mem = memory.copy(ans = v, variables = memory.variables + (name to v))
        val entry = TapeEntry(tokens.ifEmpty { listOf(Tok.ANS) }, v, note = note)
        return copy(
            memory = withTape(entry, mem), storing = false, shift = false, alpha = false,
            result = CalcValue.Num(v), resultNote = note, evaluated = true, error = null, showDms = false,
            tokens = tokens.ifEmpty { listOf(Tok.ANS) }, cursor = tokens.ifEmpty { listOf(Tok.ANS) }.size,
        )
    }

    private fun memoryAdd(sign: Int): SciCalcState {
        val v = currentValue().getOrElse { return fail(it) }
        val m = (memory.variables["M"] ?: 0.0) + sign * v
        val note = if (sign > 0) "M+" else "M−"
        val mem = memory.copy(ans = v, variables = memory.variables + ("M" to m))
        val t = tokens.ifEmpty { listOf(Tok.ANS) }
        return copy(
            memory = withTape(TapeEntry(t, v, note = note), mem),
            result = CalcValue.Num(v), resultNote = note, evaluated = true, error = null, showDms = false,
            tokens = t, cursor = t.size,
        )
    }

    /** Wczytanie wyrażenia z taśmy do edycji. */
    fun load(entry: TapeEntry): SciCalcState =
        reset().copy(tokens = entry.tokens, cursor = entry.tokens.size, evaluated = false, error = null, result = null, resultNote = null, showDms = false)

    fun clearAll(): SciCalcState = SciCalcState(memory = SciCalcMemory(angle = memory.angle, format = memory.format))

    fun withAngle(angle: AngleUnit) = copy(memory = memory.copy(angle = angle))
    fun withFormat(format: DisplayFormat) = copy(memory = memory.copy(format = format))
    fun clearTape() = copy(memory = memory.copy(tape = emptyList()))

    companion object {
        const val MAX_TAPE = 200
    }
}
