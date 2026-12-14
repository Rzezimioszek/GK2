package com.wordpress.swiateklukasz.gk2.core.data.di

import android.content.Context
import androidx.room.Room
import com.wordpress.swiateklukasz.gk2.core.data.local.GK2Database
import com.wordpress.swiateklukasz.gk2.core.data.local.ProjectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GK2Database =
        // Nowa nazwa pliku — stara baza "geokalk_database" z wersji alpha nie jest migrowana.
        Room.databaseBuilder(context, GK2Database::class.java, "gk2.db").build()

    @Provides
    fun provideProjectDao(db: GK2Database): ProjectDao = db.projectDao()
}
