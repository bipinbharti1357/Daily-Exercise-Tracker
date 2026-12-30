package com.example.dailyexercisetracker.presentation.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.CenteredContent
import com.example.dailyexercisetracker.presentation.components.EmptyMessage
import com.example.dailyexercisetracker.presentation.components.ExercisePicture
import com.example.dailyexercisetracker.presentation.components.LoadingIndicator
import com.example.dailyexercisetracker.presentation.components.ProgressRing
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import com.example.dailyexercisetracker.presentation.components.unitRes
import kotlin.math.abs

private val STEPS = listOf(1, 5, 10)

@Composable
fun ExerciseDetailsRoute(
    onBack: () -> Unit,
    viewModel: ExerciseDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseDetailsScreen(state, viewModel::onEvent, onBack)
}

@Composable
fun ExerciseDetailsScreen(
    state: ExerciseDetailsUiState,
    onEvent: (ExerciseDetailsEvent) -> Unit,
    onBack: () -> Unit,
) {
    CenteredContent {
        Column {
            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.details_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            when (state) {
                ExerciseDetailsUiState.Loading -> LoadingIndicator()
                ExerciseDetailsUiState.Unavailable -> EmptyMessage(
                    title = stringResource(R.string.details_title),
                    text = stringResource(R.string.exercise_unavailable),
                )
                is ExerciseDetailsUiState.Content -> DetailsContent(state.exercise, onEvent)
            }
        }
    }
}

@Composable
private fun DetailsContent(exercise: ExerciseProgress, onEvent: (ExerciseDetailsEvent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        ExercisePicture(
            exercise.name,
            exercise.imageName,
            Modifier.fillMaxWidth().height(200.dp),
        )
        ScreenTitle(exercise.name)
        ProgressRing(
            fraction = exercise.fraction,
            percentage = exercise.percentage,
            size = 200.dp,
            strokeWidth = 18.dp,
        )
        AppCard {
            Row(Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 8.dp)) {
                val unit = stringResource(exercise.type.unitRes)
                val cell = Modifier.weight(1f)
                CountCell(exercise.targetCount, unit, stringResource(R.string.daily_target), cell)
                CountCell(exercise.completedCount, unit, stringResource(R.string.completed_count), cell)
                CountCell(exercise.remainingCount, unit, stringResource(R.string.remaining_count), cell)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StepRow(STEPS, enabled = !exercise.isCompleted, onEvent = onEvent)
            StepRow(STEPS.map { -it }, enabled = exercise.completedCount > 0, onEvent = onEvent)
        }
        if (exercise.isCompleted) {
            OutlinedButton(
                onClick = { onEvent(ExerciseDetailsEvent.SetCompleted(false)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.clear_exercise)) }
        } else {
            Button(
                onClick = { onEvent(ExerciseDetailsEvent.SetCompleted(true)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.complete_exercise)) }
        }
    }
}

@Composable
private fun CountCell(value: Int, unit: String, label: String, modifier: Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$value $unit", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StepRow(steps: List<Int>, enabled: Boolean, onEvent: (ExerciseDetailsEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEach { step ->
            FilledTonalButton(
                onClick = { onEvent(ExerciseDetailsEvent.Adjust(step)) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            ) {
                val label = if (step > 0) R.string.signed_plus else R.string.signed_minus
                Text(stringResource(label, abs(step)))
            }
        }
    }
}
