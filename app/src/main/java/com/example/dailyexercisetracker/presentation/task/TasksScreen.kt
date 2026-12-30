package com.example.dailyexercisetracker.presentation.task

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.DailyTask
import com.example.dailyexercisetracker.domain.model.DailyTaskList
import com.example.dailyexercisetracker.domain.usecase.SaveDailyTaskUseCase
import com.example.dailyexercisetracker.domain.usecase.TaskTitleError
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.CenteredContent
import com.example.dailyexercisetracker.presentation.components.ConfirmDialog
import com.example.dailyexercisetracker.presentation.components.EmptyMessage
import com.example.dailyexercisetracker.presentation.components.LoadingIndicator
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import com.example.dailyexercisetracker.utils.formatShortDate

@Composable
fun TasksRoute(viewModel: TasksViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TasksScreen(state, viewModel::onEvent)
}

@Composable
fun TasksScreen(state: TasksUiState, onEvent: (TasksEvent) -> Unit) {
    CenteredContent {
        val list = state.list
        if (list == null) {
            LoadingIndicator()
        } else {
            TaskList(list, onEvent)
        }
    }
    state.editor?.let { TaskEditorDialog(it, onEvent) }
    state.pendingDelete?.let { task ->
        ConfirmDialog(
            title = stringResource(R.string.delete_task_title),
            text = stringResource(R.string.delete_task_message, task.title),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { onEvent(TasksEvent.DeleteConfirmed) },
            onDismiss = { onEvent(TasksEvent.DialogDismissed) },
        )
    }
}

@Composable
private fun TaskList(list: DailyTaskList, onEvent: (TasksEvent) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ScreenTitle(stringResource(R.string.tasks_title))
                    if (list.tasks.isNotEmpty()) {
                        Text(
                            stringResource(R.string.tasks_done, list.completedCount, list.tasks.size),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(onClick = { onEvent(TasksEvent.AddClicked) }) {
                    Text(stringResource(R.string.add_task))
                }
            }
        }
        item(key = "day") { DaySelector(list, onEvent) }
        if (list.tasks.isEmpty()) {
            item(key = "empty") {
                EmptyMessage(
                    title = stringResource(R.string.no_tasks),
                    text = stringResource(R.string.no_tasks_hint),
                )
            }
        }
        items(list.tasks, key = { it.id }) { task ->
            TaskCard(task, onEvent, Modifier.animateItem())
        }
    }
}

@Composable
private fun DaySelector(list: DailyTaskList, onEvent: (TasksEvent) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onEvent(TasksEvent.DayChanged(-1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.previous_day))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                formatShortDate(list.date),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (list.isToday) {
                Text(
                    stringResource(R.string.today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = { onEvent(TasksEvent.TodayClicked) }) {
                    Text(stringResource(R.string.go_to_today))
                }
            }
        }
        IconButton(onClick = { onEvent(TasksEvent.DayChanged(1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.next_day))
        }
    }
}

@Composable
private fun TaskCard(task: DailyTask, onEvent: (TasksEvent) -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            val checkboxLabel = stringResource(R.string.mark_completed, task.title)
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onEvent(TasksEvent.CompletedChanged(task.id, it)) },
                modifier = Modifier.semantics { contentDescription = checkboxLabel },
            )
            Text(
                task.title,
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                color = if (task.isCompleted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            IconButton(onClick = { onEvent(TasksEvent.EditClicked(task)) }) {
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_named, task.title))
            }
            IconButton(onClick = { onEvent(TasksEvent.DeleteClicked(task)) }) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete_named, task.title))
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(editor: TaskEditorState, onEvent: (TasksEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(TasksEvent.DialogDismissed) },
        title = {
            Text(stringResource(if (editor.id == null) R.string.add_task else R.string.edit_task))
        },
        text = {
            TaskTitleField(editor, onEvent)
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(TasksEvent.SaveClicked) },
                enabled = !editor.isSaving,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(TasksEvent.DialogDismissed) }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun TaskTitleField(editor: TaskEditorState, onEvent: (TasksEvent) -> Unit) {
    OutlinedTextField(
        value = editor.title,
        onValueChange = { onEvent(TasksEvent.TitleChanged(it)) },
        label = { Text(stringResource(R.string.field_task)) },
        isError = editor.error != null,
        supportingText = editor.error?.let { { Text(titleErrorText(it)) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onEvent(TasksEvent.SaveClicked) }),
    )
}

@Composable
private fun titleErrorText(error: TaskTitleError): String = when (error) {
    TaskTitleError.EMPTY -> stringResource(R.string.error_task_empty)
    TaskTitleError.TOO_LONG ->
        stringResource(R.string.error_name_long, SaveDailyTaskUseCase.MAX_TITLE_LENGTH)
}
