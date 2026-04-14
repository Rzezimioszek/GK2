package com.wordpress.swiateklukasz.gk2.data.local.dao

import androidx.room.*
import com.wordpress.swiateklukasz.gk2.data.local.entity.GeoPointEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeoPointDao {

    @Query("SELECT * FROM geo_points")
    fun getAll(): Flow<List<GeoPointEntity>>

    @Query("SELECT * FROM geo_points WHERE id = :id")
    suspend fun getById(id: String): GeoPointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(geoPoint: GeoPointEntity)

    @Delete
    suspend fun delete(geoPoint: GeoPointEntity)
}
