package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CalculationHistoryEntity): @JvmSuppressWildcards Long

    @Query("SELECT * FROM calculation_history WHERE projectId = :projectId ORDER BY timestamp DESC")
    fun getByProject(projectId: Long): Flow<List<CalculationHistoryEntity>>

    @Query("DELETE FROM calculation_history WHERE projectId = :projectId")
    suspend fun clearHistory(projectId: Long): @JvmSuppressWildcards Int
}
