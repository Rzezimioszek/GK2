package com.wordpress.swiateklukasz.gk2

import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcContext
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcError
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcKey
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcKey.*
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcValue
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.DisplayFormat
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.ExpressionEvaluator
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.NumberDisplay
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.ResultView
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.SciCalcMemory
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.SciCalcState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sqrt

class SciCalcTest {

    private fun run(angle: AngleUnit, vararg keys: CalcKey): SciCalcState =
        keys.fold(SciCalcState(SciCalcMemory(angle = angle))) { s, k -> s.press(k) }

    private fun num(s: SciCalcState): Double = (s.result as CalcValue.Num).v

    private fun eval(expr: List<String>, angle: AngleUnit = AngleUnit.DEG, vars: Map<String, Double> = emptyMap(), ans: Double = 0.0) =
        (ExpressionEvaluator.evaluate(expr, CalcContext(angle, vars, ans)) as CalcValue.Num).v

    private fun t(s: String): List<String> = buildList {
        // Prosty zapis testowy: znaki pojedynczo, funkcje w nawiasach klamrowych, np. "2×{sin(}30".
        var i = 0
        while (i < s.length) {
            if (s[i] == '{') { val e = s.indexOf('}', i); add(s.substring(i + 1, e)); i = e + 1 } else { add(s[i].toString()); i++ }
        }
    }

    @Test fun precedenceAndImplicit() {
        assertEquals(14.0, eval(t("2+3×4")), 1e-12)
        // Bez szumu binarnego przy różnicy współrzędnych.
        assertEquals(7.22, eval(t("5540837.72−5540830.5")), 0.0)
        assertEquals(0.3, eval(t("0.1+0.2")), 0.0)
        assertEquals(-4.0, eval(t("−2²")), 1e-12)
        assertEquals(1 / (2 * PI), eval(t("1÷2π")), 1e-12)
        assertEquals(15.0, eval(t("3(4+1)")), 1e-12)
        assertEquals(512.0, eval(t("2^3^2")), 1e-9)
        assertEquals(0.5, eval(t("2^−1")), 1e-12)
        assertEquals(10.0, eval(t("5{nCr}2")), 1e-12)
        assertEquals(20.0, eval(t("5{nPr}2")), 1e-12)
        assertEquals(120.0, eval(t("5!")), 1e-12)
        assertEquals(-2.0, eval(t("3{ˣ√}(−8)")), 1e-12)
        assertEquals(1500.0, eval(t("1.5ᴇ3")), 1e-12)
        assertEquals(0.0015, eval(t("1.5ᴇ−3")), 1e-15)
        assertEquals(1000.0, eval(t("{10^(}3")), 1e-9)
        // Nawiasy domykane automatycznie.
        assertEquals(sqrt(6.0), eval(t("{√(}2×3")), 1e-12)
        assertEquals(sqrt(2.0) * 3, eval(t("{√(}2)×3")), 1e-12)
    }

    @Test fun anglesExactAndConversions() {
        assertEquals(0.0, eval(t("{sin(}180"), AngleUnit.DEG), 0.0)
        assertEquals(1.0, eval(t("{sin(}100"), AngleUnit.GRAD), 0.0)
        assertEquals(-1.0, eval(t("{cos(}200"), AngleUnit.GRAD), 0.0)
        assertEquals(0.5, eval(t("{sin(}30"), AngleUnit.DEG), 1e-15)
        // 90° w trybie GRA = 100g; 12°30′ = 12,5°.
        assertEquals(100.0, eval(t("90°"), AngleUnit.GRAD), 1e-12)
        assertEquals(12.5, eval(t("12°30°"), AngleUnit.DEG), 1e-12)
        assertEquals(12.50416666666667, eval(t("12°30°15°"), AngleUnit.DEG), 1e-12)
        assertEquals(90.0, eval(t("100ᵍ"), AngleUnit.DEG), 1e-12)
        assertEquals(200.0, eval(t("πʳ"), AngleUnit.GRAD), 1e-12)
        assertEquals(50.0, eval(t("{tan⁻¹(}1"), AngleUnit.GRAD), 1e-12)
    }

    @Test fun errors() {
        val ctx = CalcContext(AngleUnit.DEG, emptyMap(), 0.0)
        val e1 = runCatching { ExpressionEvaluator.evaluate(t("1÷0"), ctx) }.exceptionOrNull()
        assertTrue(e1 is CalcError.Math)
        val e2 = runCatching { ExpressionEvaluator.evaluate(t("2+×3"), ctx) }.exceptionOrNull()
        assertTrue(e2 is CalcError.Syntax)
        assertEquals(2, (e2 as CalcError.Syntax).position)
        assertTrue(runCatching { ExpressionEvaluator.evaluate(t("{tan(}90"), ctx) }.exceptionOrNull() is CalcError.Math)
        assertTrue(runCatching { ExpressionEvaluator.evaluate(t("{√(}−1"), ctx) }.exceptionOrNull() is CalcError.Math)
        assertTrue(runCatching { ExpressionEvaluator.evaluate(t("2)"), ctx) }.exceptionOrNull() is CalcError.Syntax)
    }

