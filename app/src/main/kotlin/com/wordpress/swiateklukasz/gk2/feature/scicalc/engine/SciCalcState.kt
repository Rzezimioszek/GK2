package com.wordpress.swiateklukasz.gk2.feature.scicalc.engine

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import kotlinx.serialization.Serializable

/** Działanie klawisza w danej warstwie (zwykłej lub SHIFT). */
sealed interface KeyFn {
    data class Ins(val token: String) : KeyFn
    /** sin/cos/tan: z HYP — hiperboliczne, z SHIFT — odwrotne. */
    data class Trig(val base: String) : KeyFn
    /** Szablon ułamka □/□ albo ułamka mieszanego ■□/□. */
    data class Fraction(val mixed: Boolean) : KeyFn
    data object Shift : KeyFn
    data object Alpha : KeyFn
    data object Hyp : KeyFn
    data object Left : KeyFn
    data object Right : KeyFn
    data object Up : KeyFn
    data object Down : KeyFn
    data object Del : KeyFn
    data object Ac : KeyFn
    data object ClearAll : KeyFn
    data object Equals : KeyFn
    data object Sto : KeyFn
    data object Rcl : KeyFn
    data object MPlus : KeyFn
    data object MMinus : KeyFn
    data object ToDms : KeyFn
    data object Eng : KeyFn
    /** S⇔D — ułamek ⇔ liczba dziesiętna. */
    data object SToD : KeyFn
    /** a b/c ⇔ d/c — ułamek mieszany ⇔ niewłaściwy. */
    data object MixedToggle : KeyFn
    /** DRG► — wybór jednostki kąta wpisanej wartości (°, ʳ, ᵍ). */
    data object Drg : KeyFn
}

/** Rodzaj klawisza — decyduje o kolorze i wielkości. */
enum class KeyKind { MODIFIER, NAV, FUNCTION, DIGIT, OPERATOR, CLEAR, EQUALS }

