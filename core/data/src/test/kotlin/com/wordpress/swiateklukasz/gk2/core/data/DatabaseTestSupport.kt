package com.wordpress.swiateklukasz.gk2.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wordpress.swiateklukasz.gk2.core.data.local.GK2Database

/** Baza w pamięci + kontrolowany zegar. */
class TestDatabase {
    var time = 1_000L
    val clock = Clock { time }
    val db: GK2Database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        GK2Database::class.java,
    ).allowMainThreadQueries().build()

    fun close() = db.close()
}
