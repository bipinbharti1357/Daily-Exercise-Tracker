package com.example.dailyexercisetracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Progress for one exercise on one day.
 *
 * [targetCount], [exerciseType] and [isCounted] are copies of the exercise's settings on that day.
 * They stop being updated once the day is over, so editing an exercise never rewrites history.
 */
@Entity(
    tableName = "daily_exercise_progress",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["exerciseId", "date"], unique = true),
        Index(value = ["date"]),
    ],
)
data class DailyExerciseProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    /** ISO-8601 local date (yyyy-MM-dd), which also sorts chronologically. */
    val date: String,
    val completedCount: Int,
    val isCompleted: Boolean,
    val targetCount: Int,
    val exerciseType: String,
    /** False when the exercise was disabled or deleted that day. */
    val isCounted: Boolean = true,
)
