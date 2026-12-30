package com.example.dailyexercisetracker.presentation.exercise

import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.usecase.DraftImage
import com.example.dailyexercisetracker.domain.usecase.NameError
import com.example.dailyexercisetracker.domain.usecase.SaveExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.TargetError
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.CenteredContent
import com.example.dailyexercisetracker.presentation.components.ConfirmDialog
import com.example.dailyexercisetracker.presentation.components.EmptyMessage
import com.example.dailyexercisetracker.presentation.components.ExerciseImage
import com.example.dailyexercisetracker.presentation.components.ExercisePicture
import com.example.dailyexercisetracker.presentation.components.LoadingIndicator
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import com.example.dailyexercisetracker.presentation.components.StoredExerciseImage
import com.example.dailyexercisetracker.presentation.components.labelRes
import com.example.dailyexercisetracker.presentation.components.unitRes
import com.example.dailyexercisetracker.utils.newCameraPhotoUri

@Composable
fun ExercisesRoute(viewModel: ExercisesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExercisesScreen(state, viewModel::onEvent)
}

@Composable
fun ExercisesScreen(state: ExercisesUiState, onEvent: (ExercisesEvent) -> Unit) {
    CenteredContent {
        val exercises = state.exercises
        if (exercises == null) {
            LoadingIndicator()
        } else {
            ExerciseList(exercises, onEvent)
        }
    }
    state.editor?.let { ExerciseEditorDialog(it, onEvent) }
    state.pendingDelete?.let { exercise ->
        ConfirmDialog(
            title = stringResource(R.string.delete_title, exercise.name),
            text = stringResource(R.string.delete_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { onEvent(ExercisesEvent.DeleteConfirmed) },
            onDismiss = { onEvent(ExercisesEvent.DialogDismissed) },
        )
    }
}

@Composable
private fun ExerciseList(exercises: List<Exercise>, onEvent: (ExercisesEvent) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScreenTitle(stringResource(R.string.nav_exercises), Modifier.weight(1f))
                Button(onClick = { onEvent(ExercisesEvent.AddClicked) }) {
                    Text(stringResource(R.string.add_exercise))
                }
            }
        }
        if (exercises.isEmpty()) {
            item(key = "empty") {
                EmptyMessage(
                    title = stringResource(R.string.no_exercises),
                    text = stringResource(R.string.no_exercises_hint),
                )
            }
        }
        itemsIndexed(exercises, key = { _, exercise -> exercise.id }) { index, exercise ->
            ExerciseCard(
                exercise = exercise,
                canMoveUp = index > 0,
                canMoveDown = index < exercises.lastIndex,
                onEvent = onEvent,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEvent: (ExercisesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
                    color = if (exercise.isActive) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    "${exercise.targetCount} ${stringResource(exercise.type.unitRes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val switchLabel = stringResource(R.string.enable_named, exercise.name)
            Switch(
                checked = exercise.isActive,
                onCheckedChange = { onEvent(ExercisesEvent.ActiveChanged(exercise.id, it)) },
                modifier = Modifier.semantics { contentDescription = switchLabel },
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            IconAction(R.drawable.ic_arrow_up, stringResource(R.string.move_up_named, exercise.name), canMoveUp) {
                onEvent(ExercisesEvent.Moved(exercise.id, -1))
            }
            IconAction(
                R.drawable.ic_arrow_down,
                stringResource(R.string.move_down_named, exercise.name),
                canMoveDown,
            ) { onEvent(ExercisesEvent.Moved(exercise.id, 1)) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                IconAction(R.drawable.ic_edit, stringResource(R.string.edit_named, exercise.name)) {
                    onEvent(ExercisesEvent.EditClicked(exercise))
                }
                IconAction(R.drawable.ic_delete, stringResource(R.string.delete_named, exercise.name)) {
                    onEvent(ExercisesEvent.DeleteClicked(exercise))
                }
            }
        }
    }
}

@Composable
private fun IconAction(icon: Int, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(painterResource(icon), description) }
}

