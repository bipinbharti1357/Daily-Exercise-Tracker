package com.example.dailyexercisetracker.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.StatsBar
import com.example.dailyexercisetracker.domain.model.StatsPeriod
import com.example.dailyexercisetracker.domain.model.WorkoutStats
import com.example.dailyexercisetracker.domain.repository.DateProvider
import com.example.dailyexercisetracker.domain.usecase.ObserveWorkoutStatsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    /** Null until the first load finishes. */
    val stats: WorkoutStats? = null,
    val selectedBar: StatsBar? = null,
    val canGoToNext: Boolean = false,
)

sealed interface StatsEvent {
    data class PeriodSelected(val period: StatsPeriod) : StatsEvent

    /** Moves the graph by [offset] weeks, months or years. */
    data class PeriodShifted(val offset: Long) : StatsEvent
    data class BarSelected(val start: LocalDate) : StatsEvent
}

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val dateProvider: DateProvider,
    observeStats: ObserveWorkoutStatsUseCase,
) : ViewModel() {

    /** The graph shows the [period] that contains [date]. */
    private data class Query(val period: StatsPeriod, val date: LocalDate)

    private val query = MutableStateFlow(Query(StatsPeriod.WEEK, dateProvider.today()))
    private val selectedStart = MutableStateFlow<LocalDate?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val stats = query.flatMapLatest { (period, date) ->
        observeStats(period, period.startOf(date, WeekFields.of(Locale.getDefault()).firstDayOfWeek))
    }

    val uiState: StateFlow<StatsUiState> =
        combine(dateProvider.observeToday(), query, stats, selectedStart) { today, query, stats, selected ->
            StatsUiState(
                period = query.period,
                stats = stats,
                selectedBar = stats.bars.firstOrNull { it.start == selected },
                canGoToNext = stats.to < today,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun onEvent(event: StatsEvent) {
        when (event) {
            is StatsEvent.PeriodSelected -> {
                selectedStart.value = null
                query.update { it.copy(period = event.period) }
            }
            is StatsEvent.PeriodShifted -> {
                selectedStart.value = null
                query.update {
                    it.copy(date = minOf(it.period.shift(it.date, event.offset), dateProvider.today()))
                }
            }
            is StatsEvent.BarSelected -> selectedStart.value = event.start
        }
    }
}
