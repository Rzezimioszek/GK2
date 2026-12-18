package com.wordpress.swiateklukasz.gk2.feature.scicalc

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.background
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.ResultView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.calc.help.HelpSheet
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcKey
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcValue
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.DisplayFormat
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.KeyKind
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.NumberDisplay
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.SciCalcState
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.TapeEntry
import com.wordpress.swiateklukasz.gk2.ui.components.PointPickerSheet
import com.wordpress.swiateklukasz.gk2.ui.formatFixed

/** Kalkulator naukowy; [projectId] ≤ 0 — otwarty bez projektu (bez wstawiania punktów). */
@Composable
fun SciCalcScreen(projectId: Long, onBack: () -> Unit) {
    val vm = hiltViewModel<SciCalcViewModel, SciCalcViewModel.Factory>(
        key = "scicalc-$projectId",
        creationCallback = { it.create(projectId) },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val project by vm.project.collectAsStateWithLifecycle()
    SciCalcContent(state, project, vm, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SciCalcContent(state: SciCalcState, project: SciCalcProject?, vm: SciCalcViewModel, onBack: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    var formatOpen by rememberSaveable { mutableStateOf(false) }
    var pickPoint by rememberSaveable { mutableStateOf(false) }
    var pickedPoint by remember { mutableStateOf<Point?>(null) }
    val view = LocalView.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kalkulator naukowy") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
                },
                actions = {
                    if (project != null) {
                        IconButton(onClick = { pickPoint = true }) { Icon(Icons.Default.Place, contentDescription = "Wstaw współrzędną punktu") }
                    }
                    IconButton(onClick = { helpOpen = true }) { Icon(Icons.Outlined.Info, contentDescription = "Objaśnienie kalkulatora") }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Więcej") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            AngleUnit.entries.forEach { unit ->
                                DropdownMenuItem(
                                    text = { Text("Kąty: ${angleName(unit)}") },
                                    leadingIcon = { if (state.memory.angle == unit) Icon(Icons.Default.Check, null) else Spacer(Modifier.width(24.dp)) },
                                    onClick = { vm.setAngle(unit); menuOpen = false },
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Format wyniku: ${state.memory.format.label}") }, onClick = { formatOpen = true; menuOpen = false })
                            DropdownMenuItem(
                                text = { Text("Wyniki jako ułamki (MathIO)") },
                                leadingIcon = { if (state.memory.fractionResults) Icon(Icons.Default.Check, null) else Spacer(Modifier.width(24.dp)) },
                                onClick = { vm.setFractionResults(!state.memory.fractionResults); menuOpen = false },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Wyczyść taśmę obliczeń") }, onClick = { vm.clearTape(); menuOpen = false })
                            DropdownMenuItem(text = { Text("Wyczyść pamięć (CLR)") }, onClick = { vm.press(CalcKey.SHIFT); vm.press(CalcKey.D9); menuOpen = false })
                        }
                    }
                },
            )
        },
    ) { inner ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(inner).navigationBarsPadding()) {
            val press: (CalcKey) -> Unit = { key ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                vm.press(key)
            }
            if (maxWidth > maxHeight && maxWidth >= 600.dp) {
                Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Display(state, vm, Modifier.weight(1f).fillMaxHeight())
                    Keypad(state, press, Modifier.weight(1.1f).fillMaxHeight())
                }
            } else {
                val keypadHeight = (maxHeight * 0.64f).coerceIn(380.dp, 620.dp)
                Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                    Display(state, vm, Modifier.weight(1f).fillMaxWidth())
                    Keypad(state, press, Modifier.fillMaxWidth().height(keypadHeight).padding(top = 6.dp, bottom = 4.dp))
                }
            }
        }
    }

    if (helpOpen) HelpSheet("Objaśnienie: kalkulator naukowy", sciCalcHelp(), onDismiss = { helpOpen = false })
    if (formatOpen) FormatDialog(state.memory.format, onSelect = { vm.setFormat(it); formatOpen = false }, onDismiss = { formatOpen = false })
    if (state.variablesRequested) VariablesSheet(state, onPick = vm::insertVariable, onDismiss = vm::dismissVariables)
    if (state.clearAllRequested) {
        AlertDialog(
            onDismissRequest = vm::dismissClearAll,
            title = { Text("Wyczyścić pamięć?") },
            text = { Text("Zmienne A–F, X, Y, M, Ans i taśma obliczeń zostaną wyzerowane. Tryb kątów i format zostają.") },
            confirmButton = { TextButton(onClick = vm::clearAll) { Text("Wyczyść") } },
            dismissButton = { TextButton(onClick = vm::dismissClearAll) { Text("Anuluj") } },
        )
    }
    if (state.drgRequested) {
        AlertDialog(
            onDismissRequest = vm::dismissDrg,
            title = { Text("DRG► — jednostka wpisanego kąta") },
            text = {
                Column {
                    Text("Wartość zostanie przeliczona na bieżący tryb (${angleShort(state.memory.angle)}).", style = MaterialTheme.typography.bodyMedium)
                    listOf("°  stopnie" to "°", "ʳ  radiany" to "ʳ", "ᵍ  grady" to "ᵍ").forEach { (label, token) ->
                        TextButton(onClick = { vm.insertToken(token) }, modifier = Modifier.fillMaxWidth()) {
                            Text(label, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = vm::dismissDrg) { Text("Anuluj") } },
        )
    }
    if (pickPoint && project != null) {
        PointPickerSheet(
            title = "Wstaw współrzędną punktu",
            points = project.points,
            precision = project.precision,
            onDismiss = { pickPoint = false },
            onSelect = { pickedPoint = it; pickPoint = false },
        )
    }
    pickedPoint?.let { p ->
        val prec = project?.precision ?: 3
        AlertDialog(
            onDismissRequest = { pickedPoint = null },
            title = { Text("Punkt ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Wybierz wartość do wstawienia w miejscu kursora.")
                    listOfNotNull("X" to p.x, "Y" to p.y, p.h?.let { "H" to it }).forEach { (label, v) ->
                        TextButton(onClick = { vm.insertValue(v); pickedPoint = null }, modifier = Modifier.fillMaxWidth()) {
                            Text("$label  ${formatFixed(v, prec)}", style = CoordinateTextStyle, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickedPoint = null }) { Text("Anuluj") } },
        )
    }
}

private fun angleName(u: AngleUnit) = when (u) {
    AngleUnit.DEG -> "stopnie (DEG)"
    AngleUnit.RAD -> "radiany (RAD)"
    AngleUnit.GRAD -> "grady (GRA)"
}

private fun angleShort(u: AngleUnit) = when (u) {
    AngleUnit.DEG -> "DEG"
    AngleUnit.RAD -> "RAD"
    AngleUnit.GRAD -> "GRA"
}

// ---------------------------------------------------------------- wyświetlacz

@Composable
private fun Display(state: SciCalcState, vm: SciCalcViewModel, modifier: Modifier) {
    Column(modifier) {
        Tape(state, onLoad = vm::load, onInsert = vm::insertResult, modifier = Modifier.weight(1f).fillMaxWidth())
        Lcd(state, onCycleAngle = vm::cycleAngle)
    }
}

@Composable
private fun Tape(state: SciCalcState, onLoad: (TapeEntry) -> Unit, onInsert: (TapeEntry) -> Unit, modifier: Modifier) {
    val tape = state.memory.tape
    val listState = rememberLazyListState()
    LaunchedEffect(tape.size) { if (tape.isNotEmpty()) listState.animateScrollToItem(0) }
    if (tape.isEmpty()) {
        Box(modifier.padding(16.dp), contentAlignment = Alignment.BottomCenter) {
            Text(
                "Tu pojawią się kolejne kroki obliczeń. Dotknij wyrażenia, żeby je poprawić, albo wyniku, żeby go wstawić. ▲▼ przegląda je jak REPLAY.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    LazyColumn(modifier, state = listState, reverseLayout = true, contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
        val reversed = tape.asReversed()
        itemsIndexed(reversed, key = { i, _ -> tape.size - i }) { i, entry ->
            TapeRow(entry, state.memory.format, highlighted = state.replay == i, onLoad = { onLoad(entry) }, onInsert = { onInsert(entry) })
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun TapeRow(entry: TapeEntry, format: DisplayFormat, highlighted: Boolean, onLoad: () -> Unit, onInsert: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(if (highlighted) cs.secondaryContainer.copy(alpha = 0.5f) else Color.Transparent).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).clickable(onClick = onLoad).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            MathText(entry.tokens, cursor = null, style = CoordinateTextStyle.copy(fontSize = 14.sp, lineHeight = 18.sp), color = cs.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
            entry.note?.let { Text("  $it", style = CoordinateTextStyle.copy(fontSize = 14.sp), color = cs.tertiary) }
        }
        Row(Modifier.clickable(onClick = onInsert).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("= ", style = CoordinateTextStyle.copy(fontSize = 16.sp))
            ValueView(entry.value, entry.view, format, CoordinateTextStyle.copy(fontSize = 16.sp, lineHeight = 20.sp), cs.onSurface, pairInline = true)
        }
    }
}

@Composable
private fun Lcd(state: SciCalcState, onCycleAngle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(color = cs.surfaceContainerHighest, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            // Wskaźniki stanu jak na wyświetlaczu Casio.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Indicator("S", state.shift, cs.tertiary)
                Indicator("A", state.alpha, cs.error)
                Indicator("hyp", state.hyp, cs.primary)
                Indicator("STO", state.storing, cs.tertiary)
                Indicator("M", (state.memory.variables["M"] ?: 0.0) != 0.0, cs.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                if (state.memory.format != DisplayFormat.Norm) {
                    Text(state.memory.format.label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                Surface(
                    onClick = onCycleAngle,
                    shape = RoundedCornerShape(6.dp),
                    color = cs.secondaryContainer,
                    modifier = Modifier.semantics { contentDescription = "Tryb kątów ${angleName(state.memory.angle)}, dotknij aby zmienić" },
                ) {
                    Text(
                        angleShort(state.memory.angle),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            ExpressionLine(state)
            Spacer(Modifier.height(4.dp))
            ResultLine(state)
        }
    }
}

@Composable
private fun Indicator(text: String, on: Boolean, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (on) color else Color.Transparent,
    )
}

@Composable
private fun ExpressionLine(state: SciCalcState) {
    val cs = MaterialTheme.colorScheme
    val blink by rememberInfiniteTransition(label = "kursor").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "kursor",
    )
    Box(Modifier.fillMaxWidth().heightIn(min = 30.dp).semantics { contentDescription = "Wyrażenie: ${state.tokens.joinToString("")}" }) {
        MathText(
            tokens = state.tokens,
            cursor = if (state.evaluated) null else state.cursor,
            style = CoordinateTextStyle.copy(fontSize = 20.sp, lineHeight = 26.sp),
            color = cs.onSurface,
            cursorColor = cs.primary.copy(alpha = if (blink < 0.55f) 1f else 0f),
        )
    }
}

@Composable
private fun ResultLine(state: SciCalcState) {
    val cs = MaterialTheme.colorScheme
    val fmt = state.memory.format
    when {
        state.error != null -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            Text(state.error, style = MaterialTheme.typography.titleMedium, color = cs.error, textAlign = TextAlign.End)
            Text("Popraw: ◀ ▶ DEL · zacznij od nowa: AC", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        state.result != null -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            state.resultNote?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = cs.tertiary, modifier = Modifier.padding(bottom = 6.dp)) }
            Spacer(Modifier.weight(1f))
            ValueView(
                state.result, state.view, fmt,
                CoordinateTextStyle.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
                cs.onSurface.copy(alpha = if (state.evaluated) 1f else 0.45f),
            )
        }
        else -> BigNumber("0", Modifier.fillMaxWidth(), dim = true)
    }
}

/** Wynik w wybranej postaci: dziesiętnie, ułamek, ułamek mieszany, DMS, ENG; para Pol/Rec. */
@Composable
private fun ValueView(value: CalcValue, view: ResultView, fmt: DisplayFormat, style: TextStyle, color: Color, pairInline: Boolean = false) {
    when (value) {
        is CalcValue.Num -> {
            val q = value.exact
            when {
                (view == ResultView.FRAC || view == ResultView.MIXED) && q != null ->
                    FractionResult(NumberDisplay.fraction(q, view == ResultView.MIXED), style, color)
                else -> {
                    val text = when (view) {
                        ResultView.DMS -> NumberDisplay.dms(value.v)
                        ResultView.ENG -> NumberDisplay.eng(value.v)
                        else -> NumberDisplay.format(value.v, fmt)
                    }
                    AutoSizeText(text, style, color)
                }
            }
        }
        is CalcValue.Pair -> {
            val a = "${value.firstName}=${NumberDisplay.format(value.first, fmt)}"
            val b = "${value.secondName}=${NumberDisplay.format(value.second, fmt)}"
            if (pairInline) Text("$a  $b", style = style, color = color)
            else Column(horizontalAlignment = Alignment.End) {
                AutoSizeText(a, style.copy(fontSize = style.fontSize * 0.8f), color)
                AutoSizeText(b, style.copy(fontSize = style.fontSize * 0.8f), color)
            }
        }
    }
}

@Composable
private fun AutoSizeText(text: String, style: TextStyle, color: Color) {
    // Długie liczby zmniejszają czcionkę, żeby zmieścić się w jednej linii.
    val scale = when {
        text.length > 22 -> 0.6f
        text.length > 16 -> 0.75f
        else -> 1f
    }
    Text(text, style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale), color = color, maxLines = 1, textAlign = TextAlign.End)
}

@Composable
private fun BigNumber(text: String, modifier: Modifier, dim: Boolean, size: Int = 34) {
    // Długie liczby zmniejszają czcionkę, żeby zmieścić się w jednej linii.
    val fontSize = when {
        text.length > 22 -> size * 0.6f
        text.length > 16 -> size * 0.75f
        else -> size.toFloat()
    }
    Text(
        text,
        style = CoordinateTextStyle.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.2f).sp, fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (dim) 0.45f else 1f),
        textAlign = TextAlign.End,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------- klawiatura

@Composable
private fun Keypad(state: SciCalcState, onKey: (CalcKey) -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CalcKey.FUNCTION_ROWS.forEach { row ->
            KeyRow(row, state, onKey, big = false, Modifier.weight(0.74f))
        }
        Spacer(Modifier.height(4.dp))
        CalcKey.MAIN_ROWS.forEach { row ->
            KeyRow(row, state, onKey, big = true, Modifier.weight(1f))
        }
    }
}

@Composable
private fun KeyRow(keys: List<CalcKey>, state: SciCalcState, onKey: (CalcKey) -> Unit, big: Boolean, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (big) 8.dp else 5.dp)) {
        keys.forEach { key -> CalcKeyButton(key, state, onKey, big) }
    }
}

@Composable
private fun RowScope.CalcKeyButton(key: CalcKey, state: SciCalcState, onKey: (CalcKey) -> Unit, big: Boolean) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.weight(1f).fillMaxHeight()) {
        // Etykiety nad klawiszem: SHIFT (po lewej) i ALPHA/zmienna (po prawej).
        Row(Modifier.fillMaxWidth().height(14.dp).padding(horizontal = 2.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                key.shiftLabel.orEmpty(),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                fontWeight = if (state.shift) FontWeight.Bold else FontWeight.Medium,
                color = cs.tertiary.copy(alpha = if (state.alpha || state.storing) 0.4f else 1f),
                modifier = Modifier.weight(1f),
            )
            Text(
                key.alphaVar.orEmpty(),
                fontSize = 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                fontWeight = if (state.alpha || state.storing) FontWeight.Bold else FontWeight.Medium,
                color = cs.error.copy(alpha = if (state.shift) 0.4f else 1f),
            )
        }
        KeyFace(key, state, onKey, big, Modifier.fillMaxWidth().weight(1f))
    }
}

