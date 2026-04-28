package com.wordpress.swiateklukasz.gk2.presentation.point

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toEntity
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AddPointUiState(
    val name: String = "",
    val x: String = "",
    val y: String = "",
    val z: String = "0.0",
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

sealed interface AddPointEvent {
    data object Success : AddPointEvent
}

class AddPointViewModel(
    private val projectId: Long,
    private val pointDao: PointDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddPointUiState())
    val uiState: StateFlow<AddPointUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddPointEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name, errorMessage = null) }
    }

    fun onXChanged(x: String) {
        _uiState.update { it.copy(x = x, errorMessage = null) }
    }

    fun onYChanged(y: String) {
        _uiState.update { it.copy(y = y, errorMessage = null) }
    }

    fun onZChanged(z: String) {
        _uiState.update { it.copy(z = z, errorMessage = null) }
    }

    fun savePoint() {
        val state = _uiState.value
        
        if (state.name.isBlank() || state.x.isBlank() || state.y.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Wypełnij wymagane pola (Nazwa, X, Y)") }
            return
        }

        val xVal = state.x.replace(',', '.').toDoubleOrNull()
        val yVal = state.y.replace(',', '.').toDoubleOrNull()
        val zVal = state.z.replace(',', '.').toDoubleOrNull() ?: 0.0

        if (xVal == null || yVal == null) {
            _uiState.update { it.copy(errorMessage = "Nieprawidłowe współrzędne") }
            return
        }

        viewModelScope.launch {
            try {
                val newPoint = GeoPoint(
                    id = UUID.randomUUID().toString(),
                    name = state.name,
                    x = xVal,
                    y = yVal,
                    z = zVal
                )
                pointDao.upsert(newPoint.toEntity(projectId))
                _uiState.update { it.copy(isSuccess = true) }
                _events.send(AddPointEvent.Success)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Błąd zapisu: ${e.message}") }
            }
        }
    }

    class Factory(
        private val projectId: Long,
        private val pointDao: PointDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AddPointViewModel(projectId, pointDao) as T
        }
    }
}
