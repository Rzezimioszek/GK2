package com.wordpress.swiateklukasz.gk2.presentation.polar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.PointEntity
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.data.local.toEntity
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Stan UI dla ekranu metody biegunowej.
 */
data class PolarUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPoint: GeoPoint? = null,
    val distance: String = "",
    val azimuth: String = "",
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel obsługujący obliczenia metody biegunowej i ich zapis do bazy danych.
 */
class PolarViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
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
                _uiState.update { it.copy(points = projectPoints) }
            }
            .launchIn(viewModelScope)
    }

    fun onPointSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPoint = point) }
    }

    fun onDistanceChanged(distance: String) {
        _uiState.update { it.copy(distance = distance) }
    }

    fun onAzimuthChanged(azimuth: String) {
        _uiState.update { it.copy(azimuth = azimuth) }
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
        val distStr = state.distance
        val azStr = state.azimuth
        val name = state.newPointName.ifBlank { "P-${UUID.randomUUID().toString().take(4)}" }

        if (startPoint == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz punkt początkowy") }
            return
        }

        try {
            val distance = distStr.toDouble()
            val azimuth = azStr.toDouble()

            viewModelScope.launch {
                val resultGeoPoint = GeodesyMath.calculatePolarPoint(
                    startPoint = startPoint,
                    distance = distance,
                    azimuthGrads = azimuth,
                    newPointId = UUID.randomUUID().toString()
                ).copy(name = name)

                // Mapowanie na encję z uwzględnieniem projectId
                val entity = resultGeoPoint.toEntity(projectId)
                pointDao.upsert(entity)

                _uiState.update { 
                    it.copy(
                        resultPoint = resultGeoPoint,
                        errorMessage = null,
                        distance = "",
                        azimuth = "",
                        newPointName = ""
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
     * Fabryka dla PolarViewModel, umożliwiająca przekazanie projectId i PointDao.
     */
    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PolarViewModel::class.java)) {
                return PolarViewModel(projectId, pointDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
