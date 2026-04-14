package com.wordpress.swiateklukasz.gk2.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.GeoPointRepository
import com.wordpress.swiateklukasz.gk2.domain.model.distanceTo2D
import com.wordpress.swiateklukasz.gk2.domain.model.distanceTo3D
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DistanceResult(
    val distance2d: Double,
    val distance3d: Double?
)

class GeoPointViewModel(
    private val repository: GeoPointRepository
) : ViewModel() {

    private val _selectedPointIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPointIds: StateFlow<Set<String>> = _selectedPointIds.asStateFlow()

    /**
     * StateFlow udostępniający listę wszystkich punktów z bazy danych.
     * Lista jest automatycznie aktualizowana dzięki Flow z Room.
     */
    val geoPoints: StateFlow<List<GeoPoint>> = repository.getAllPoints()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    /**
     * Wynik obliczeń między dwoma wybranymi punktami.
     */
    val distanceResult: StateFlow<DistanceResult?> = combine(geoPoints, _selectedPointIds) { points, selectedIds ->
        if (selectedIds.size == 2) {
            val selectedPoints = points.filter { it.id in selectedIds }
            if (selectedPoints.size == 2) {
                val p1 = selectedPoints[0]
                val p2 = selectedPoints[1]
                DistanceResult(
                    distance2d = p1.distanceTo2D(p2),
                    distance3d = if (p1.z != 0.0 || p2.z != 0.0) p1.distanceTo3D(p2) else null
                )
            } else null
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleSelection(pointId: String) {
        val current = _selectedPointIds.value
        if (current.contains(pointId)) {
            _selectedPointIds.value = current - pointId
        } else if (current.size < 2) {
            _selectedPointIds.value = current + pointId
        } else {
            // Jeśli już są dwa, a wybieramy trzeci - resetujemy i wybieramy nowy jako pierwszy
            _selectedPointIds.value = setOf(pointId)
        }
    }

    /**
     * Dodaje lub aktualizuje punkt w bazie danych.
     */
    fun addPoint(point: GeoPoint) {
        viewModelScope.launch {
            repository.insertPoint(point)
        }
    }

    /**
     * Usuwa punkt o podanym identyfikatorze.
     */
    fun deletePoint(id: String) {
        viewModelScope.launch {
            // Najpierw pobieramy punkt, aby móc go usunąć (Room Delete wymaga obiektu/encji)
            val point = repository.getPointById(id)
            point?.let {
                repository.deletePoint(it)
            }
        }
    }
}
