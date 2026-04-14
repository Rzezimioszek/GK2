package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint

/**
 * Encja bazy danych Room reprezentująca punkt geodezyjny.
 * Odwzorowuje model domenowy [GeoPoint] na strukturę tabeli "points".
 *
 * @property id Unikalny identyfikator punktu (Klucz Główny).
 * @property name Nazwa własna punktu.
 * @property x Współrzędna na osi Północ (North) - EPSG:2180.
 * @property y Współrzędna na osi Wschód (East) - EPSG:2180.
 * @property z Wysokość punktu (domyślnie 0.0).
 */
@Entity(tableName = "points")
data class PointEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val x: Double,
    val y: Double,
    val z: Double
)

/**
 * Mapuje encję bazy danych [PointEntity] na model domenowy [GeoPoint].
 */
fun PointEntity.toDomain(): GeoPoint {
    return GeoPoint(
        id = this.id,
        name = this.name,
        x = this.x,
        y = this.y,
        z = this.z
    )
}

/**
 * Mapuje model domenowy [GeoPoint] na encję bazy danych [PointEntity].
 */
fun GeoPoint.toEntity(): PointEntity {
    return PointEntity(
        id = this.id,
        name = this.name,
        x = this.x,
        y = this.y,
        z = this.z
    )
}
