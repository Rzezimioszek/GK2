package com.wordpress.swiateklukasz.gk2.feature.gnss

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Skąd brać wysokość H zapisywanego punktu. */
@Serializable
enum class HeightMode(val label: String) {
    MSL("n.p.m. (model geoidy telefonu)"),
    ELLIPSOIDAL("elipsoidalna WGS84"),
    NONE("nie zapisuj H"),
}

/** Ustawienia pomiaru — wspólne dla projektów. */
@Serializable
data class GnssSettings(
    val epochs: Int = 10,
    /** Epoki z gorszą dokładnością poziomą są odrzucane; null — bez progu. */
    val maxAccuracy: Float? = null,
    val autoSave: Boolean = true,
    val height: HeightMode = HeightMode.MSL,
)

@Singleton
class GnssPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("gnss", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var settings: GnssSettings
        get() = prefs.getString("settings", null)?.let { runCatching { json.decodeFromString<GnssSettings>(it) }.getOrNull() } ?: GnssSettings()
        set(value) = prefs.edit { putString("settings", json.encodeToString(value)) }

    fun name(projectId: Long): String? = prefs.getString("name_$projectId", null)
    fun code(projectId: Long): String? = prefs.getString("code_$projectId", null)
    fun remember(projectId: Long, name: String, code: String) = prefs.edit {
        putString("name_$projectId", name)
        putString("code_$projectId", code)
    }
}

