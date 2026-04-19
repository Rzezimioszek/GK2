package com.wordpress.swiateklukasz.gk2.presentation.angle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData

data class AngleUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedLeft: GeoPoint? = null,
    val selectedVertex: GeoPoint? = null,
    val selectedRight: GeoPoint? = null,
    val angleGrads: Double? = null,
    val angleDegrees: Double? = null,
    val errorMessage: String? = null,
    val visualization: VisualizationData? = null
)

class AngleViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AngleUiState())
    val uiState: StateFlow<AngleUiState> = _uiState.asStateFlow()

    init {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(points = points) }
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

        val grads = GeodesyMath.calculateAngle(left, vertex, right)
        val degrees = grads * 0.9

        _uiState.update {
            it.copy(
                angleGrads = grads,
                angleDegrees = degrees,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            historyDao.insert(
                CalculationHistoryEntity(
                    projectId = projectId,
                    calculationType = "KĄT Z 3 PUNKTÓW",
                    inputData = "L=${left.name}, W=${vertex.name}, P=${right.name}",
                    resultSummary = "Kąt: ${String.format(Locale.US, "%.4f", grads)}g"
                )
            )
        }
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AngleViewModel(projectId, pointDao, historyDao) as T
        }
    }
}
