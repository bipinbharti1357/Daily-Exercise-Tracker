package com.example.dailyexercisetracker.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.AppSettings
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.domain.usecase.ObserveSettingsUseCase
import com.example.dailyexercisetracker.domain.usecase.ResetTodayUseCase
import com.example.dailyexercisetracker.domain.usecase.RestoreDefaultExercisesUseCase
import com.example.dailyexercisetracker.domain.usecase.SetReminderUseCase
import com.example.dailyexercisetracker.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SettingsMessage { RESET_DONE, RESTORE_DONE, PERMISSION_DENIED }

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    /** One-off message; the screen reports [SettingsEvent.MessageShown] after displaying it. */
    val message: SettingsMessage? = null,
)

sealed interface SettingsEvent {
    data class ThemeSelected(val mode: ThemeMode) : SettingsEvent
    data class ReminderToggled(val enabled: Boolean) : SettingsEvent
    data class ReminderTimeChanged(val time: LocalTime) : SettingsEvent
    data object NotificationPermissionDenied : SettingsEvent
    data object ResetToday : SettingsEvent
    data object RestoreDefaults : SettingsEvent
    data object MessageShown : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val setReminder: SetReminderUseCase,
    private val resetToday: ResetTodayUseCase,
    private val restoreDefaults: RestoreDefaultExercisesUseCase,
) : ViewModel() {

    private val message = MutableStateFlow<SettingsMessage?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(observeSettings(), message, ::SettingsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onEvent(event: SettingsEvent) {
        val settings = uiState.value.settings
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.ThemeSelected -> setThemeMode(event.mode)
                is SettingsEvent.ReminderToggled -> setReminder(event.enabled, settings.reminderTime)
                is SettingsEvent.ReminderTimeChanged -> setReminder(settings.reminderEnabled, event.time)
                SettingsEvent.NotificationPermissionDenied ->
                    message.value = SettingsMessage.PERMISSION_DENIED
                SettingsEvent.ResetToday -> {
                    resetToday()
                    message.value = SettingsMessage.RESET_DONE
                }
                SettingsEvent.RestoreDefaults -> {
                    restoreDefaults()
                    message.value = SettingsMessage.RESTORE_DONE
                }
                SettingsEvent.MessageShown -> message.value = null
            }
        }
    }
}
