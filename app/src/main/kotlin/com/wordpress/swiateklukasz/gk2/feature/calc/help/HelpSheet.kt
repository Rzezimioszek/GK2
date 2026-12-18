package com.wordpress.swiateklukasz.gk2.feature.calc.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.core.designsystem.theme.CoordinateTextStyle
import com.wordpress.swiateklukasz.gk2.feature.calc.CalculatorType

/** Karta objaśnienia obliczenia jako arkusz od dołu ekranu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorHelpSheet(type: CalculatorType, onDismiss: () -> Unit) {
    HelpSheet("Objaśnienie: ${type.title}", type.help(), onDismiss)
}

/** Arkusz objaśnienia z dowolną treścią (np. kalkulator naukowy). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSheet(title: String, help: CalculatorHelp, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(help.summary, style = MaterialTheme.typography.bodyLarge)
            help.sections.forEach { section ->
                HorizontalDivider()
                Text(section.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                section.lines.forEach { line ->
                    if (line.startsWith("=")) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(line.removePrefix("=").trim(), style = CoordinateTextStyle, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    } else {
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
