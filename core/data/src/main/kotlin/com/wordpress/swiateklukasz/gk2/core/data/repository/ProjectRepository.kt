package com.wordpress.swiateklukasz.gk2.core.data.repository

import com.wordpress.swiateklukasz.gk2.core.data.Clock
import com.wordpress.swiateklukasz.gk2.core.data.local.ProjectDao
import com.wordpress.swiateklukasz.gk2.core.data.local.ProjectEntity
import com.wordpress.swiateklukasz.gk2.core.data.local.toModel
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val clock: Clock,
) {
    fun observeProjects(): Flow<List<Project>> =
        projectDao.observeAll().map { list -> list.map { it.toModel() } }

    fun observeProject(id: Long): Flow<Project?> = projectDao.observe(id).map { it?.toModel() }

    suspend fun getProject(id: Long): Project? = projectDao.getById(id)?.toModel()

    suspend fun createProject(name: String, angleUnit: AngleUnit = AngleUnit.GRAD, precision: Int = 3): Long {
        val now = clock.now()
        return projectDao.insert(
            ProjectEntity(
                name = name.trim(),
                angleUnit = angleUnit.name,
                precision = precision.coerceIn(0, 6),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    /**
     * Zmiana nazwy i ustawień (jednostka kątów, liczba miejsc po przecinku 0–6, układ współrzędnych).
     * @return false, gdy brak projektu.
     */
    suspend fun updateSettings(
        id: Long,
        name: String,
        angleUnit: AngleUnit,
        precision: Int,
        coordinateSystem: CoordinateSystem?,
    ): Boolean = projectDao.updateSettings(
        id, name.trim(), angleUnit.name, precision.coerceIn(0, 6), coordinateSystem?.epsg, clock.now(),
    ) > 0

    /** Jak wyżej, bez zmiany układu współrzędnych. */
    suspend fun updateSettings(id: Long, name: String, angleUnit: AngleUnit, precision: Int): Boolean {
        val current = getProject(id) ?: return false
        return updateSettings(id, name, angleUnit, precision, current.coordinateSystem)
    }

    /** Usuwa projekt razem z punktami i historią obliczeń (kaskada w bazie). */
    suspend fun deleteProject(id: Long) = projectDao.delete(id)
}
