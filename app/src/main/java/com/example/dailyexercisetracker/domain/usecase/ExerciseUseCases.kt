package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.DEFAULT_EXERCISES
import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.repository.ExerciseImageRepository
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onStart

class ObserveExercisesUseCase @Inject constructor(
    private val repository: ExerciseRepository,
) {
    operator fun invoke(): Flow<List<Exercise>> = repository.observeExercises()
        .onStart { repository.initializeIfFirstLaunch(DEFAULT_EXERCISES) }
}

enum class NameError { EMPTY, TOO_LONG, DUPLICATE }
enum class TargetError { NOT_A_NUMBER, OUT_OF_RANGE }

/** The photo chosen in the editor. */
sealed interface DraftImage {
    /** Already saved with the exercise. */
    data class Stored(val imageName: String) : DraftImage

    /** Just picked by the user; copied into the app when the exercise is saved. */
    data class Picked(val uri: String) : DraftImage
}

data class ExerciseDraft(
    /** Null when creating a new exercise. */
    val id: Long?,
    val name: String,
    val target: String,
    val type: ExerciseType,
    val image: DraftImage? = null,
)

sealed interface SaveExerciseResult {
    data object Saved : SaveExerciseResult
    data class Invalid(val nameError: NameError?, val targetError: TargetError?) : SaveExerciseResult

    /** The picked photo could not be read; nothing was saved. */
    data object ImageUnreadable : SaveExerciseResult
}

/** Validates user input and, when valid, creates or updates the exercise. */
class SaveExerciseUseCase @Inject constructor(
    private val repository: ExerciseRepository,
    private val imageRepository: ExerciseImageRepository,
    private val removeUnusedImages: RemoveUnusedImagesUseCase,
) {
    suspend operator fun invoke(draft: ExerciseDraft): SaveExerciseResult {
        val name = draft.name.trim()
        val target = draft.target.trim().toIntOrNull()
        val nameError = validateName(name, draft.id)
        val targetError = when (target) {
            null -> TargetError.NOT_A_NUMBER
            !in TARGET_RANGE -> TargetError.OUT_OF_RANGE
            else -> null
        }
        if (nameError != null || targetError != null || target == null) {
            return SaveExerciseResult.Invalid(nameError, targetError)
        }
        val imageName = when (val image = draft.image) {
            null -> null
            is DraftImage.Stored -> image.imageName
            is DraftImage.Picked ->
                imageRepository.import(image.uri) ?: return SaveExerciseResult.ImageUnreadable
        }
        if (draft.id == null) {
            repository.addExercise(name, target, draft.type, imageName)
        } else {
            repository.updateExercise(draft.id, name, target, draft.type, imageName)
        }
        removeUnusedImages()
        return SaveExerciseResult.Saved
    }

    private suspend fun validateName(name: String, id: Long?): NameError? = when {
        name.isEmpty() -> NameError.EMPTY
        name.length > MAX_NAME_LENGTH -> NameError.TOO_LONG
        repository.getExercises().any { it.id != id && it.name.equals(name, ignoreCase = true) } ->
            NameError.DUPLICATE
        else -> null
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        val TARGET_RANGE = 1..10_000
    }
}

/** Frees the storage of photos that were replaced, or whose exercise is gone. */
class RemoveUnusedImagesUseCase @Inject constructor(
    private val repository: ExerciseRepository,
    private val imageRepository: ExerciseImageRepository,
) {
    suspend operator fun invoke() =
        imageRepository.deleteAllExcept(repository.getExercises().mapNotNull { it.imageName }.toSet())
}

class DeleteExerciseUseCase @Inject constructor(
    private val repository: ExerciseRepository,
    private val removeUnusedImages: RemoveUnusedImagesUseCase,
) {
    suspend operator fun invoke(id: Long) {
        repository.deleteExercise(id)
        removeUnusedImages()
    }
}

class SetExerciseActiveUseCase @Inject constructor(private val repository: ExerciseRepository) {
    suspend operator fun invoke(id: Long, isActive: Boolean) = repository.setActive(id, isActive)
}

/** Moves an exercise up (negative offset) or down the list; moves past either end are ignored. */
class MoveExerciseUseCase @Inject constructor(private val repository: ExerciseRepository) {
    suspend operator fun invoke(id: Long, offset: Int) {
        val ids = repository.getExercises().map { it.id }.toMutableList()
        val from = ids.indexOf(id)
        val to = from + offset
        if (from == -1 || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        repository.reorder(ids)
    }
}

class RestoreDefaultExercisesUseCase @Inject constructor(
    private val repository: ExerciseRepository,
    private val removeUnusedImages: RemoveUnusedImagesUseCase,
) {
    suspend operator fun invoke() {
        repository.restoreDefaults(DEFAULT_EXERCISES)
        removeUnusedImages()
    }
}
