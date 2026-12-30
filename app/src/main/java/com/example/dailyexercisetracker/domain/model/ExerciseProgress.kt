package com.example.dailyexercisetracker.domain.model

/** One exercise on one day. [targetCount] and [type] are the values that applied on that day. */
data class ExerciseProgress(
    val exerciseId: Long,
    val name: String,
    val type: ExerciseType,
    val targetCount: Int,
    val completedCount: Int,
    val imageName: String? = null,
) {
    val isCompleted: Boolean get() = completedCount >= targetCount
    val remainingCount: Int get() = (targetCount - completedCount).coerceAtLeast(0)
    val fraction: Float
        get() = if (targetCount <= 0) 0f else (completedCount.toFloat() / targetCount).coerceIn(0f, 1f)
    val percentage: Int
        get() = if (targetCount <= 0) 0 else (completedCount * 100L / targetCount).toInt().coerceIn(0, 100)
}
