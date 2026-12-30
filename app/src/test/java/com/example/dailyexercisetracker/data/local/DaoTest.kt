package com.example.dailyexercisetracker.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.data.local.entity.DailyExerciseProgressEntity
import com.example.dailyexercisetracker.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class DaoTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        AppDatabase::class.java,
    ).build()
    private val exerciseDao = database.exerciseDao()
    private val progressDao = database.dailyExerciseProgressDao()

    @After
    fun close() = database.close()

    private fun exercise(name: String, order: Int = 0, isDeleted: Boolean = false) =
        ExerciseEntity(0, name, 50, "REPS", order, isActive = true, isDeleted = isDeleted)

    private fun progress(exerciseId: Long, date: String, completed: Int = 0, isCounted: Boolean = true) =
        DailyExerciseProgressEntity(0, exerciseId, date, completed, completed >= 50, 50, "REPS", isCounted)

    @Test
    fun exercisesAreOrderedAndDeletedOnesHidden() = runTest {
        exerciseDao.insertAll(listOf(exercise("B", 1), exercise("A", 0), exercise("Gone", 2, isDeleted = true)))

        assertEquals(listOf("A", "B"), exerciseDao.observeExercises().first().map { it.name })
        assertEquals(3, exerciseDao.getAllIncludingDeleted().size)
        val deletedId = exerciseDao.getAllIncludingDeleted().single { it.isDeleted }.id
        assertNull(exerciseDao.getExercise(deletedId))
    }

    @Test
    fun onlyOneProgressRecordPerExerciseAndDay() = runTest {
        val id = exerciseDao.insert(exercise("A"))
        progressDao.insertAll(listOf(progress(id, "2026-03-10"), progress(id, "2026-03-11")))

        val error = runCatching { progressDao.insertAll(listOf(progress(id, "2026-03-10"))) }.exceptionOrNull()

        assertTrue("was $error", error is SQLiteConstraintException)
    }

    @Test
    fun progressRequiresAnExistingExercise() = runTest {
        val error = runCatching { progressDao.insertAll(listOf(progress(99, "2026-03-10"))) }.exceptionOrNull()

        assertTrue("was $error", error is SQLiteConstraintException)
    }

    @Test
    fun rangeIsInclusiveAndSkipsUncountedRows() = runTest {
        val a = exerciseDao.insert(exercise("A", 1))
        val b = exerciseDao.insert(exercise("B", 0))
        progressDao.insertAll(
            listOf(
                progress(a, "2026-02-28"),
                progress(a, "2026-03-01"),
                progress(b, "2026-03-01"),
                progress(a, "2026-03-31"),
                progress(b, "2026-03-31", isCounted = false),
                progress(a, "2026-04-01"),
            ),
        )

        val rows = progressDao.observeBetween("2026-03-01", "2026-03-31").first()

        assertEquals(
            listOf("2026-03-01" to "B", "2026-03-01" to "A", "2026-03-31" to "A"),
            rows.map { it.progress.date to it.name },
        )
    }

    @Test
    fun resetLeavesOtherDaysAlone() = runTest {
        val id = exerciseDao.insert(exercise("A"))
        progressDao.insertAll(listOf(progress(id, "2026-03-09", 50), progress(id, "2026-03-10", 50)))

        progressDao.resetDate("2026-03-10")

        assertEquals(50, progressDao.getProgress(id, "2026-03-09")?.progress?.completedCount)
        val today = progressDao.getForDate("2026-03-10").single()
        assertEquals(0, today.completedCount)
        assertEquals(false, today.isCompleted)
    }
}
