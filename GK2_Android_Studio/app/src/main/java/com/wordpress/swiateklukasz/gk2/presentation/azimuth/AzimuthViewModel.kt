package com.wordpress.swiateklukasz.gk2.presentation.azimuth

import androidx.lifecycle.ViewModel
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.model.distanceTo2D
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

import java.util.Locale

/**
 * Stan interfejsu użytkownika dla ekranu obliczeń azymutu.
 */
data class AzimuthUiState(
    val pointAX: String = "",
    val pointAY: String = "",
    val pointBX: String = "",
    val pointBY: String = "",
    val resultText: String = "",
    val errorMessage: String? = null
)

/**
 * ViewModel odpowiedzialny za logikę ekranu obliczania azymutu i odległości.
 */
class AzimuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AzimuthUiState())
    val uiState: StateFlow<AzimuthUiState> = _uiState.asStateFlow()

    /**
     * Aktualizuje współrzędne Punktu A i czyści błędy.
     */
    fun onPointAChanged(x: String, y: String) {
        _uiState.update {
            it.copy(
                pointAX = x,
                pointAY = y,
                errorMessage = null
            )
        }
    }

    /**
     * Aktualizuje współrzędne Punktu B i czyści błędy.
     */
    fun onPointBChanged(x: String, y: String) {
        _uiState.update {
            it.copy(
                pointBX = x,
                pointBY = y,
                errorMessage = null
            )
        }
    }

    /**
     * Wykonuje obliczenia azymutu i odległości na podstawie danych ze stanu.
     */
    fun calculate() {
        val state = _uiState.value
        
        try {
            val ax = state.pointAX.toDouble()
            val ay = state.pointAY.toDouble()
            val bx = state.pointBX.toDouble()
            val by = state.pointBY.toDouble()

            val pointA = GeoPoint(x = ax, y = ay, id = "A")
            val pointB = GeoPoint(x = bx, y = by, id = "B")

            val azimuthRad = GeodesyMath.azimuth(pointA, pointB)
            val azimuthDeg = Math.toDegrees(azimuthRad)
            val distance = pointA.distanceTo2D(pointB)

            val formattedResult = String.format(
                Locale.US,
                "Azymut: %.4f°\nOdległość: %.4f m",
                azimuthDeg,
                distance
            )

            _uiState.update {
                it.copy(
                    resultText = formattedResult,
                    errorMessage = null
                )
            }
        } catch (e: NumberFormatException) {
            _uiState.update {
                it.copy(errorMessage = "Nieprawidłowe dane wejściowe")
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorMessage = e.message ?: "Błąd obliczenia")
            }
        }
    }
}
