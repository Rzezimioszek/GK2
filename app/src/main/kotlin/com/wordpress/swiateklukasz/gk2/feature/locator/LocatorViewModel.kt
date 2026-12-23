package com.wordpress.swiateklukasz.gk2.feature.locator

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointError
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.model.PointResult
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.core.data.uldk.LocatorSearch
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkResult
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugClient
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugPlace
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UugResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.GeographicCoordinates
import com.wordpress.swiateklukasz.gk2.feature.map.hasLocationPermission
import com.wordpress.swiateklukasz.gk2.feature.map.isWithinSystem
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** Historia wyszukiwań — tylko w pamięci aplikacji. */
@Singleton
class LocatorPrefs @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("locator", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var history: List<LocatorHistoryEntry>
        get() = prefs.getString("history", null)
            ?.let { runCatching { json.decodeFromString<List<LocatorHistoryEntry>>(it) }.getOrNull() }.orEmpty()
        set(value) = prefs.edit { putString("history", json.encodeToString(value)) }
}

/** Jednorazowy odczyt pozycji telefonu bez usług Google. */
@Singleton
class DeviceLocation @Inject constructor(@ApplicationContext private val context: Context) {
    @SuppressLint("MissingPermission") // sprawdzane na początku
    suspend fun current(): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val fine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        fun usable(p: String) = p in manager.allProviders && runCatching { manager.isProviderEnabled(p) }.getOrDefault(false)
        val precise = buildList {
            if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
            if (fine) add(LocationManager.GPS_PROVIDER)
        }.filter(::usable)
        // Dokładne źródła równolegle — wygrywa pierwsza pozycja; sama sieć dopiero, gdy żadne nie odpowie.
        val first = channelFlow { precise.forEach { p -> launch { request(manager, p)?.let { send(it) } } } }.firstOrNull()
        return first ?: LocationManager.NETWORK_PROVIDER.takeIf(::usable)?.let { request(manager, it) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun request(manager: LocationManager, provider: String): Location? = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        runCatching {
            LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) { location ->
                if (cont.isActive) cont.resume(location)
            }
        }.onFailure { if (cont.isActive) cont.resume(null) }
    }
}

data class LocatorState(
    val kind: LocatorKind = LocatorKind.ADDRESS,
    val query: String = "",
    val loading: Boolean = false,
    /** Trwa ustalanie pozycji telefonu. */
    val locating: Boolean = false,
    val results: List<LocatorResult> = emptyList(),
    val selected: LocatorResult? = null,
    val target: NavTarget? = null,
    /** Adres najbliższy wybranej działce lub budynkowi. */
    val nearest: UugPlace? = null,
    val message: String? = null,
    /** Dokładność pozycji użytej w „co tu jest?” [m]. */
    val accuracy: Float? = null,
)

