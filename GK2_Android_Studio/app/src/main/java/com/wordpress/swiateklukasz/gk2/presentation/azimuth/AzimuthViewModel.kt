package com.wordpress.swiateklukasz.gk2.presentation.azimuth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.model.distanceTo2D
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

data class AzimuthUiState(
    val availablePoints: List<GeoPoint> = emptyList(),
    val selectedPointA: GeoPoint? = null,
    val selectedPointB: GeoPoint? = null,
    val resultText: String = "",
    val errorMessage: String? = null,
    val visualization: VisualizationData = VisualizationData()
)

class AzimuthViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AzimuthUiState())
    val uiState: StateFlow<AzimuthUiState> = _uiState.asStateFlow()

    init {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(availablePoints = points) }
            }
            .launchIn(viewModelScope)
    }

    fun onPointASelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointA = point, errorMessage = null) }
    }

    fun onPointBSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointB = point, errorMessage = null) }
    }

    fun calculate() {
        val state = _uiState.value
        val pointA = state.selectedPointA
        val pointB = state.selectedPointB

        if (pointA == null || pointB == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz oba punkty") }
            return
        }

        if (pointA.id == pointB.id) {
            _uiState.update { it.copy(errorMessage = "Punkty muszą być różne") }
            return
        }

        val azimuthGrad = GeodesyMath.azimuthGrads(pointA, pointB)
        val distance = pointA.distanceTo2D(pointB)

        val formattedResult = String.format(
            Locale.US,
            "Azymut: %.4f g\nOdległość: %.3f m",
            azimuthGrad,
            distance
        )

        _uiState.update {
            it.copy(
                resultText = formattedResult,
                errorMessage = null,
                visualization = VisualizationData(
                    basePoints = listOf(pointA, pointB),
                    lines = listOf(pointA to pointB)
                )
            )
        }

        viewModelScope.launch {
            historyDao.insert(
                CalculationHistoryEntity(
                    projectId = projectId,
                    calculationType = "AZYMUT I ODLEGŁOŚĆ",
                    inputData = "A=${pointA.name}, B=${pointB.name}",
                    resultSummary = "Az=${String.format(Locale.US, "%.4f", azimuthGrad)}g, d=${String.format(Locale.US, "%.3f", distance)}m"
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
            return AzimuthViewModel(projectId, pointDao, historyDao) as T
        }
    }
}
