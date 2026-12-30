package com.example.dailyexercisetracker.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.dailyexercisetracker.domain.usecase.ObserveTodayWorkoutUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/** Reminds the user about today's workout, unless there is nothing left to do. */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val observeTodayWorkout: ObserveTodayWorkoutUseCase,
    private val notifier: ReminderNotifier,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pending = observeTodayWorkout().first().pendingExercises
        if (pending > 0) notifier.showReminder(pending)
        return Result.success()
    }
}
