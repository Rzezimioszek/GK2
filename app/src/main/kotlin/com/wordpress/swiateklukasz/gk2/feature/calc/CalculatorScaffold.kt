package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.calc.NetworkInput
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeodesyResult
import com.wordpress.swiateklukasz.gk2.ui.components.ErrorCard
import com.wordpress.swiateklukasz.gk2.ui.message
import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelpSheet
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchCard
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.buildSketch

/**
 * Wspólny układ kalkulatora: formularz → wynik liczony na bieżąco → zapis.
 * [form] zwraca kompletne wejście albo null, gdy dane są niepełne.
 * Na szerokim ekranie (≥ 720 dp) formularz i wynik są obok siebie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScaffold(
    type: CalculatorType,
    env: CalculatorEnv,
    onBack: () -> Unit,
    onSave: (CalculationInput, overwrite: Boolean) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    form: @Composable ColumnScope.() -> CalculationInput?,
) {
    var overwrite by rememberSaveable { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    if (showHelp) CalculatorHelpSheet(type) { showHelp = false }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(type.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
                },
                actions = {
                    IconButton(onClick = { showHelp = true }) { Icon(Icons.Outlined.Info, contentDescription = "Objaśnienie obliczenia") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).imePadding()) {
            val wide = maxWidth >= 720.dp
            // Formularz zawsze w tym samym miejscu drzewa kompozycji — inaczej przy zmianie
            // układu (obrót, okno na tablecie) rememberSaveable traci wpisane dane.
            Row(
                Modifier.fillMaxSize().padding(horizontal = if (wide) 24.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                var input: CalculationInput? = null
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    input = form()
                    if (!wide) ResultSection(type, input, env, overwrite, { overwrite = it }, onSave)
                }
                if (wide) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) { ResultSection(type, input, env, overwrite, { overwrite = it }, onSave) }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ResultSection(
    type: CalculatorType,
    input: CalculationInput?,
    env: CalculatorEnv,
    overwrite: Boolean,
    onOverwriteChange: (Boolean) -> Unit,
    onSave: (CalculationInput, Boolean) -> Unit,
) {
    if (input == null) {
        Text(
            "Uzupełnij dane — wynik pojawi się tutaj od razu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    when (val result = remember(input) { input.compute() }) {
        is GeodesyResult.Failure -> ErrorCard(result.error.message())
        is GeodesyResult.Success -> {
            val output = result.value
            OutputView(output, env.unit, env.precision)
            val sketch = remember(input, output, env.unit, env.precision) { buildSketch(input, output, env.unit, env.precision) }
            SketchCard(sketch, type.title)
            // Wyrównanie sieci poprawia istniejące punkty (ich współrzędne były przybliżeniem) — zawsze nadpisuje.
            val refinesExisting = input is NetworkInput
            val conflicts = output.points.any { it.name in env.names }
            if (refinesExisting) {
                Text(
                    "Zapis zastąpi współrzędne przybliżone punktów wyznaczanych wyrównanymi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (conflicts) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(value = overwrite, role = Role.Checkbox, onValueChange = onOverwriteChange),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = overwrite, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                    Text("Nadpisz istniejące punkty o tych numerach", style = MaterialTheme.typography.bodyMedium)
                }
            }
            val label = when {
                output.points.isNotEmpty() -> "Zapisz punkty i obliczenie"
                output.heights.isNotEmpty() -> "Zapisz wysokości i obliczenie"
                else -> "Zapisz w historii"
            }
            Button(onClick = { onSave(input, overwrite || refinesExisting) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Check, contentDescription = null)
                Text("  $label")
            }
        }
    }
}
