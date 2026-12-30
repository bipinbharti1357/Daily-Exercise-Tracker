package com.example.dailyexercisetracker.domain.model

import java.time.LocalTime

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false,
    val reminderTime: LocalTime = LocalTime.of(19, 0),
)