/**
 * Klawiatura w układzie Casio fx-350ES PLUS: pięć rzędów funkcyjnych (6 kolumn, pierwszy rząd
 * zamiast kursora REPLAY ma strzałki) i cztery rzędy cyfr i działań (5 kolumn).
 * Etykieta SHIFT nad klawiszem po lewej, ALPHA (zmienna, e) po prawej.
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
    UP("▲", KeyFn.Up, KeyKind.NAV, description = "W górę: licznik albo poprzednie obliczenie"),
    DOWN("▼", KeyFn.Down, KeyKind.NAV, description = "W dół: mianownik albo następne obliczenie"),
    RIGHT("▶", KeyFn.Right, KeyKind.NAV, description = "Kursor w prawo"),

    ABS("Abs", KeyFn.Ins("Abs("), KeyKind.FUNCTION),
    CUBE("x³", KeyFn.Ins(Tok.CUBE), KeyKind.FUNCTION),
    INV("x⁻¹", KeyFn.Ins(Tok.INVERSE), KeyKind.FUNCTION, "x!", KeyFn.Ins(Tok.FACT)),
    LOGAB("logₐb", KeyFn.Ins(Tok.LOGAB), KeyKind.FUNCTION, description = "Logarytm o podstawie a"),

    FRAC("▭⁄▭", KeyFn.Fraction(false), KeyKind.FUNCTION, "■▭⁄▭", KeyFn.Fraction(true), description = "Ułamek"),
    SQRT("√", KeyFn.Ins("√("), KeyKind.FUNCTION, "∛", KeyFn.Ins("∛(")),
    SQUARE("x²", KeyFn.Ins(Tok.SQUARE), KeyKind.FUNCTION),
    POW("xʸ", KeyFn.Ins(Tok.POW), KeyKind.FUNCTION, "ˣ√", KeyFn.Ins(Tok.ROOT)),
    LOG("log", KeyFn.Ins("log("), KeyKind.FUNCTION, "10ˣ", KeyFn.Ins(Tok.POW10)),
    LN("ln", KeyFn.Ins("ln("), KeyKind.FUNCTION, "eˣ", KeyFn.Ins(Tok.EXPE)),

    NEG("(−)", KeyFn.Ins(Tok.MINUS), KeyKind.FUNCTION, alphaVar = "A", description = "Znak minus"),
    DMS("°′″", KeyFn.Ins(Tok.DEG), KeyKind.FUNCTION, "►DMS", KeyFn.ToDms, alphaVar = "B", description = "Stopnie, minuty, sekundy"),
    HYP("hyp", KeyFn.Hyp, KeyKind.FUNCTION, alphaVar = "C"),
    SIN("sin", KeyFn.Trig("sin"), KeyKind.FUNCTION, "sin⁻¹", null, alphaVar = "D"),
    COS("cos", KeyFn.Trig("cos"), KeyKind.FUNCTION, "cos⁻¹", null, alphaVar = "E"),
    TAN("tan", KeyFn.Trig("tan"), KeyKind.FUNCTION, "tan⁻¹", null, alphaVar = "F"),

    RCL("RCL", KeyFn.Rcl, KeyKind.FUNCTION, "STO", KeyFn.Sto, description = "Zmienne"),
    ENG("ENG", KeyFn.Eng, KeyKind.FUNCTION, description = "Zapis inżynierski"),
    LPAREN("(", KeyFn.Ins(Tok.LPAREN), KeyKind.FUNCTION, "%", KeyFn.Ins(Tok.PERCENT)),
    RPAREN(")", KeyFn.Ins(Tok.RPAREN), KeyKind.FUNCTION, ",", KeyFn.Ins(Tok.COMMA), alphaVar = "X"),
    SD("S⇔D", KeyFn.SToD, KeyKind.FUNCTION, "a b/c⇔d/c", KeyFn.MixedToggle, alphaVar = "Y", description = "Ułamek albo liczba dziesiętna"),
    MPLUS("M+", KeyFn.MPlus, KeyKind.FUNCTION, "M−", KeyFn.MMinus, alphaVar = "M"),

    D7("7", KeyFn.Ins("7"), KeyKind.DIGIT), D8("8", KeyFn.Ins("8"), KeyKind.DIGIT),
    D9("9", KeyFn.Ins("9"), KeyKind.DIGIT, "CLR", KeyFn.ClearAll),
    DEL("DEL", KeyFn.Del, KeyKind.CLEAR, description = "Usuń"),
    AC("AC", KeyFn.Ac, KeyKind.CLEAR, description = "Wyczyść"),
    D4("4", KeyFn.Ins("4"), KeyKind.DIGIT), D5("5", KeyFn.Ins("5"), KeyKind.DIGIT), D6("6", KeyFn.Ins("6"), KeyKind.DIGIT),
    TIMES("×", KeyFn.Ins(Tok.TIMES), KeyKind.OPERATOR, "nPr", KeyFn.Ins(Tok.NPR), description = "Razy"),
    DIVIDE("÷", KeyFn.Ins(Tok.DIVIDE), KeyKind.OPERATOR, "nCr", KeyFn.Ins(Tok.NCR), description = "Podzielić"),
    D1("1", KeyFn.Ins("1"), KeyKind.DIGIT), D2("2", KeyFn.Ins("2"), KeyKind.DIGIT), D3("3", KeyFn.Ins("3"), KeyKind.DIGIT),
    PLUS("+", KeyFn.Ins(Tok.PLUS), KeyKind.OPERATOR, "Pol", KeyFn.Ins(Tok.POL), description = "Plus"),
    MINUS("−", KeyFn.Ins(Tok.MINUS), KeyKind.OPERATOR, "Rec", KeyFn.Ins(Tok.REC), description = "Minus"),
    D0("0", KeyFn.Ins("0"), KeyKind.DIGIT, "Rnd", KeyFn.Ins("Rnd(")),
    POINT(".", KeyFn.Ins(Tok.POINT), KeyKind.DIGIT, "Ran#", KeyFn.Ins(Tok.RAN), description = "Przecinek dziesiętny"),
    EXP("×10ˣ", KeyFn.Ins(Tok.EXP), KeyKind.DIGIT, "π", KeyFn.Ins(Tok.PI_), alphaVar = Tok.E_),
    ANS("Ans", KeyFn.Ins(Tok.ANS), KeyKind.DIGIT, "DRG►", KeyFn.Drg),
    EQUALS("=", KeyFn.Equals, KeyKind.EQUALS, description = "Równa się");

    companion object {
        val FUNCTION_ROWS = listOf(
            listOf(SHIFT, ALPHA, LEFT, UP, DOWN, RIGHT),
            listOf(ABS, CUBE, INV, LOGAB),
            listOf(FRAC, SQRT, SQUARE, POW, LOG, LN),
            listOf(NEG, DMS, HYP, SIN, COS, TAN),
            listOf(RCL, ENG, LPAREN, RPAREN, SD, MPLUS),
        )
        val MAIN_ROWS = listOf(
            listOf(D7, D8, D9, DEL, AC),
            listOf(D4, D5, D6, TIMES, DIVIDE),
            listOf(D1, D2, D3, PLUS, MINUS),
            listOf(D0, POINT, EXP, ANS, EQUALS),
        )
    }
}

/** Postać wyświetlanego wyniku. */
@Serializable
enum class ResultView { DEC, FRAC, MIXED, DMS, ENG }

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
    /** Dokładny ułamek wyniku „n/d”. */
    val exact: String? = null,
    val view: ResultView = ResultView.DEC,
) {
    val value: CalcValue
        get() = if (second != null) CalcValue.Pair(first, second, firstName, secondName) else CalcValue.Num(first, Rational.decode(exact))
}

