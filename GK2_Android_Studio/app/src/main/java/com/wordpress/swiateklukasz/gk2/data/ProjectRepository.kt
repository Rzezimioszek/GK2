package com.wordpress.swiateklukasz.gk2.data

import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.data.local.ProjectEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repozytorium zarządzające danymi projektów.
 *
 * @property projectDao Interfejs dostępu do tabeli projektów.
 * @property pointDao Interfejs dostępu do tabeli punktów.
 */
class ProjectRepository(
    private val projectDao: ProjectDao,
    private val pointDao: PointDao
) {

    /**
     * Pobiera strumień wszystkich projektów z bazy danych.
     */
    fun getProjects(): Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    /**
     * Pobiera liczbę punktów w projekcie.
     */
    fun getPointsCount(projectId: Long): Flow<Int> = pointDao.getPointsCountForProject(projectId)

    /**
     * Usuwa podany projekt z bazy danych.
     */
    suspend fun delete(project: ProjectEntity) {
        projectDao.delete(project)
    }

    /**
     * Tworzy nowy projekt z podaną nazwą i opisem.
     *
     * @param name Nazwa projektu.
     * @param description Opcjonalny opis.
     * @return Identyfikator nowo utworzonego projektu.
     */
    suspend fun createProject(name: String, description: String?): Long {
        val now = System.currentTimeMillis()
        val project = ProjectEntity(
            name = name,
            description = description,
            createdAt = now,
            lastModifiedAt = now
        )
        return projectDao.insert(project)
    }

    /**
     * Tworzy szybki projekt tymczasowy ("Projekt bez nazwy") i ustawia go w sesji.
     *
     * @return Identyfikator nowo utworzonego projektu.
     */
    suspend fun startQuickProject(): Long {
        val insertedId = createProject(
            name = "Projekt bez nazwy",
            description = null
        )
        SessionManager.setCurrentProject(insertedId)
        return insertedId
    }
}
