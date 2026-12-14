package com.wordpress.swiateklukasz.gk2.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.core.data.demo.DemoProjectSeeder
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProjectListUiState {
    data object Loading : ProjectListUiState
    data class Ready(val projects: List<Project>) : ProjectListUiState
}

@HiltViewModel
class ProjectListViewModel @Inject constructor(
    private val repository: ProjectRepository,
    private val demo: DemoProjectSeeder,
) : ViewModel() {

    private val _preparingDemo = MutableStateFlow(false)
    val preparingDemo: StateFlow<Boolean> = _preparingDemo.asStateFlow()

    /** Otwiera (tworząc za pierwszym razem) projekt przykładowy. */
    fun openDemo(onReady: (Project) -> Unit) {
        if (_preparingDemo.value) return
        _preparingDemo.value = true
        viewModelScope.launch {
            try {
                val id = demo.openOrCreate()
                repository.getProject(id)?.let(onReady)
            } finally {
                _preparingDemo.value = false
            }
        }
    }

    val uiState: StateFlow<ProjectListUiState> = repository.observeProjects()
        .map<List<Project>, ProjectListUiState> { ProjectListUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProjectListUiState.Loading)

    fun createProject(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createProject(name) }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch { repository.deleteProject(id) }
    }
}
