package com.example.dailyexercisetracker.presentation.task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.model.DailyTaskList
import com.example.dailyexercisetracker.domain.usecase.DeleteDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveDailyTasksUseCase
import com.example.dailyexercisetracker.domain.usecase.SaveDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.SetDailyTaskCompletedUseCase
import com.example.dailyexercisetracker.domain.usecase.TaskTitleError
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskEditorState(
    /** Null when creating a new task. */
    val id: Long?,
    val title: String,
    /** The day a new task is added to. */
    val date: LocalDate,
    val error: TaskTitleError? = null,
    val isSaving: Boolean = false,
)

data class TasksUiState(
    /** Null until the first load finishes. */
    val list: DailyTaskList? = null,
    /** Non-null while the add/edit dialog is open. */
    val editor: TaskEditorState? = null,
    /** Non-null while asking the user to confirm a deletion. */
    val pendingDelete: DailyTask? = null,
)

sealed interface TasksEvent {
    /** Moves [offset] days forward, or back when negative. */
    data class DayChanged(val offset: Long) : TasksEvent
    data object TodayClicked : TasksEvent
    data object AddClicked : TasksEvent
    data class EditClicked(val task: DailyTask) : TasksEvent
    data class TitleChanged(val title: String) : TasksEvent
    data object SaveClicked : TasksEvent
    data class CompletedChanged(val id: Long, val completed: Boolean) : TasksEvent
    data class DeleteClicked(val task: DailyTask) : TasksEvent
    data object DeleteConfirmed : TasksEvent
    data object DialogDismissed : TasksEvent
}

@HiltViewModel
class TasksViewModel @Inject constructor(
    observeTasks: ObserveDailyTasksUseCase,
    private val saveTask: SaveDailyTaskUseCase,
    private val setCompleted: SetDailyTaskCompletedUseCase,
    private val deleteTask: DeleteDailyTaskUseCase,
) : ViewModel() {

    /** Null follows the current day, including past midnight. */
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val editor = MutableStateFlow<TaskEditorState?>(null)
    private val pendingDelete = MutableStateFlow<DailyTask?>(null)

    val uiState: StateFlow<TasksUiState> =
        combine(observeTasks(selectedDate), editor, pendingDelete, ::TasksUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun onEvent(event: TasksEvent) {
        when (event) {
            is TasksEvent.DayChanged -> changeDay(event.offset)
            TasksEvent.TodayClicked -> selectedDate.value = null
            TasksEvent.AddClicked -> openEditor(null, "")
            is TasksEvent.EditClicked -> openEditor(event.task.id, event.task.title)
            is TasksEvent.TitleChanged -> editor.update { it?.copy(title = event.title, error = null) }
            TasksEvent.SaveClicked -> save()
            is TasksEvent.CompletedChanged ->
                viewModelScope.launch { setCompleted(event.id, event.completed) }
            is TasksEvent.DeleteClicked -> pendingDelete.value = event.task
            TasksEvent.DeleteConfirmed -> confirmDelete()
            TasksEvent.DialogDismissed -> {
                editor.value = null
                pendingDelete.value = null
            }
        }
    }

    private fun changeDay(offset: Long) {
        // The selection is read first, as the list on screen lags behind quick repeated taps.
        val current = selectedDate.value ?: uiState.value.list?.date ?: return
        selectedDate.value = current.plusDays(offset)
    }

    private fun openEditor(id: Long?, title: String) {
        // Remembers the day, so a task written across midnight stays on the day it was meant for.
        val date = uiState.value.list?.date ?: return
        editor.value = TaskEditorState(id, title, date)
    }

    private fun save() {
        val current = editor.value ?: return
        // A double tap must not add the task twice.
        if (current.isSaving) return
        editor.value = current.copy(isSaving = true)
        viewModelScope.launch {
            val error = saveTask(current.id, current.title, current.date)
            if (error == null) {
                editor.value = null
            } else {
                editor.update { it?.copy(error = error, isSaving = false) }
            }
        }
    }

    private fun confirmDelete() {
        val task = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch { deleteTask(task.id) }
    }
}
