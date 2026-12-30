package com.example.dailyexercisetracker.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.dailyexercisetracker.data.local.dao.DailyExerciseProgressDao
import com.example.dailyexercisetracker.data.local.dao.DailyTaskDao
import com.example.dailyexercisetracker.data.local.dao.ExerciseDao
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.data.local.database.MIGRATION_3_4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(MIGRATION_3_4)
            .build()

    @Provides
    fun provideExerciseDao(database: AppDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideProgressDao(database: AppDatabase): DailyExerciseProgressDao =
        database.dailyExerciseProgressDao()

    @Provides
    fun provideTaskDao(database: AppDatabase): DailyTaskDao = database.dailyTaskDao()

    @Provides
    @Singleton
    fun providePreferences(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
}
