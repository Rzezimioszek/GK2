package com.wordpress.swiateklukasz.gk2.presentation.point_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

/**
 * Stan UI dla listy punktów i podglądu mapy/szkicu.
 */
data class PointListUiState(
    val points: List<GeoPoint> = emptyList(),
    val minX: Double = 0.0,
    val maxX: Double = 0.0,
    val minY: Double = 0.0,
    val maxY: Double = 0.0
)

/**
 * ViewModel obsługujący listę punktów projektu oraz obliczanie zakresu (Bounding Box).
 */
class PointListViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(PointListUiState())
    val uiState: StateFlow<PointListUiState> = _uiState.asStateFlow()

    init {
        observePoints()
    }

    private fun observePoints() {
        pointDao.getPointsForProject(projectId)
            .onEach { entities ->
                val points = entities.map { it.toDomain() }
                
                val minX: Double
                val maxX: Double
                val minY: Double
                val maxY: Double

                if (points.isEmpty()) {
                    minX = 0.0
                    maxX = 0.0
                    minY = 0.0
                    maxY = 0.0
                } else {
                    minX = points.minOf { it.x }
                    maxX = points.maxOf { it.x }
                    minY = points.minOf { it.y }
                    maxY = points.maxOf { it.y }
                }

                _uiState.update {
                    it.copy(
                        points = points,
                        minX = minX,
                        maxX = maxX,
                        minY = minY,
                        maxY = maxY
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    /**
     * Fabryka dla PointListViewModel.
     */
    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PointListViewModel::class.java)) {
                return PointListViewModel(projectId, pointDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
