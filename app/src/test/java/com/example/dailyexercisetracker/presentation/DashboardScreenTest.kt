package com.example.dailyexercisetracker.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.presentation.dashboard.DashboardEvent
import com.example.dailyexercisetracker.presentation.dashboard.DashboardScreen
import com.example.dailyexercisetracker.presentation.dashboard.DashboardUiState
import com.example.dailyexercisetracker.presentation.theme.ExerciseTrackerTheme
import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.progress
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class DashboardScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var workout by mutableStateOf(
        DailyWorkout(TODAY, listOf(progress(1, 0, name = "Stick"), progress(2, 49, name = "Side Stick"))),
    )
    private val clicked = mutableListOf<Long>()

    /** Shows the screen with a minimal stand-in for the ViewModel. */
    private fun show() = compose.setContent {
        ExerciseTrackerTheme(darkTheme = false) {
            DashboardScreen(
                state = DashboardUiState(workout),
                onEvent = ::handle,
                onExerciseClick = { clicked += it },
                onManageExercises = {},
            )
        }
    }

    private fun handle(event: DashboardEvent) {
        workout = workout.copy(
            exercises = workout.exercises.map {
                when {
                    event is DashboardEvent.Adjust && event.exerciseId == it.exerciseId ->
                        it.copy(completedCount = it.completedCount + event.delta)
                    event is DashboardEvent.SetCompleted && event.exerciseId == it.exerciseId ->
                        it.copy(completedCount = if (event.completed) it.targetCount else 0)
                    event is DashboardEvent.ResetToday -> it.copy(completedCount = 0)
                    else -> it
                }
            },
        )
    }

    private fun assertShown(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertExists()
    }

    @Test
    fun plusAndMinusChangeTheCount() {
        show()
        compose.onNodeWithContentDescription("Decrease Stick").assertIsNotEnabled()

        compose.onNodeWithContentDescription("Increase Stick").performClick().performClick()
        assertShown("2 / 50 reps")

        compose.onNodeWithContentDescription("Decrease Stick").performClick()
        assertShown("1 / 50 reps")
    }

    @Test
    fun holdingPlusAddsFive() {
        show()
        compose.onNodeWithContentDescription("Increase Stick").performTouchInput { longClick() }
        assertShown("5 / 50 reps")
    }

    @Test
    fun reachingTheTargetMarksTheExerciseCompleted() {
        show()
        compose.onNodeWithContentDescription("Mark Side Stick completed").assertIsOff()

        compose.onNodeWithContentDescription("Increase Side Stick").performClick()

        compose.onNodeWithContentDescription("Mark Side Stick completed").assertIsOn()
        compose.onNodeWithContentDescription("Increase Side Stick").assertDoesNotExist()
    }

    @Test
    fun checkboxTogglesCompletion() {
        show()
        compose.onNodeWithContentDescription("Mark Stick completed").performClick().assertIsOn()
        assertShown("50 / 50 reps")
        compose.onNodeWithContentDescription("Mark Stick completed").performClick().assertIsOff()
        assertShown("0 / 50 reps")
    }

    @Test
    fun resetAsksFirst() {
        show()
        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertShown("49 / 50 reps")
    }

    @Test
    fun tappingACardOpensItsDetails() {
        show()
        compose.onNodeWithText("Stick").performClick()
        assertEquals(listOf(1L), clicked)
    }

    @Test
    fun emptyListOffersToManageExercises() {
        workout = DailyWorkout(TODAY, emptyList())
        show()
        compose.onNodeWithText("Manage exercises").assertExists()
    }
}
