package com.wordpress.swiateklukasz.gk2.feature.history

import androidx.compose.runtime.remember
import com.wordpress.swiateklukasz.gk2.feature.calc.help.CalculatorHelpSheet
import com.wordpress.swiateklukasz.gk2.feature.calc.help.calculatorType
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.SketchCard
import com.wordpress.swiateklukasz.gk2.feature.calc.sketch.buildSketch
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.model.Calculation
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.calc.OutputView
import com.wordpress.swiateklukasz.gk2.ui.components.ResultCard
import com.wordpress.swiateklukasz.gk2.ui.components.ResultRow
import com.wordpress.swiateklukasz.gk2.ui.formatDateTime

@Composable
fun HistoryTab(history: List<Calculation>?, onOpen: (Calculation) -> Unit, contentPadding: PaddingValues) {
    when {
        history == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        history.isEmpty() -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Historia jest pusta", style = MaterialTheme.typography.titleLarge)
            Text(
                "Zapisane obliczenia pojawią się tutaj — z danymi wejściowymi, żeby można je było sprawdzić i powtórzyć.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        else -> LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(history, key = { it.id }) { calc ->
                ElevatedCard(onClick = { onOpen(calc) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(calc.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatDateTime(calc.createdAt) +
                                if (calc.output.points.isNotEmpty()) " · punkty: ${calc.output.points.joinToString { it.name }}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailSheet(
    calculation: Calculation,
    unit: AngleUnit,
    precision: Int,
    onDismiss: () -> Unit,
    onVerify: (onResult: (Boolean) -> Unit) -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit = {},
) {
    var verified by rememberSaveable(calculation.id) { mutableStateOf<Boolean?>(null) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    if (showHelp) CalculatorHelpSheet(calculation.input.calculatorType()) { showHelp = false }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(calculation.title, style = MaterialTheme.typography.titleLarge)
            Text(formatDateTime(calculation.createdAt), style = MaterialTheme.typography.bodySmall)
            ResultCard("Dane") {
                describeInput(calculation.input, unit, precision).forEach { (label, value) -> ResultRow(label, value) }
            }
            OutputView(calculation.output, unit, precision)
            val sketch = remember(calculation.id, unit, precision) { buildSketch(calculation.input, calculation.output, unit, precision) }
            SketchCard(sketch, calculation.title)
            Text(
                "Współrzędne punktów zapisano w chwili obliczenia — późniejsza zmiana punktów nie zmienia tego wpisu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            verified?.let { ok ->
                Text(
                    if (ok) "✓ Sprawdzono: ponowne przeliczenie daje ten sam wynik."
                    else "⚠ Ponowne przeliczenie daje inny wynik — zapis mógł zostać uszkodzony.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showHelp = true }) {
                    Icon(Icons.Outlined.Info, contentDescription = null)
                    Text(" Objaśnienie")
                }
                OutlinedButton(onClick = onExport) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text(" Eksport CSV / PDF")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onVerify { verified = it } }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text(" Przelicz ponownie")
                }
                OutlinedButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Text(" Usuń")
                }
            }
        }
    }
}
