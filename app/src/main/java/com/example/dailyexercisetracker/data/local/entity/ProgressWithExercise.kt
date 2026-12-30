package com.example.dailyexercisetracker.data.local.entity

import androidx.room.Embedded

data class ProgressWithExercise(
    @Embedded val progress: DailyExerciseProgressEntity,
    val name: String,
    val imageName: String?,
)
