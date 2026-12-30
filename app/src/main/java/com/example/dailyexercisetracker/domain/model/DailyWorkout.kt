package com.example.dailyexercisetracker.domain.model

import java.time.LocalDate

/** Everything that counted towards a single day's workout. */
data class DailyWorkout(
    val date: LocalDate,
    val exercises: List<ExerciseProgress>,
) {
    val totalExercises: Int get() = exercises.size
    val completedExercises: Int get() = exercises.count { it.isCompleted }
    val pendingExercises: Int get() = totalExercises - completedExercises

    /**
     * Average of each exercise's own completion. Raw counts are not summed because the
     * exercises use different units (reps, seconds, minutes).
     */
    val fraction: Float
        get() = if (exercises.isEmpty()) 0f else exercises.map { it.fraction }.average().toFloat()

    /** Rounded down, so 100 is only reported when every exercise is complete. */
    val percentage: Int
        get() = when {
            exercises.isEmpty() -> 0
            pendingExercises == 0 -> 100
            else -> (fraction * 100 + ROUNDING_TOLERANCE).toInt().coerceAtMost(99)
        }

    /** Counts summed per unit, in the order the units first appear. */
    val totals: List<UnitTotal>
        get() = exercises.groupBy { it.type }.map { (type, items) ->
            UnitTotal(type, items.sumOf { it.completedCount }, items.sumOf { it.targetCount })
        }

    private companion object {
        const val ROUNDING_TOLERANCE = 0.001f
    }
}

data class UnitTotal(val type: ExerciseType, val completedCount: Int, val targetCount: Int)
