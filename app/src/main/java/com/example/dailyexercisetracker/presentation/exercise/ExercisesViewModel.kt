package com.example.dailyexercisetracker.presentation.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.usecase.DeleteExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.DraftImage
import com.example.dailyexercisetracker.domain.usecase.ExerciseDraft
import com.example.dailyexercisetracker.domain.usecase.MoveExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.NameError
import com.example.dailyexercisetracker.domain.usecase.ObserveExercisesUseCase
import com.example.dailyexercisetracker.domain.usecase.SaveExerciseResult
import com.example.dailyexercisetracker.domain.usecase.SaveExerciseUseCase
import com.example.dailyexercisetracker.domain.usecase.SetExerciseActiveUseCase
import com.example.dailyexercisetracker.domain.usecase.TargetError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseEditorState(
    val draft: ExerciseDraft,
    val nameError: NameError? = null,
    val targetError: TargetError? = null,
    val imageUnreadable: Boolean = false,
    val isSaving: Boolean = false,
)

data class ExercisesUiState(
    /** Null until the first load finishes. */
    val exercises: List<Exercise>? = null,
    /** Non-null while the add/edit dialog is open. */
    val editor: ExerciseEditorState? = null,
    /** Non-null while asking the user to confirm a deletion. */
    val pendingDelete: Exercise? = null,
)

sealed interface ExercisesEvent {
    data object AddClicked : ExercisesEvent
    data class EditClicked(val exercise: Exercise) : ExercisesEvent
    data class NameChanged(val name: String) : ExercisesEvent
    data class TargetChanged(val target: String) : ExercisesEvent
    data class TypeChanged(val type: ExerciseType) : ExercisesEvent
    data class ImagePicked(val uri: String) : ExercisesEvent
    data object ImageRemoved : ExercisesEvent
    data object SaveClicked : ExercisesEvent
    data class DeleteClicked(val exercise: Exercise) : ExercisesEvent
    data object DeleteConfirmed : ExercisesEvent
    data object DialogDismissed : ExercisesEvent
    data class ActiveChanged(val id: Long, val isActive: Boolean) : ExercisesEvent
    data class Moved(val id: Long, val offset: Int) : ExercisesEvent
}

@HiltViewModel
class ExercisesViewModel @Inject constructor(
    observeExercises: ObserveExercisesUseCase,
    private val saveExercise: SaveExerciseUseCase,
    private val deleteExercise: DeleteExerciseUseCase,
    private val setExerciseActive: SetExerciseActiveUseCase,
    private val moveExercise: MoveExerciseUseCase,
) : ViewModel() {

    private val editor = MutableStateFlow<ExerciseEditorState?>(null)
    private val pendingDelete = MutableStateFlow<Exercise?>(null)

    val uiState: StateFlow<ExercisesUiState> =
        combine(observeExercises(), editor, pendingDelete, ::ExercisesUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExercisesUiState())

    fun onEvent(event: ExercisesEvent) {
        when (event) {
            ExercisesEvent.AddClicked -> openEditor(ExerciseDraft(null, "", "", ExerciseType.REPS))
            is ExercisesEvent.EditClicked -> with(event.exercise) {
                openEditor(
                    ExerciseDraft(id, name, targetCount.toString(), type, imageName?.let(DraftImage::Stored)),
                )
            }
            is ExercisesEvent.NameChanged -> editor.update {
                it?.copy(draft = it.draft.copy(name = event.name), nameError = null)
            }
            is ExercisesEvent.TargetChanged -> editor.update {
                it?.copy(draft = it.draft.copy(target = event.target), targetError = null)
            }
            is ExercisesEvent.TypeChanged -> editor.update {
                it?.copy(draft = it.draft.copy(type = event.type))
            }
            is ExercisesEvent.ImagePicked -> setImage(DraftImage.Picked(event.uri))
            ExercisesEvent.ImageRemoved -> setImage(null)
            ExercisesEvent.SaveClicked -> save()
            is ExercisesEvent.DeleteClicked -> pendingDelete.value = event.exercise
            ExercisesEvent.DeleteConfirmed -> confirmDelete()
            ExercisesEvent.DialogDismissed -> {
                editor.value = null
                pendingDelete.value = null
            }
            is ExercisesEvent.ActiveChanged ->
                viewModelScope.launch { setExerciseActive(event.id, event.isActive) }
            is ExercisesEvent.Moved ->
                viewModelScope.launch { moveExercise(event.id, event.offset) }
        }
    }

    private fun openEditor(draft: ExerciseDraft) {
        editor.value = ExerciseEditorState(draft)
    }

    private fun setImage(image: DraftImage?) = editor.update {
        it?.copy(draft = it.draft.copy(image = image), imageUnreadable = false)
    }

    private fun save() {
        val current = editor.value ?: return
        // A double tap must not add the exercise twice.
        if (current.isSaving) return
        editor.value = current.copy(isSaving = true)
        viewModelScope.launch {
            when (val result = saveExercise(current.draft)) {
                SaveExerciseResult.Saved -> editor.value = null
                SaveExerciseResult.ImageUnreadable -> editor.update {
                    it?.copy(imageUnreadable = true, isSaving = false)
                }
                is SaveExerciseResult.Invalid -> editor.update {
                    it?.copy(
                        nameError = result.nameError,
                        targetError = result.targetError,
                        isSaving = false,
                    )
                }
            }
        }
    }

    private fun confirmDelete() {
        val exercise = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch { deleteExercise(exercise.id) }
    }
}
