package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val coordinateSystem: String = "PL2000",
    val angleUnit: String = "GRAD",
    val precision: Int = 3
)