@Composable
private fun ColumnScope.KeyFace(key: CalcKey, state: SciCalcState, onKey: (CalcKey) -> Unit, big: Boolean, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val active = (key == CalcKey.SHIFT && state.shift) || (key == CalcKey.ALPHA && state.alpha) || (key == CalcKey.HYP && state.hyp)
    val (bg, fg) = when {
        active && key == CalcKey.ALPHA -> cs.error to cs.onError
        active -> cs.tertiary to cs.onTertiary
        key == CalcKey.SHIFT -> cs.tertiaryContainer to cs.onTertiaryContainer
        key == CalcKey.ALPHA -> cs.errorContainer to cs.onErrorContainer
        else -> when (key.kind) {
            KeyKind.MODIFIER, KeyKind.NAV -> cs.surfaceContainerHigh to cs.onSurface
            KeyKind.FUNCTION -> cs.surfaceContainerHigh to cs.onSurface
            KeyKind.DIGIT -> cs.surfaceContainerHighest to cs.onSurface
            KeyKind.OPERATOR -> cs.secondaryContainer to cs.onSecondaryContainer
            KeyKind.CLEAR -> cs.primaryContainer to cs.onPrimaryContainer
            KeyKind.EQUALS -> cs.primary to cs.onPrimary
        }
    }
    Surface(
        onClick = { onKey(key) },
        shape = RoundedCornerShape(if (big) 14.dp else 10.dp),
        color = bg,
        contentColor = fg,
        modifier = modifier.semantics { contentDescription = key.description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            val size = when {
                big && key.kind == KeyKind.DIGIT && key.label.length == 1 -> 24.sp
                big -> 18.sp
                key.label.length >= 5 -> 11.sp
                key.label.length >= 3 -> 14.sp
                else -> 17.sp
            }
            Text(key.label, fontSize = size, fontWeight = if (big) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------- okna

@Composable
private fun FormatDialog(current: DisplayFormat, onSelect: (DisplayFormat) -> Unit, onDismiss: () -> Unit) {
    var mode by remember { mutableStateOf(current::class.simpleName ?: "Norm") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Format wyniku") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = mode == "Norm", onClick = { onSelect(DisplayFormat.Norm) }, label = { Text("Norm") })
                    FilterChip(selected = mode == "Fix", onClick = { mode = "Fix" }, label = { Text("Fix") })
                    FilterChip(selected = mode == "Sci", onClick = { mode = "Sci" }, label = { Text("Sci") })
                }
                when (mode) {
                    "Fix" -> {
                        Text("Miejsca po przecinku:", style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0..9).forEach { n ->
                                FilterChip(selected = current == DisplayFormat.Fix(n), onClick = { onSelect(DisplayFormat.Fix(n)) }, label = { Text("$n") })
                            }
                        }
                    }
                    "Sci" -> {
                        Text("Cyfry znaczące:", style = MaterialTheme.typography.bodyMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..10).forEach { n ->
                                FilterChip(selected = current == DisplayFormat.Sci(n), onClick = { onSelect(DisplayFormat.Sci(n)) }, label = { Text("$n") })
                            }
                        }
                    }
                    else -> Text(
                        "Norm: do ${NumberDisplay.NORM_DIGITS} cyfr znaczących, bardzo małe i bardzo duże liczby w zapisie wykładniczym.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Zamknij") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VariablesSheet(state: SciCalcState, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text("Zmienne (RCL)", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                "Dotknij, żeby wstawić do wyrażenia. Zapis: SHIFT RCL (STO), potem klawisz zmiennej.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            SciCalcViewModel.RCL_NAMES.forEach { name ->
                val v = if (name == "Ans") state.memory.ans else state.memory.variables[name] ?: 0.0
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(name) }.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.width(56.dp))
                    Text(NumberDisplay.format(v, state.memory.format), style = CoordinateTextStyle, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
