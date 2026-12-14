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
    entities = [PointEntity::class, ProjectEntity::class, CalculationHistoryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /**
     * Zwraca interfejs DAO do operacji na punktach.
     */
    abstract fun pointDao(): PointDao

    /**
     * Zwraca interfejs DAO do operacji na projektach.
     */
    abstract fun projectDao(): ProjectDao

    /**
     * Zwraca interfejs DAO do operacji na historii obliczeń.
     */
    abstract fun calculationHistoryDao(): CalculationHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "geokalk_database"
                )
                .fallbackToDestructiveMigration() // Dla celów deweloperskich
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
