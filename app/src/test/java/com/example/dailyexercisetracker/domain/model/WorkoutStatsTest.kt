package com.example.dailyexercisetracker.domain.model

import com.example.dailyexercisetracker.testutil.progress
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutStatsTest {
    private fun workout(date: String, completed: Int) =
        DailyWorkout(LocalDate.parse(date), listOf(progress(completed = completed, target = 100)))

    private fun stats(period: StatsPeriod, from: String, vararg workouts: DailyWorkout) =
        WorkoutStats.create(period, LocalDate.parse(from), workouts.toList())

    @Test
    fun `week has seven bars and tells zero from no record`() {
        val stats = stats(StatsPeriod.WEEK, "2026-12-28", workout("2026-12-28", 0), workout("2027-01-03", 100))

        assertEquals(LocalDate.of(2027, 1, 3), stats.to)
        assertEquals(listOf(0, null, null, null, null, null, 100), stats.bars.map { it.percentage })
        assertEquals(50, stats.averagePercentage)
        assertEquals(2, stats.recordedDays)
        assertEquals(1, stats.fullyCompletedDays)
    }

    @Test
    fun `month has one bar per day`() {
        assertEquals(28, stats(StatsPeriod.MONTH, "2026-02-01").bars.size)
        assertEquals(29, stats(StatsPeriod.MONTH, "2028-02-01").bars.size)
        assertEquals(31, stats(StatsPeriod.MONTH, "2026-12-01").bars.size)
    }

    @Test
    fun `year averages the recorded days of each month`() {
        val stats = stats(
            StatsPeriod.YEAR,
            "2026-01-01",
            workout("2026-01-01", 100),
            workout("2026-01-31", 50),
            workout("2026-12-31", 30),
        )

        assertEquals(12, stats.bars.size)
        assertEquals(75, stats.bars.first().percentage)
        assertNull(stats.bars[1].percentage)
        assertEquals(30, stats.bars.last().percentage)
        assertEquals(60, stats.averagePercentage)
    }

    @Test
    fun `almost complete never shows as 100`() {
        val days = (1..28).map { workout("2026-02-%02d".format(it), if (it == 1) 99 else 100) }
        assertEquals(99, stats(StatsPeriod.MONTH, "2026-02-01", *days.toTypedArray()).averagePercentage)
    }

    @Test
    fun `an empty period has no average`() {
        assertNull(stats(StatsPeriod.WEEK, "2026-12-28").averagePercentage)
    }

    @Test
    fun `periods start on the right day`() {
        val wednesday = LocalDate.of(2026, 12, 30)
        assertEquals(LocalDate.of(2026, 12, 28), StatsPeriod.WEEK.startOf(wednesday, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 12, 27), StatsPeriod.WEEK.startOf(wednesday, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 1), StatsPeriod.MONTH.startOf(wednesday, DayOfWeek.MONDAY))
        assertEquals(LocalDate.of(2026, 1, 1), StatsPeriod.YEAR.startOf(wednesday, DayOfWeek.MONDAY))
    }
}
