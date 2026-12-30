package com.example.dailyexercisetracker.presentation.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.usecase.AdjustProgressUseCase
import com.example.dailyexercisetracker.domain.usecase.ObserveTodayWorkoutUseCase
import com.example.dailyexercisetracker.domain.usecase.SetCompletedUseCase
import com.example.dailyexercisetracker.presentation.navigation.EXERCISE_ID_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ExerciseDetailsUiState {
    data object Loading : ExerciseDetailsUiState

    /** The exercise was deleted or disabled. */
    data object Unavailable : ExerciseDetailsUiState
    data class Content(val date: LocalDate, val exercise: ExerciseProgress) : ExerciseDetailsUiState
}

sealed interface ExerciseDetailsEvent {
    data class Adjust(val delta: Int) : ExerciseDetailsEvent
    data class SetCompleted(val completed: Boolean) : ExerciseDetailsEvent
}

@HiltViewModel
class ExerciseDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeTodayWorkout: ObserveTodayWorkoutUseCase,
    private val adjustProgress: AdjustProgressUseCase,
    private val setCompleted: SetCompletedUseCase,
) : ViewModel() {

    private val exerciseId: Long = checkNotNull(savedStateHandle[EXERCISE_ID_ARG])

    val uiState: StateFlow<ExerciseDetailsUiState> = observeTodayWorkout()
        .map { workout ->
            workout.exercises.firstOrNull { it.exerciseId == exerciseId }
                ?.let { ExerciseDetailsUiState.Content(workout.date, it) }
                ?: ExerciseDetailsUiState.Unavailable
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailsUiState.Loading)

    fun onEvent(event: ExerciseDetailsEvent) {
        val date = (uiState.value as? ExerciseDetailsUiState.Content)?.date ?: return
        viewModelScope.launch {
            when (event) {
                is ExerciseDetailsEvent.Adjust -> adjustProgress(exerciseId, date, event.delta)
                is ExerciseDetailsEvent.SetCompleted -> setCompleted(exerciseId, date, event.completed)
            }
        }
    }
}
