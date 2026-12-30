package com.example.dailyexercisetracker.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.repository.DateProvider
import com.example.dailyexercisetracker.domain.usecase.ObserveMonthHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class HistoryUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val workouts: Map<LocalDate, DailyWorkout> = emptyMap(),
    val isLoading: Boolean = true,
) {
    val month: YearMonth get() = YearMonth.from(selectedDate)
    val selectedWorkout: DailyWorkout? get() = workouts[selectedDate]
    val canGoToNextMonth: Boolean get() = month < YearMonth.from(today)
}

sealed interface HistoryEvent {
    data class DateSelected(val date: LocalDate) : HistoryEvent

    /** Moves the calendar by [offset] months. */
    data class MonthChanged(val offset: Long) : HistoryEvent
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val dateProvider: DateProvider,
    observeMonthHistory: ObserveMonthHistoryUseCase,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(dateProvider.today())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthWorkouts = selectedDate
        .map { YearMonth.from(it) }
        .distinctUntilChanged()
        .flatMapLatest { observeMonthHistory(it) }

    val uiState: StateFlow<HistoryUiState> =
        combine(dateProvider.observeToday(), selectedDate, monthWorkouts) { today, selected, workouts ->
            HistoryUiState(today, selected, workouts, isLoading = false)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HistoryUiState(dateProvider.today(), selectedDate.value),
        )

    fun onEvent(event: HistoryEvent) {
        when (event) {
            is HistoryEvent.DateSelected -> selectedDate.value = notInFuture(event.date)
            is HistoryEvent.MonthChanged ->
                selectedDate.update { notInFuture(it.plusMonths(event.offset)) }
        }
    }

    private fun notInFuture(date: LocalDate): LocalDate = minOf(date, dateProvider.today())
}
