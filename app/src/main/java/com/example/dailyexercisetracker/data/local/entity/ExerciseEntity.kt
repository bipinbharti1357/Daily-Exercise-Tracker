package com.example.dailyexercisetracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCount: Int,
    val exerciseType: String,
    val displayOrder: Int,
    val isActive: Boolean,
    /** Deleted exercises keep their row so that past workouts can still show them. */
    val isDeleted: Boolean = false,
    /** File name of the photo in app storage, or null. */
    val imageName: String? = null,
)
