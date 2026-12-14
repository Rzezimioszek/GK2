package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Zapis obliczenia: typ, wejście i wynik jako JSON (patrz `CalculationJson`).
 * [formatVersion] pozwala później migrować sam format JSON bez zmiany schematu bazy.
 */
@Entity(
    tableName = "calculations",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId", "createdAt"])],
)
data class CalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val type: String,
    val title: String,
    val inputJson: String,
    val outputJson: String,
    val formatVersion: Int,
    val createdAt: Long,
)
