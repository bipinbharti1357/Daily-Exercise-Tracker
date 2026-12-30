package com.example.dailyexercisetracker.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.ThemeMode
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun startsWithDefaultsAndStoresChanges() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        }
        val repository = SettingsRepositoryImpl(dataStore)
        assertEquals(AppSettings(), repository.settings.first())

        repository.setThemeMode(ThemeMode.DARK)
        repository.setReminder(true, LocalTime.of(6, 45))

        assertEquals(AppSettings(ThemeMode.DARK, true, LocalTime.of(6, 45)), repository.settings.first())
    }
}
