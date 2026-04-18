package com.wordpress.swiateklukasz.gk2.presentation.angular_intersection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryDao
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.PointEntity
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.math.GeodesyMath
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AngularIntersectionUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedA: GeoPoint? = null,
    val selectedB: GeoPoint? = null,
    val alpha: String = "",
    val beta: String = "",
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false,
    val visualization: VisualizationData = VisualizationData()
)

class AngularIntersectionViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AngularIntersectionUiState())
    val uiState: StateFlow<AngularIntersectionUiState> = _uiState.asStateFlow()

    init {
        pointDao.getPointsForProject(projectId)
            .map { entities -> entities.map { it.toDomain() } }
            .onEach { points ->
                _uiState.update { it.copy(points = points) }
            }
            .launchIn(viewModelScope)
    }

    fun onPointASelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedA = point, errorMessage = null) }
    }

    fun onPointBSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedB = point, errorMessage = null) }
    }

    fun onAlphaChanged(value: String) {
        _uiState.update { it.copy(alpha = value, errorMessage = null) }
    }

    fun onBetaChanged(value: String) {
        _uiState.update { it.copy(beta = value, errorMessage = null) }
    }

    fun onNewPointNameChanged(value: String) {
        _uiState.update { it.copy(newPointName = value, errorMessage = null) }
    }

    fun calculateAndSave() {
        val state = _uiState.value
        val a = state.selectedA
        val b = state.selectedB
        val alphaVal = state.alpha.toDoubleOrNull()
        val betaVal = state.beta.toDoubleOrNull()
        val name = state.newPointName

        if (a == null || b == null || alphaVal == null || betaVal == null || name.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Wypełnij wszystkie pola poprawnie") }
            return
        }

        if (a.id == b.id) {
            _uiState.update { it.copy(errorMessage = "Punkty A i B muszą być różne") }
            return
        }

        val result = GeodesyMath.calculateAngularIntersection(a, b, alphaVal, betaVal)

        if (result == null) {
            _uiState.update { it.copy(errorMessage = "Błąd obliczeń (prawdopodobnie suma kątów = 200g)") }
        } else {
            viewModelScope.launch {
                val entity = PointEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    projectId = projectId,
                    name = name,
                    x = result.x,
                    y = result.y,
                    z = a.z
                )
                pointDao.upsert(entity)
                val finalResultPoint = result.copy(name = name)
                
                // History logging
                historyDao.insert(
                    CalculationHistoryEntity(
                        projectId = projectId,
                        calculationType = "Wcięcie kątowe",
                        inputData = "A=${a.name}, B=${b.name}, \u03B1=${state.alpha}g, \u03B2=${state.beta}g",
                        resultSummary = "P=$name (X=${String.format("%.3f", result.x)}, Y=${String.format("%.3f", result.y)})",
                        timestamp = System.currentTimeMillis()
                    )
                )

                _uiState.update { 
                    it.copy(
                        isSuccess = true, 
                        resultPoint = finalResultPoint,
                        visualization = VisualizationData(
                            basePoints = listOf(a, b),
                            resultPoints = listOf(finalResultPoint),
                            lines = listOf(
                                a to finalResultPoint,
                                b to finalResultPoint
                            )
                        )
                    ) 
                }
            }
        }
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val historyDao: CalculationHistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AngularIntersectionViewModel(projectId, pointDao, historyDao) as T
        }
    }
}
