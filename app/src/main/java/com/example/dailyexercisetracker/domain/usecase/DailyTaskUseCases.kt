package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.DailyTaskList
import com.example.dailyexercisetracker.domain.repository.DailyTaskRepository
import com.example.dailyexercisetracker.domain.repository.DateProvider
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** The to-do list of the selected day, or of the current day while the selection is null. */
class ObserveDailyTasksUseCase @Inject constructor(
    private val dateProvider: DateProvider,
    private val repository: DailyTaskRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(selectedDate: Flow<LocalDate?>): Flow<DailyTaskList> =
        combine(dateProvider.observeToday(), selectedDate) { today, selected -> today to (selected ?: today) }
            .distinctUntilChanged()
            .flatMapLatest { (today, date) ->
                repository.observeTasks(date).map { DailyTaskList(date, today, it) }
            }
}

enum class TaskTitleError { EMPTY, TOO_LONG }

/** Creates a task, or renames an existing one. Returns the problem when the title is invalid. */
class SaveDailyTaskUseCase @Inject constructor(private val repository: DailyTaskRepository) {
    /** [id] is null when creating a new task, which is then added to [date]. */
    suspend operator fun invoke(id: Long?, title: String, date: LocalDate): TaskTitleError? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return TaskTitleError.EMPTY
        if (trimmed.length > MAX_TITLE_LENGTH) return TaskTitleError.TOO_LONG
        if (id == null) repository.addTask(trimmed, date) else repository.renameTask(id, trimmed)
        return null
    }

    companion object {
        const val MAX_TITLE_LENGTH = 100
    }
}

class SetDailyTaskCompletedUseCase @Inject constructor(private val repository: DailyTaskRepository) {
    suspend operator fun invoke(id: Long, completed: Boolean) =
        repository.setCompleted(id, completed)
}

class DeleteDailyTaskUseCase @Inject constructor(private val repository: DailyTaskRepository) {
    suspend operator fun invoke(id: Long) = repository.deleteTask(id)
}
