package com.example.dailyexercisetracker.data.repository

import com.example.dailyexercisetracker.data.local.dao.DailyExerciseProgressDao
import com.example.dailyexercisetracker.data.local.dao.ExerciseDao
import com.example.dailyexercisetracker.data.local.entity.DailyExerciseProgressEntity
import java.time.LocalDate
import javax.inject.Inject

/**
 * Brings one day's progress rows in line with the current exercise list: adds missing rows, copies
 * changed targets, and hides disabled exercises without losing their count.
 *
 * Must be called inside a transaction. Only ever pass the current day, as this rewrites targets.
 */
class DailyProgressSynchronizer @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val progressDao: DailyExerciseProgressDao,
) {
    suspend fun sync(date: LocalDate) {
        val existing = progressDao.getForDate(date.toString()).associateBy { it.exerciseId }
        val missing = mutableListOf<DailyExerciseProgressEntity>()
        val changed = mutableListOf<DailyExerciseProgressEntity>()

        exerciseDao.getAllIncludingDeleted().forEach { exercise ->
            val isCounted = exercise.isActive && !exercise.isDeleted
            val current = existing[exercise.id]
            if (current == null) {
                if (isCounted) {
                    missing += DailyExerciseProgressEntity(
                        exerciseId = exercise.id,
                        date = date.toString(),
                        completedCount = 0,
                        isCompleted = false,
                        targetCount = exercise.targetCount,
                        exerciseType = exercise.exerciseType,
                    )
                }
            } else {
                val completed = current.completedCount.coerceAtMost(exercise.targetCount)
                val updated = current.copy(
                    completedCount = completed,
                    isCompleted = completed >= exercise.targetCount,
                    targetCount = exercise.targetCount,
                    exerciseType = exercise.exerciseType,
                    isCounted = isCounted,
                )
                if (updated != current) changed += updated
            }
        }
        if (missing.isNotEmpty()) progressDao.insertAll(missing)
        if (changed.isNotEmpty()) progressDao.updateAll(changed)
    }
}
