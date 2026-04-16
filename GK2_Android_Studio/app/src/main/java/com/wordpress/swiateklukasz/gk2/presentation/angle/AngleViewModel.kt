package com.wordpress.swiateklukasz.gk2.presentation.angle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.*

data class AngleUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedLeft: GeoPoint? = null,
    val selectedVertex: GeoPoint? = null,
    val selectedRight: GeoPoint? = null,
    val angleGrads: Double? = null,
    val angleDegrees: Double? = null,
    val errorMessage: String? = null
)

class AngleViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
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
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AngleViewModel(projectId, pointDao) as T
        }
    }
}
