package com.example.dailyexercisetracker.data.mapper

import com.example.dailyexercisetracker.data.local.entity.DailyTaskEntity
import com.example.dailyexercisetracker.data.local.entity.ExerciseEntity
import com.example.dailyexercisetracker.data.local.entity.ProgressWithExercise
import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.model.ExerciseType

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    targetCount = targetCount,
    type = exerciseType.toExerciseType(),
    displayOrder = displayOrder,
    isActive = isActive,
    imageName = imageName,
)

fun ProgressWithExercise.toDomain() = ExerciseProgress(
    exerciseId = progress.exerciseId,
    name = name,
    type = progress.exerciseType.toExerciseType(),
    targetCount = progress.targetCount,
    completedCount = progress.completedCount,
    imageName = imageName,
)

fun DailyTaskEntity.toDomain() = DailyTask(id = id, title = title, isCompleted = isCompleted)

private fun String.toExerciseType(): ExerciseType =
    ExerciseType.entries.firstOrNull { it.name == this } ?: ExerciseType.REPS
