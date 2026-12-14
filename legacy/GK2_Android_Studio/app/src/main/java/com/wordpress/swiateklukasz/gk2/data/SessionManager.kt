package com.wordpress.swiateklukasz.gk2.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manager sesji użytkownika.
 * Przechowuje informację o aktualnie wybranym projekcie, nad którym trwają prace.
 */
object SessionManager {

    private val _currentProjectId = MutableStateFlow<Long?>(null)
    
    /**
     * Strumień stanu z identyfikatorem aktualnego projektu.
     * null oznacza brak wybranego projektu.
     */
    val currentProjectId: StateFlow<Long?> = _currentProjectId.asStateFlow()

    /**
     * Aktualizuje identyfikator bieżącego projektu.
     *
     * @param id Nowy identyfikator projektu.
     */
    fun setCurrentProject(id: Long?) {
        _currentProjectId.value = id
    }
    
    /**
     * Pobiera aktualną wartość identyfikatora projektu.
     */
    fun getCurrentProjectIdValue(): Long? = _currentProjectId.value
}
