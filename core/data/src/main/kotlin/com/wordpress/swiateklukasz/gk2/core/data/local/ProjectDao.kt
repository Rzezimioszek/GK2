package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observe(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: Long): ProjectEntity?

    @Insert
    suspend fun insert(project: ProjectEntity): Long

    @Query(
        "UPDATE projects SET name = :name, angleUnit = :angleUnit, precision = :precision, " +
            "coordinateSystemEpsg = :epsg, updatedAt = :now WHERE id = :id",
    )
    suspend fun updateSettings(id: Long, name: String, angleUnit: String, precision: Int, epsg: Int?, now: Long): Int

    /** Każda zmiana punktów/obliczeń podbija projekt na górę listy. */
    @Query("UPDATE projects SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: Long)
}
