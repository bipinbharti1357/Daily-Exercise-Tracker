package com.example.dailyexercisetracker.domain.repository

import java.time.LocalTime

interface ReminderScheduler {
    fun schedule(time: LocalTime)
    fun cancel()
}
