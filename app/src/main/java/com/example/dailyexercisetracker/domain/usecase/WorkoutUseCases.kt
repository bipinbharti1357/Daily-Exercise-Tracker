package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.DEFAULT_EXERCISES
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.StatsPeriod
import com.example.dailyexercisetracker.domain.model.WorkoutStats
import com.example.dailyexercisetracker.domain.repository.DateProvider
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** Seeds the default list on first launch and creates the day's empty records. */
class PrepareDayUseCase @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(date: LocalDate) {
        exerciseRepository.initializeIfFirstLaunch(DEFAULT_EXERCISES)
        progressRepository.prepareDay(date)
    }
}

/** Today's workout; switches to a fresh one when the date changes while the app is open. */
class ObserveTodayWorkoutUseCase @Inject constructor(
    private val dateProvider: DateProvider,
    private val prepareDay: PrepareDayUseCase,
    private val workoutRepository: WorkoutHistoryRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<DailyWorkout> =
        dateProvider.observeToday().distinctUntilChanged().flatMapLatest { date ->
            flow {
                prepareDay(date)
                emitAll(workoutRepository.observeWorkout(date))
            }
        }
}

class ObserveMonthHistoryUseCase @Inject constructor(
    private val workoutRepository: WorkoutHistoryRepository,
) {
    operator fun invoke(month: YearMonth): Flow<Map<LocalDate, DailyWorkout>> =
        workoutRepository.observeWorkouts(month.atDay(1), month.atEndOfMonth())
            .map { workouts -> workouts.associateBy { it.date } }
}

/** Completion statistics of the [StatsPeriod] that starts on the given day. */
class ObserveWorkoutStatsUseCase @Inject constructor(
    private val workoutRepository: WorkoutHistoryRepository,
) {
    operator fun invoke(period: StatsPeriod, from: LocalDate): Flow<WorkoutStats> =
        workoutRepository.observeWorkouts(from, period.shift(from, 1).minusDays(1))
            .map { WorkoutStats.create(period, from, it) }
}

/** Adds [delta] (which may be negative), keeping the count between zero and the target. */
class AdjustProgressUseCase @Inject constructor(
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(exerciseId: Long, date: LocalDate, delta: Int) =
        progressRepository.updateCompletedCount(exerciseId, date) { progress ->
            (progress.completedCount + delta).coerceIn(0, progress.targetCount)
        }
}

/** Marks an exercise as fully done, or clears it. */
class SetCompletedUseCase @Inject constructor(
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke(exerciseId: Long, date: LocalDate, completed: Boolean) =
        progressRepository.updateCompletedCount(exerciseId, date) { progress ->
            if (completed) progress.targetCount else 0
        }
}

class ResetTodayUseCase @Inject constructor(
    private val dateProvider: DateProvider,
    private val progressRepository: ProgressRepository,
) {
    suspend operator fun invoke() = progressRepository.resetDay(dateProvider.today())
}
