package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Encja reprezentująca projekt w systemie.
 * Projekt grupuje powiązane ze sobą punkty geodezyjne i obliczenia.
 *
 * @property id Unikalny identyfikator projektu (generowany automatycznie).
 * @property name Nazwa projektu.
 * @property description Opcjonalny opis projektu.
 * @property createdAt Znacznik czasu utworzenia projektu (w milisekundach).
 * @property lastModifiedAt Znacznik czasu ostatniej modyfikacji projektu (w milisekundach).
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    /** Nazwa projektu. */
    val name: String,
    
    /** Opcjonalny opis projektu. */
    val description: String?,
    
    /** Znacznik czasu utworzenia projektu. */
    val createdAt: Long,
    
    /** Znacznik czasu ostatniej modyfikacji projektu. */
    val lastModifiedAt: Long
)
