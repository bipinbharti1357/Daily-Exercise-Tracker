package com.example.dailyexercisetracker.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.domain.repository.SettingsRepository
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        // An unreadable file falls back to defaults instead of crashing the app.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setReminder(enabled: Boolean, time: LocalTime) {
        dataStore.edit {
            it[REMINDER_ENABLED] = enabled
            it[REMINDER_MINUTE_OF_DAY] = time.hour * MINUTES_PER_HOUR + time.minute
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = ThemeMode.entries.firstOrNull { it.name == this[THEME_MODE] } ?: defaults.themeMode,
            reminderEnabled = this[REMINDER_ENABLED] ?: defaults.reminderEnabled,
            reminderTime = this[REMINDER_MINUTE_OF_DAY]
                ?.let { LocalTime.of(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) }
                ?: defaults.reminderTime,
        )
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE_OF_DAY = intPreferencesKey("reminder_minute_of_day")
    }
}
