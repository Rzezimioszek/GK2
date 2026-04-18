package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val calculationType: String,
    val inputData: String,
    val resultSummary: String,
    val timestamp: Long = System.currentTimeMillis()
)
