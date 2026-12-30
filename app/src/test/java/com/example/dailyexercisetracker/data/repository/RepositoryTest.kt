package com.example.dailyexercisetracker.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.domain.model.DEFAULT_EXERCISES
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.testutil.FakeDateProvider
import com.example.dailyexercisetracker.testutil.TODAY
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Exercises both repositories against a real in-memory database. */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class RepositoryTest {
    private val yesterday = TODAY.minusDays(1)
    private val dates = FakeDateProvider(yesterday)
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        AppDatabase::class.java,
    ).build()
    private val synchronizer =
        DailyProgressSynchronizer(database.exerciseDao(), database.dailyExerciseProgressDao())
    private val exercises =
        ExerciseRepositoryImpl(database, database.exerciseDao(), synchronizer, dates)
    private val workouts =
        WorkoutRepositoryImpl(database, database.dailyExerciseProgressDao(), synchronizer)

    @After
    fun close() = database.close()

    private suspend fun startDay(date: LocalDate) {
        dates.date.value = date
        exercises.initializeIfFirstLaunch(DEFAULT_EXERCISES)
        workouts.prepareDay(date)
    }

    private suspend fun workout(date: LocalDate) = workouts.observeWorkout(date).first()
    private suspend fun idOf(name: String) = exercises.getExercises().single { it.name == name }.id
    private suspend fun setCount(name: String, date: LocalDate, count: Int) =
        workouts.updateCompletedCount(idOf(name), date) { count }
    private suspend fun progressOf(name: String, date: LocalDate): ExerciseProgress? =
        workout(date).exercises.singleOrNull { it.name == name }

    @Test
    fun firstLaunchSeedsDefaultsInOrder() = runTest {
        startDay(TODAY)

        assertEquals(DEFAULT_EXERCISES.map { it.name }, workout(TODAY).exercises.map { it.name })
        assertEquals(DEFAULT_EXERCISES.map { it.targetCount }, workout(TODAY).exercises.map { it.targetCount })
    }

    @Test
    fun defaultsDoNotComeBackAfterDeletingEverything() = runTest {
        startDay(TODAY)
        exercises.getExercises().forEach { exercises.deleteExercise(it.id) }

        startDay(TODAY)

        assertTrue(exercises.getExercises().isEmpty())
    }

    @Test
    fun nextDayStartsAtZeroAndKeepsThePreviousDay() = runTest {
        startDay(yesterday)
        setCount("Stick", yesterday, 50)

        startDay(TODAY)

        assertEquals(0, progressOf("Stick", TODAY)?.completedCount)
        assertEquals(50, progressOf("Stick", yesterday)?.completedCount)
    }

    @Test
    fun preparingTwiceKeepsProgress() = runTest {
        startDay(TODAY)
        setCount("Stick", TODAY, 12)

        startDay(TODAY)

        assertEquals(12, progressOf("Stick", TODAY)?.completedCount)
        assertEquals(DEFAULT_EXERCISES.size, workout(TODAY).totalExercises)
    }

    @Test
    fun editingAnExerciseChangesTodayButNotHistory() = runTest {
        startDay(yesterday)
        setCount("Stick", yesterday, 50)
        startDay(TODAY)
        setCount("Stick", TODAY, 50)

        exercises.updateExercise(idOf("Stick"), "Stick", 100, ExerciseType.SECONDS, null)

        val today = progressOf("Stick", TODAY)!!
        assertEquals(100, today.targetCount)
        assertEquals(50, today.completedCount)
        assertFalse(today.isCompleted)
        val past = progressOf("Stick", yesterday)!!
        assertEquals(50, past.targetCount)
        assertEquals(ExerciseType.REPS, past.type)
        assertTrue(past.isCompleted)
    }

    @Test
    fun loweringTheTargetCapsTodaysCount() = runTest {
        startDay(TODAY)
        setCount("Stick", TODAY, 40)

        exercises.updateExercise(idOf("Stick"), "Stick", 30, ExerciseType.REPS, null)

        assertEquals(30, progressOf("Stick", TODAY)?.completedCount)
    }

    @Test
    fun deletingKeepsHistory() = runTest {
        startDay(yesterday)
        setCount("Plank", yesterday, 10)
        startDay(TODAY)

        exercises.deleteExercise(idOf("Plank"))

        assertEquals(null, progressOf("Plank", TODAY))
        assertEquals(10, progressOf("Plank", yesterday)?.completedCount)
    }

    @Test
    fun disablingHidesFromTodayAndEnablingRestoresTheCount() = runTest {
        startDay(TODAY)
        setCount("Plank", TODAY, 5)
        val id = idOf("Plank")

        exercises.setActive(id, false)
        assertEquals(null, progressOf("Plank", TODAY))
        assertEquals(DEFAULT_EXERCISES.size - 1, workout(TODAY).totalExercises)

        exercises.setActive(id, true)
        assertEquals(5, progressOf("Plank", TODAY)?.completedCount)
    }

    @Test
    fun addedExerciseGoesLastAndAppearsToday() = runTest {
        startDay(TODAY)

        exercises.addExercise("Burpees", 15, ExerciseType.REPS, null)

        assertEquals("Burpees", workout(TODAY).exercises.last().name)
    }

    @Test
    fun reorderIsPersisted() = runTest {
        startDay(TODAY)
        val reversed = exercises.getExercises().map { it.id }.reversed()

        exercises.reorder(reversed)

        assertEquals(reversed, exercises.observeExercises().first().map { it.id })
        assertEquals(reversed, workout(TODAY).exercises.map { it.exerciseId })
    }

    @Test
    fun restoringDefaultsKeepsHistoryAndMatchingProgress() = runTest {
        startDay(yesterday)
        exercises.addExercise("Burpees", 15, ExerciseType.REPS, null)
        setCount("Burpees", yesterday, 15)
        startDay(TODAY)
        setCount("Stick", TODAY, 20)
        exercises.updateExercise(idOf("Stick"), "Stick", 80, ExerciseType.REPS, null)
        exercises.deleteExercise(idOf("Plank"))
        exercises.setActive(idOf("Squats"), false)

        exercises.restoreDefaults(DEFAULT_EXERCISES)

        val restored = exercises.getExercises()
        assertEquals(DEFAULT_EXERCISES.map { it.name }, restored.map { it.name })
        assertEquals(DEFAULT_EXERCISES.map { it.targetCount }, restored.map { it.targetCount })
        assertTrue(restored.all { it.isActive })
        assertEquals(20, progressOf("Stick", TODAY)?.completedCount)
        assertEquals(15, progressOf("Burpees", yesterday)?.completedCount)
        assertEquals(null, progressOf("Burpees", TODAY))
    }

    @Test
    fun resetTodayKeepsHistory() = runTest {
        startDay(yesterday)
        setCount("Stick", yesterday, 50)
        startDay(TODAY)
        setCount("Stick", TODAY, 50)

        workouts.resetDay(TODAY)

        assertEquals(0, progressOf("Stick", TODAY)?.completedCount)
        assertEquals(50, progressOf("Stick", yesterday)?.completedCount)
    }

    @Test
    fun rapidUpdatesAreNotLost() = runTest {
        startDay(TODAY)
        val id = idOf("Stick")

        List(20) {
            async { workouts.updateCompletedCount(id, TODAY) { it.completedCount + 1 } }
        }.awaitAll()

        assertEquals(20, progressOf("Stick", TODAY)?.completedCount)
    }

    @Test
    fun historyRangeOmitsDaysWithoutRecords() = runTest {
        startDay(TODAY.minusDays(5))
        startDay(TODAY)

        val days = workouts.observeWorkouts(TODAY.minusDays(7), TODAY).first().map { it.date }

        assertEquals(listOf(TODAY.minusDays(5), TODAY), days)
    }

    @Test
    fun photosFollowTheExerciseUntilItIsDeleted() = runTest {
        startDay(TODAY)
        exercises.updateExercise(idOf("Stick"), "Stick", 50, ExerciseType.REPS, "stick.webp")
        exercises.addExercise("Burpees", 15, ExerciseType.REPS, "burpees.webp")
        assertEquals("stick.webp", progressOf("Stick", TODAY)?.imageName)
        assertEquals("burpees.webp", progressOf("Burpees", TODAY)?.imageName)

        exercises.restoreDefaults(DEFAULT_EXERCISES)
        assertEquals("stick.webp", progressOf("Stick", TODAY)?.imageName)

        exercises.deleteExercise(idOf("Stick"))
        assertTrue(database.exerciseDao().getAllIncludingDeleted().all { it.imageName == null })
    }
}
