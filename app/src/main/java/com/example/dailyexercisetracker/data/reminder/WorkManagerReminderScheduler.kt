package com.example.dailyexercisetracker.data.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.dailyexercisetracker.domain.repository.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

class WorkManagerReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReminderScheduler {

    override fun schedule(time: LocalTime) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(Duration.ofDays(1))
            .setInitialDelay(delayUntilNext(time, ZonedDateTime.now()))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        )
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "daily_workout_reminder"
    }
}

/** Time from [now] until the next occurrence of [time] on the wall clock. */
internal fun delayUntilNext(time: LocalTime, now: ZonedDateTime): Duration {
    val todayAtTime = now.toLocalDate().atTime(time).atZone(now.zone)
    val next = if (todayAtTime.isAfter(now)) {
        todayAtTime
    } else {
        now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
    }
    return Duration.between(now, next)
}
