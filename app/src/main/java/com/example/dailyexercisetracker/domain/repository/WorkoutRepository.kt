package com.example.dailyexercisetracker.domain.repository

import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Reads recorded workouts. */
interface WorkoutHistoryRepository {
    fun observeWorkout(date: LocalDate): Flow<DailyWorkout>

    /** Recorded days between [from] and [to], both inclusive. Days without records are omitted. */
    fun observeWorkouts(from: LocalDate, to: LocalDate): Flow<List<DailyWorkout>>
}

/** Changes the progress of a day. */
interface ProgressRepository {
    /** Makes sure every active exercise has a record for [date]. Safe to call repeatedly. */
    suspend fun prepareDay(date: LocalDate)

    /** Atomically replaces the completed count with the result of [transform]. */
    suspend fun updateCompletedCount(
        exerciseId: Long,
        date: LocalDate,
        transform: (ExerciseProgress) -> Int,
    )

    suspend fun resetDay(date: LocalDate)
}