/** Przebieg pomiaru punktu. */
sealed interface Measurement {
    data object Idle : Measurement
    data class Running(val epochs: List<Epoch>, val target: Int, val rejected: Int) : Measurement
    data class Done(val stats: EpochStats, val name: String, val code: String, val savedId: Long?, val rejected: Int) : Measurement
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = GnssViewModel.Factory::class)
class GnssViewModel @AssistedInject constructor(
    @Assisted private val projectId: Long,
    private val source: GnssSource,
    private val prefs: GnssPrefs,
    projects: ProjectRepository,
    private val points: PointRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): GnssViewModel
    }

    val project: StateFlow<Project?> = projects.observeProject(projectId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val pointList = points.observePoints(projectId).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val takenNames: StateFlow<Set<String>> = pointList.map { list -> list.map { it.name }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val codes: StateFlow<List<String>> = pointList.map { list -> recentCodes(list.sortedByDescending { it.createdAt }.map { it.code }) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val permitted = MutableStateFlow(false)

    val snapshot: StateFlow<GnssSnapshot> = permitted
        .flatMapLatest { if (it) source.snapshots() else flowOf(GnssSnapshot(providerEnabled = source.isEnabled())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), GnssSnapshot())

    private val _settings = MutableStateFlow(prefs.settings)
    val settings: StateFlow<GnssSettings> = _settings.asStateFlow()

    private val _name = MutableStateFlow(prefs.name(projectId) ?: "1")
    val name: StateFlow<String> = _name.asStateFlow()
    private val _code = MutableStateFlow(prefs.code(projectId) ?: "")
    val code: StateFlow<String> = _code.asStateFlow()

    private val _measurement = MutableStateFlow<Measurement>(Measurement.Idle)
    val measurement: StateFlow<Measurement> = _measurement.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var job: Job? = null

    fun setPermitted(ok: Boolean) { permitted.value = ok }
    fun setName(v: String) { _name.value = v; prefs.remember(projectId, v, _code.value) }
    fun setCode(v: String) { _code.value = v; prefs.remember(projectId, _name.value, v) }
    fun updateSettings(f: (GnssSettings) -> GnssSettings) {
        _settings.update(f)
        prefs.settings = _settings.value
    }

    /** Współrzędne w układzie projektu (null — projekt w układzie lokalnym). */
    fun toProject(fix: GnssFix, crs: CoordinateSystem?, nmea: NmeaInfo): Epoch? {
        crs ?: return null
        val c = crs.fromGeographic(GeographicCoordinates(fix.latitude, fix.longitude))
        val h = when (_settings.value.height) {
            HeightMode.MSL -> fix.mslAltitude ?: nmea.mslAltitude
            HeightMode.ELLIPSOIDAL -> fix.ellipsoidalHeight
            HeightMode.NONE -> null
        }
        return Epoch(c.x, c.y, h, fix.horizontalAccuracy, fix.verticalAccuracy, fix.time)
    }

    fun start() {
        val crs = project.value?.coordinateSystem
        if (crs == null) {
            _messages.trySend("Projekt jest w układzie lokalnym — ustaw układ PL-2000 lub PL-1992 w ustawieniach projektu.")
            return
        }
        snapshot.value.fix?.let { fix ->
            if (!inZone(crs, fix.latitude, fix.longitude)) {
                _messages.trySend("Pozycja jest poza zasięgiem układu ${crs.label}")
                return
            }
        }
        val name = _name.value.trim()
        if (name.isEmpty()) { _messages.trySend("Podaj numer punktu"); return }
        if (name in takenNames.value) { _messages.trySend("Punkt $name już istnieje — zmień numer"); return }
        val target = _settings.value.epochs.coerceAtLeast(1)
        val startedAt = System.currentTimeMillis()
        _measurement.value = Measurement.Running(emptyList(), target, 0)
        job?.cancel()
        job = viewModelScope.launch {
            var lastTime = Long.MIN_VALUE
            snapshot.collect { snap ->
                val fix = snap.fix ?: return@collect
                // Tylko nowe epoki odebrane po rozpoczęciu pomiaru.
                if (fix.time <= lastTime || fix.receivedAt < startedAt) return@collect
                lastTime = fix.time
                val running = _measurement.value as? Measurement.Running ?: return@collect
                val max = _settings.value.maxAccuracy
                if (max != null && (fix.horizontalAccuracy == null || fix.horizontalAccuracy > max)) {
                    _measurement.value = running.copy(rejected = running.rejected + 1)
                    return@collect
                }
                val epoch = toProject(fix, crs, snap.nmea) ?: return@collect
                val epochs = running.epochs + epoch
                if (epochs.size >= running.target) {
                    finish(epochs, running.rejected)
                    job?.cancel()
                } else {
                    _measurement.value = running.copy(epochs = epochs)
                }
            }
        }
    }

    fun cancel() {
        job?.cancel()
        _measurement.value = Measurement.Idle
    }

    /** Zakończ wcześniej — średnia z epok zebranych do tej pory. */
    fun finishNow() {
        val running = _measurement.value as? Measurement.Running ?: return
        job?.cancel()
        if (running.epochs.isEmpty()) { _measurement.value = Measurement.Idle; return }
        finish(running.epochs, running.rejected)
    }

    private fun finish(epochs: List<Epoch>, rejected: Int) {
        val stats = epochStats(epochs) ?: return
        val done = Measurement.Done(stats, _name.value.trim(), _code.value.trim(), null, rejected)
        _measurement.value = done
        if (_settings.value.autoSave) save()
    }

    fun save() {
        val done = _measurement.value as? Measurement.Done ?: return
        if (done.savedId != null) return
        viewModelScope.launch {
            val s = done.stats
            val draft = PointDraft(done.name, s.x, s.y, s.h, done.code.ifEmpty { null }, origin = PointOrigin.MEASURED)
            when (val r = points.addPoint(projectId, draft)) {
                is PointResult.Saved -> {
                    _measurement.value = done.copy(savedId = r.id)
                    val next = nextPointName(done.name, takenNames.value + done.name)
                    setName(next)
                }
                is PointResult.Rejected -> _messages.send(
                    when (r.error) {
                        PointError.DUPLICATE_NAME -> "Punkt ${done.name} już istnieje — zmień numer i zapisz ponownie"
                        else -> "Nie zapisano punktu: ${r.error}"
                    },
                )
            }
        }
    }

    /** Zapis z nową nazwą (gdy poprzednia była zajęta). */
    fun renameAndSave(newName: String) {
        val done = _measurement.value as? Measurement.Done ?: return
        _measurement.value = done.copy(name = newName.trim())
        setName(newName.trim())
        save()
    }

    /** Cofnięcie zapisu: punkt usunięty, numer wraca do poprzedniego. */
    fun undo() {
        val done = _measurement.value as? Measurement.Done ?: return
        val id = done.savedId ?: return
        viewModelScope.launch {
            points.deletePoint(id)
            setName(done.name)
            _measurement.value = Measurement.Idle
            _messages.send("Usunięto punkt ${done.name}")
        }
    }

    fun dismissResult() { _measurement.value = Measurement.Idle }
}
