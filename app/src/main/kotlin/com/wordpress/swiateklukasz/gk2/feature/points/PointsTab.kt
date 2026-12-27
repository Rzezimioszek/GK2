package com.wordpress.swiateklukasz.gk2.feature.points

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.data.io.ColumnOrder
import com.wordpress.swiateklukasz.gk2.core.data.io.DxfOptions
import com.wordpress.swiateklukasz.gk2.core.data.io.PointTextParser
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.ui.formatFixed
import com.wordpress.swiateklukasz.gk2.core.data.io.PointExportFormat
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportReport
import com.wordpress.swiateklukasz.gk2.ui.components.ChoiceRow
import com.wordpress.swiateklukasz.gk2.ui.components.NumberField
import com.wordpress.swiateklukasz.gk2.ui.components.PointRow
import com.wordpress.swiateklukasz.gk2.ui.message
import com.wordpress.swiateklukasz.gk2.ui.parseNumber
import com.wordpress.swiateklukasz.gk2.ui.pointsCount

/** Lista punktów projektu z wyszukiwarką. */
@Composable
fun PointsTab(
    points: List<Point>?,
    totalCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    precision: Int,
    onOpen: (Point) -> Unit,
    contentPadding: PaddingValues,
) {
    if (points == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (totalCount == 0) {
        EmptyPoints(Modifier.fillMaxSize())
        return
    }
    LazyColumn(contentPadding = contentPadding, modifier = Modifier.fillMaxSize()) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Szukaj numeru lub kodu") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Clear, contentDescription = "Wyczyść") } }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                if (query.isBlank()) pointsCount(totalCount) else "${points.size} z ${pointsCount(totalCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(points, key = { it.id }) { point ->
            PointRow(point, precision, onClick = { onOpen(point) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun EmptyPoints(modifier: Modifier) {
    Column(modifier.padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Brak punktów", style = MaterialTheme.typography.titleLarge)
        Text(
            "Dodaj punkt przyciskiem „+” albo wczytaj plik „nr X Y H” z menu (Import).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/**
 * Edytor punktu w arkuszu dolnym. [point] == null — nowy punkt.
 * Zapis przez [onSave]; błąd (np. zajęty numer) pokazujemy przy polu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointEditorSheet(
    point: Point?,
    suggestedName: String,
    precision: Int,
    prefill: PointDraft? = null,
    onDismiss: () -> Unit,
    onSave: (PointDraft, onResult: (PointResult) -> Unit) -> Unit,
    onDelete: (Point) -> Unit,
    onGuide: ((Point) -> Unit)? = null,
) {
    var name by rememberSaveable { mutableStateOf(point?.name ?: suggestedName) }
    var x by rememberSaveable { mutableStateOf((point?.x ?: prefill?.x)?.let(::editableNumber) ?: "") }
    var y by rememberSaveable { mutableStateOf((point?.y ?: prefill?.y)?.let(::editableNumber) ?: "") }
    var h by rememberSaveable { mutableStateOf((point?.h ?: prefill?.h)?.let(::editableNumber) ?: "") }
    var code by rememberSaveable { mutableStateOf(point?.code ?: prefill?.code ?: "") }
    var control by rememberSaveable { mutableStateOf(point?.isControl ?: false) }
    var error by rememberSaveable { mutableStateOf<PointError?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val xv = parseNumber(x)
    val yv = parseNumber(y)
    val hv = parseNumber(h)
    val valid = name.isNotBlank() && xv != null && yv != null && (h.isBlank() || hv != null)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp).imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(if (point == null) "Nowy punkt" else "Punkt ${point.name}", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Numer") },
                singleLine = true,
                isError = error == PointError.DUPLICATE_NAME || error == PointError.INVALID_NAME || error == PointError.EMPTY_NAME,
                supportingText = error?.let { { Text(it.message()) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            NumberField(x, { x = it }, "X (północ)", suffix = "m", allowNegative = true)
            NumberField(y, { y = it }, "Y (wschód)", suffix = "m", allowNegative = true)
            NumberField(h, { h = it }, "H (opcjonalnie)", suffix = "m", allowNegative = true)
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Kod / opis (opcjonalnie)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = control, onCheckedChange = { control = it })
                Text("Punkt osnowy (stały)")
            }
            if (point != null && onGuide != null) {
                OutlinedButton(onClick = { onGuide(point) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Place, contentDescription = null)
                    Text(" Dojdź do punktu")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (point != null) {
                    OutlinedButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Text(" Usuń")
                    }
                }
                Box(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Anuluj") }
                Button(
                    enabled = valid,
                    onClick = {
                        val draft = PointDraft(
                            name = name, x = xv!!, y = yv!!, h = hv, code = code.ifBlank { null }, isControl = control,
                            origin = point?.origin ?: PointOrigin.MANUAL,
                        )
                        onSave(draft) { result ->
                            when (result) {
                                is PointResult.Saved -> onDismiss()
                                is PointResult.Rejected -> error = result.error
                            }
                        }
                    },
                ) { Text("Zapisz") }
            }
        }
    }
    if (confirmDelete && point != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Usunąć punkt ${point.name}?") },
            text = { Text("Zapisane obliczenia, w których go użyto, pozostaną w historii.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(point)
                    onDismiss()
                }) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Anuluj") } },
        )
    }
}

/** Pełna wartość do edycji — bez zaokrąglania do dokładności projektu (inaczej zapis bez zmian obcinałby cyfry). */
internal fun editableNumber(value: Double): String = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

/**
 * Opcje importu wybranego pliku TXT/CSV z podglądem: rozpoznane kolumny, liczba punktów
 * i błędnych linii oraz pierwsze punkty — zanim cokolwiek trafi do projektu.
 * [text] — treść pliku (null w trakcie wczytywania).
 */
@Composable
fun ImportOptionsDialog(
    fileName: String?,
    text: String?,
    precision: Int,
    onDismiss: () -> Unit,
    onConfirm: (ColumnOrder, ImportConflictPolicy) -> Unit,
) {
    var order by rememberSaveable { mutableStateOf(ColumnOrder.NUMBER_X_Y_H) }
    var policy by rememberSaveable { mutableStateOf(ImportConflictPolicy.SKIP) }
    val parsed = remember(text, order) { text?.let { PointTextParser.parse(it, order) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import punktów") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fileName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (parsed == null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.padding(4.dp))
                        Text("Wczytywanie pliku…")
                    }
                    return@Column
                }
                val header = parsed.header
                if (header != null) {
                    Text("Kolumny z nagłówka: ${header.describe()}", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text("Kolejność kolumn", style = MaterialTheme.typography.labelLarge)
                    ChoiceRow(listOf(ColumnOrder.NUMBER_X_Y_H to "nr X Y H", ColumnOrder.NUMBER_Y_X_H to "nr Y X H"), order, { order = it })
                }
                Text("Gdy numer już istnieje", style = MaterialTheme.typography.labelLarge)
                ChoiceRow(listOf(ImportConflictPolicy.SKIP to "Pomiń", ImportConflictPolicy.OVERWRITE to "Nadpisz"), policy, { policy = it })
                HorizontalDivider()
                Text("Podgląd: ${pointsCount(parsed.points.size)}", style = MaterialTheme.typography.labelLarge)
                parsed.points.take(5).forEach { p ->
                    Text(
                        listOfNotNull(
                            p.name, formatFixed(p.x, precision), formatFixed(p.y, precision),
                            p.h?.let { formatFixed(it, precision) }, p.code,
                        ).joinToString("  "),
                        style = CoordinateTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
                        maxLines = 2,
                    )
                }
                if (parsed.points.size > 5) Text("…", style = MaterialTheme.typography.bodySmall)
                if (parsed.issues.isNotEmpty()) {
                    Text("Linie z błędami: ${parsed.issues.size}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    parsed.issues.take(3).forEach {
                        Text("linia ${it.lineNumber}: ${it.reason.message()}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    "TXT i CSV: separator spacja, tabulator, średnik lub przecinek; przecinek dziesiętny, pola w cudzysłowach " +
                        "i nagłówek z nazwami kolumn (np. „Nazwa;Y;X;Z;Opis”) są rozpoznawane.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(order, policy) }, enabled = !parsed?.points.isNullOrEmpty()) { Text("Importuj") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

/** Raport po imporcie — z listą linii, których nie udało się odczytać. */
@Composable
fun ImportReportDialog(fileName: String?, report: ImportReport, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import zakończony") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                fileName?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
                Text("Dodano: ${pointsCount(report.added)}")
                if (report.updated > 0) Text("Nadpisano: ${pointsCount(report.updated)}")
                if (report.skipped.isNotEmpty()) {
                    Text("Pominięto (numer już istnieje): ${report.skipped.size}")
                    Text(report.skipped.take(20).joinToString() + if (report.skipped.size > 20) "…" else "", style = MaterialTheme.typography.bodySmall)
                }
                if (report.issues.isNotEmpty()) {
                    Text("Linie z błędami: ${report.issues.size}", color = MaterialTheme.colorScheme.error)
                    report.issues.take(30).forEach {
                        Text("linia ${it.lineNumber}: ${it.reason.message()} — „${it.line.trim().take(40)}”", style = MaterialTheme.typography.bodySmall)
                    }
                    if (report.issues.size > 30) Text("…", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
    )
}

/** Wybór formatu eksportu i sposobu (zapis pliku / udostępnienie). */
@Composable
fun ExportDialog(
    pointCount: Int,
    onDismiss: () -> Unit,
    onSaveAs: (PointExportFormat, DxfOptions) -> Unit,
    onShare: (PointExportFormat, DxfOptions) -> Unit,
    polygonCount: Int = 0,
    contourInterval: Double? = null,
) {
    var format by rememberSaveable { mutableStateOf(PointExportFormat.TXT) }
    var scale by rememberSaveable { mutableIntStateOf(500) }
    var heights by rememberSaveable { mutableStateOf(true) }
    var codes by rememberSaveable { mutableStateOf(false) }
    var polygons by rememberSaveable { mutableStateOf(true) }
    var contours by rememberSaveable { mutableStateOf(true) }
    val dxf = DxfOptions(scale, heights, codes, polygons && polygonCount > 0, contours && contourInterval != null)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eksport ${pointsCount(pointCount)}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    PointExportFormat.TXT to "TXT — „nr X Y H kod” (programy geodezyjne)",
                    PointExportFormat.CSV to "CSV — średniki, przecinek dziesiętny (Excel)",
                    PointExportFormat.GEOJSON to "GeoJSON — GIS (WGS84, gdy projekt ma układ PL-2000/PL-1992)",
                    PointExportFormat.DXF to "DXF — rysunek do programów CAD (AutoCAD, C-Geo, QGIS…)",
                ).forEach { (value, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = format == value, role = Role.RadioButton, onClick = { format = value })
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(selected = format == value, onClick = null)
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (format == PointExportFormat.DXF) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Wielkość opisów dla skali 1:", style = MaterialTheme.typography.labelLarge)
                    ChoiceRow(listOf(250, 500, 1000, 2000).map { it to it.toString() }, scale, { scale = it })
                    DxfCheck("Wysokości H", heights) { heights = it }
                    DxfCheck("Kody punktów", codes) { codes = it }
                    if (polygonCount > 0) DxfCheck("Wieloboki z obliczeń pola ($polygonCount)", polygons) { polygons = it }
                    if (contourInterval != null) {
                        DxfCheck("Ostatnio zapisane warstwice (co ${formatFixed(contourInterval, 2)} m)", contours) { contours = it }
                    }
                    Text(
                        "Osie rysunku: X — wschód, Y — północ. Każdy rodzaj obiektu ma osobną warstwę.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onShare(format, dxf) }) { Text("Udostępnij") }
                TextButton(onClick = { onSaveAs(format, dxf) }) { Text("Zapisz plik") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}

@Composable
private fun DxfCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text("  $label", style = MaterialTheme.typography.bodyMedium)
    }
}
