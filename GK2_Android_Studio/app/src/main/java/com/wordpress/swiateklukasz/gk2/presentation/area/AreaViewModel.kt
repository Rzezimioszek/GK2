package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.*

data class AreaUiState(
    val availablePoints: List<GeoPoint> = emptyList(),
    val polygonPoints: List<GeoPoint> = emptyList(),
    val areaM2: Double = 0.0,
    val areaHa: Double = 0.0,
    val visualization: VisualizationData = VisualizationData()
)

class AreaViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AreaUiState())
    val uiState: StateFlow<AreaUiState> = _uiState.asStateFlow()

    init {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(availablePoints = points) }
            }
            .launchIn(viewModelScope)
    }

    fun addPointToPolygon(point: GeoPoint) {
        _uiState.update { currentState ->
            val updatedPoints = currentState.polygonPoints + point
            val newArea = GeodesyMath.calculateArea(updatedPoints)
            currentState.copy(
                polygonPoints = updatedPoints,
                areaM2 = newArea,
                areaHa = newArea / 10000.0,
                visualization = createVisualization(updatedPoints)
            )
        }
    }

    fun removePointFromPolygon(index: Int) {
        _uiState.update { currentState ->
            val updatedPoints = currentState.polygonPoints.filterIndexed { i, _ -> i != index }
            val newArea = GeodesyMath.calculateArea(updatedPoints)
            currentState.copy(
                polygonPoints = updatedPoints,
                areaM2 = newArea,
                areaHa = newArea / 10000.0,
                visualization = createVisualization(updatedPoints)
            )
        }
    }

    fun clearPolygon() {
        _uiState.update {
            it.copy(
                polygonPoints = emptyList(),
                areaM2 = 0.0,
                areaHa = 0.0,
                visualization = VisualizationData()
            )
        }
    }

    private fun createVisualization(points: List<GeoPoint>): VisualizationData {
        if (points.size < 2) return VisualizationData(basePoints = points)
        
        val lines = points.zipWithNext().toMutableList()
        if (points.size > 2) {
            lines.add(points.last() to points.first())
        }
        
        return VisualizationData(
            basePoints = points,
            lines = lines
        )
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AreaViewModel(projectId, pointDao) as T
        }
    }
}
