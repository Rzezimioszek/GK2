package com.wordpress.swiateklukasz.gk2.feature.scicalc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.NumberDisplay
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.Tok

/** Węzeł wyrażenia do wyświetlenia: zwykły token albo szablon ułamka z polami. */
internal sealed interface MathNode {
    /** Token na pozycji [index]. */
    data class Token(val index: Int, val text: String) : MathNode

    /** Ułamek (mieszany: pierwsze pole to całości). Pola: zakres pozycji kursora i zawartość. */
    data class Fraction(val open: Int, val mixed: Boolean, val slots: List<Slot>) : MathNode

    data class Slot(val start: Int, val end: Int, val nodes: List<MathNode>)
}

/** Rozbiór listy tokenów na drzewo (ułamki zagnieżdżone). */
internal fun mathNodes(tokens: List<String>, from: Int = 0, to: Int = tokens.size): List<MathNode> {
    val out = mutableListOf<MathNode>()
    var j = from
    while (j < to) {
        val t = tokens[j]
        if (Tok.isOpen(t)) {
            val bounds = mutableListOf<Int>()
            var depth = 0
            var close = to
            var k = j + 1
            while (k < to) {
                val u = tokens[k]
                if (Tok.isOpen(u)) depth++
                else if (u == Tok.CLOSE) { if (depth == 0) { close = k; break } else depth-- }
                else if (u == Tok.SEP && depth == 0) bounds += k
                k++
            }
            val starts = listOf(j) + bounds
            val ends = bounds + close
            val slots = starts.zip(ends).map { (s, e) -> MathNode.Slot(s + 1, e, mathNodes(tokens, s + 1, e)) }
            out += MathNode.Fraction(j, t == Tok.MIXED, slots)
            j = close + 1
        } else {
            out += MathNode.Token(j, t)
            j++
        }
    }
    return out
}

/**
 * Wyrażenie jak na wyświetlaczu Casio w trybie Math: ułamki piętrowo, kursor w miejscu [cursor]
 * (null — bez kursora). Długie wyrażenia zawijają się między tokenami.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MathText(
    tokens: List<String>,
    cursor: Int?,
    style: TextStyle,
    color: Color,
    cursorColor: Color = color,
    modifier: Modifier = Modifier,
) {
    val nodes = mathNodes(tokens)
    FlowRow(modifier, verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        MathItems(nodes, tokens.size, cursor, style, color, cursorColor)
    }
}

@Composable
private fun MathItems(nodes: List<MathNode>, end: Int, cursor: Int?, style: TextStyle, color: Color, cursorColor: Color) {
    nodes.forEach { node ->
        when (node) {
            is MathNode.Token -> {
                if (cursor == node.index) Cursor(style, cursorColor)
                Text(node.text, style = style, color = color)
            }
            is MathNode.Fraction -> {
                if (cursor == node.open) Cursor(style, cursorColor)
                FractionNode(node, cursor, style, color, cursorColor)
            }
        }
    }
    if (cursor == end) Cursor(style, cursorColor)
}

@Composable
private fun SlotRow(slot: MathNode.Slot, cursor: Int?, style: TextStyle, color: Color, cursorColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (slot.nodes.isEmpty()) {
            if (cursor == slot.start) Cursor(style, cursorColor)
            // Puste pole szablonu — jak przerywany kwadrat w Casio.
            Text("▢", style = style, color = color.copy(alpha = 0.4f))
        } else {
            MathItems(slot.nodes, slot.end, cursor, style, color, cursorColor)
        }
    }
}

@Composable
private fun FractionNode(node: MathNode.Fraction, cursor: Int?, style: TextStyle, color: Color, cursorColor: Color) {
    val inner = style.copy(fontSize = style.fontSize * 0.85f, lineHeight = style.lineHeight * 0.85f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val parts = if (node.mixed && node.slots.size == 3) {
            SlotRow(node.slots[0], cursor, style, color, cursorColor)
            node.slots.drop(1)
        } else {
            node.slots
        }
        Stacked(
            top = { SlotRow(parts[0], cursor, inner, color, cursorColor) },
            bottom = { parts.getOrNull(1)?.let { SlotRow(it, cursor, inner, color, cursorColor) } },
            color = color,
        )
    }
}

/** Licznik nad kreską ułamkową nad mianownikiem. */
@Composable
internal fun Stacked(top: @Composable () -> Unit, bottom: @Composable () -> Unit, color: Color) {
    Column(
        Modifier.width(IntrinsicSize.Max).padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        top()
        Box(Modifier.fillMaxWidth().padding(vertical = 1.dp).height(1.5.dp).background(color))
        bottom()
    }
}

@Composable
private fun Cursor(style: TextStyle, color: Color) {
    val h = with(LocalDensity.current) { (if (style.fontSize != TextUnit.Unspecified) style.fontSize else style.lineHeight).toDp() * 1.15f }
    Box(Modifier.padding(horizontal = 0.5.dp).width(2.dp).height(h).background(color))
}

/** Wynik w postaci ułamka (niewłaściwego albo mieszanego) — piętrowo. */
@Composable
internal fun FractionResult(parts: NumberDisplay.FractionParts, style: TextStyle, color: Color) {
    val inner = style.copy(fontSize = style.fontSize * 0.8f, lineHeight = style.lineHeight * 0.8f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (parts.negative) Text("−", style = style, color = color)
        parts.whole?.let { Text(it, style = style, color = color) }
        Stacked(
            top = { Text(parts.numerator, style = inner, color = color) },
            bottom = { Text(parts.denominator, style = inner, color = color) },
            color = color,
        )
    }
}
