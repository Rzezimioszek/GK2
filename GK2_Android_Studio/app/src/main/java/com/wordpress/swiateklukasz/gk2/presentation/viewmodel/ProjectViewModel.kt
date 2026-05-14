package com.wordpress.swiateklukasz.gk2.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectEntity
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.FileImportService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras

class ProjectViewModel(
    private val projectDao: ProjectDao,
    private val pointDao: PointDao,
    private val fileImportService: FileImportService
) : ViewModel() {

    class Factory(
        private val projectDao: ProjectDao,
        private val pointDao: PointDao,
        private val fileImportService: FileImportService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return ProjectViewModel(projectDao, pointDao, fileImportService) as T
        }
    }

    // Strumień wszystkich projektów z bazy danych
    val projects: StateFlow<List<ProjectEntity>> = projectDao.getProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedProject = MutableStateFlow<ProjectEntity?>(null)
    val selectedProject: StateFlow<ProjectEntity?> = _selectedProject.asStateFlow()

    fun selectProject(project: ProjectEntity?) {
        _selectedProject.value = project
    }

    fun createProject(name: String) {
        if (name.isBlank()) return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val newProject = ProjectEntity(
                name = name.trim(),
                createdAt = now,
                updatedAt = now
            )
            projectDao.insertProject(newProject)
        }
    }

    fun renameProject(id: Long, newName: String) {
        if (newName.isBlank()) return

        viewModelScope.launch {
            val project = projectDao.getProjectById(id)
            project?.let { p ->
                val updatedProject = p.copy(
                    name = newName.trim(),
                    updatedAt = System.currentTimeMillis()
                )
                projectDao.updateProject(updatedProject)
                
                // Aktualizuj zaznaczony projekt, jeśli to ten sam
                if (_selectedProject.value?.id == id) {
                    _selectedProject.value = updatedProject
                }
            }
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            val project = projectDao.getProjectById(id)
            project?.let { p ->
                projectDao.deleteProject(p)
                if (_selectedProject.value?.id == id) {
                    _selectedProject.value = null
                }
            }
        }
    }

    suspend fun getPointsForProject(projectId: Long): List<GeoPoint> {
        return pointDao.getPointsForProjectOnce(projectId).map { it.toDomain() }
    }

    suspend fun importPoints(projectId: Long, uri: Uri, context: Context): Int {
        return fileImportService.importPointsFromText(uri, context, projectId)
    }
}
