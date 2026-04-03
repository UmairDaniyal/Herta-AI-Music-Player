package com.herta.app.di

import android.content.Context
import androidx.room.Room
import com.herta.app.data.local.HertaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HertaDatabase {
        return Room.databaseBuilder(
            context,
            HertaDatabase::class.java,
            "herta_database"
        ).build()
    }
}
