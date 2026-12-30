package com.example.dailyexercisetracker.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.CenteredContent
import com.example.dailyexercisetracker.presentation.components.ExercisePicture
import com.example.dailyexercisetracker.presentation.components.ProgressBar
import com.example.dailyexercisetracker.presentation.components.ProgressRing
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import com.example.dailyexercisetracker.presentation.components.countText
import com.example.dailyexercisetracker.utils.formatFullDate

@Composable
fun HistoryRoute(viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(state, viewModel::onEvent)
}

private enum class HistoryView { CALENDAR, GRAPH }

/** [graph] is a slot because the graph has its own ViewModel. */
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onEvent: (HistoryEvent) -> Unit,
    graph: @Composable () -> Unit = { StatsRoute() },
) {
    var view by rememberSaveable { mutableStateOf(HistoryView.CALENDAR) }
    CenteredContent {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenTitle(stringResource(R.string.nav_history))
            SegmentedSelector(
                options = HistoryView.entries,
                selected = view,
                label = {
                    stringResource(
                        if (it == HistoryView.CALENDAR) R.string.history_calendar else R.string.history_graph,
                    )
                },
                onSelect = { view = it },
            )
            when (view) {
                HistoryView.CALENDAR -> CalendarContent(state, onEvent)
                HistoryView.GRAPH -> graph()
            }
        }
    }
}

@Composable
private fun CalendarContent(state: HistoryUiState, onEvent: (HistoryEvent) -> Unit) {
    AppCard { MonthCalendar(state, onEvent, Modifier.padding(12.dp)) }
    Text(formatFullDate(state.selectedDate), style = MaterialTheme.typography.titleMedium)
    val workout = state.selectedWorkout
    when {
        workout != null -> {
            DaySummaryCard(workout)
            DayExercisesCard(workout.exercises)
        }
        !state.isLoading -> Text(
            stringResource(R.string.no_record),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DaySummaryCard(workout: DailyWorkout) {
    AppCard {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ProgressRing(
                fraction = workout.fraction,
                percentage = workout.percentage,
                size = 96.dp,
                strokeWidth = 10.dp,
                textStyle = MaterialTheme.typography.titleLarge,
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabelledValue(
                    stringResource(R.string.exercises_completed),
                    listOf(
                        stringResource(
                            R.string.count_of_target,
                            workout.completedExercises,
                            workout.totalExercises,
                        ),
                    ),
                )
                LabelledValue(
                    stringResource(R.string.total_progress),
                    workout.totals.map { countText(it.completedCount, it.targetCount, it.type) },
                )
            }
        }
    }
}

@Composable
private fun LabelledValue(label: String, values: List<String>) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        values.forEach { Text(it, style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun DayExercisesCard(exercises: List<ExerciseProgress>) {
    AppCard {
        exercises.forEachIndexed { index, exercise ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ExercisePicture(
                        exercise.name,
                        exercise.imageName,
                        Modifier.padding(end = 12.dp).size(40.dp),
                    )
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Text(
                        countText(exercise.completedCount, exercise.targetCount, exercise.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (exercise.isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                ProgressBar(exercise.fraction)
            }
        }
    }
}
