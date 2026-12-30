package com.example.dailyexercisetracker.domain.model

data class ExerciseTemplate(val name: String, val targetCount: Int, val type: ExerciseType)

val DEFAULT_EXERCISES: List<ExerciseTemplate> = listOf(
    ExerciseTemplate("Stick", 50, ExerciseType.REPS),
    ExerciseTemplate("Side Stick", 50, ExerciseType.REPS),
    ExerciseTemplate("Upper Stick", 50, ExerciseType.REPS),
    ExerciseTemplate("Plank", 10, ExerciseType.SECONDS),
    ExerciseTemplate("Push-ups", 20, ExerciseType.REPS),
    ExerciseTemplate("Squats", 20, ExerciseType.REPS),
    ExerciseTemplate("Jumping Jacks", 30, ExerciseType.REPS),
    ExerciseTemplate("Stretching", 10, ExerciseType.MINUTES),
    ExerciseTemplate("Walk", 45, ExerciseType.MINUTES),
)
