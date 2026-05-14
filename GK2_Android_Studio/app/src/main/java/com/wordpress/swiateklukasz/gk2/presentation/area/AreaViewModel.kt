package com.wordpress.swiateklukasz.gk2.presentation.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

data class AreaUiState(
    val availablePoints: List<GeoPoint> = emptyList(),
    val polygonPoints: List<GeoPoint> = emptyList(),
    val areaM2: Double = 0.0,
    val areaHa: Double = 0.0,
    val precision: Int = 3,
    val visualization: VisualizationData = VisualizationData()
)

class AreaViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AreaUiState())
    val uiState: StateFlow<AreaUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(availablePoints = points) }
            }
            .launchIn(viewModelScope)

        projectDao.observeProjectById(projectId)
            .filterNotNull()
            .onEach { project ->
                _uiState.update { it.copy(precision = project.precision) }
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

    fun saveToHistory() {
        val state = _uiState.value
        if (state.polygonPoints.size < 3) return

        viewModelScope.launch {
            val pointsList = state.polygonPoints.joinToString(", ") { it.name }
            historyDao.insert(
                CalculationHistoryEntity(
                    projectId = projectId,
                    calculationType = "Pole powierzchni",
                    inputData = "Punkty: [$pointsList]",
                    resultSummary = "P = ${PrecisionFormatter.format(state.areaM2, state.precision)} m2 (${PrecisionFormatter.format(state.areaHa, 4)} ha)",
                    timestamp = System.currentTimeMillis()
                )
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
        private val pointDao: PointDao,
        private val projectDao: ProjectDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AreaViewModel(projectId, pointDao, projectDao, historyDao) as T
        }
    }
}
