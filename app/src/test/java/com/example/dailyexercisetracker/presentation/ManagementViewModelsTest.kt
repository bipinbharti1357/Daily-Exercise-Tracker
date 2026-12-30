package com.example.dailyexercisetracker.presentation

import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.DEFAULT_EXERCISES
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.domain.repository.ExerciseImageRepository
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import com.example.dailyexercisetracker.domain.repository.ProgressRepository
import com.example.dailyexercisetracker.domain.repository.ReminderScheduler
import com.example.dailyexercisetracker.domain.repository.SettingsRepository
import com.example.dailyexercisetracker.domain.usecase.DeleteExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.MoveExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.NameError
import com.example.dailyexercisetracker.domain.usecase.ObserveExercisesUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveSettingsUseCase
import com.example.dailyexercisetracker.domain.usecase.RemoveUnusedImagesUseCase
import com.example.dailyexercisetracker.domain.usecase.ResetTodayUseCase
import com.example.dailyexercisetracker.domain.usecase.RestoreDefaultExercisesUseCase
import com.example.dailyexercisetracker.domain.usecase.SaveExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.SetExerciseActiveUseCase
import com.example.dailyexercisetracker.domain.usecase.SetReminderUseCase
import com.example.dailyexercisetracker.domain.usecase.SetThemeModeUseCase
import com.example.dailyexercisetracker.domain.usecase.TargetError
import com.example.dailyexercisetracker.presentation.exercise.ExercisesEvent
import com.example.dailyexercisetracker.presentation.exercise.ExercisesViewModel
import com.example.dailyexercisetracker.presentation.settings.SettingsEvent
import com.example.dailyexercisetracker.presentation.settings.SettingsMessage
import com.example.dailyexercisetracker.presentation.settings.SettingsViewModel
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.MainDispatcherRule
import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.exercise
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ManagementViewModelsTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val list = listOf(exercise(1, "Stick"), exercise(2, "Plank"))
    private val exerciseRepository = mockk<ExerciseRepository>(relaxUnitFun = true) {
        every { observeExercises() } returns MutableStateFlow(list)
        coEvery { getExercises() } returns list
    }
    private val images = mockk<ExerciseImageRepository>(relaxUnitFun = true)
    private val removeUnusedImages = RemoveUnusedImagesUseCase(exerciseRepository, images)
    private val progressRepository = mockk<ProgressRepository>(relaxUnitFun = true)
    private val settings = MutableStateFlow(AppSettings())
    private val settingsRepository = mockk<SettingsRepository>(relaxUnitFun = true) {
        every { settings } returns this@ManagementViewModelsTest.settings
    }
    private val scheduler = mockk<ReminderScheduler>(relaxUnitFun = true)

    private fun exercisesViewModel() = ExercisesViewModel(
        ObserveExercisesUseCase(exerciseRepository),
        SaveExerciseUseCase(exerciseRepository, images, removeUnusedImages),
        DeleteExerciseUseCase(exerciseRepository, removeUnusedImages),
        SetExerciseActiveUseCase(exerciseRepository),
        MoveExerciseUseCase(exerciseRepository),
    )

    private fun settingsViewModel() = SettingsViewModel(
        ObserveSettingsUseCase(settingsRepository),
        SetThemeModeUseCase(settingsRepository),
        SetReminderUseCase(settingsRepository, scheduler),
        ResetTodayUseCase(FakeDateProvider(), progressRepository),
        RestoreDefaultExercisesUseCase(exerciseRepository, removeUnusedImages),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
    }

    @Test
    fun `saving a valid exercise closes the editor`() = runTest {
        val viewModel = exercisesViewModel()
        collect(viewModel.uiState)

        viewModel.onEvent(ExercisesEvent.AddClicked)
        viewModel.onEvent(ExercisesEvent.NameChanged("Burpees"))
        viewModel.onEvent(ExercisesEvent.TargetChanged("15"))
        viewModel.onEvent(ExercisesEvent.TypeChanged(ExerciseType.MINUTES))
        viewModel.onEvent(ExercisesEvent.SaveClicked)

        coVerify { exerciseRepository.addExercise("Burpees", 15, ExerciseType.MINUTES, null) }
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun `invalid input shows errors that clear while typing`() = runTest {
        val viewModel = exercisesViewModel()
        collect(viewModel.uiState)
        viewModel.onEvent(ExercisesEvent.AddClicked)

        viewModel.onEvent(ExercisesEvent.SaveClicked)
        assertEquals(NameError.EMPTY, viewModel.uiState.value.editor?.nameError)
        assertEquals(TargetError.NOT_A_NUMBER, viewModel.uiState.value.editor?.targetError)

        viewModel.onEvent(ExercisesEvent.NameChanged("B"))
        assertNull(viewModel.uiState.value.editor?.nameError)
        assertEquals(false, viewModel.uiState.value.editor?.isSaving)
    }

    @Test
    fun `double tapping save adds only once`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { exerciseRepository.addExercise(any(), any(), any(), any()) } coAnswers { gate.await() }
        val viewModel = exercisesViewModel()
        collect(viewModel.uiState)
        viewModel.onEvent(ExercisesEvent.AddClicked)
        viewModel.onEvent(ExercisesEvent.NameChanged("Burpees"))
        viewModel.onEvent(ExercisesEvent.TargetChanged("15"))

        viewModel.onEvent(ExercisesEvent.SaveClicked)
        viewModel.onEvent(ExercisesEvent.SaveClicked)
        gate.complete(Unit)

        coVerify(exactly = 1) { exerciseRepository.addExercise(any(), any(), any(), any()) }
    }

    @Test
    fun `delete waits for confirmation`() = runTest {
        val viewModel = exercisesViewModel()
        collect(viewModel.uiState)

        viewModel.onEvent(ExercisesEvent.DeleteClicked(list[0]))
        assertEquals(list[0], viewModel.uiState.value.pendingDelete)
        viewModel.onEvent(ExercisesEvent.DialogDismissed)
        viewModel.onEvent(ExercisesEvent.DeleteConfirmed)
        coVerify(exactly = 0) { exerciseRepository.deleteExercise(any()) }

        viewModel.onEvent(ExercisesEvent.DeleteClicked(list[0]))
        viewModel.onEvent(ExercisesEvent.DeleteConfirmed)
        coVerify(exactly = 1) { exerciseRepository.deleteExercise(1) }
        assertNull(viewModel.uiState.value.pendingDelete)
    }

    @Test
    fun `theme and reminder changes are stored`() = runTest {
        val viewModel = settingsViewModel()
        collect(viewModel.uiState)

        viewModel.onEvent(SettingsEvent.ThemeSelected(ThemeMode.DARK))
        viewModel.onEvent(SettingsEvent.ReminderToggled(true))

        coVerify { settingsRepository.setThemeMode(ThemeMode.DARK) }
        coVerify { settingsRepository.setReminder(true, LocalTime.of(19, 0)) }
        verify { scheduler.schedule(LocalTime.of(19, 0)) }
    }

    @Test
    fun `reset and restore report success once`() = runTest {
        val viewModel = settingsViewModel()
        collect(viewModel.uiState)

        viewModel.onEvent(SettingsEvent.ResetToday)
        coVerify { progressRepository.resetDay(TODAY) }
        assertEquals(SettingsMessage.RESET_DONE, viewModel.uiState.value.message)

        viewModel.onEvent(SettingsEvent.MessageShown)
        assertNull(viewModel.uiState.value.message)

        viewModel.onEvent(SettingsEvent.RestoreDefaults)
        coVerify { exerciseRepository.restoreDefaults(DEFAULT_EXERCISES) }
        assertEquals(SettingsMessage.RESTORE_DONE, viewModel.uiState.value.message)
    }

    @Test
    fun `unreadable photo keeps the editor open until another is chosen`() = runTest {
        coEvery { images.import("content://broken") } returns null
        val viewModel = exercisesViewModel()
        collect(viewModel.uiState)
        viewModel.onEvent(ExercisesEvent.EditClicked(list[0]))

        viewModel.onEvent(ExercisesEvent.ImagePicked("content://broken"))
        viewModel.onEvent(ExercisesEvent.SaveClicked)
        assertEquals(true, viewModel.uiState.value.editor?.imageUnreadable)

        viewModel.onEvent(ExercisesEvent.ImageRemoved)
        assertEquals(false, viewModel.uiState.value.editor?.imageUnreadable)
        viewModel.onEvent(ExercisesEvent.SaveClicked)
        assertNull(viewModel.uiState.value.editor)
    }
}
