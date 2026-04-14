package com.wordpress.swiateklukasz.gk2.data.local.dao

import androidx.room.*
import com.wordpress.swiateklukasz.gk2.data.local.entity.PointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PointDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(point: PointEntity)

    @Delete
    suspend fun delete(point: PointEntity)

    @Query("SELECT * FROM points")
    fun getAll(): Flow<List<PointEntity>>

    @Query("SELECT * FROM points WHERE name LIKE '%' || :query || '%'")
    fun searchByName(query: String): Flow<List<PointEntity>>
}
