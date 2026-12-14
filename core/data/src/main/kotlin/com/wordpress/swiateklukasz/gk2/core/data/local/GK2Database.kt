package com.wordpress.swiateklukasz.gk2.core.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Baza aplikacji. Każda zmiana schematu = podbicie wersji + migracja + test migracji
 * (`MigrationTest`). Bez fallbackToDestructiveMigration — dane z terenu nie mogą znikać po aktualizacji.
 *
 * Historia: 1 — projekty; 2 — punkty i obliczenia (nowe tabele); 3 — układ współrzędnych projektu
 * (nowa kolumna z NULL). Wszystkie migracje automatyczne, bo tylko dodają.
 */
@Database(
    entities = [ProjectEntity::class, PointEntity::class, CalculationEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class GK2Database : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun pointDao(): PointDao
    abstract fun calculationDao(): CalculationDao
}
