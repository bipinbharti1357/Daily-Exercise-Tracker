package com.example.dailyexercisetracker.domain.repository

import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.ThemeMode
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReminder(enabled: Boolean, time: LocalTime)
}
