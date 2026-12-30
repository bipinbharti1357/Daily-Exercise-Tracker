package com.example.dailyexercisetracker.domain.model

import java.time.LocalDate

/** A to-do item for one day. */
data class DailyTask(val id: Long, val title: String, val isCompleted: Boolean)

/** The to-do list of [date]. */
data class DailyTaskList(val date: LocalDate, val today: LocalDate, val tasks: List<DailyTask>) {
    val isToday: Boolean get() = date == today
    val completedCount: Int get() = tasks.count { it.isCompleted }
}
