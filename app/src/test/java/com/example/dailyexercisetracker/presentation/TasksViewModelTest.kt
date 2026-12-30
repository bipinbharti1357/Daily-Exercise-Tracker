package com.example.dailyexercisetracker.presentation

import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.usecase.DeleteDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveDailyTasksUseCase
import com.example.dailyexercisetracker.domain.usecase.SaveDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.SetDailyTaskCompletedUseCase
import com.example.dailyexercisetracker.domain.usecase.TaskTitleError
import com.example.dailyexercisetracker.presentation.task.TasksEvent
import com.example.dailyexercisetracker.presentation.task.TasksViewModel
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.FakeTaskRepository
import com.example.dailyexercisetracker.testutil.MainDispatcherRule
import com.example.dailyexercisetracker.testutil.TODAY
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TasksViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val dates = FakeDateProvider()
    private val repository = FakeTaskRepository()
    private val viewModel by lazy {
        TasksViewModel(
            ObserveDailyTasksUseCase(dates, repository),
            SaveDailyTaskUseCase(repository),
            SetDailyTaskCompletedUseCase(repository),
            DeleteDailyTaskUseCase(repository),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun save(title: String) {
        viewModel.onEvent(TasksEvent.TitleChanged(title))
        viewModel.onEvent(TasksEvent.SaveClicked)
    }

    private fun titles() = viewModel.uiState.value.list?.tasks?.map { it.title }

    @Test
    fun `adding trims the title and closes the editor`() = runTest {
        collectState()
        viewModel.onEvent(TasksEvent.AddClicked)
        save("  Drink water ")

        assertEquals(listOf("Drink water"), titles())
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun `new tasks go to the day on screen`() = runTest {
        collectState()
        viewModel.onEvent(TasksEvent.DayChanged(1))
        viewModel.onEvent(TasksEvent.DayChanged(1))
        viewModel.onEvent(TasksEvent.AddClicked)
        save("Pack")

        assertEquals(listOf("Pack"), repository.titlesOn(TODAY.plusDays(2)))
        viewModel.onEvent(TasksEvent.TodayClicked)
        assertEquals(emptyList<String>(), titles())
    }

    @Test
    fun `a task written across midnight stays on its day`() = runTest {
        collectState()
        viewModel.onEvent(TasksEvent.AddClicked)
        dates.date.value = TODAY.plusDays(1)
        save("Read")

        assertEquals(listOf("Read"), repository.titlesOn(TODAY))
    }

    @Test
    fun `renaming changes the existing task`() = runTest {
        collectState()
        repository.addTask("Read", TODAY)
        viewModel.onEvent(TasksEvent.EditClicked(DailyTask(1, "Read", false)))
        assertEquals("Read", viewModel.uiState.value.editor?.title)
        save("Read a book")

        assertEquals(listOf("Read a book"), titles())
    }

    @Test
    fun `invalid titles keep the editor open until corrected`() = runTest {
        collectState()
        viewModel.onEvent(TasksEvent.AddClicked)
        save("   ")
        assertEquals(TaskTitleError.EMPTY, viewModel.uiState.value.editor?.error)
        save("x".repeat(101))
        assertEquals(TaskTitleError.TOO_LONG, viewModel.uiState.value.editor?.error)
        assertEquals(emptyList<String>(), titles())

        save("x".repeat(100))
        assertEquals(1, titles()?.size)
        assertNull(viewModel.uiState.value.editor)
    }
}
