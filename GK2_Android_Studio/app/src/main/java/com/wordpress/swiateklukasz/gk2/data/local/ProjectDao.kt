package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun getProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProjectById(id: Long): Flow<ProjectEntity?>

    @Query("UPDATE projects SET coordinateSystem = :system, angleUnit = :unit, precision = :precision, updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectSettings(
        projectId: Long,
        system: String,
        unit: String,
        precision: Int,
        updatedAt: Long = System.currentTimeMillis()
    )
}
