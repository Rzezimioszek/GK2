package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CalculatorScreen(projectId: Long, type: CalculatorType, onBack: () -> Unit) {
    val viewModel = hiltViewModel<CalculatorViewModel, CalculatorViewModel.Factory>(
        key = "calc-$projectId-$type",
        creationCallback = { it.create(projectId) },
    )
    val env by viewModel.env.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it) } }

    val current = env
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    CalculatorScaffold(type, current, onBack, viewModel::save, snackbar) { CalculatorForm(type, current) }
}
