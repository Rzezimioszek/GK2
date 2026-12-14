package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.wordpress.swiateklukasz.gk2.core.data.model.Project
import com.wordpress.swiateklukasz.gk2.core.geodesy.AngleUnit

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val angleUnit: String = AngleUnit.GRAD.name,
    val precision: Int = 3,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun ProjectEntity.toModel() = Project(
    id = id,
    name = name,
    angleUnit = AngleUnit.entries.firstOrNull { it.name == angleUnit } ?: AngleUnit.GRAD,
    precision = precision,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
