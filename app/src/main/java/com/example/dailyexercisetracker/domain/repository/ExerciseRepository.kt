package com.example.dailyexercisetracker.domain.repository

import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseTemplate
import com.example.dailyexercisetracker.domain.model.ExerciseType
import kotlinx.coroutines.flow.Flow

/** The user's configurable exercise list. Changes also apply to today's workout, never to past days. */
interface ExerciseRepository {
    fun observeExercises(): Flow<List<Exercise>>
    suspend fun getExercises(): List<Exercise>
    suspend fun addExercise(name: String, targetCount: Int, type: ExerciseType, imageName: String?)
    suspend fun updateExercise(
        id: Long,
        name: String,
        targetCount: Int,
        type: ExerciseType,
        imageName: String?,
    )
    suspend fun setActive(id: Long, isActive: Boolean)
    suspend fun deleteExercise(id: Long)

    /** Persists the given order; ids that are not in the list keep their relative order at the end. */
    suspend fun reorder(orderedIds: List<Long>)

    /** Inserts [defaults] only when no exercise has ever been stored. */
    suspend fun initializeIfFirstLaunch(defaults: List<ExerciseTemplate>)

    /** Makes [defaults] the current list, keeping history and matching exercises' progress. */
    suspend fun restoreDefaults(defaults: List<ExerciseTemplate>)
}
