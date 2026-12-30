package com.example.dailyexercisetracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.domain.usecase.ObserveSettingsUseCase
import com.example.dailyexercisetracker.domain.usecase.RefreshReminderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    refreshReminder: RefreshReminderUseCase,
) : ViewModel() {

    /** Null until the stored theme is known, so the app never flashes the wrong one. */
    val themeMode: StateFlow<ThemeMode?> = observeSettings()
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch { refreshReminder() }
    }
}
