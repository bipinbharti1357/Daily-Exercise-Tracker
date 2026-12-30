package com.example.dailyexercisetracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A to-do item for a single day; unlike exercises, tasks do not repeat. */
@Entity(tableName = "daily_tasks", indices = [Index(value = ["date"])])
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** ISO-8601 local date (yyyy-MM-dd). */
    val date: String,
    val isCompleted: Boolean = false,
)
