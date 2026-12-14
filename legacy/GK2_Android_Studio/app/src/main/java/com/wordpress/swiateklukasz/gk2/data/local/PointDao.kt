package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Interfejs DAO (Data Access Object) dla operacji na tabeli "points".
 * Zawiera metody dostępu do danych dla encji [PointEntity].
 */
@Dao
interface PointDao {

    /**
     * Dodaje nowy punkt lub aktualizuje istniejący (na podstawie ID).
     *
     * @param point Encja punktu do zapisania.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(point: PointEntity): Long

    /**
     * Wstawia listę punktów w ramach jednej transakcji.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<PointEntity>)

    /**
     * Usuwa podany punkt z bazy danych.
     *
     * @param point Encja punktu do usunięcia.
     */
    @Delete
    suspend fun delete(point: PointEntity): Int

    /**
     * Pobiera wszystkie punkty zapisane w bazie danych.
     * Zwraca reaktywny strumień danych [Flow].
     *
     * @return Lista wszystkich punktów w postaci Flow.
     */
    @Query("SELECT * FROM points")
    fun getAllPoints(): Flow<List<PointEntity>>

    /**
     * Pobiera wszystkie punkty przypisane do konkretnego projektu.
     */
    @Query("SELECT * FROM points WHERE projectId = :projectId")
    fun getPointsForProject(projectId: Long): Flow<List<PointEntity>>

    @Query("SELECT * FROM points WHERE projectId = :projectId")
    suspend fun getPointsForProjectOnce(projectId: Long): List<PointEntity>

    @Query("SELECT * FROM points WHERE id = :id")
    suspend fun getPointById(id: String): PointEntity?

    /**
     * Zwraca liczbę punktów przypisanych do danego projektu.
     *
     * @param projectId ID projektu.
     * @return Strumień Flow z liczbą punktów.
     */
    @Query("SELECT COUNT(*) FROM points WHERE projectId = :projectId")
    fun getPointsCountForProject(projectId: Long): Flow<Int>
}
