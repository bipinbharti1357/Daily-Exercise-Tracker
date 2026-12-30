package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.repository.ReminderScheduler
import com.example.dailyexercisetracker.domain.repository.SettingsRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalTime
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SettingsUseCasesTest {
    private val time = LocalTime.of(7, 30)
    private val scheduler = mockk<ReminderScheduler>(relaxUnitFun = true)
    private val repository = mockk<SettingsRepository>(relaxUnitFun = true)

    @Test
    fun `enabling stores the preference and schedules`() = runTest {
        SetReminderUseCase(repository, scheduler)(true, time)

        coVerify { repository.setReminder(true, time) }
        verify { scheduler.schedule(time) }
    }

    @Test
    fun `disabling cancels`() = runTest {
        SetReminderUseCase(repository, scheduler)(false, time)

        verify { scheduler.cancel() }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun `refresh only schedules an enabled reminder`() = runTest {
        every { repository.settings } returns flowOf(AppSettings(reminderEnabled = false))
        RefreshReminderUseCase(repository, scheduler)()
        verify(exactly = 0) { scheduler.schedule(any()) }

        every { repository.settings } returns flowOf(AppSettings(reminderEnabled = true, reminderTime = time))
        RefreshReminderUseCase(repository, scheduler)()
        verify { scheduler.schedule(time) }
    }
}
