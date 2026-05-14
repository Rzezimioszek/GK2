package com.wordpress.swiateklukasz.gk2.presentation.angle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AngleUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedLeft: GeoPoint? = null,
    val selectedVertex: GeoPoint? = null,
    val selectedRight: GeoPoint? = null,
    val angleResult: Double? = null,
    val angleUnit: AngleUnit = AngleUnit.GRAD,
    val precision: Int = 3,
    val errorMessage: String? = null,
    val visualization: VisualizationData? = null
)

class AngleViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AngleUiState())
    val uiState: StateFlow<AngleUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(points = points) }
            }
            .launchIn(viewModelScope)

        projectDao.observeProjectById(projectId)
            .filterNotNull()
            .onEach { project ->
                _uiState.update { it.copy(
                    angleUnit = AngleUnit.valueOf(project.angleUnit),
                    precision = project.precision
                ) }
            }
            .launchIn(viewModelScope)
    }

    fun onLeftSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedLeft = point, errorMessage = null) }
    }

    fun onVertexSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedVertex = point, errorMessage = null) }
    }

    fun onRightSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedRight = point, errorMessage = null) }
    }

    fun calculate() {
        val state = _uiState.value
        val left = state.selectedLeft
        val vertex = state.selectedVertex
        val right = state.selectedRight

        if (left == null || vertex == null || right == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz wszystkie trzy punkty") }
            return
        }

        if (left.id == vertex.id || vertex.id == right.id || left.id == right.id) {
            _uiState.update { it.copy(errorMessage = "Punkty muszą być różne") }
            return
        }

        val angleValue = GeodesyMath.calculateAngle(left, vertex, right, state.angleUnit)

        _uiState.update {
            it.copy(
                angleResult = angleValue,
                errorMessage = null,
                visualization = VisualizationData(
                    basePoints = listOf(left, vertex, right),
                    lines = listOf(vertex to left, vertex to right)
                )
            )
        }

        viewModelScope.launch {
            val unitLabel = state.angleUnit.label
            historyDao.insert(
                CalculationHistoryEntity(
                    projectId = projectId,
                    calculationType = "KĄT Z 3 PUNKTÓW",
                    inputData = "L=${left.name}, W=${vertex.name}, P=${right.name}",
                    resultSummary = "Kąt: ${PrecisionFormatter.format(angleValue, state.precision + 1)}$unitLabel"
                )
            )
        }
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val projectDao: ProjectDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AngleViewModel(projectId, pointDao, projectDao, historyDao) as T
        }
    }
}
