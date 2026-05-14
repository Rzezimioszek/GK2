package com.wordpress.swiateklukasz.gk2.presentation.linear_intersection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.data.local.toEntity
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.PrecisionFormatter
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Stan UI dla ekranu wcięcia liniowego.
 */
data class LinearIntersectionUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPointA: GeoPoint? = null,
    val selectedPointB: GeoPoint? = null,
    val distanceA: String = "",
    val distanceB: String = "",
    val possibleResults: List<GeoPoint> = emptyList(),
    val errorMessage: String? = null,
    val precision: Int = 3,
    val visualization: VisualizationData = VisualizationData()
)

class LinearIntersectionViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(LinearIntersectionUiState())
    val uiState: StateFlow<LinearIntersectionUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        pointDao.getAllPoints()
            .onEach { entities ->
                val projectPoints = entities
                    .filter { it.projectId == projectId }
                    .map { it.toDomain() }
                
                _uiState.update { currentState ->
                    val newPoint = if (projectPoints.size > currentState.points.size) {
                        projectPoints.lastOrNull()
                    } else null

                    currentState.copy(
                        points = projectPoints,
                        selectedPointA = newPoint ?: currentState.selectedPointA
                    )
                }
            }
            .launchIn(viewModelScope)

        projectDao.observeProjectById(projectId)
            .filterNotNull()
            .onEach { project ->
                _uiState.update { it.copy(precision = project.precision) }
            }
            .launchIn(viewModelScope)
    }

    fun onPointASelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointA = point, errorMessage = null) }
    }

    fun onPointBSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointB = point, errorMessage = null) }
    }

    fun onDistanceAChanged(value: String) {
        _uiState.update { it.copy(distanceA = value, errorMessage = null) }
    }

    fun onDistanceBChanged(value: String) {
        _uiState.update { it.copy(distanceB = value, errorMessage = null) }
    }

    /**
     * Oblicza możliwe punkty przecięcia.
     */
    fun calculate() {
        val state = _uiState.value
        val pointA = state.selectedPointA
        val pointB = state.selectedPointB
        val dAStr = state.distanceA.replace(',', '.')
        val dBStr = state.distanceB.replace(',', '.')

        if (pointA == null || pointB == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz oba punkty osnowy (A i B)") }
            return
        }

        if (pointA.id == pointB.id) {
            _uiState.update { it.copy(errorMessage = "Punkty A i B muszą być różne") }
            return
        }

        try {
            val distA = dAStr.toDoubleOrNull() ?: throw NumberFormatException()
            val distB = dBStr.toDoubleOrNull() ?: throw NumberFormatException()

            val results = GeodesyMath.calculateLinearIntersection(pointA, pointB, distA, distB)

            if (results == null) {
                _uiState.update { 
                    it.copy(
                        errorMessage = "Okręgi się nie przecinają",
                        possibleResults = emptyList(),
                        visualization = VisualizationData()
                    )
                }
            } else {
                val p1 = results.first.copy(name = "P1")
                val p2 = results.second.copy(name = "P2")
                _uiState.update { 
                    it.copy(
                        possibleResults = listOf(p1, p2),
                        errorMessage = null,
                        visualization = VisualizationData(
                            basePoints = listOf(pointA, pointB),
                            resultPoints = listOf(p1, p2),
                            circles = listOf(
                                pointA to distA,
                                pointB to distB
                            )
                        )
                    )
                }
            }
        } catch (e: NumberFormatException) {
            _uiState.update { it.copy(errorMessage = "Nieprawidłowy format odległości") }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Błąd: ${e.message}") }
        }
    }

    /**
     * Zapisuje wybrany punkt do bazy danych.
     */
    fun savePoint(point: GeoPoint, name: String) {
        viewModelScope.launch {
            try {
                val pointToSave = point.copy(
                    id = UUID.randomUUID().toString(),
                    name = name
                )
                pointDao.upsert(pointToSave.toEntity(projectId))
                
                // Zapisz historię
                historyDao.insert(
                    CalculationHistoryEntity(
                        projectId = projectId,
                        calculationType = "WCIĘCIE LINIOWE",
                        inputData = "A=${_uiState.value.selectedPointA?.name}, B=${_uiState.value.selectedPointB?.name}, dA=${_uiState.value.distanceA}m, dB=${_uiState.value.distanceB}m",
                        resultSummary = "${pointToSave.name}: X=${PrecisionFormatter.format(pointToSave.x, _uiState.value.precision)}, Y=${PrecisionFormatter.format(pointToSave.y, _uiState.value.precision)}"
                    )
                )

                // Czyścimy wyniki po zapisie
                _uiState.update { 
                    it.copy(
                        possibleResults = emptyList(),
                        distanceA = "",
                        distanceB = "",
                        visualization = VisualizationData()
                    ) 
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Błąd zapisu: ${e.message}") }
            }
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
            if (modelClass.isAssignableFrom(LinearIntersectionViewModel::class.java)) {
                return LinearIntersectionViewModel(projectId, pointDao, projectDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
