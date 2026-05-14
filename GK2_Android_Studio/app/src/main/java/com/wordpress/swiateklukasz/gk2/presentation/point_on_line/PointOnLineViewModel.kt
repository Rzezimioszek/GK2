package com.wordpress.swiateklukasz.gk2.presentation.point_on_line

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
import java.util.Locale
import java.util.UUID

/**
 * Stan UI dla ekranu "Punkt na prostej".
 */
data class PointOnLineUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPointA: GeoPoint? = null,
    val selectedPointB: GeoPoint? = null,
    val distance: String = "",
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null,
    val precision: Int = 3,
    val visualization: VisualizationData = VisualizationData()
)

/**
 * ViewModel dla obliczeń punktu na prostej.
 */
class PointOnLineViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(PointOnLineUiState())
    val uiState: StateFlow<PointOnLineUiState> = _uiState.asStateFlow()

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
                    currentState.copy(points = projectPoints)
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
        _uiState.update { it.copy(selectedPointA = point) }
    }

    fun onPointBSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointB = point) }
    }

    fun onDistanceChanged(distance: String) {
        _uiState.update { it.copy(distance = distance) }
    }

    fun onNewPointNameChanged(name: String) {
        _uiState.update { it.copy(newPointName = name) }
    }

    fun calculateAndSave() {
        val state = _uiState.value
        val pointA = state.selectedPointA
        val pointB = state.selectedPointB
        val distStr = state.distance.replace(',', '.')
        val name = state.newPointName.ifBlank { "P-${UUID.randomUUID().toString().take(4)}" }

        if (pointA == null || pointB == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz oba punkty bazy (A i B)") }
            return
        }

        try {
            val distance = distStr.toDoubleOrNull() ?: throw NumberFormatException()

            viewModelScope.launch {
                val resultGeoPoint = GeodesyMath.calculatePointOnLine(
                    pointA = pointA,
                    pointB = pointB,
                    distanceFromA = distance
                ).copy(name = name)

                val entity = resultGeoPoint.toEntity(projectId)
                pointDao.upsert(entity)

                // History logging
                historyDao.insert(
                    CalculationHistoryEntity(
                        projectId = projectId,
                        calculationType = "Punkt na prostej",
                        inputData = "A=${pointA.name}, B=${pointB.name}, d=$distance m",
                        resultSummary = "P=$name (X=${PrecisionFormatter.format(resultGeoPoint.x, state.precision)}, Y=${PrecisionFormatter.format(resultGeoPoint.y, state.precision)})",
                        timestamp = System.currentTimeMillis()
                    )
                )

                _uiState.update { 
                    it.copy(
                        resultPoint = resultGeoPoint,
                        errorMessage = null,
                        distance = "",
                        newPointName = "",
                        visualization = VisualizationData(
                            basePoints = listOf(pointA, pointB),
                            resultPoints = listOf(resultGeoPoint),
                            lines = listOf(pointA to pointB)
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

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val projectDao: ProjectDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PointOnLineViewModel::class.java)) {
                return PointOnLineViewModel(projectId, pointDao, projectDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
