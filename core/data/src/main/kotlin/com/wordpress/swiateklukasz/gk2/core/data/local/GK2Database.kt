package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Baza aplikacji. Każda zmiana schematu = podbicie wersji + migracja + test migracji
 * (`MigrationTest`). Bez fallbackToDestructiveMigration — dane z terenu nie mogą znikać po aktualizacji.
 *
 * Historia: 1 — projekty; 2 — punkty i obliczenia (tylko nowe tabele, więc migracja automatyczna).
 */
@Database(
    entities = [ProjectEntity::class, PointEntity::class, CalculationEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class GK2Database : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun pointDao(): PointDao
    abstract fun calculationDao(): CalculationDao
}
