package com.wordpress.swiateklukasz.gk2.core.data.repository

import com.wordpress.swiateklukasz.gk2.core.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.core.data.local.ProjectEntity
import com.wordpress.swiateklukasz.gk2.core.data.local.toModel
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
) {
    fun observeProjects(): Flow<List<Project>> =
        projectDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun createProject(name: String): Long {
        val now = System.currentTimeMillis()
        return projectDao.insert(ProjectEntity(name = name.trim(), createdAt = now, updatedAt = now))
    }

    suspend fun deleteProject(id: Long) = projectDao.delete(id)
}
