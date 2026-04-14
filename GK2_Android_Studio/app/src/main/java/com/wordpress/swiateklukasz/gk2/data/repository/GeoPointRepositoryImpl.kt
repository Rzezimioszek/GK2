package com.wordpress.swiateklukasz.gk2.data.repository

import com.wordpress.swiateklukasz.gk2.data.local.dao.GeoPointDao
import com.wordpress.swiateklukasz.gk2.data.local.entity.toDomain
import com.wordpress.swiateklukasz.gk2.data.local.entity.toEntity
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.GeoPointRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GeoPointRepositoryImpl(
    private val geoPointDao: GeoPointDao
) : GeoPointRepository {

    override fun getAllPoints(): Flow<List<GeoPoint>> {
        return geoPointDao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getPointById(id: String): GeoPoint? {
        return geoPointDao.getById(id)?.toDomain()
    }

    override suspend fun insertPoint(point: GeoPoint) {
        geoPointDao.insert(point.toEntity())
    }

    override suspend fun deletePoint(point: GeoPoint) {
        geoPointDao.delete(point.toEntity())
    }
}
