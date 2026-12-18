package com.wordpress.swiateklukasz.gk2.feature.scicalc

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.CalcKey
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.DisplayFormat
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.NumberDisplay
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.Rational
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.ResultView
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.SciCalcMemory
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.SciCalcState
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.TapeEntry
import com.wordpress.swiateklukasz.gk2.feature.scicalc.engine.Tok
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Pamięć kalkulatora naukowego (zmienne, Ans, taśma, tryby) — wspólna dla wszystkich projektów, jak w urządzeniu. */
@Singleton
class SciCalcStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("scientific_calculator", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): SciCalcMemory? = prefs.getString(KEY, null)?.let { runCatching { json.decodeFromString<SciCalcMemory>(it) }.getOrNull() }

    fun save(memory: SciCalcMemory) = prefs.edit { putString(KEY, json.encodeToString(memory)) }

    private companion object { const val KEY = "memory" }
}

/** Projekt, z którego otwarto kalkulator — punkty do wstawiania współrzędnych. */
data class SciCalcProject(val points: List<Point>, val precision: Int)

@HiltViewModel(assistedFactory = SciCalcViewModel.Factory::class)
class SciCalcViewModel @AssistedInject constructor(
    @Assisted private val projectId: Long,
    private val store: SciCalcStore,
    private val projects: ProjectRepository,
    points: PointRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): SciCalcViewModel
    }

    private val _state = MutableStateFlow(SciCalcState(memory = store.load() ?: SciCalcMemory()))
    val state: StateFlow<SciCalcState> = _state.asStateFlow()

    val project: StateFlow<SciCalcProject?> =
        (
            if (projectId > 0) {
                combine(points.observePoints(projectId), projects.observeProject(projectId)) { list, p -> SciCalcProject(list, p?.precision ?: 3) }
            } else {
                emptyFlow()
            }
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Pierwsze uruchomienie z projektu: tryb kątów projektu.
        if (store.load() == null && projectId > 0) {
            viewModelScope.launch {
                projects.observeProject(projectId).first()?.let { p -> change { it.withAngle(p.angleUnit) } }
            }
        }
    }

    private fun change(f: (SciCalcState) -> SciCalcState) {
        val before = _state.value.memory
        _state.update(f)
        val after = _state.value.memory
        if (after != before) store.save(after)
    }

    fun press(key: CalcKey) = change { it.press(key) }
    fun insertValue(v: Double) = change { it.insertAll(NumberDisplay.tokens(v)) }
    fun insertToken(token: String) = change { it.copy(drgRequested = false).insert(token) }
    fun dismissDrg() = change { it.copy(drgRequested = false) }
    fun setFractionResults(on: Boolean) = change { it.withFractionResults(on) }

    /** Wynik z taśmy w miejscu kursora — jako ułamek, gdy tak był wyświetlany. */
    fun insertResult(entry: TapeEntry) = change {
        val q = Rational.decode(entry.exact)
        if (q != null && (entry.view == ResultView.FRAC || entry.view == ResultView.MIXED) && !q.isInteger) {
            it.insertAll(NumberDisplay.fractionTokens(q))
        } else {
            it.insertAll(NumberDisplay.tokens(entry.first))
        }
    }

    fun insertVariable(name: String) = change { it.copy(variablesRequested = false).insert(name) }
    fun load(entry: TapeEntry) = change { it.load(entry) }
    fun dismissVariables() = change { it.copy(variablesRequested = false) }
    fun dismissClearAll() = change { it.copy(clearAllRequested = false) }
    fun clearAll() = change { it.clearAll() }
    fun clearTape() = change { it.clearTape() }
    fun setAngle(a: AngleUnit) = change { it.withAngle(a) }
    fun setFormat(f: DisplayFormat) = change { it.withFormat(f) }

    fun cycleAngle() = change {
        it.withAngle(
            when (it.memory.angle) {
                AngleUnit.DEG -> AngleUnit.RAD
                AngleUnit.RAD -> AngleUnit.GRAD
                AngleUnit.GRAD -> AngleUnit.DEG
            },
        )
    }

    companion object {
        /** Zmienne pokazywane w arkuszu RCL (z Ans). */
        val RCL_NAMES = Tok.VARIABLES + Tok.ANS
    }
}
