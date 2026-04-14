package com.wordpress.swiateklukasz.gk2.domain.repository

import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import kotlinx.coroutines.flow.Flow

interface GeoPointRepository {
    fun getAllPoints(): Flow<List<GeoPoint>>
    suspend fun getPointById(id: String): GeoPoint?
    suspend fun insertPoint(point: GeoPoint)
    suspend fun deletePoint(point: GeoPoint)
}
