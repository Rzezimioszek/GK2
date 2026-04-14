package com.wordpress.swiateklukasz.gk2.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint

@Entity(tableName = "geo_points")
data class GeoPointEntity(
    @PrimaryKey val id: String,
    val x: Double,
    val y: Double,
    val z: Double,
    val name: String
)

/**
 * Konwertuje encję bazy danych na model domenowy.
 */
fun GeoPointEntity.toDomain(): GeoPoint {
    return GeoPoint(
        x = x,
        y = y,
        z = z,
        id = id,
        name = name
    )
}

/**
 * Konwertuje model domenowy na encję bazy danych.
 */
fun GeoPoint.toEntity(): GeoPointEntity {
    return GeoPointEntity(
        id = id,
        x = x,
        y = y,
        z = z,
        name = name
    )
}
