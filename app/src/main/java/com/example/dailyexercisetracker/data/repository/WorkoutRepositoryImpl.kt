package com.example.dailyexercisetracker.data.repository

import androidx.room.withTransaction
import com.example.dailyexercisetracker.data.local.dao.DailyExerciseProgressDao
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.data.mapper.toDomain
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class WorkoutRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val progressDao: DailyExerciseProgressDao,
    private val synchronizer: DailyProgressSynchronizer,
) : WorkoutHistoryRepository, ProgressRepository {

    override fun observeWorkout(date: LocalDate): Flow<DailyWorkout> =
        observeWorkouts(date, date).map { it.firstOrNull() ?: DailyWorkout(date, emptyList()) }

    override fun observeWorkouts(from: LocalDate, to: LocalDate): Flow<List<DailyWorkout>> =
        progressDao.observeBetween(from.toString(), to.toString())
            .map { rows ->
                rows.groupBy { it.progress.date }.map { (date, dayRows) ->
                    DailyWorkout(LocalDate.parse(date), dayRows.map { it.toDomain() })
                }
            }
            .distinctUntilChanged()

    override suspend fun prepareDay(date: LocalDate) =
        database.withTransaction { synchronizer.sync(date) }

    override suspend fun updateCompletedCount(
        exerciseId: Long,
        date: LocalDate,
        transform: (ExerciseProgress) -> Int,
    ) = database.withTransaction {
        val row = progressDao.getProgress(exerciseId, date.toString()) ?: return@withTransaction
        val completed = transform(row.toDomain())
        progressDao.update(
            row.progress.copy(
                completedCount = completed,
                isCompleted = completed >= row.progress.targetCount,
            ),
        )
    }

    override suspend fun resetDay(date: LocalDate) = progressDao.resetDate(date.toString())
}
