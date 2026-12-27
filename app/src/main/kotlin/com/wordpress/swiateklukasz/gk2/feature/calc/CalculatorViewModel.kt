package com.wordpress.swiateklukasz.gk2.feature.calc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.calc.CalculationInput
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.CalculationSaveResult
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.ui.message
import com.wordpress.swiateklukasz.gk2.ui.pointsCount
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = CalculatorViewModel.Factory::class)
class CalculatorViewModel @AssistedInject constructor(
    @Assisted private val projectId: Long,
    projects: ProjectRepository,
    points: PointRepository,
    private val calculations: CalculationRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): CalculatorViewModel
    }

    val env: StateFlow<CalculatorEnv?> = combine(
        projects.observeProject(projectId).filterNotNull(),
        points.observePoints(projectId),
    ) { project, list -> CalculatorEnv(project.angleUnit, project.precision, list, projectId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun save(input: CalculationInput, overwrite: Boolean) {
        viewModelScope.launch {
            val policy = if (overwrite) ImportConflictPolicy.OVERWRITE else ImportConflictPolicy.SKIP
            _messages.send(
                when (val r = calculations.run(projectId, input, savePoints = true, policy = policy)) {
                    is CalculationSaveResult.Failed -> r.error.message()
                    is CalculationSaveResult.Saved ->
                        saveSummary(r.report.added, r.report.updated, r.report.skipped, r.heightsUpdated, r.heightsMissing)
                },
            )
        }
    }
}

/** „Zapisano. Dodano 2 punkty, pominięto: 101” itp. */
internal fun saveSummary(
    added: Int,
    updated: Int,
    skipped: List<String>,
    heightsUpdated: List<String> = emptyList(),
    heightsMissing: List<String> = emptyList(),
): String = buildString {
    append("Zapisano w historii")
    val parts = buildList {
        if (added > 0) add("dodano ${pointsCount(added)}")
        if (updated > 0) add("nadpisano ${pointsCount(updated)}")
        if (skipped.isNotEmpty()) add("pominięto istniejące: ${skipped.joinToString()}")
        if (heightsUpdated.isNotEmpty()) add("zapisano H: ${heightsUpdated.joinToString()}")
        if (heightsMissing.isNotEmpty()) add("brak w projekcie (H tylko w historii): ${heightsMissing.joinToString()}")
    }
    if (parts.isNotEmpty()) append(". ").append(parts.joinToString(", ").replaceFirstChar { it.uppercase() })
}
