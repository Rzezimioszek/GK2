package com.wordpress.swiateklukasz.gk2.presentation.calculators

import androidx.lifecycle.ViewModel
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.round

data class AzimuthState(
    val pointA: GeoPoint? = null,
    val pointB: GeoPoint? = null,
    val result: AzimuthResult = AzimuthResult.Empty
)

sealed interface AzimuthResult {
    object Empty : AzimuthResult
    data class Success(val radians: Double, val degrees: Double) : AzimuthResult
    data class Error(val message: String) : AzimuthResult
}

class AzimuthViewModel : ViewModel() {

    private val _state = MutableStateFlow(AzimuthState())
    val state: StateFlow<AzimuthState> = _state.asStateFlow()

    fun setPointA(point: GeoPoint) {
        _state.update { it.copy(pointA = point) }
        calculate()
    }

    fun setPointB(point: GeoPoint) {
        _state.update { it.copy(pointB = point) }
        calculate()
    }

    private fun calculate() {
        val currentState = _state.value
        val pA = currentState.pointA
        val pB = currentState.pointB

        if (pA == null || pB == null) {
            _state.update { it.copy(result = AzimuthResult.Error("Ustaw oba punkty")) }
            return
        }

        if (pA.x == pB.x && pA.y == pB.y) {
            _state.update { it.copy(result = AzimuthResult.Error("Punkty są identyczne — azymut nieokreślony")) }
            return
        }

        try {
            val radians = GeodesyMath.azimuthRad(pA, pB)
            val rawDegrees = Math.toDegrees(radians)
            
            // Zaokrąglenie do 4 miejsc po przecinku: (x * 10000).round / 10000.0
            val degrees = round(rawDegrees * 10000) / 10000.0
            
            _state.update { 
                it.copy(result = AzimuthResult.Success(radians, degrees)) 
            }
        } catch (e: Exception) {
            _state.update { 
                it.copy(result = AzimuthResult.Error(e.message ?: "Błąd obliczenia")) 
            }
        }
    }

    fun reset() {
        _state.value = AzimuthState()
    }
}
