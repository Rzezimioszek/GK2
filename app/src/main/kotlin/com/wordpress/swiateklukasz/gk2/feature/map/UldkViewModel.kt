package com.wordpress.swiateklukasz.gk2.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.model.PointDraft
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin
import com.wordpress.swiateklukasz.gk2.core.data.repository.ImportConflictPolicy
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.uldk.SnappedPoint
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkClient
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObject
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkObjectType
import com.wordpress.swiateklukasz.gk2.core.data.uldk.UldkResult
import com.wordpress.swiateklukasz.gk2.core.geodesy.Coordinates
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import com.wordpress.swiateklukasz.gk2.ui.pointsCount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Stan wyszukiwania w ULDK na mapie. */
data class UldkState(
    val loading: Boolean = false,
    /** Kilka wyników do wyboru (np. „Stara Wieś 756”). */
    val choices: List<UldkObject> = emptyList(),
    val selected: UldkObject? = null,
    val message: String? = null,
)

@HiltViewModel
class UldkViewModel @Inject constructor(
    private val client: UldkClient,
    private val points: PointRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UldkState())
    val state: StateFlow<UldkState> = _state.asStateFlow()
    private var job: Job? = null

    private fun launch(block: suspend () -> UldkResult) {
        job?.cancel()
        _state.update { it.copy(loading = true, message = null, choices = emptyList()) }
        job = viewModelScope.launch {
            val result = block()
            _state.update {
                when (result) {
                    is UldkResult.Found ->
                        if (result.objects.size == 1) it.copy(loading = false, selected = result.objects.single())
                        else it.copy(loading = false, choices = result.objects)
                    is UldkResult.NotFound -> it.copy(loading = false, message = "ULDK: ${result.message}")
                    is UldkResult.Failure -> it.copy(loading = false, message = result.message)
                }
            }
        }
    }

    fun search(type: UldkObjectType, query: String, system: CoordinateSystem) = launch { client.search(type, query, system) }

    fun identify(type: UldkObjectType, point: Coordinates, system: CoordinateSystem) = launch { client.at(type, point, system) }

    fun choose(obj: UldkObject) = _state.update { it.copy(choices = emptyList(), selected = obj) }

    fun clear() {
        job?.cancel()
        _state.value = UldkState()
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun snap(point: Coordinates, system: CoordinateSystem, onResult: (SnappedPoint?) -> Unit) {
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            val snapped = client.snap(point, system, radius = 15.0)
            _state.update {
                it.copy(loading = false, message = if (snapped == null) "Brak punktu załamania granicy w promieniu 15 m" else null)
            }
            onResult(snapped)
        }
    }

    /** Zapis punktów załamania granicy jako punkty projektu: [prefix]1, [prefix]2, … */
    fun importVertices(projectId: Long, obj: UldkObject, prefix: String) {
        viewModelScope.launch {
            val drafts = obj.outerVertices.mapIndexed { i, c ->
                PointDraft("$prefix${i + 1}", c.x, c.y, code = "granica ${obj.id} (ULDK)", origin = PointOrigin.IMPORTED)
            }
            val report = points.savePoints(projectId, drafts, ImportConflictPolicy.SKIP)
            _state.update {
                it.copy(
                    message = "Dodano ${pointsCount(report.added)}" +
                        if (report.skipped.isNotEmpty()) ", pominięto istniejące: ${report.skipped.size}" else "",
                )
            }
        }
    }
}

/** Domyślny przedrostek nazw punktów załamania: numer działki („844/34-”), dla budynku „B-”. */
fun defaultVertexPrefix(obj: UldkObject): String = when (obj.type) {
    UldkObjectType.PARCEL -> obj.parcel.ifEmpty { obj.id.substringAfterLast('.') }.replace(" ", "") + "-"
    UldkObjectType.BUILDING -> "B" + obj.id.substringAfterLast('.').removeSuffix("_BUD").replace(" ", "") + "-"
    else -> "G-"
}
