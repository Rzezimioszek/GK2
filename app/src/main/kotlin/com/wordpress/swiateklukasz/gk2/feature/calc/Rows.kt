package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/** Edytowalna lista wierszy tekstowych o stałej liczbie kolumn, zachowywana przy obrocie ekranu. */
@Composable
fun rememberRows(columns: Int, initial: () -> List<List<String>>): MutableState<List<List<String>>> =
    rememberSaveable(
        saver = Saver(
            save = { state -> ArrayList(state.value.flatten()) },
            restore = { flat -> mutableStateOf(flat.chunked(columns)) },
        ),
    ) { mutableStateOf(initial()) }

fun List<List<String>>.update(row: Int, column: Int, value: String) =
    mapIndexed { i, r -> if (i == row) r.mapIndexed { j, v -> if (j == column) value else v } else r }

fun List<List<String>>.removeRow(row: Int) = filterIndexed { i, _ -> i != row }
