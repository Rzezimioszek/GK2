package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PointDao {
    /** Sortowanie „naturalne” robimy w repozytorium — SQLite nie zna kolejności P2 < P10. */
    @Query("SELECT * FROM points WHERE projectId = :projectId")
    fun observeByProject(projectId: Long): Flow<List<PointEntity>>

    @Query("SELECT * FROM points WHERE projectId = :projectId")
    suspend fun getByProject(projectId: Long): List<PointEntity>

    @Query("SELECT * FROM points WHERE id = :id")
    suspend fun getById(id: Long): PointEntity?

    @Query("SELECT * FROM points WHERE projectId = :projectId AND name = :name")
    suspend fun getByName(projectId: Long, name: String): PointEntity?

    @Insert
    suspend fun insert(point: PointEntity): Long

    @Update
    suspend fun update(point: PointEntity)

    @Query("DELETE FROM points WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT COUNT(*) FROM points WHERE projectId = :projectId")
    fun observeCount(projectId: Long): Flow<Int>
}
