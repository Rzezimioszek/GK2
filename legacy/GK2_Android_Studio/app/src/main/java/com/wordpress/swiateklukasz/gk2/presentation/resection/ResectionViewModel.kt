package com.wordpress.swiateklukasz.gk2.presentation.resection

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
import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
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
 * Stan UI dla ekranu "Wcięcie wstecz".
 */
data class ResectionUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPointL: GeoPoint? = null,
    val selectedPointM: GeoPoint? = null,
    val selectedPointR: GeoPoint? = null,
    val angleAlpha: String = "", // Kąt L-P-M
    val angleBeta: String = "",  // Kąt M-P-R
    val newPointName: String = "",
    val resultPoint: GeoPoint? = null,
    val errorMessage: String? = null,
    val angleUnit: AngleUnit = AngleUnit.GRAD,
    val precision: Int = 3,
    val visualization: VisualizationData = VisualizationData()
)

/**
 * ViewModel dla obliczeń wcięcia wstecz (Tienstra).
 */
class ResectionViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val projectDao: ProjectDao,
    private val historyDao: CalculationHistoryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResectionUiState())
    val uiState: StateFlow<ResectionUiState> = _uiState.asStateFlow()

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
                _uiState.update { it.copy(
                    angleUnit = AngleUnit.valueOf(project.angleUnit),
                    precision = project.precision
                ) }
            }
            .launchIn(viewModelScope)
    }

    fun onPointLSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointL = point) }
    }

    fun onPointMSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointM = point) }
    }

    fun onPointRSelected(point: GeoPoint) {
        _uiState.update { it.copy(selectedPointR = point) }
    }

    fun onAngleAlphaChanged(angle: String) {
        _uiState.update { it.copy(angleAlpha = angle) }
    }

    fun onAngleBetaChanged(angle: String) {
        _uiState.update { it.copy(angleBeta = angle) }
    }

    fun onNewPointNameChanged(name: String) {
        _uiState.update { it.copy(newPointName = name) }
    }

    fun calculateAndSave() {
        val state = _uiState.value
        val pL = state.selectedPointL
        val pM = state.selectedPointM
        val pR = state.selectedPointR
        val alphaStr = state.angleAlpha.replace(',', '.')
        val betaStr = state.angleBeta.replace(',', '.')
        val name = state.newPointName.ifBlank { "P-${UUID.randomUUID().toString().take(4)}" }

        if (pL == null || pM == null || pR == null) {
            _uiState.update { it.copy(errorMessage = "Wybierz trzy punkty bazy (L, M, R)") }
            return
        }

        try {
            val alpha = alphaStr.toDoubleOrNull() ?: throw NumberFormatException()
            val beta = betaStr.toDoubleOrNull() ?: throw NumberFormatException()

            viewModelScope.launch {
                val resultGeoPoint = GeodesyMath.calculateResection(
                    pointL = pL,
                    pointM = pM,
                    pointR = pR,
                    alpha = alpha,
                    beta = beta,
                    unit = state.angleUnit
                )?.copy(name = name)

                if (resultGeoPoint != null) {
                    val entity = resultGeoPoint.toEntity(projectId)
                    pointDao.upsert(entity)

                    // Zapisz historię
                    val unitSuffix = state.angleUnit.label
                    historyDao.insert(
                        CalculationHistoryEntity(
                            projectId = projectId,
                            calculationType = "WCIĘCIE WSTECZ",
                            inputData = "L=${pL.name}, M=${pM.name}, R=${pR.name}, α=${state.angleAlpha}$unitSuffix, β=${state.angleBeta}$unitSuffix",
                            resultSummary = "${resultGeoPoint.name}: X=${PrecisionFormatter.format(resultGeoPoint.x, state.precision)}, Y=${PrecisionFormatter.format(resultGeoPoint.y, state.precision)}"
                        )
                    )

                    _uiState.update { 
                        it.copy(
                            resultPoint = resultGeoPoint,
                            errorMessage = null,
                            angleAlpha = "",
                            angleBeta = "",
                            newPointName = "",
                            visualization = VisualizationData(
                                basePoints = listOf(pL, pM, pR),
                                resultPoints = listOf(resultGeoPoint),
                                lines = listOf(pL to resultGeoPoint, pM to resultGeoPoint, pR to resultGeoPoint)
                            )
                        ) 
                    }
                } else {
                    _uiState.update { it.copy(errorMessage = "Błąd: Punkt leży na okręgu niebezpieczeństwa lub inne ograniczenie geometryczne.") }
                }
            }
        } catch (e: NumberFormatException) {
            _uiState.update { it.copy(errorMessage = "Nieprawidłowy format kątów") }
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
            if (modelClass.isAssignableFrom(ResectionViewModel::class.java)) {
                return ResectionViewModel(projectId, pointDao, projectDao, historyDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
