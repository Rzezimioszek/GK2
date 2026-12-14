package com.wordpress.swiateklukasz.gk2.core.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.wordpress.swiateklukasz.gk2.core.data.local.GK2Database
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Każda wersja schematu musi się migrować do bieżącej bez utraty danych. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), GK2Database::class.java)

    @Test
    fun `migracja 1 do 2 zachowuje projekty i dodaje punkty oraz obliczenia`() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO projects (id, name, angleUnit, precision, createdAt, updatedAt) " +
                    "VALUES (7, 'Stary projekt', 'DEG', 4, 100, 200)",
            )
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT name, angleUnit, precision FROM projects WHERE id = 7").use { c ->
                c.moveToFirst()
                assertEquals("Stary projekt", c.getString(0))
                assertEquals("DEG", c.getString(1))
                assertEquals(4, c.getInt(2))
            }
            db.execSQL(
                "INSERT INTO points (projectId, name, x, y, h, code, isControl, origin, createdAt, updatedAt) " +
                    "VALUES (7, '1', 1.0, 2.0, NULL, NULL, 0, 'MANUAL', 1, 1)",
            )
            db.query("SELECT COUNT(*) FROM points").use { c ->
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
            }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
