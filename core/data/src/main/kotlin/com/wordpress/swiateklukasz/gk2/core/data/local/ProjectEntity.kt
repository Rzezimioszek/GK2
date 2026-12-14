package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit
import com.wordpress.swiateklukasz.gk2.core.geodesy.CoordinateSystem

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val angleUnit: String = AngleUnit.GRAD.name,
    val precision: Int = 3,
    /** Kod EPSG układu współrzędnych (2176–2180); null — układ lokalny. Dodane w wersji 3 bazy. */
    val coordinateSystemEpsg: Int? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun ProjectEntity.toModel() = Project(
    id = id,
    name = name,
    angleUnit = AngleUnit.entries.firstOrNull { it.name == angleUnit } ?: AngleUnit.GRAD,
    precision = precision,
    coordinateSystem = coordinateSystemEpsg?.let(CoordinateSystem::fromEpsg),
    createdAt = createdAt,
    updatedAt = updatedAt,
)
