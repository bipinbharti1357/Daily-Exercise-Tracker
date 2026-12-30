package com.example.dailyexercisetracker.di

import com.example.dailyexercisetracker.data.reminder.WorkManagerReminderScheduler
import com.example.dailyexercisetracker.data.repository.DailyTaskRepositoryImpl
import com.example.dailyexercisetracker.data.repository.ExerciseImageRepositoryImpl
import com.example.dailyexercisetracker.data.repository.ExerciseRepositoryImpl
import com.example.dailyexercisetracker.data.repository.SettingsRepositoryImpl
import com.example.dailyexercisetracker.data.repository.WorkoutRepositoryImpl
import com.example.dailyexercisetracker.domain.repository.DailyTaskRepository
import com.example.dailyexercisetracker.domain.repository.DateProvider
import com.example.dailyexercisetracker.domain.repository.ExerciseImageRepository
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.ReminderScheduler
import com.example.dailyexercisetracker.domain.repository.SettingsRepository
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import com.example.dailyexercisetracker.utils.SystemDateProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Use cases and ViewModels need no module: Hilt builds them from their @Inject constructors. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    abstract fun bindWorkoutHistoryRepository(impl: WorkoutRepositoryImpl): WorkoutHistoryRepository

    @Binds
    abstract fun bindProgressRepository(impl: WorkoutRepositoryImpl): ProgressRepository

    @Binds
    abstract fun bindExerciseImageRepository(impl: ExerciseImageRepositoryImpl): ExerciseImageRepository

    @Binds
    abstract fun bindDailyTaskRepository(impl: DailyTaskRepositoryImpl): DailyTaskRepository

    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler

    @Binds
    abstract fun bindDateProvider(impl: SystemDateProvider): DateProvider
}
