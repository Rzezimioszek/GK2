package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Baza aplikacji. Każda zmiana schematu = podbicie wersji + migracja + test migracji.
 * Bez fallbackToDestructiveMigration — dane z terenu nie mogą znikać po aktualizacji.
 */
@Database(
    entities = [ProjectEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class GK2Database : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
