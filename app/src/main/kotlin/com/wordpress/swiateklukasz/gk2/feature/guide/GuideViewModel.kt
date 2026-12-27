package com.wordpress.swiateklukasz.gk2.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.PointRepository
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import com.wordpress.swiateklukasz.gk2.feature.gnss.GnssSnapshot
import com.wordpress.swiateklukasz.gk2.feature.gnss.GnssSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = GuideViewModel.Factory::class)
class GuideViewModel @AssistedInject constructor(
    @Assisted projectId: Long,
    source: GnssSource,
    compassSource: CompassSource,
    projects: ProjectRepository,
    points: PointRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(projectId: Long): GuideViewModel
    }

    val project: StateFlow<Project?> = projects.observeProject(projectId).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val points: StateFlow<List<Point>> = points.observePoints(projectId).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val permitted = MutableStateFlow(false)
    fun setPermitted(ok: Boolean) { permitted.value = ok }

    // Odbiornik i kompas pracują tylko, gdy ekran jest widoczny.
    val snapshot: StateFlow<GnssSnapshot> = permitted
        .flatMapLatest { if (it) source.snapshots() else flowOf(GnssSnapshot(providerEnabled = source.isEnabled())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), GnssSnapshot())

    val compass: StateFlow<CompassState> = compassSource.states()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), CompassState())
}
