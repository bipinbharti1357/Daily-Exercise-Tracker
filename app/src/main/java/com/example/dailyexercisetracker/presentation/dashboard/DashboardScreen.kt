package com.example.dailyexercisetracker.presentation.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.ConfirmDialog
import com.example.dailyexercisetracker.presentation.components.EmptyMessage
import com.example.dailyexercisetracker.presentation.components.ExercisePicture
import com.example.dailyexercisetracker.presentation.components.LoadingIndicator
import com.example.dailyexercisetracker.presentation.components.ProgressBar
import com.example.dailyexercisetracker.presentation.components.ProgressRing
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import com.example.dailyexercisetracker.presentation.components.StepButton
import com.example.dailyexercisetracker.presentation.components.countText
import com.example.dailyexercisetracker.presentation.theme.ExerciseTrackerTheme
import com.example.dailyexercisetracker.utils.formatFullDate
import java.time.LocalDate

private const val LARGE_STEP = 5

@Composable
fun DashboardRoute(
    onExerciseClick: (Long) -> Unit,
    onManageExercises: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(state, viewModel::onEvent, onExerciseClick, onManageExercises)
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onEvent: (DashboardEvent) -> Unit,
    onExerciseClick: (Long) -> Unit,
    onManageExercises: () -> Unit,
) {
    val workout = state.workout
    if (workout == null) {
        LoadingIndicator()
        return
    }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) { DashboardHeader(workout.date) }
        if (workout.exercises.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyMessage(
                    title = stringResource(R.string.no_active_exercises),
                    text = stringResource(R.string.no_active_exercises_hint),
                ) {
                    Button(onClick = onManageExercises) {
                        Text(stringResource(R.string.manage_exercises))
                    }
                }
            }
        } else {
            item(key = "summary", span = { GridItemSpan(maxLineSpan) }) { SummaryCard(workout) }
            item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.hold_hint, LARGE_STEP),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { confirmReset = true }) {
                        Text(stringResource(R.string.reset))
                    }
                }
            }
            items(workout.exercises, key = { it.exerciseId }) { exercise ->
                ExerciseProgressCard(
                    exercise = exercise,
                    onAdjust = { onEvent(DashboardEvent.Adjust(exercise.exerciseId, it)) },
                    onCompletedChange = {
                        onEvent(DashboardEvent.SetCompleted(exercise.exerciseId, it))
                    },
                    onClick = { onExerciseClick(exercise.exerciseId) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.reset_today),
            text = stringResource(R.string.reset_today_message),
            confirmLabel = stringResource(R.string.reset),
            onConfirm = {
                confirmReset = false
                onEvent(DashboardEvent.ResetToday)
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun DashboardHeader(date: LocalDate) {
    Column {
        ScreenTitle(stringResource(R.string.today))
        Text(
            text = formatFullDate(date),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SummaryCard(workout: DailyWorkout) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            ProgressRing(
                fraction = workout.fraction,
                percentage = workout.percentage,
                size = 148.dp,
                strokeWidth = 14.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(workout.totalExercises, stringResource(R.string.stat_total))
                Stat(workout.completedExercises, stringResource(R.string.stat_completed))
                Stat(workout.pendingExercises, stringResource(R.string.stat_pending))
            }
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(value.toString(), style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExerciseProgressCard(
    exercise: ExerciseProgress,
    onAdjust: (Int) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier) {
        Column(
            Modifier
                .clickable(onClick = onClick)
                .padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val checkboxLabel = stringResource(R.string.mark_completed, exercise.name)
                Checkbox(
                    checked = exercise.isCompleted,
                    onCheckedChange = onCompletedChange,
                    modifier = Modifier.semantics { contentDescription = checkboxLabel },
                )
                ExercisePicture(
                    exercise.name,
                    exercise.imageName,
                    Modifier.padding(end = 12.dp).size(48.dp),
                )
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        countText(exercise.completedCount, exercise.targetCount, exercise.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AnimatedContent(exercise.isCompleted, label = "actions") { completed ->
                    if (completed) {
                        Text(
                            stringResource(R.string.stat_completed),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        StepButtons(exercise, onAdjust)
                    }
                }
            }
            ProgressBar(exercise.fraction, Modifier.padding(start = 12.dp, top = 8.dp))
        }
    }
}

@Composable
private fun StepButtons(exercise: ExerciseProgress, onAdjust: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StepButton(
            icon = R.drawable.ic_remove,
            description = stringResource(R.string.decrease, exercise.name),
            longClickDescription = stringResource(R.string.change_by, -LARGE_STEP),
            enabled = exercise.completedCount > 0,
            onClick = { onAdjust(-1) },
            onLongClick = { onAdjust(-LARGE_STEP) },
        )
        StepButton(
            icon = R.drawable.ic_add,
            description = stringResource(R.string.increase, exercise.name),
            longClickDescription = stringResource(R.string.change_by, LARGE_STEP),
            enabled = true,
            onClick = { onAdjust(1) },
            onLongClick = { onAdjust(LARGE_STEP) },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    ExerciseTrackerTheme(darkTheme = false) {
        DashboardScreen(
            state = DashboardUiState(
                DailyWorkout(
                    LocalDate.of(2026, 1, 15),
                    listOf(
                        ExerciseProgress(1, "Stick", ExerciseType.REPS, 50, 30),
                        ExerciseProgress(2, "Side Stick", ExerciseType.REPS, 50, 50),
                        ExerciseProgress(3, "Plank", ExerciseType.SECONDS, 10, 5),
                    ),
                ),
            ),
            onEvent = {},
            onExerciseClick = {},
            onManageExercises = {},
        )
    }
}
