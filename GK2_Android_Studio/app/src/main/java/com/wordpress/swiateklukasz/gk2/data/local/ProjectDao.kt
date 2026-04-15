package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Interfejs DAO (Data Access Object) dla operacji na tabeli "projects".
 */
@Dao
interface ProjectDao {

    /**
     * Pobiera wszystkie projekty posortowane według daty ostatniej modyfikacji (od najnowszych).
     *
     * @return Strumień Flow zawierający listę wszystkich projektów.
     */
    @Query("SELECT * FROM projects ORDER BY lastModifiedAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    /**
     * Dodaje nowy projekt do bazy danych.
     *
     * @param project Encja projektu do zapisania.
     * @return ID nowo utworzonego projektu.
     */
    @Insert
    suspend fun insert(project: ProjectEntity): @JvmSuppressWildcards Long

    /**
     * Usuwa podany projekt z bazy danych.
     *
     * @param project Encja projektu do usunięcia.
     */
    @Delete
    suspend fun delete(project: ProjectEntity): @JvmSuppressWildcards Int
}
