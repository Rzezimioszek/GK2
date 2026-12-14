package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wordpress.swiateklukasz.gk2.core.data.model.Point
import com.wordpress.swiateklukasz.gk2.core.data.model.PointOrigin

@Entity(
    tableName = "points",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId", "name"], unique = true)],
)
data class PointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val x: Double,
    val y: Double,
    val h: Double?,
    val code: String?,
    val isControl: Boolean,
    val origin: String,
    val createdAt: Long,
    val updatedAt: Long,
)

internal fun PointEntity.toModel() = Point(
    id = id,
    projectId = projectId,
    name = name,
    x = x,
    y = y,
    h = h,
    code = code,
    isControl = isControl,
    origin = PointOrigin.entries.firstOrNull { it.name == origin } ?: PointOrigin.MANUAL,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
