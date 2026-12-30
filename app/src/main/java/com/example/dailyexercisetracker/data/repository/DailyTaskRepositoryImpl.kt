package com.example.dailyexercisetracker.data.repository

import com.example.dailyexercisetracker.data.local.dao.DailyTaskDao
import com.example.dailyexercisetracker.data.local.entity.DailyTaskEntity
import com.example.dailyexercisetracker.data.mapper.toDomain
import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.repository.DailyTaskRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DailyTaskRepositoryImpl @Inject constructor(
    private val taskDao: DailyTaskDao,
) : DailyTaskRepository {

    override fun observeTasks(date: LocalDate): Flow<List<DailyTask>> =
        taskDao.observeTasks(date.toString())
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun addTask(title: String, date: LocalDate) {
        taskDao.insert(DailyTaskEntity(title = title, date = date.toString()))
    }

    override suspend fun renameTask(id: Long, title: String) = taskDao.rename(id, title)

    override suspend fun setCompleted(id: Long, completed: Boolean) =
        taskDao.setCompleted(id, completed)

    override suspend fun deleteTask(id: Long) = taskDao.delete(id)
}
