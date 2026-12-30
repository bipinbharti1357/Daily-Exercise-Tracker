package com.example.dailyexercisetracker.domain.model

import com.example.dailyexercisetracker.testutil.TODAY
import com.example.dailyexercisetracker.testutil.progress
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyWorkoutTest {
    @Test
    fun `counts completed and pending exercises`() {
        val workout = DailyWorkout(TODAY, listOf(progress(1, 50), progress(2, 20), progress(3, 0)))

        assertEquals(3, workout.totalExercises)
        assertEquals(1, workout.completedExercises)
        assertEquals(2, workout.pendingExercises)
    }

    @Test
    fun `percentage weighs every exercise equally regardless of target size`() {
        val workout = DailyWorkout(TODAY, listOf(progress(1, 10, target = 10), progress(2, 0, target = 1000)))

        assertEquals(50, workout.percentage)
    }

    @Test
    fun `percentage never reports 100 while something is pending`() {
        val workout = DailyWorkout(TODAY, listOf(progress(1, 9_999, target = 10_000)))

        assertEquals(99, workout.percentage)
    }

    @Test
    fun `whole percentages are not lost to float rounding`() {
        (0..99).forEach { count ->
            assertEquals(count, DailyWorkout(TODAY, listOf(progress(1, count, target = 100))).percentage)
        }
    }

    @Test
    fun `empty workout is zero percent`() {
        assertEquals(0, DailyWorkout(TODAY, emptyList()).percentage)
    }

    @Test
    fun `totals are kept separate per unit`() {
        val workout = DailyWorkout(
            TODAY,
            listOf(
                progress(1, 10, 50),
                progress(2, 5, 10, type = ExerciseType.SECONDS),
                progress(3, 20, 20),
            ),
        )

        assertEquals(
            listOf(UnitTotal(ExerciseType.REPS, 30, 70), UnitTotal(ExerciseType.SECONDS, 5, 10)),
            workout.totals,
        )
    }
}
