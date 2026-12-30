package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.DEFAULT_EXERCISES
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.progress
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressUseCasesTest {
    private val progressRepository = mockk<ProgressRepository>(relaxUnitFun = true)

    /** Runs the captured transform against [current] and returns the count it produced. */
    private suspend fun resultFor(current: ExerciseProgress, action: suspend () -> Unit): Int {
        var result = -1
        coEvery { progressRepository.updateCompletedCount(any(), any(), any()) } answers {
            result = thirdArg<(ExerciseProgress) -> Int>()(current)
        }
        action()
        return result
    }

    @Test
    fun `adjust adds and subtracts`() = runTest {
        val adjust = AdjustProgressUseCase(progressRepository)

        assertEquals(31, resultFor(progress(completed = 30)) { adjust(1, TODAY, 1) })
        assertEquals(25, resultFor(progress(completed = 30)) { adjust(1, TODAY, -5) })
        coVerify { progressRepository.updateCompletedCount(1, TODAY, any()) }
    }

    @Test
    fun `adjust stays between zero and the target`() = runTest {
        val adjust = AdjustProgressUseCase(progressRepository)

        assertEquals(50, resultFor(progress(completed = 48)) { adjust(1, TODAY, 5) })
        assertEquals(0, resultFor(progress(completed = 0)) { adjust(1, TODAY, -1) })
    }

    @Test
    fun `set completed fills or clears the count`() = runTest {
        val setCompleted = SetCompletedUseCase(progressRepository)

        assertEquals(50, resultFor(progress(completed = 30)) { setCompleted(1, TODAY, true) })
        assertEquals(0, resultFor(progress(completed = 50)) { setCompleted(1, TODAY, false) })
    }

    @Test
    fun `reset only touches today`() = runTest {
        ResetTodayUseCase(FakeDateProvider(), progressRepository)()

        coVerify(exactly = 1) { progressRepository.resetDay(any()) }
        coVerify { progressRepository.resetDay(TODAY) }
    }

    @Test
    fun `preparing a day seeds defaults first`() = runTest {
        val exerciseRepository = mockk<ExerciseRepository>(relaxUnitFun = true)

        PrepareDayUseCase(exerciseRepository, progressRepository)(TODAY)

        coVerifyOrder {
            exerciseRepository.initializeIfFirstLaunch(DEFAULT_EXERCISES)
            progressRepository.prepareDay(TODAY)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `today's workout switches when the date changes`() = runTest {
        val dates = FakeDateProvider()
        val history = mockk<WorkoutHistoryRepository>()
        every { history.observeWorkout(any()) } answers {
            flowOf(DailyWorkout(firstArg<LocalDate>(), emptyList()))
        }
        val prepareDay = PrepareDayUseCase(mockk(relaxUnitFun = true), progressRepository)
        val emitted = mutableListOf<DailyWorkout>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ObserveTodayWorkoutUseCase(dates, prepareDay, history)().toList(emitted)
        }

        dates.date.value = TODAY.plusDays(1)

        assertEquals(listOf(TODAY, TODAY.plusDays(1)), emitted.map { it.date })
        coVerify { progressRepository.prepareDay(TODAY.plusDays(1)) }
    }
}
