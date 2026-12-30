package com.example.dailyexercisetracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.dailyexercisetracker.data.local.entity.DailyExerciseProgressEntity
import com.example.dailyexercisetracker.data.local.entity.ProgressWithExercise
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyExerciseProgressDao {
    /** Dates are inclusive ISO-8601 strings. Pass the same date twice for a single day. */
    @Query(
        """
        SELECT p.*, e.name AS name, e.imageName AS imageName
        FROM daily_exercise_progress p
        INNER JOIN exercises e ON e.id = p.exerciseId
        WHERE p.date BETWEEN :from AND :to AND p.isCounted = 1
        ORDER BY p.date, e.displayOrder, e.id
        """,
    )
    fun observeBetween(from: String, to: String): Flow<List<ProgressWithExercise>>

    @Query(
        """
        SELECT p.*, e.name AS name, e.imageName AS imageName
        FROM daily_exercise_progress p
        INNER JOIN exercises e ON e.id = p.exerciseId
        WHERE p.exerciseId = :exerciseId AND p.date = :date
        """,
    )
    suspend fun getProgress(exerciseId: Long, date: String): ProgressWithExercise?

    @Query("SELECT * FROM daily_exercise_progress WHERE date = :date")
    suspend fun getForDate(date: String): List<DailyExerciseProgressEntity>

    @Insert
    suspend fun insertAll(progress: List<DailyExerciseProgressEntity>)

    @Update
    suspend fun update(progress: DailyExerciseProgressEntity)

    @Update
    suspend fun updateAll(progress: List<DailyExerciseProgressEntity>)

    @Query("UPDATE daily_exercise_progress SET completedCount = 0, isCompleted = 0 WHERE date = :date")
    suspend fun resetDate(date: String)
}
