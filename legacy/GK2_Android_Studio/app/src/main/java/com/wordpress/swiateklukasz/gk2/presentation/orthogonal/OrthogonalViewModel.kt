package com.wordpress.swiateklukasz.gk2.presentation.orthogonal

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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.*
import java.util.UUID

/**
 * Stan UI dla ekranu metody ortogonalnej (domiarów).
 */
data class OrthogonalUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPointA: GeoPoint? = null,
    val selectedPointB: GeoPoint? = null,
    val chainage: String = "",
    val offset: String = "",
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null,
    val precision: Int = 3,
    val visualization: VisualizationData = VisualizationData()
)

/**
 * ViewModel obsługujący obliczenia metody ortogonalnej i ich zapis do bazy danych.
 */
class OrthogonalViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrthogonalUiState())
    val uiState: StateFlow<OrthogonalUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        pointDao.getAllPoints()
            .onEach { entities ->
                val projectPoints = entities
                    .filter { it.projectId == projectId }
                    .map { it.toDomain() }
                _uiState.update { it.copy(points = projectPoints) }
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

    fun onChainageChanged(value: String) {
        _uiState.update { it.copy(chainage = value, errorMessage = null) }
    }

    fun onOffsetChanged(value: String) {
        _uiState.update { it.copy(offset = value, errorMessage = null) }
    }

    fun onNewPointNameChanged(name: String) {
        _uiState.update { it.copy(newPointName = name) }
    }

    /**
     * Wykonuje obliczenia metody ortogonalnej i zapisuje wynik.
     */
    fun calculateAndSave() {
        val state = _uiState.value
        val pointA = state.selectedPointA
        val pointB = state.selectedPointB
        val chStr = state.chainage.replace(',', '.')
        val offStr = state.offset.replace(',', '.')
        val name = state.newPointName.ifBlank { "D-${UUID.randomUUID().toString().take(4)}" }

        // 1. Walidacja
        if (pointA == null || pointB == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz oba punkty osnowy (A i B)") }
            return
        }

        if (pointA.id == pointB.id) {
            _uiState.update { it.copy(errorMessage = "Punkt A i B muszą być różne") }
            return
        }

        try {
            val chainage = chStr.toDoubleOrNull() ?: throw NumberFormatException()
            val offset = offStr.toDoubleOrNull() ?: throw NumberFormatException()

            viewModelScope.launch {
                // 2. Obliczenie
                val resultGeoPoint = GeodesyMath.calculateOrthogonalPoint(
                    pointA = pointA,
                    pointB = pointB,
                    chainage = chainage,
                    offset = offset,
                    newPointId = UUID.randomUUID().toString()
                ).copy(name = name)

                // 3. Zapis do bazy (projectId z konstruktora)
                val entity = resultGeoPoint.toEntity(projectId)
                pointDao.upsert(entity)

                // Zapisz historię
                historyDao.insert(
                    CalculationHistoryEntity(
                        projectId = projectId,
                        calculationType = "DOMIAR ORTOGONALNY",
                        inputData = "A=${pointA.name}, B=${pointB.name}, b=${state.chainage}m, o=${state.offset}m",
                        resultSummary = "${resultGeoPoint.name}: X=${PrecisionFormatter.format(resultGeoPoint.x, state.precision)}, Y=${PrecisionFormatter.format(resultGeoPoint.y, state.precision)}"
                    )
                )

                // 4. Aktualizacja stanu
                _uiState.update { 
                    it.copy(
                        resultPoint = resultGeoPoint,
                        errorMessage = null,
                        chainage = "",
                        offset = "",
                        newPointName = "",
                        visualization = VisualizationData(
                            basePoints = listOf(pointA, pointB),
                            resultPoints = listOf(resultGeoPoint),
                            lines = listOf(
                                pointA to pointB,
                                pointA to resultGeoPoint // Opcjonalnie: pokazuje relację do bazy
                            )
                        )
                    ) 
                }
            }
        } catch (e: NumberFormatException) {
            _uiState.update { it.copy(errorMessage = "Nieprawidłowy format danych liczbowych") }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Błąd: ${e.message}") }
        }
    }

    /**
     * Fabryka dla OrthogonalViewModel.
     */
    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val projectDao: ProjectDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OrthogonalViewModel::class.java)) {
                return OrthogonalViewModel(projectId, pointDao, projectDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
