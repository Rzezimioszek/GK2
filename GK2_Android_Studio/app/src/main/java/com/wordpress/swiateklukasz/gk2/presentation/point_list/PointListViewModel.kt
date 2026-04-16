package com.wordpress.swiateklukasz.gk2.presentation.point_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.*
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
    val maxY: Double = 0.0
)

/**
 * ViewModel obsługujący listę punktów projektu oraz obliczanie zakresu (Bounding Box).
 */
class PointListViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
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
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PointListViewModel::class.java)) {
                return PointListViewModel(projectId, pointDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
