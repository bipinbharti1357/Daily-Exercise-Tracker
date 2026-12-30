package com.example.dailyexercisetracker.presentation

import androidx.lifecycle.SavedStateHandle
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import com.example.dailyexercisetracker.domain.usecase.AdjustProgressUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveMonthHistoryUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveTodayWorkoutUseCase
import com.example.dailyexercisetracker.domain.usecase.PrepareDayUseCase
import com.example.dailyexercisetracker.domain.usecase.ResetTodayUseCase
import com.example.dailyexercisetracker.domain.usecase.SetCompletedUseCase
import com.example.dailyexercisetracker.presentation.dashboard.DashboardEvent
import com.example.dailyexercisetracker.presentation.dashboard.DashboardUiState
import com.example.dailyexercisetracker.presentation.dashboard.DashboardViewModel
import com.example.dailyexercisetracker.presentation.exercise.ExerciseDetailsEvent
import com.example.dailyexercisetracker.presentation.exercise.ExerciseDetailsUiState
import com.example.dailyexercisetracker.presentation.exercise.ExerciseDetailsViewModel
import com.example.dailyexercisetracker.presentation.history.HistoryEvent
import com.example.dailyexercisetracker.presentation.history.HistoryViewModel
import com.example.dailyexercisetracker.presentation.navigation.EXERCISE_ID_ARG
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.MainDispatcherRule
import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.progress
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProgressViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val dates = FakeDateProvider()
    private val stored = MutableStateFlow(DailyWorkout(TODAY, listOf(progress(1, 30), progress(2, 50))))
    private val historyRepository = mockk<WorkoutHistoryRepository> {
        every { observeWorkout(any()) } returns stored
    }
    private val progressRepository = mockk<ProgressRepository>(relaxUnitFun = true) {
        coEvery { updateCompletedCount(any(), any(), any()) } answers {
            val id = firstArg<Long>()
            val transform = thirdArg<(ExerciseProgress) -> Int>()
            stored.update { workout ->
                workout.copy(
                    exercises = workout.exercises.map {
                        if (it.exerciseId == id) it.copy(completedCount = transform(it)) else it
                    },
                )
            }
        }
    }
    private val observeToday = ObserveTodayWorkoutUseCase(
        dates,
        PrepareDayUseCase(mockk(relaxUnitFun = true), progressRepository),
        historyRepository,
    )
    private val adjust = AdjustProgressUseCase(progressRepository)
    private val setCompleted = SetCompletedUseCase(progressRepository)

    private fun dashboard() =
        DashboardViewModel(observeToday, adjust, setCompleted, ResetTodayUseCase(dates, progressRepository))

    private fun details(id: Long) =
        ExerciseDetailsViewModel(SavedStateHandle(mapOf(EXERCISE_ID_ARG to id)), observeToday, adjust, setCompleted)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
    }

    @Test
    fun `dashboard starts loading, then shows today`() = runTest {
        val viewModel = dashboard()
        assertEquals(DashboardUiState(), viewModel.uiState.value)

        collect(viewModel.uiState)

        val workout = viewModel.uiState.value.workout!!
        assertEquals(TODAY, workout.date)
        assertEquals(1, workout.completedExercises)
        assertEquals(80, workout.percentage)
    }

    @Test
    fun `dashboard events update the state`() = runTest {
        val viewModel = dashboard()
        collect(viewModel.uiState)
        fun count() = viewModel.uiState.value.workout!!.exercises.first().completedCount

        viewModel.onEvent(DashboardEvent.Adjust(1, 1))
        assertEquals(31, count())
        viewModel.onEvent(DashboardEvent.Adjust(1, -1))
        assertEquals(30, count())
        viewModel.onEvent(DashboardEvent.SetCompleted(1, true))
        assertEquals(50, count())
        assertEquals(100, viewModel.uiState.value.workout!!.percentage)
    }

    @Test
    fun `dashboard reset clears today`() = runTest {
        val viewModel = dashboard()
        collect(viewModel.uiState)

        viewModel.onEvent(DashboardEvent.ResetToday)

        coVerify { progressRepository.resetDay(TODAY) }
    }

    @Test
    fun `details follow a single exercise`() = runTest {
        val viewModel = details(1)
        collect(viewModel.uiState)

        viewModel.onEvent(ExerciseDetailsEvent.Adjust(10))

        val content = viewModel.uiState.value as ExerciseDetailsUiState.Content
        assertEquals(40, content.exercise.completedCount)
        assertEquals(10, content.exercise.remainingCount)
        assertEquals(80, content.exercise.percentage)
    }

    @Test
    fun `details of a removed exercise are unavailable`() = runTest {
        val viewModel = details(99)
        collect(viewModel.uiState)

        assertEquals(ExerciseDetailsUiState.Unavailable, viewModel.uiState.value)
    }

    @Test
    fun `history loads the month of the selected date`() = runTest {
        val february = LocalDate.of(2026, 2, 3)
        every { historyRepository.observeWorkouts(any(), any()) } answers {
            val from = firstArg<LocalDate>()
            val day = if (from.monthValue == 2) february else TODAY
            flowOf(listOf(DailyWorkout(day, listOf(progress(1, 50)))))
        }
        val viewModel = HistoryViewModel(dates, ObserveMonthHistoryUseCase(historyRepository))
        collect(viewModel.uiState)
        assertEquals(100, viewModel.uiState.value.selectedWorkout?.percentage)
        assertFalse(viewModel.uiState.value.canGoToNextMonth)

        viewModel.onEvent(HistoryEvent.MonthChanged(-1))
        assertEquals(YearMonth.of(2026, 2), viewModel.uiState.value.month)
        assertNull(viewModel.uiState.value.selectedWorkout)
        assertTrue(viewModel.uiState.value.canGoToNextMonth)

        viewModel.onEvent(HistoryEvent.DateSelected(february))
        assertEquals(february, viewModel.uiState.value.selectedWorkout?.date)
    }

    @Test
    fun `history never selects a future date`() = runTest {
        every { historyRepository.observeWorkouts(any(), any()) } returns flowOf(emptyList())
        val viewModel = HistoryViewModel(dates, ObserveMonthHistoryUseCase(historyRepository))
        collect(viewModel.uiState)

        viewModel.onEvent(HistoryEvent.DateSelected(LocalDate.of(2026, 2, 20)))
        viewModel.onEvent(HistoryEvent.MonthChanged(1))

        assertEquals(TODAY, viewModel.uiState.value.selectedDate)
    }
}