@Composable
private fun ExerciseEditorDialog(editor: ExerciseEditorState, onEvent: (ExercisesEvent) -> Unit) {
    val draft = editor.draft
    AlertDialog(
        onDismissRequest = { onEvent(ExercisesEvent.DialogDismissed) },
        title = {
            Text(stringResource(if (draft.id == null) R.string.add_exercise else R.string.edit_exercise))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { onEvent(ExercisesEvent.NameChanged(it)) },
                    label = { Text(stringResource(R.string.field_name)) },
                    isError = editor.nameError != null,
                    supportingText = editor.nameError?.let { { Text(nameErrorText(it)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                )
                OutlinedTextField(
                    value = draft.target,
                    onValueChange = { onEvent(ExercisesEvent.TargetChanged(it)) },
                    label = { Text(stringResource(R.string.field_target)) },
                    isError = editor.targetError != null,
                    supportingText = editor.targetError?.let { { Text(targetErrorText(it)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                )
                TypeSelector(draft.type) { onEvent(ExercisesEvent.TypeChanged(it)) }
                ImageSelector(draft.image, editor.imageUnreadable, onEvent)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onEvent(ExercisesEvent.SaveClicked) },
                enabled = !editor.isSaving,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ExercisesEvent.DialogDismissed) }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun ImageSelector(
    image: DraftImage?,
    isUnreadable: Boolean,
    onEvent: (ExercisesEvent) -> Unit,
) {
    // The system picker only shares the chosen photo, so no storage permission is needed.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onEvent(ExercisesEvent.ImagePicked(uri.toString()))
    }
    val imageModifier = Modifier.fillMaxWidth().height(140.dp)
    Column {
        when (image) {
            is DraftImage.Stored -> StoredExerciseImage(image.imageName, imageModifier)
            is DraftImage.Picked -> ExerciseImage(image.uri, imageModifier)
            null -> Unit
        }
        FlowRow {
            TakePhotoButton(onPhotoTaken = { onEvent(ExercisesEvent.ImagePicked(it)) })
            TextButton(
                onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            ) { Text(stringResource(R.string.choose_photo)) }
            if (image != null) {
                TextButton(onClick = { onEvent(ExercisesEvent.ImageRemoved) }) {
                    Text(stringResource(R.string.remove_photo))
                }
            }
        }
        if (isUnreadable) {
            Text(
                stringResource(R.string.error_photo_unreadable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** Opens the device's camera app, which needs no camera permission. Hidden without a camera. */
@Composable
private fun TakePhotoButton(onPhotoTaken: (String) -> Unit) {
    val context = LocalContext.current
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    if (!hasCamera) return

    // Saved, because Android may recreate this screen while the camera app is open.
    var photoUri by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) photoUri?.let(onPhotoTaken)
    }
    TextButton(
        onClick = {
            val uri = newCameraPhotoUri(context)
            photoUri = uri.toString()
            try {
                camera.launch(uri)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.error_no_camera_app, Toast.LENGTH_SHORT).show()
            }
        },
    ) { Text(stringResource(R.string.take_photo)) }
}

@Composable
private fun TypeSelector(selected: ExerciseType, onSelect: (ExerciseType) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ExerciseType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, ExerciseType.entries.size),
                icon = {},
            ) { Text(stringResource(type.labelRes), maxLines = 1) }
        }
    }
}

@Composable
private fun nameErrorText(error: NameError): String = when (error) {
    NameError.EMPTY -> stringResource(R.string.error_name_empty)
    NameError.TOO_LONG -> stringResource(R.string.error_name_long, SaveExerciseUseCase.MAX_NAME_LENGTH)
    NameError.DUPLICATE -> stringResource(R.string.error_name_duplicate)
}

@Composable
private fun targetErrorText(error: TargetError): String = when (error) {
    TargetError.NOT_A_NUMBER -> stringResource(R.string.error_target_number)
    TargetError.OUT_OF_RANGE -> with(SaveExerciseUseCase.TARGET_RANGE) {
        stringResource(R.string.error_target_range, first, last)
    }
}
