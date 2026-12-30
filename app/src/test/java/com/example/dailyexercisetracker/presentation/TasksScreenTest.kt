package com.example.dailyexercisetracker.presentation

import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.usecase.DeleteDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveDailyTasksUseCase
import com.example.dailyexercisetracker.domain.usecase.SaveDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.SetDailyTaskCompletedUseCase
import com.example.dailyexercisetracker.domain.usecase.TaskTitleError
import com.example.dailyexercisetracker.presentation.task.TaskEditorState
import com.example.dailyexercisetracker.presentation.task.TaskTitleField
import com.example.dailyexercisetracker.presentation.task.TasksEvent
import com.example.dailyexercisetracker.presentation.task.TasksScreen
import com.example.dailyexercisetracker.presentation.task.TasksViewModel
import com.example.dailyexercisetracker.presentation.theme.ExerciseTrackerTheme
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.FakeTaskRepository
import com.example.dailyexercisetracker.testutil.FakeTaskRow
import com.example.dailyexercisetracker.testutil.TODAY
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// The add/edit dialog is not opened: text fields inside a dialog never become idle under Robolectric.
// Its field is tested alone here, and its behaviour in TasksViewModelTest.
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class TasksScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val dates = FakeDateProvider()
    private val repository = FakeTaskRepository()

    private fun show(vararg titles: String) {
        repository.rows.value = titles.mapIndexed { index, title -> FakeTaskRow(DailyTask(index + 1L, title, false), TODAY) }
        val viewModel = TasksViewModel(
            ObserveDailyTasksUseCase(dates, repository),
            SaveDailyTaskUseCase(repository),
            SetDailyTaskCompletedUseCase(repository),
            DeleteDailyTaskUseCase(repository),
        )
        compose.setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ExerciseTrackerTheme(darkTheme = false) { TasksScreen(state, viewModel::onEvent) }
        }
    }

    private fun titles() = repository.titlesOn(TODAY)

    @Test
    fun tasksDoNotRepeatOnTheNextDay() {
        show("Read", "Stretch")
        compose.onNodeWithContentDescription("Mark Read completed").performClick().assertIsOn()
        compose.onNodeWithText("1 of 2 done").assertExists()

        dates.date.value = TODAY.plusDays(1)
        compose.onNodeWithText("No tasks yet").assertExists()
        compose.onNodeWithText("Read").assertDoesNotExist()

        compose.onNodeWithContentDescription("Previous day").performClick()
        compose.onNodeWithContentDescription("Mark Read completed").assertIsOn()
        compose.onNodeWithContentDescription("Mark Stretch completed").assertIsOff()

        compose.onNodeWithText("Go to today").performClick()
        compose.onNodeWithText("No tasks yet").assertExists()
    }

    @Test
    fun deletingAsksFirst() {
        show("Read", "Stretch")
        compose.onNodeWithContentDescription("Delete Read").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("Read", "Stretch"), titles())

        compose.onNodeWithContentDescription("Delete Read").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(listOf("Stretch"), titles())
    }

    @Test
    fun emptyListShowsAHint() {
        show()
        compose.onNodeWithText("No tasks yet").assertExists()
    }

    @Test
    fun titleFieldReportsTypingAndShowsErrors() {
        val events = mutableListOf<TasksEvent>()
        compose.setContent {
            ExerciseTrackerTheme(darkTheme = false) {
                TaskTitleField(TaskEditorState(null, "", TODAY, TaskTitleError.EMPTY)) { events += it }
            }
        }
        compose.onNodeWithText("Enter a task").assertExists()

        compose.onNode(hasSetTextAction()).performTextInput("Read")

        assertEquals(TasksEvent.TitleChanged("Read"), events.first())
    }
}
