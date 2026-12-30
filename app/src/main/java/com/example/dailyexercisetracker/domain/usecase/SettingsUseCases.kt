package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.domain.repository.ReminderScheduler
import com.example.dailyexercisetracker.domain.repository.SettingsRepository
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ObserveSettingsUseCase @Inject constructor(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.settings
}

class SetThemeModeUseCase @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = repository.setThemeMode(mode)
}

class SetReminderUseCase @Inject constructor(
    private val repository: SettingsRepository,
    private val scheduler: ReminderScheduler,
) {
    suspend operator fun invoke(enabled: Boolean, time: LocalTime) {
        repository.setReminder(enabled, time)
        if (enabled) scheduler.schedule(time) else scheduler.cancel()
    }
}

/** Re-aligns the reminder with the wall clock after time zone or daylight saving changes. */
class RefreshReminderUseCase @Inject constructor(
    private val repository: SettingsRepository,
    private val scheduler: ReminderScheduler,
) {
    suspend operator fun invoke() {
        val settings = repository.settings.first()
        if (settings.reminderEnabled) scheduler.schedule(settings.reminderTime)
    }
}
