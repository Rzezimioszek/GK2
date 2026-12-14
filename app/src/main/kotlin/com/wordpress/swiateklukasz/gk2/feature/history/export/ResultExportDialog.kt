package com.wordpress.swiateklukasz.gk2.feature.history.export

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Wybór formatu eksportu wyników (CSV / PDF) i sposobu (zapis pliku / udostępnienie). */
@Composable
fun ResultExportDialog(
    title: String,
    onDismiss: () -> Unit,
    onSaveAs: (ResultExportFormat) -> Unit,
    onShare: (ResultExportFormat) -> Unit,
) {
    var format by rememberSaveable { mutableStateOf(ResultExportFormat.PDF) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                ResultExportFormat.entries.forEach { value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = format == value, role = Role.RadioButton, onClick = { format = value })
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(selected = format == value, onClick = null)
                        Text(value.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    "Wartości w jednostkach i dokładności projektu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onShare(format) }) { Text("Udostępnij") }
                TextButton(onClick = { onSaveAs(format) }) { Text("Zapisz plik") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}
