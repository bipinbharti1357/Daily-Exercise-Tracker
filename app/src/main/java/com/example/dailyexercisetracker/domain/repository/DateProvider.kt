package com.example.dailyexercisetracker.domain.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface DateProvider {
    fun today(): LocalDate

    /** Emits the current date, and again whenever it changes. */
    fun observeToday(): Flow<LocalDate>
}
