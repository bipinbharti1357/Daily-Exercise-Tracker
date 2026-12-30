package com.example.dailyexercisetracker.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.usecase.AdjustProgressUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveTodayWorkoutUseCase
import com.example.dailyexercisetracker.domain.usecase.ResetTodayUseCase
import com.example.dailyexercisetracker.domain.usecase.SetCompletedUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [workout] is null until the first load finishes. */
data class DashboardUiState(val workout: DailyWorkout? = null)

sealed interface DashboardEvent {
    /** Adds [delta] to the exercise's count; use a negative value to decrement. */
    data class Adjust(val exerciseId: Long, val delta: Int) : DashboardEvent
    data class SetCompleted(val exerciseId: Long, val completed: Boolean) : DashboardEvent
    data object ResetToday : DashboardEvent
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeTodayWorkout: ObserveTodayWorkoutUseCase,
    private val adjustProgress: AdjustProgressUseCase,
    private val setCompleted: SetCompletedUseCase,
    private val resetToday: ResetTodayUseCase,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = observeTodayWorkout()
        .map { DashboardUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun onEvent(event: DashboardEvent) {
        // Changes go to the day on screen, so a tap at midnight cannot land on the wrong day.
        val date = uiState.value.workout?.date ?: return
        viewModelScope.launch {
            when (event) {
                is DashboardEvent.Adjust -> adjustProgress(event.exerciseId, date, event.delta)
                is DashboardEvent.SetCompleted -> setCompleted(event.exerciseId, date, event.completed)
                DashboardEvent.ResetToday -> resetToday()
            }
        }
    }
}