@HiltViewModel(assistedFactory = LocatorViewModel.Factory::class)
class LocatorViewModel @AssistedInject constructor(
    @Assisted private val projectId: Long,
    private val search: LocatorSearch,
    private val uug: UugClient,
    private val device: DeviceLocation,
    private val prefs: LocatorPrefs,
    projects: ProjectRepository,
    private val points: PointRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): LocatorViewModel
    }

    private val _state = MutableStateFlow(LocatorState())
    val state: StateFlow<LocatorState> = _state.asStateFlow()
    private val _history = MutableStateFlow(prefs.history)
    val history: StateFlow<List<LocatorHistoryEntry>> = _history.asStateFlow()

    val project: StateFlow<Project?> = (if (projectId > 0) projects.observeProject(projectId) else emptyFlow())
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val takenNames: StateFlow<Set<String>> =
        (if (projectId > 0) points.observePoints(projectId).map { l -> l.map { it.name }.toSet() } else emptyFlow())
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var job: Job? = null
    private var nearestJob: Job? = null

    fun setKind(kind: LocatorKind) {
        job?.cancel()
        _state.update { it.copy(kind = kind, loading = false, locating = false, results = emptyList(), message = null) }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    private sealed interface Outcome {
        data class Results(val list: List<LocatorResult>, val accuracy: Float? = null) : Outcome
        data class Problem(val text: String) : Outcome
    }

    private fun execute(block: suspend () -> Outcome) {
        job?.cancel()
        nearestJob?.cancel()
        _state.update { it.copy(loading = true, locating = false, results = emptyList(), selected = null, target = null, nearest = null, message = null, accuracy = null) }
        job = viewModelScope.launch {
            when (val o = block()) {
                is Outcome.Problem -> _state.update { it.copy(loading = false, message = o.text) }
                is Outcome.Results -> {
                    _state.update { it.copy(loading = false, results = o.list, accuracy = o.accuracy) }
                    o.list.singleOrNull()?.let(::select)
                }
            }
        }
    }

    private suspend fun UldkResult.outcome(accuracy: Float? = null): Outcome = when (this) {
        is UldkResult.Found -> Outcome.Results(withContext(Dispatchers.Default) { objects.map(LocatorResult::of) }, accuracy)
        is UldkResult.NotFound -> Outcome.Problem("Nie znaleziono. Sprawdź zapis (także polskie znaki) i wybrany rodzaj obiektu.")
        is UldkResult.Failure -> Outcome.Problem(message)
    }

    private fun UugResult.outcome(accuracy: Float? = null, notFound: String): Outcome = when (this) {
        is UugResult.Found -> Outcome.Results(places.map(LocatorResult::of), accuracy)
        UugResult.NotFound -> Outcome.Problem(notFound)
        is UugResult.Failure -> Outcome.Problem(message)
    }

    fun search() {
        val s = _state.value
        if (s.query.isBlank()) return
        execute {
            val type = s.kind.uldk
            if (type != null) search.search(type, s.query).outcome()
            else uug.search(s.query).outcome(notFound = "Nie znaleziono adresu. Wpisz miejscowość z polskimi znakami, potem po przecinku ulicę i numer (sam numer, gdy wieś nie ma ulic).")
        }
    }

    /** „Co tu jest?” — obiekt wybranego rodzaju w miejscu telefonu. */
    fun identifyHere() {
        val kind = _state.value.kind
        execute {
            _state.update { it.copy(locating = true) }
            val location = device.current()
            _state.update { it.copy(locating = false) }
            if (location == null) return@execute Outcome.Problem("Nie udało się ustalić pozycji. Sprawdź, czy lokalizacja jest włączona, i spróbuj pod gołym niebem.")
            val accuracy = if (location.hasAccuracy()) location.accuracy else null
            val here = GeographicCoordinates(location.latitude, location.longitude)
            val type = kind.uldk
            if (type != null) search.at(type, here).outcome(accuracy)
            else uug.nearest(here).outcome(accuracy, "Brak adresu w promieniu 100 m.")
        }
    }

    fun openHistory(entry: LocatorHistoryEntry) {
        _state.update { it.copy(kind = entry.kind, query = entry.id ?: entry.title) }
        execute {
            val address = entry.address
            val type = entry.kind.uldk
            when {
                address != null -> Outcome.Results(listOf(LocatorResult.of(address)))
                type != null && entry.id != null -> search.search(type, entry.id).outcome()
                else -> Outcome.Problem("Nie można otworzyć wpisu.")
            }
        }
    }

    fun clearHistory() {
        prefs.history = emptyList()
        _history.value = emptyList()
    }

    fun select(result: LocatorResult) {
        nearestJob?.cancel()
        _state.update { it.copy(selected = result, target = defaultTarget(result), nearest = null) }
        prefs.history = _history.value.with(result.toHistory())
        _history.value = prefs.history
        val position = result.position ?: return
        if (result.kind == LocatorKind.PARCEL || result.kind == LocatorKind.BUILDING) {
            nearestJob = viewModelScope.launch {
                val near = (uug.nearest(position) as? UugResult.Found)?.places?.firstOrNull() ?: return@launch
                _state.update { if (it.selected === result) it.copy(nearest = near) else it }
            }
        }
    }

    /** Powrót do listy wyników (lub do wyszukiwania, gdy wynik był jeden). */
    fun closeSelected() {
        nearestJob?.cancel()
        _state.update { it.copy(selected = null, target = null, nearest = null, results = if (it.results.size > 1) it.results else emptyList()) }
    }

    fun targetObject() = _state.update { s -> s.copy(target = s.selected?.let(::defaultTarget)) }
    fun targetNearest() = _state.update { s -> s.nearest?.let { s.copy(target = NavTarget(TargetType.NEAREST_ADDRESS, it.position, it.title)) } ?: s }
    fun targetPicked(p: GeographicCoordinates) = _state.update { s ->
        s.copy(target = NavTarget(TargetType.PICKED, p, s.selected?.title ?: "Cel"))
    }

    fun savePoint(name: String, code: String, onSaved: () -> Unit) {
        val target = _state.value.target ?: return
        val system = project.value?.coordinateSystem ?: return
        viewModelScope.launch {
            if (!isWithinSystem(target.position.latitude, target.position.longitude, system)) {
                _messages.send("Miejsce leży poza zasięgiem układu ${system.label}.")
                return@launch
            }
            val c = system.fromGeographic(target.position)
            fun cm(v: Double) = kotlin.math.round(v * 100) / 100
            when (val r = points.addPoint(projectId, PointDraft(name, cm(c.x), cm(c.y), code = code.ifBlank { null }, origin = PointOrigin.IMPORTED))) {
                is PointResult.Saved -> {
                    onSaved()
                    _messages.send("Zapisano punkt ${name.trim()}")
                }
                is PointResult.Rejected -> _messages.send(
                    if (r.error == PointError.DUPLICATE_NAME) "Punkt ${name.trim()} już istnieje — zmień numer" else "Nie zapisano punktu: ${r.error}",
                )
            }
        }
    }
}
