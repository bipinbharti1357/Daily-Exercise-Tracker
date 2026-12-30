package com.example.dailyexercisetracker.domain.usecase

import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.repository.ExerciseImageRepository
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import com.example.dailyexercisetracker.testutil.exercise
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseUseCasesTest {
    private val repository = mockk<ExerciseRepository>(relaxUnitFun = true) {
        coEvery { getExercises() } returns listOf(exercise(1, "Stick"), exercise(2, "Plank"), exercise(3, "Squats"))
    }
    private val images = mockk<ExerciseImageRepository>(relaxUnitFun = true)
    private val removeUnusedImages = RemoveUnusedImagesUseCase(repository, images)
    private val save = SaveExerciseUseCase(repository, images, removeUnusedImages)

    private fun draft(id: Long? = null, name: String = "Burpees", target: String = "15") =
        ExerciseDraft(id, name, target, ExerciseType.REPS)

    @Test
    fun `new exercise is trimmed and added`() = runTest {
        assertEquals(SaveExerciseResult.Saved, save(draft(name = "  Burpees ", target = " 15 ")))
        coVerify { repository.addExercise("Burpees", 15, ExerciseType.REPS, null) }
    }

    @Test
    fun `existing exercise is updated and may keep its own name`() = runTest {
        assertEquals(SaveExerciseResult.Saved, save(draft(id = 1, name = "stick", target = "60")))
        coVerify { repository.updateExercise(1, "stick", 60, ExerciseType.REPS, null) }
        coVerify(exactly = 0) { repository.addExercise(any(), any(), any(), any()) }
    }

    @Test
    fun `invalid names are rejected`() = runTest {
        assertEquals(SaveExerciseResult.Invalid(NameError.EMPTY, null), save(draft(name = "  ")))
        assertEquals(SaveExerciseResult.Invalid(NameError.TOO_LONG, null), save(draft(name = "x".repeat(41))))
        assertEquals(SaveExerciseResult.Invalid(NameError.DUPLICATE, null), save(draft(name = "PLANK")))
        coVerify(exactly = 0) { repository.addExercise(any(), any(), any(), any()) }
    }

    @Test
    fun `invalid targets are rejected`() = runTest {
        listOf("", "abc", "1.5", "99999999999").forEach {
            assertEquals(SaveExerciseResult.Invalid(null, TargetError.NOT_A_NUMBER), save(draft(target = it)))
        }
        listOf("0", "-5", "10001").forEach {
            assertEquals(SaveExerciseResult.Invalid(null, TargetError.OUT_OF_RANGE), save(draft(target = it)))
        }
        coVerify(exactly = 0) { repository.addExercise(any(), any(), any(), any()) }
    }

    @Test
    fun `both errors are reported together`() = runTest {
        assertEquals(
            SaveExerciseResult.Invalid(NameError.EMPTY, TargetError.NOT_A_NUMBER),
            save(draft(name = "", target = "")),
        )
    }

    @Test
    fun `move swaps with the neighbour`() = runTest {
        MoveExerciseUseCase(repository)(2, -1)
        coVerify { repository.reorder(listOf(2, 1, 3)) }

        MoveExerciseUseCase(repository)(2, 1)
        coVerify { repository.reorder(listOf(1, 3, 2)) }
    }

    @Test
    fun `move past either end or of an unknown exercise is ignored`() = runTest {
        val move = MoveExerciseUseCase(repository)
        move(1, -1)
        move(3, 1)
        move(99, 1)
        coVerify(exactly = 0) { repository.reorder(any()) }
    }

    @Test
    fun `picked photo is imported and saved with the exercise`() = runTest {
        coEvery { images.import("content://photo") } returns "new.webp"

        save(draft().copy(image = DraftImage.Picked("content://photo")))

        coVerify { repository.addExercise("Burpees", 15, ExerciseType.REPS, "new.webp") }
    }

    @Test
    fun `stored photo is kept without importing again`() = runTest {
        save(draft(id = 1, name = "Stick").copy(image = DraftImage.Stored("old.webp")))

        coVerify { repository.updateExercise(1, "Stick", 15, ExerciseType.REPS, "old.webp") }
        coVerify(exactly = 0) { images.import(any()) }
    }

    @Test
    fun `unreadable photo saves nothing`() = runTest {
        coEvery { images.import(any()) } returns null

        val result = save(draft().copy(image = DraftImage.Picked("content://broken")))

        assertEquals(SaveExerciseResult.ImageUnreadable, result)
        coVerify(exactly = 0) { repository.addExercise(any(), any(), any(), any()) }
    }

    @Test
    fun `deleting removes only photos no exercise uses`() = runTest {
        coEvery { repository.getExercises() } returns listOf(exercise(2).copy(imageName = "keep.webp"), exercise(3))

        DeleteExerciseUseCase(repository, removeUnusedImages)(1)

        coVerify { images.deleteAllExcept(setOf("keep.webp")) }
    }
}
