package com.example.dailyexercisetracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.dailyexercisetracker.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY displayOrder, id")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isDeleted = 0 ORDER BY displayOrder, id")
    suspend fun getExercises(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises ORDER BY displayOrder, id")
    suspend fun getAllIncludingDeleted(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id AND isDeleted = 0")
    suspend fun getExercise(id: Long): ExerciseEntity?

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    @Update
    suspend fun updateAll(exercises: List<ExerciseEntity>)
}
