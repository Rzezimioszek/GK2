package com.wordpress.swiateklukasz.gk2.presentation.project_settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.domain.model.AngleUnit
import com.wordpress.swiateklukasz.gk2.domain.model.CoordinateSystem
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProjectSettingsUiState(
    val coordinateSystem: CoordinateSystem = CoordinateSystem.PL2000,
    val angleUnit: AngleUnit = AngleUnit.GRAD,
    val precision: String = "3",
    val isSaved: Boolean = false,
    val isLoading: Boolean = true
)

class ProjectSettingsViewModel(
    private val projectId: Long,
    private val projectDao: ProjectDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectSettingsUiState())
    val uiState: StateFlow<ProjectSettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        projectDao.observeProjectById(projectId)
            .filterNotNull()
            .take(1)
            .onEach { entity ->
                _uiState.update {
                    it.copy(
                        coordinateSystem = CoordinateSystem.valueOf(entity.coordinateSystem),
                        angleUnit = AngleUnit.valueOf(entity.angleUnit),
                        precision = entity.precision.toString(),
                        isLoading = false
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun updateCoordinateSystem(system: CoordinateSystem) {
        _uiState.update { it.copy(coordinateSystem = system, isSaved = false) }
    }

    fun updateAngleUnit(unit: AngleUnit) {
        _uiState.update { it.copy(angleUnit = unit, isSaved = false) }
    }

    fun updatePrecision(precisionStr: String) {
        // Pozwalamy na wpisywanie tylko cyfr
        if (precisionStr.isEmpty() || precisionStr.all { it.isDigit() }) {
            _uiState.update { it.copy(precision = precisionStr, isSaved = false) }
        }
    }

    fun saveSettings() {
        val currentState = _uiState.value
        val precisionInt = currentState.precision.toIntOrNull() ?: 3
        
        // Walidacja zakresu 0-6
        val validatedPrecision = precisionInt.coerceIn(0, 6)

        viewModelScope.launch {
            projectDao.updateProjectSettings(
                projectId = projectId,
                system = currentState.coordinateSystem.name,
                unit = currentState.angleUnit.name,
                precision = validatedPrecision
            )
            _uiState.update { 
                it.copy(
                    isSaved = true,
                    precision = validatedPrecision.toString() 
                ) 
            }
        }
    }

    fun resetSavedStatus() {
        _uiState.update { it.copy(isSaved = false) }
    }

    class Factory(
        private val projectId: Long,
        private val projectDao: ProjectDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectSettingsViewModel(projectId, projectDao) as T
        }
    }
}
