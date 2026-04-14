package com.wordpress.swiateklukasz.gk2.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Główna klasa bazy danych Room dla aplikacji.
 * Definiuje listę encji, wersję bazy oraz udostępnia interfejsy DAO.
 *
 * @property PointEntity Rejestracja encji punktów.
 */
@Database(
    entities = [PointEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /**
     * Zwraca interfejs DAO do operacji na punktach.
     *
     * @return Instancja [PointDao].
     */
    abstract fun pointDao(): PointDao
}
