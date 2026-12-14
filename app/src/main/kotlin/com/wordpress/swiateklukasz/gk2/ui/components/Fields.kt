package com.wordpress.swiateklukasz.gk2.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.ui.angleHint
import com.wordpress.swiateklukasz.gk2.ui.parseAngle
import com.wordpress.swiateklukasz.gk2.ui.parseNumber

/**
 * Pole liczby. Pokazuje błąd tylko dla niepustego, niepoprawnego tekstu.
 * [allowNegative] dodaje przycisk „±” — klawiatury numeryczne często nie mają minusa.
 */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    allowNegative: Boolean = false,
    supportingText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
) {
    val invalid = value.isNotBlank() && parseNumber(value) == null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = CoordinateTextStyle,
        isError = invalid,
        suffix = suffix?.let { { Text(it) } },
        supportingText = when {
            invalid -> { { Text("To nie jest liczba") } }
            supportingText != null -> { { Text(supportingText) } }
            else -> null
        },
        trailingIcon = if (allowNegative) {
            {
                TextButton(
                    onClick = { onValueChange(toggleSign(value)) },
                    modifier = Modifier.semantics { contentDescription = "Zmień znak: $label" },
                ) { Text("±") }
            }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        modifier = modifier.fillMaxWidth(),
    )
}

internal fun toggleSign(text: String): String {
    val t = text.trim()
    return if (t.startsWith("-")) t.drop(1) else "-$t"
}

/** Pole kąta w jednostce projektu (z zapisem ° ′ ″ lub g c cc — patrz [parseAngle]). */
@Composable
fun AngleField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: AngleUnit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
) {
    val invalid = value.isNotBlank() && parseAngle(value, unit) == null
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = CoordinateTextStyle,
        isError = invalid,
        suffix = { Text(unitSuffix(unit)) },
        supportingText = { Text(if (invalid) "Niepoprawny kąt — ${angleHint(unit)}" else angleHint(unit)) },
        // Text: zapis „245 57 20” wymaga spacji, której klawiatura numeryczna nie ma.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = imeAction),
        modifier = modifier.fillMaxWidth(),
    )
}

private fun unitSuffix(unit: AngleUnit) = when (unit) {
    AngleUnit.GRAD -> "g"
    AngleUnit.DEG -> "°"
    AngleUnit.RAD -> "rad"
}

/** Pole numeru nowego punktu z ostrzeżeniem o zajętej nazwie. */
@Composable
fun NewPointNameField(
    value: String,
    onValueChange: (String) -> Unit,
    existingNames: Set<String>,
    modifier: Modifier = Modifier,
    label: String = "Numer nowego punktu",
) {
    val taken = value.trim() in existingNames
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.replace(" ", "")) },
        label = { Text(label) },
        singleLine = true,
        supportingText = if (taken) {
            { Text("Taki punkt już jest — przy zapisie zostanie pominięty (chyba że włączysz nadpisywanie)") }
        } else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth(),
    )
}
