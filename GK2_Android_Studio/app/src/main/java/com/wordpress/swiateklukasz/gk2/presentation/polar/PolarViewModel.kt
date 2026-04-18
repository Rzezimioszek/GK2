package com.wordpress.swiateklukasz.gk2.presentation.polar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.data.local.toEntity
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class PolarMode {
    CLASSIC,
    WITH_REFERENCE
}

/**
 * Stan UI dla ekranu metody biegunowej.
 */
data class PolarUiState(
    val mode: PolarMode = PolarMode.CLASSIC,
    val points: List<GeoPoint> = emptyList(),
    val selectedPoint: GeoPoint? = null,
    val referencePoint: GeoPoint? = null,
    val distance: String = "",
    val azimuth: String = "",
    val angle: String = "",
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null,
    val visualization: VisualizationData = VisualizationData()
)

/**
 * ViewModel obsługujący obliczenia metody biegunowej i ich zapis do bazy danych.
 */
class PolarViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(PolarUiState())
    val uiState: StateFlow<PolarUiState> = _uiState.asStateFlow()

    init {
        loadPoints()
    }

    private fun loadPoints() {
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
                        selectedPoint = newPoint ?: currentState.selectedPoint
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onModeChanged(mode: PolarMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null, resultPoint = null) }
    }

    fun onPointSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPoint = point) }
    }

    fun onReferencePointSelected(point: GeoPoint) {
        _uiState.update { it.copy(referencePoint = point) }
    }

    fun onDistanceChanged(distance: String) {
        _uiState.update { it.copy(distance = distance) }
    }

    fun onAzimuthChanged(azimuth: String) {
        _uiState.update { it.copy(azimuth = azimuth) }
    }

    fun onAngleChanged(angle: String) {
        _uiState.update { it.copy(angle = angle) }
    }

    fun onNewPointNameChanged(name: String) {
        _uiState.update { it.copy(newPointName = name) }
    }

    /**
     * Wykonuje obliczenia i zapisuje wynik do bazy danych.
     */
    fun calculateAndSave() {
        val state = _uiState.value
        val startPoint = state.selectedPoint
        val distStr = state.distance.replace(',', '.')
        val name = state.newPointName.ifBlank { "P-${UUID.randomUUID().toString().take(4)}" }

        if (startPoint == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz punkt początkowy") }
            return
        }

        try {
            val distance = distStr.toDoubleOrNull() ?: throw NumberFormatException()
            
            val finalAzimuthGrads = when (state.mode) {
                PolarMode.CLASSIC -> {
                    state.azimuth.replace(',', '.').toDoubleOrNull() ?: throw NumberFormatException()
                }
                PolarMode.WITH_REFERENCE -> {
                    val refPoint = state.referencePoint ?: throw IllegalStateException("Wybierz punkt nawiązania")
                    val inputAngle = state.angle.replace(',', '.').toDoubleOrNull() ?: throw NumberFormatException()
                    
                    val baseAzimuthGrads = GeodesyMath.azimuthGrads(startPoint, refPoint)
                    var combined = baseAzimuthGrads + inputAngle
                    
                    // Normalizacja do 400g
                    while (combined >= 400.0) combined -= 400.0
                    while (combined < 0.0) combined += 400.0
                    combined
                }
            }

            viewModelScope.launch {
                val resultGeoPoint = GeodesyMath.calculatePolarPoint(
                    startPoint = startPoint,
                    distance = distance,
                    azimuthGrads = finalAzimuthGrads,
                    newPointId = UUID.randomUUID().toString()
                ).copy(name = name)

                val entity = resultGeoPoint.toEntity(projectId)
                pointDao.upsert(entity)

                // Zapisz historię
                val inputData = when (state.mode) {
                    PolarMode.CLASSIC -> "A=${startPoint.name}, Az=${state.azimuth}g, d=${state.distance}m"
                    PolarMode.WITH_REFERENCE -> "A=${startPoint.name}, R=${state.referencePoint?.name}, K=${state.angle}g, d=${state.distance}m"
                }
                historyDao.insert(
                    CalculationHistoryEntity(
                        projectId = projectId,
                        calculationType = "METODA BIEGUNOWA",
                        inputData = inputData,
                        resultSummary = "${resultGeoPoint.name}: X=${String.format("%.2f", resultGeoPoint.x)}, Y=${String.format("%.2f", resultGeoPoint.y)}"
                    )
                )

                _uiState.update { 
                    it.copy(
                        resultPoint = resultGeoPoint,
                        errorMessage = null,
                        distance = "",
                        azimuth = "",
                        angle = "",
                        newPointName = "",
                        visualization = VisualizationData(
                            basePoints = listOfNotNull(startPoint, state.referencePoint),
                            resultPoints = listOf(resultGeoPoint),
                            lines = listOf(startPoint to resultGeoPoint)
                        )
                    ) 
                }
            }
        } catch (e: NumberFormatException) {
            _uiState.update { it.copy(errorMessage = "Nieprawidłowy format danych liczbowych") }
        } catch (e: IllegalStateException) {
            _uiState.update { it.copy(errorMessage = e.message) }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Błąd: ${e.message}") }
        }
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PolarViewModel::class.java)) {
                return PolarViewModel(projectId, pointDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
