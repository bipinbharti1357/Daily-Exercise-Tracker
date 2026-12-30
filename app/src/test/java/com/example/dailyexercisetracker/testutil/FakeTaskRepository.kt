package com.example.dailyexercisetracker.testutil

import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.repository.DailyTaskRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

data class FakeTaskRow(val task: DailyTask, val date: LocalDate)

class FakeTaskRepository : DailyTaskRepository {
    val rows = MutableStateFlow(emptyList<FakeTaskRow>())

    fun titlesOn(date: LocalDate) = rows.value.filter { it.date == date }.map { it.task.title }

    override fun observeTasks(date: LocalDate): Flow<List<DailyTask>> =
        rows.map { list -> list.filter { it.date == date }.map { it.task } }

    override suspend fun addTask(title: String, date: LocalDate) =
        rows.update { it + FakeTaskRow(DailyTask(it.size + 1L, title, false), date) }

    override suspend fun renameTask(id: Long, title: String) = edit(id) { it.copy(title = title) }

    override suspend fun setCompleted(id: Long, completed: Boolean) =
        edit(id) { it.copy(isCompleted = completed) }

    override suspend fun deleteTask(id: Long) =
        rows.update { list -> list.filter { it.task.id != id } }

    private fun edit(id: Long, change: (DailyTask) -> DailyTask) = rows.update { list ->
        list.map { if (it.task.id == id) it.copy(task = change(it.task)) else it }
    }
}
