package com.example.dailyexercisetracker.presentation

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.repository.WorkoutHistoryRepository
import com.example.dailyexercisetracker.domain.usecase.ObserveWorkoutStatsUseCase
import com.example.dailyexercisetracker.presentation.history.HistoryScreen
import com.example.dailyexercisetracker.presentation.history.HistoryUiState
import com.example.dailyexercisetracker.presentation.history.StatsContent
import com.example.dailyexercisetracker.presentation.history.StatsViewModel
import com.example.dailyexercisetracker.presentation.theme.ExerciseTrackerTheme
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.progress
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Drives the graph together with its real ViewModel. TODAY is Tuesday 10 March 2026. */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, qualifiers = "en-rGB-w411dp-h891dp")
class StatsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val workouts = listOf(
        workout(TODAY, 40),
        workout(TODAY.minusDays(1), 50),
        workout(LocalDate.of(2026, 2, 5), 25),
        workout(LocalDate.of(2025, 6, 1), 50),
    )

    private fun workout(date: LocalDate, completed: Int) =
        DailyWorkout(date, listOf(progress(completed = completed)))

    @Before
    fun openGraph() {
        val repository = mockk<WorkoutHistoryRepository> {
            every { observeWorkouts(any(), any()) } answers {
                flowOf(workouts.filter { it.date in firstArg<LocalDate>()..secondArg<LocalDate>() })
            }
        }
        val viewModel = StatsViewModel(FakeDateProvider(), ObserveWorkoutStatsUseCase(repository))
        compose.setContent {
            ExerciseTrackerTheme(darkTheme = false) {
                HistoryScreen(HistoryUiState(TODAY, TODAY), onEvent = {}) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    StatsContent(state, viewModel::onEvent)
                }
            }
        }
        compose.onNodeWithText("Graph").performClick()
    }

    @Test
    fun weekShowsTheAverageAndTappedBars() {
        compose.onNodeWithText("9 Mar – 15 Mar 2026").assertExists()
        compose.onNodeWithText("90%").assertExists()

        compose.onNodeWithContentDescription("Tue, 10 Mar 2026, 80% completed").performClick()
        compose.onNodeWithText("Tue, 10 Mar 2026, 80% completed").assertExists()

        compose.onNodeWithContentDescription("Wed, 11 Mar 2026, no workout recorded").performClick()
        compose.onNodeWithText("Wed, 11 Mar 2026, no workout recorded").assertExists()
    }

    @Test
    fun monthAndYearCanBeBrowsedButNotIntoTheFuture() {
        compose.onNodeWithText("Month").performClick()
        compose.onNodeWithText("March 2026").assertExists()
        compose.onNodeWithContentDescription("Next period").assertIsNotEnabled()

        compose.onNodeWithContentDescription("Previous period").performClick()
        compose.onNodeWithText("February 2026").assertExists()
        compose.onNodeWithContentDescription("Next period").assertIsEnabled()

        compose.onNodeWithText("Year").performClick()
        compose.onNodeWithContentDescription("February 2026, average 50% completed").assertExists()
        compose.onNodeWithContentDescription("Previous period").performClick()
        compose.onNodeWithText("2025").assertExists()
        compose.onNodeWithContentDescription("June 2025, average 100% completed").assertExists()
    }

    @Test
    fun anEmptyPeriodSaysSo() {
        compose.onNodeWithContentDescription("Previous period").performClick()
        compose.onNodeWithText("No workouts recorded in this period").assertExists()
    }
}
