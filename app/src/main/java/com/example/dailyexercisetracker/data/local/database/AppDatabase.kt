package com.example.dailyexercisetracker.data.local.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.dailyexercisetracker.data.local.dao.DailyExerciseProgressDao
import com.example.dailyexercisetracker.data.local.dao.DailyTaskDao
import com.example.dailyexercisetracker.data.local.dao.ExerciseDao
import com.example.dailyexercisetracker.data.local.entity.DailyExerciseProgressEntity
import com.example.dailyexercisetracker.data.local.entity.DailyTaskEntity
import com.example.dailyexercisetracker.data.local.entity.ExerciseEntity

@Database(
    entities = [ExerciseEntity::class, DailyExerciseProgressEntity::class, DailyTaskEntity::class],
    version = 4,
    exportSchema = true,
    // 2 adds exercises.imageName; 3 adds the daily_tasks table. See also MIGRATION_3_4.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun dailyExerciseProgressDao(): DailyExerciseProgressDao
    abstract fun dailyTaskDao(): DailyTaskDao

    companion object {
        const val NAME = "daily_exercise_tracker.db"
    }
}