    @Test fun polAsAzimuthAndRec() {
        // ΔX = −50, ΔY = 50 → azymut 150g (SE), odległość 70,71.
        val v = ExpressionEvaluator.evaluate(t("{Pol(}−50,50)"), CalcContext(AngleUnit.GRAD, emptyMap(), 0.0)) as CalcValue.Pair
        assertEquals(70.71067811865476, v.first, 1e-12)
        assertEquals(150.0, v.second, 1e-12)
        val r = ExpressionEvaluator.evaluate(t("{Rec(}10,100"), CalcContext(AngleUnit.GRAD, emptyMap(), 0.0)) as CalcValue.Pair
        assertEquals(0.0, r.first, 0.0)
        assertEquals(10.0, r.second, 0.0)
    }

    @Test fun keySequencesStepByStep() {
        // 12 + 30 = , potem „× 2 =” kontynuuje od Ans.
        var s = run(AngleUnit.DEG, D1, D2, PLUS, D3, D0, EQUALS)
        assertEquals(42.0, num(s), 0.0)
        s = s.press(TIMES).press(D2).press(EQUALS)
        assertEquals(84.0, num(s), 0.0)
        assertEquals(listOf("Ans", "×", "2"), s.tokens)
        // Ponowne „=” powtarza Ans×2.
        assertEquals(168.0, num(s.press(EQUALS)), 0.0)
        assertEquals(3, s.press(EQUALS).memory.tape.size)

        // Cyfra po wyniku zaczyna nowe wyrażenie.
        assertEquals(listOf("5"), s.press(D5).tokens)

        // SHIFT sin = sin⁻¹, hyp sin = sinh.
        val inv = run(AngleUnit.DEG, SHIFT, SIN, D1, EQUALS)
        assertEquals(90.0, num(inv), 0.0)
        assertEquals("sinh(", run(AngleUnit.DEG, HYP, SIN).tokens.single())
        assertNull(run(AngleUnit.DEG, SHIFT, SIN).let { if (it.shift) it else null })
    }

    @Test fun editingWithCursor() {
        var s = run(AngleUnit.DEG, D1, D2, D3)
        s = s.press(LEFT).press(LEFT).press(DEL) // usuwa „1”
        assertEquals(listOf("2", "3"), s.tokens)
        s = s.press(D9) // wstawia przed „2”
        assertEquals(listOf("9", "2", "3"), s.tokens)
        assertEquals(1, s.cursor)
        // Błąd składni ustawia kursor na miejscu błędu.
        val e = run(AngleUnit.DEG, D2, PLUS, TIMES, D3, EQUALS)
        assertNotNull(e.error)
        assertEquals(2, e.cursor)
    }

    @Test fun memoryAndVariables() {
        // 5 STO A, ALPHA A × 2 =
        var s = run(AngleUnit.DEG, D5, SHIFT, RCL, NEG)
        assertEquals(5.0, s.memory.variables["A"]!!, 0.0)
        assertEquals("→A", s.resultNote)
        s = s.press(ALPHA).press(NEG).press(TIMES).press(D2).press(EQUALS)
        assertEquals(listOf("A", "×", "2"), s.tokens)
        assertEquals(10.0, num(s), 0.0)
        // M+ i M−
        s = s.press(AC).press(D3).press(MPLUS).press(D1).press(SHIFT).press(MPLUS)
        assertEquals(2.0, s.memory.variables["M"]!!, 0.0)
        // Pol zapisuje X i Y.
        val p = run(AngleUnit.GRAD, SHIFT, PLUS, D3, SHIFT, RPAREN, D4, EQUALS)
        assertEquals(5.0, p.memory.variables["X"]!!, 1e-12)
        assertEquals(5.0, p.memory.ans, 1e-12)
    }

