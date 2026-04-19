package com.wordpress.swiateklukasz.gk2.presentation.point_list

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Stan UI dla listy punktów i podglądu mapy/szkicu.
 */
data class PointListUiState(
    val points: List<GeoPoint> = emptyList(),
    val selectedPointIds: Set<String> = emptySet(),
    val minX: Double = 0.0,
    val maxX: Double = 0.0,
    val minY: Double = 0.0,
    val maxY: Double = 0.0,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel obsługujący listę punktów projektu oraz obliczanie zakresu (Bounding Box).
 */
class PointListViewModel(
    private val projectId: Long,
    private val pointDao: PointDao,
    private val fileImportService: FileImportService
) : ViewModel() {

    private val _uiState = MutableStateFlow(PointListUiState())
    val uiState: StateFlow<PointListUiState> = _uiState.asStateFlow()

    init {
        observePoints()
    }

    private fun observePoints() {
        pointDao.getPointsForProject(projectId)
            .onEach { entities ->
                val points = entities.map { it.toDomain() }
                
                val minX: Double
                val maxX: Double
                val minY: Double
                val maxY: Double

                if (points.isEmpty()) {
                    minX = 0.0
                    maxX = 0.0
                    minY = 0.0
                    maxY = 0.0
                } else {
                    minX = points.minOf { it.x }
                    maxX = points.maxOf { it.x }
                    minY = points.minOf { it.y }
                    maxY = points.maxOf { it.y }
                }

                _uiState.update {
                    it.copy(
                        points = points,
                        minX = minX,
                        maxX = maxX,
                        minY = minY,
                        maxY = maxY
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun importPoints(uri: Uri, context: Context) {
        viewModelScope.launch {
            val extension = context.contentResolver.getType(uri) ?: ""
            val count = if (uri.toString().endsWith(".json") || uri.toString().endsWith(".geojson") || extension.contains("json")) {
                fileImportService.importGeoJson(uri, context, projectId)
            } else {
                fileImportService.importPointsFromText(uri, context, projectId)
            }

            if (count > 0) {
                _uiState.update { it.copy(successMessage = "ZAIMPORTOWANO $count PUNKTÓW") }
            } else {
                _uiState.update { it.copy(errorMessage = "BŁĄD IMPORTU LUB BRAK DANYCH") }
            }
        }
    }

    fun exportPoints(uri: Uri, context: Context) {
        viewModelScope.launch {
            val points = _uiState.value.points
            if (points.isEmpty()) {
                _uiState.update { it.copy(errorMessage = "BRAK PUNKTÓW DO EKSPORTU") }
                return@launch
            }
            fileImportService.exportPointsToText(uri, context, points)
            _uiState.update { it.copy(successMessage = "EKSPORT ZAKOŃCZONY POMYŚLNIE") }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    fun toggleSelection(pointId: String) {
        _uiState.update { state ->
            val newSelection = if (state.selectedPointIds.contains(pointId)) {
                state.selectedPointIds - pointId
            } else {
                state.selectedPointIds + pointId
            }
            state.copy(selectedPointIds = newSelection)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPointIds = emptySet()) }
    }

    fun getSelectedPointsFormatted(): String {
        val state = _uiState.value
        val selected = state.points.filter { it.id in state.selectedPointIds }
        if (selected.isEmpty()) return ""

        val sb = StringBuilder()
        sb.append("ID\tX (N)\tY (E)\tZ (H)\n")
        selected.forEach { p ->
            sb.append(String.format(Locale.US, "%s\t%.3f\t%.3f\t%.3f\n", p.id, p.x, p.y, p.z))
        }
        return sb.toString()
    }

    /**
     * Fabryka dla PointListViewModel.
     */
    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao,
        private val fileImportService: FileImportService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PointListViewModel::class.java)) {
                return PointListViewModel(projectId, pointDao, fileImportService) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
