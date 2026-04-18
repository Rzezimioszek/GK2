package com.wordpress.swiateklukasz.gk2.data.repository

import com.wordpress.swiateklukasz.gk2.data.SessionManager
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.data.local.toDomain
import com.wordpress.swiateklukasz.gk2.data.local.toEntity
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
import com.wordpress.swiateklukasz.gk2.domain.repository.GeoPointRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class GeoPointRepositoryImpl(
    private val pointDao: PointDao
) : GeoPointRepository {

    override fun getAllPoints(): Flow<List<GeoPoint>> {
        return SessionManager.currentProjectId.flatMapLatest { projectId ->
            if (projectId != null) {
                pointDao.getPointsForProject(projectId).map { entities ->
                    entities.map { it.toDomain() }
                }
            } else {
                emptyFlow()
            }
        }
    }

    override suspend fun getPointById(id: String): GeoPoint? {
        return pointDao.getPointById(id)?.toDomain()
    }

    override suspend fun insertPoint(point: GeoPoint) {
        val projectId = SessionManager.getCurrentProjectIdValue()
        if (projectId != null) {
            pointDao.upsert(point.toEntity(projectId))
        }
    }

    override suspend fun deletePoint(point: GeoPoint) {
        val projectId = SessionManager.getCurrentProjectIdValue()
        if (projectId != null) {
            pointDao.delete(point.toEntity(projectId))
        }
    }
}
