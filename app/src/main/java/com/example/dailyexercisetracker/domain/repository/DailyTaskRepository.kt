package com.example.dailyexercisetracker.domain.repository

import com.example.dailyexercisetracker.domain.model.DailyTask
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DailyTaskRepository {
    /** The tasks that belong to [date]. */
    fun observeTasks(date: LocalDate): Flow<List<DailyTask>>

    suspend fun addTask(title: String, date: LocalDate)
    suspend fun renameTask(id: Long, title: String)
    suspend fun setCompleted(id: Long, completed: Boolean)
    suspend fun deleteTask(id: Long)
}
