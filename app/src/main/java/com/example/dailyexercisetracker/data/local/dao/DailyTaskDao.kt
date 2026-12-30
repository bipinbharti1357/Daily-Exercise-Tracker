package com.example.dailyexercisetracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dailyexercisetracker.data.local.entity.DailyTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyTaskDao {
    @Query("SELECT * FROM daily_tasks WHERE date = :date ORDER BY id")
    fun observeTasks(date: String): Flow<List<DailyTaskEntity>>

    @Insert
    suspend fun insert(task: DailyTaskEntity): Long

    @Query("UPDATE daily_tasks SET title = :title WHERE id = :id")
    suspend fun rename(id: Long, title: String)

    @Query("UPDATE daily_tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun delete(id: Long)
}