    @Test fun fractionsExact() {
        // 1/3 + 1/6 = 1/2 — szablon ułamka: liczba przed □/□ staje się licznikiem.
        var s = run(AngleUnit.DEG, D1, FRAC, D3, RIGHT, PLUS, D1, FRAC, D6, EQUALS)
        assertEquals(listOf("⟦", "1", "‖", "3", "⟧", "+", "⟦", "1", "‖", "6", "⟧"), s.tokens)
        val r = s.result as CalcValue.Num
        assertEquals("1/2", r.exact!!.encode())
        assertEquals(ResultView.FRAC, s.view)
        // S⇔D → dziesiętnie, ponownie → ułamek; a b/c dla 7/2 → 3 1/2.
        s = s.press(SD)
        assertEquals(ResultView.DEC, s.view)
        val m = run(AngleUnit.DEG, D7, FRAC, D2, EQUALS).press(SHIFT).press(SD)
        assertEquals(ResultView.MIXED, m.view)
        assertEquals(NumberDisplay.FractionParts(false, "3", "1", "2"), NumberDisplay.fraction((m.result as CalcValue.Num).exact!!, true))
        // Ułamek mieszany na wejściu: 2 1/4 × 4 = 9.
        val mixed = run(AngleUnit.DEG, D2, SHIFT, FRAC, D1, DOWN, D4, RIGHT, TIMES, D4, EQUALS)
        assertEquals(9.0, num(mixed), 0.0)
        // Dziesiętne też dokładnie: 5540837.72 − 5540830.5 = 361/50 = 7.22.
        val d = ExpressionEvaluator.evaluate(t("5540837.72−5540830.5"), CalcContext(AngleUnit.DEG, emptyMap(), 0.0)) as CalcValue.Num
        assertEquals("361/50", d.exact!!.encode())
        assertEquals(7.22, d.v, 0.0)
        // Bez szablonu ułamka wynik domyślnie dziesiętny, chyba że włączone MathIO.
        assertEquals(ResultView.DEC, run(AngleUnit.DEG, D1, DIVIDE, D3, EQUALS).view)
        val mathIo = listOf(D1, DIVIDE, D3, EQUALS).fold(SciCalcState(SciCalcMemory(fractionResults = true))) { st, k -> st.press(k) }
        assertEquals(ResultView.FRAC, mathIo.view)
        // ▲ z mianownika do licznika, DEL na początku licznika rozbija szablon.
        val e = run(AngleUnit.DEG, FRAC, D1, DOWN, D2, UP)
        assertEquals(2, e.cursor)
        val dissolved = run(AngleUnit.DEG, D1, D2, FRAC, D3).press(UP).press(LEFT).press(LEFT).press(DEL)
        assertEquals(listOf("(", "1", "2", ")", "÷", "3"), dissolved.tokens)
        // Ans po „=” jako licznik.
        val ans = run(AngleUnit.DEG, D3, EQUALS, FRAC, D4, EQUALS)
        assertEquals("3/4", (ans.result as CalcValue.Num).exact!!.encode())
    }

    @Test fun replayAndExtras() {
        var s = run(AngleUnit.DEG, D1, PLUS, D1, EQUALS, D2, TIMES, D3, EQUALS)
        s = s.press(UP)
        assertEquals(listOf("2", "×", "3"), s.tokens)
        s = s.press(UP)
        assertEquals(listOf("1", "+", "1"), s.tokens)
        s = s.press(DOWN)
        assertEquals(listOf("2", "×", "3"), s.tokens)
        // % i nCr pod SHIFT.
        assertEquals(25.0, num(run(AngleUnit.DEG, D5, D0, SHIFT, LPAREN, TIMES, D5, D0, EQUALS)), 1e-12)
        assertEquals(10.0, num(run(AngleUnit.DEG, D5, SHIFT, DIVIDE, D2, EQUALS)), 0.0)
        // logₐ(2,8) = 3.
        assertEquals(3.0, num(run(AngleUnit.DEG, LOGAB, D2, SHIFT, RPAREN, D8, EQUALS)), 1e-12)
        // ENG
        assertEquals("12.3×10³", NumberDisplay.eng(12300.0))
        assertEquals("1.5×10⁻⁶", NumberDisplay.eng(1.5e-6))
    }

    @Test fun numberFormatting() {
        assertEquals("5540789.743", NumberDisplay.format(5540789.743, DisplayFormat.Norm))
        assertEquals("0.1", NumberDisplay.format(0.1 + 0.2 - 0.2, DisplayFormat.Norm))
        assertEquals("1.5×10⁻¹²", NumberDisplay.format(1.5e-12, DisplayFormat.Norm))
        assertEquals("−3.14", NumberDisplay.format(-3.14159, DisplayFormat.Fix(2)))
        assertEquals("1.230×10⁴", NumberDisplay.format(12300.0, DisplayFormat.Sci(4)))
        assertEquals("12°30′15″", NumberDisplay.dms(12.50416666666667))
        assertEquals("−0°30′0″", NumberDisplay.dms(-0.5))
        assertEquals(listOf("(", "−", "2", ".", "5", ")"), NumberDisplay.tokens(-2.5))
        assertEquals(listOf("1", "ᴇ", "−", "2", "0"), NumberDisplay.tokens(1e-20))
    }
}
