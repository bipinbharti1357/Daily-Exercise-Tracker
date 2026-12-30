package com.example.dailyexercisetracker.domain.model

enum class ExerciseType { REPS, SECONDS, MINUTES }

data class Exercise(
    val id: Long,
    val name: String,
    val targetCount: Int,
    val type: ExerciseType,
    val displayOrder: Int,
    val isActive: Boolean,
    /** Identifies the stored photo, or null when there is none. */
    val imageName: String? = null,
)