/** Stan zapisywany między uruchomieniami (pamięć kalkulatora, jak w prawdziwym urządzeniu). */
@Serializable
data class SciCalcMemory(
    val angle: AngleUnit = AngleUnit.GRAD,
    val format: DisplayFormat = DisplayFormat.Norm,
    val variables: Map<String, Double> = emptyMap(),
    /** Dokładne ułamki zmiennych „n/d”. */
    val exact: Map<String, String> = emptyMap(),
    val ans: Double = 0.0,
    val ansExact: String? = null,
    val tape: List<TapeEntry> = emptyList(),
    /** Wyniki wymierne od razu jako ułamki (jak tryb MathIO w Casio); domyślnie dziesiętnie. */
    val fractionResults: Boolean = false,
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
    val view: ResultView = ResultView.DEC,
    /** REPLAY: które obliczenie od końca taśmy jest wczytane (▲▼). */
    val replay: Int? = null,
    /** Prośby do interfejsu: arkusz zmiennych (RCL), potwierdzenie CLR, menu DRG►. */
    val variablesRequested: Boolean = false,
    val clearAllRequested: Boolean = false,
    val drgRequested: Boolean = false,
) {
    val ctx
        get() = CalcContext(
            angle = memory.angle,
            variables = memory.variables,
            ans = memory.ans,
            exact = memory.exact.mapNotNull { (k, v) -> Rational.decode(v)?.let { k to it } }.toMap(),
            ansExact = Rational.decode(memory.ansExact),
            format = memory.format,
        )

    fun press(key: CalcKey): SciCalcState {
        val fn = if (shift && key.shiftLabel != null) key.shiftFn ?: (key.fn as? KeyFn.Trig)?.let { KeyFn.Trig(it.base) } else key.fn
        // Zmienna: z ALPHA wstawiana, przy STO — zapis wyniku.
        if (storing) {
            val v = key.alphaVar?.takeIf { it in Tok.VARIABLES }
            return if (v != null) store(v) else copy(storing = false, shift = false, alpha = false)
        }
        if (alpha && key.alphaVar != null) return reset().insert(key.alphaVar)
        return when (fn) {
            null -> reset()
            KeyFn.Shift -> copy(shift = !shift, alpha = false)
            KeyFn.Alpha -> copy(alpha = !alpha, shift = false)
            KeyFn.Hyp -> copy(hyp = !hyp, shift = false, alpha = false)
            is KeyFn.Ins -> reset().insert(fn.token)
            is KeyFn.Fraction -> reset().insertFraction(fn.mixed)
            is KeyFn.Trig -> {
                val name = fn.base + (if (hyp) "h" else "") + (if (shift) "⁻¹" else "") + "("
                reset().copy(hyp = false).insert(name)
            }
            KeyFn.Left -> reset().moveCursor(-1)
            KeyFn.Right -> reset().moveCursor(+1)
            KeyFn.Up -> reset().vertical(up = true)
            KeyFn.Down -> reset().vertical(up = false)
            KeyFn.Del -> reset().delete()
            KeyFn.Ac -> reset().copy(tokens = emptyList(), cursor = 0, result = null, resultNote = null, error = null, evaluated = false, view = ResultView.DEC, replay = null)
            KeyFn.ClearAll -> reset().copy(clearAllRequested = true)
            KeyFn.Equals -> reset().equals()
            KeyFn.Sto -> reset().copy(storing = true)
            KeyFn.Rcl -> reset().copy(variablesRequested = true)
            KeyFn.MPlus -> reset().memoryAdd(+1)
            KeyFn.MMinus -> reset().memoryAdd(-1)
            KeyFn.ToDms -> reset().evaluatedForView().toggleView(ResultView.DMS)
            KeyFn.Eng -> reset().evaluatedForView().toggleView(ResultView.ENG)
            KeyFn.SToD -> reset().evaluatedForView().fractionToggle()
            KeyFn.MixedToggle -> reset().evaluatedForView().mixedToggle()
            KeyFn.Drg -> reset().copy(drgRequested = true)
        }
    }

    private fun reset() = copy(shift = false, alpha = false, storing = false)

    // ------------------------------------------------------------ edycja

    /** Wstawia token w miejscu kursora; po „=” zaczyna nowe wyrażenie (operator kontynuuje od Ans). */
    fun insert(token: String): SciCalcState = insertAll(listOf(token))

    fun insertAll(new: List<String>): SciCalcState {
        if (evaluated || error != null && tokens.isEmpty()) {
            val base = if (evaluated && new.firstOrNull() in Tok.CONTINUES_ANS) listOf(Tok.ANS) else emptyList()
            val t = base + new
            return copy(tokens = t, cursor = t.size, evaluated = false, error = null, view = ResultView.DEC, drgRequested = false)
        }
        val t = tokens.toMutableList().apply { addAll(cursor, new) }
        return copy(tokens = t, cursor = cursor + new.size, error = null, drgRequested = false)
    }

    /**
     * Szablon ułamka. Liczba tuż przed kursorem (albo Ans po „=”) staje się licznikiem
     * (w mieszanym — całościami), a kursor przechodzi do następnego pola.
     */
    private fun insertFraction(mixed: Boolean): SciCalcState {
        val open = if (mixed) Tok.MIXED else Tok.FRAC
        val tail = if (mixed) listOf(Tok.SEP, Tok.SEP, Tok.CLOSE) else listOf(Tok.SEP, Tok.CLOSE)
        if (evaluated) {
            val t = listOf(open, Tok.ANS) + tail
            return copy(tokens = t, cursor = 3, evaluated = false, error = null, view = ResultView.DEC)
        }
        var start = cursor
        while (start > 0 && (Tok.isDigit(tokens[start - 1]) || tokens[start - 1] == Tok.POINT)) start--
        val number = tokens.subList(start, cursor)
        val t = tokens.toMutableList()
        repeat(number.size) { t.removeAt(start) }
        t.addAll(start, listOf(open) + number + tail)
        // Bez liczby — kursor w pierwszym polu; z liczbą — w następnym (za pierwszym „‖”).
        val c = if (number.isEmpty()) start + 1 else start + 1 + number.size + 1
        return copy(tokens = t, cursor = c, error = null)
    }

    private fun moveCursor(d: Int): SciCalcState {
        if (evaluated) {
            // Jak w Casio: ◀ — edycja od końca, ▶ — od początku poprzedniego wyrażenia.
            return copy(evaluated = false, error = null, cursor = if (d < 0) tokens.size else 0)
        }
        return copy(cursor = (cursor + d).coerceIn(0, tokens.size), error = null)
    }

    /** Pola szablonu zaczynającego się w [open]: indeksy separatorów i zamknięcia. */
    private fun structure(open: Int): kotlin.Pair<List<Int>, Int> {
        val seps = mutableListOf<Int>()
        var depth = 0
        for (j in open + 1 until tokens.size) {
            val t = tokens[j]
            when {
                Tok.isOpen(t) -> depth++
                t == Tok.CLOSE -> if (depth == 0) return seps to j else depth--
                t == Tok.SEP && depth == 0 -> seps += j
            }
        }
        return seps to tokens.size
    }

    /** Najbliższy szablon ułamka zawierający kursor. */
    private fun enclosing(): Triple<Int, List<Int>, Int>? {
        for (o in cursor - 1 downTo 0) {
            if (!Tok.isOpen(tokens[o])) continue
            val (seps, close) = structure(o)
            if (close >= cursor) return Triple(o, seps, close)
        }
        return null
    }

    /** ▲▼: w ułamku — między licznikiem a mianownikiem; poza nim — REPLAY poprzednich obliczeń. */
    private fun vertical(up: Boolean): SciCalcState {
        if (!evaluated) {
            enclosing()?.let { (o, seps, close) ->
                val bounds = (listOf(o) + seps).zip(seps + close)
                val slot = bounds.indexOfFirst { (s, e) -> cursor in (s + 1)..e }
                val last = bounds.size - 1
                return when {
                    up && slot == last -> copy(cursor = bounds[last - 1].second)
                    !up && slot < last -> copy(cursor = close)
                    else -> this
                }
            }
        }
        val tape = memory.tape
        if (tape.isEmpty()) return this
        val idx = if (up) (replay ?: -1) + 1 else (replay ?: 0) - 1
        if (idx !in tape.indices) return this
        val e = tape[tape.size - 1 - idx]
        return copy(tokens = e.tokens, cursor = e.tokens.size, evaluated = false, error = null, replay = idx, result = e.value, view = e.view, resultNote = e.note)
    }

    private fun delete(): SciCalcState {
        if (evaluated) return copy(evaluated = false, tokens = tokens.dropLast(1), cursor = (tokens.size - 1).coerceAtLeast(0), error = null)
        if (cursor == 0) return copy(error = null)
        val t = tokens[cursor - 1]
        // Separator / zamknięcie szablonu: kursor wchodzi do poprzedniego pola.
        if (t == Tok.SEP || t == Tok.CLOSE) return copy(cursor = cursor - 1, error = null)
        if (Tok.isOpen(t)) return dissolve(cursor - 1)
        val list = tokens.toMutableList().apply { removeAt(cursor - 1) }
        return copy(tokens = list, cursor = cursor - 1, error = null)
    }

    /** DEL na początku ułamka: szablon znika, pola zostają jako zwykłe dzielenie. */
    private fun dissolve(o: Int): SciCalcState {
        val (seps, close) = structure(o)
        val bounds = (listOf(o) + seps).zip(seps + close)
        val slots = bounds.map { (s, e) -> tokens.subList(s + 1, e) }
        fun wrap(s: List<String>) = if (s.size > 1) listOf(Tok.LPAREN) + s + Tok.RPAREN else s
        val replacement = if (slots.all { it.isEmpty() }) {
            emptyList()
        } else if (tokens[o] == Tok.MIXED && slots.size == 3) {
            wrap(slots[0]) + Tok.PLUS + wrap(slots[1]) + Tok.DIVIDE + wrap(slots[2])
        } else {
            wrap(slots[0]) + Tok.DIVIDE + wrap(slots.getOrElse(1) { emptyList() })
        }
        val end = (close + 1).coerceAtMost(tokens.size)
        val list = tokens.subList(0, o) + replacement + tokens.subList(end, tokens.size)
        return copy(tokens = list, cursor = o, error = null)
    }

    // ------------------------------------------------------------ obliczenia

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

    private fun defaultView(v: CalcValue): ResultView {
        val q = (v as? CalcValue.Num)?.exact ?: return ResultView.DEC
        val wantsFraction = memory.fractionResults || tokens.any { Tok.isOpen(it) }
        return if (wantsFraction && !q.isInteger && q.fitsDisplay()) ResultView.FRAC else ResultView.DEC
    }

    private fun equals(): SciCalcState {
        if (tokens.isEmpty()) return this
        val v = evaluate().getOrElse { return fail(it) }
        var mem = memory
        when (v) {
            is CalcValue.Num -> mem = mem.copy(ans = v.v, ansExact = v.exact?.encode())
            is CalcValue.Pair -> mem = mem.copy(
                ans = v.first,
                ansExact = null,
                // Jak w Casio: Pol/Rec zapisują wyniki do X i Y.
                variables = mem.variables + ("X" to v.first) + ("Y" to v.second),
                exact = mem.exact - "X" - "Y",
            )
        }
        val view = defaultView(v)
        val entry = when (v) {
            is CalcValue.Num -> TapeEntry(tokens, v.v, exact = v.exact?.encode(), view = view)
            is CalcValue.Pair -> TapeEntry(tokens, v.first, v.second, v.firstName, v.secondName)
        }
        return copy(memory = withTape(entry, mem), result = v, resultNote = null, error = null, evaluated = true, view = view, cursor = tokens.size, replay = null)
    }

    /** S⇔D, ENG, ►DMS w trakcie wpisywania najpierw obliczają wyrażenie (jak w Casio). */
    private fun evaluatedForView(): SciCalcState = if (!evaluated && tokens.isNotEmpty() && error == null) equals() else this

    private fun setView(v: ResultView): SciCalcState {
        if (!evaluated) return copy(view = v)
        val tape = memory.tape
        val updated = if (tape.isNotEmpty()) tape.dropLast(1) + tape.last().copy(view = v) else tape
        return copy(view = v, memory = memory.copy(tape = updated))
    }

    private fun numResult() = result as? CalcValue.Num

    private fun toggleView(v: ResultView): SciCalcState {
        numResult() ?: return this
        return setView(if (view == v) ResultView.DEC else v)
    }

    private fun fractionToggle(): SciCalcState {
        val r = numResult() ?: return this
        val canFraction = r.exact?.let { !it.isInteger && it.fitsDisplay() } == true
        return when {
            view == ResultView.FRAC || view == ResultView.MIXED -> setView(ResultView.DEC)
            canFraction -> setView(ResultView.FRAC)
            else -> setView(ResultView.DEC)
        }
    }

    private fun mixedToggle(): SciCalcState {
        val r = numResult() ?: return this
        val canFraction = r.exact?.let { !it.isInteger && it.fitsDisplay() } == true
        if (!canFraction) return this
        return setView(if (view == ResultView.MIXED) ResultView.FRAC else ResultView.MIXED)
    }

    /** Wartość bieżącego wyrażenia albo — gdy puste lub już obliczone — Ans. */
    private fun currentValue(): Result<CalcValue.Num> = when {
        tokens.isEmpty() || (evaluated && result != null) -> Result.success(CalcValue.Num(memory.ans, Rational.decode(memory.ansExact)))
        else -> evaluate().map {
            when (it) {
                is CalcValue.Num -> it
                is CalcValue.Pair -> CalcValue.Num(it.first)
            }
        }
    }

    private fun store(name: String): SciCalcState {
        val v = currentValue().getOrElse { return copy(storing = false).fail(it) }
        val note = "→$name"
        val exact = v.exact?.encode()
        val mem = memory.copy(
            ans = v.v, ansExact = exact,
            variables = memory.variables + (name to v.v),
            exact = if (exact != null) memory.exact + (name to exact) else memory.exact - name,
        )
        val t = tokens.ifEmpty { listOf(Tok.ANS) }
        val view = if (view == ResultView.FRAC || view == ResultView.MIXED) view else defaultView(v)
        return copy(
            memory = withTape(TapeEntry(t, v.v, note = note, exact = exact, view = view), mem),
            storing = false, shift = false, alpha = false,
            result = v, resultNote = note, evaluated = true, error = null, view = view,
            tokens = t, cursor = t.size,
        )
    }

    private fun memoryAdd(sign: Int): SciCalcState {
        val v = currentValue().getOrElse { return fail(it) }
        val mOld = memory.variables["M"] ?: 0.0
        val mExactOld = Rational.decode(memory.exact["M"]) ?: if (memory.variables["M"] == null) Rational.ZERO else null
        val mExact = mExactOld?.let { a -> v.exact?.let { if (sign > 0) a + it else a - it } }
        val m = mExact?.toDouble() ?: (mOld + sign * v.v)
        val note = if (sign > 0) "M+" else "M−"
        val mem = memory.copy(
            ans = v.v, ansExact = v.exact?.encode(),
            variables = memory.variables + ("M" to m),
            exact = if (mExact != null) memory.exact + ("M" to mExact.encode()) else memory.exact - "M",
        )
        val t = tokens.ifEmpty { listOf(Tok.ANS) }
        val view = defaultView(v)
        return copy(
            memory = withTape(TapeEntry(t, v.v, note = note, exact = v.exact?.encode(), view = view), mem),
            result = v, resultNote = note, evaluated = true, error = null, view = view,
            tokens = t, cursor = t.size,
        )
    }

    /** Wczytanie wyrażenia z taśmy do edycji. */
    fun load(entry: TapeEntry): SciCalcState =
        reset().copy(tokens = entry.tokens, cursor = entry.tokens.size, evaluated = false, error = null, result = null, resultNote = null, view = ResultView.DEC, replay = null)

    fun clearAll(): SciCalcState =
        SciCalcState(memory = SciCalcMemory(angle = memory.angle, format = memory.format, fractionResults = memory.fractionResults))

    fun withAngle(angle: AngleUnit) = copy(memory = memory.copy(angle = angle))
    fun withFormat(format: DisplayFormat) = copy(memory = memory.copy(format = format))
    fun withFractionResults(on: Boolean) = copy(memory = memory.copy(fractionResults = on))
    fun clearTape() = copy(memory = memory.copy(tape = emptyList()), replay = null)

    companion object {
        const val MAX_TAPE = 200
    }
}
