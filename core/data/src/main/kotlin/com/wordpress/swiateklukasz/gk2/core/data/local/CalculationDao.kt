package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {
    @Query("SELECT * FROM calculations WHERE projectId = :projectId ORDER BY createdAt DESC, id DESC")
    fun observeByProject(projectId: Long): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE id = :id")
    suspend fun getById(id: Long): CalculationEntity?

    @Insert
    suspend fun insert(calculation: CalculationEntity): Long

    @Query("DELETE FROM calculations WHERE id = :id")
    suspend fun delete(id: Long): Int
}
