package com.example.dailyexercisetracker.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The time span of one graph. */
enum class StatsPeriod {
    WEEK, MONTH, YEAR;

    fun startOf(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate = when (this) {
        WEEK -> date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        MONTH -> date.withDayOfMonth(1)
        YEAR -> date.withDayOfYear(1)
    }

    fun shift(date: LocalDate, offset: Long): LocalDate = when (this) {
        WEEK -> date.plusWeeks(offset)
        MONTH -> date.plusMonths(offset)
        YEAR -> date.plusYears(offset)
    }
}

/** One bar: a day, or in a yearly graph a month. [fraction] is null when nothing was recorded. */
data class StatsBar(val start: LocalDate, val fraction: Float?) {
    val percentage: Int? get() = fraction?.toPercentage()
}

/**
 * Workout completion over one period. Days without a record are left out of every average, because
 * the app cannot tell a rest day from a missed one.
 */
data class WorkoutStats(
    val period: StatsPeriod,
    val from: LocalDate,
    /** Inclusive. */
    val to: LocalDate,
    val bars: List<StatsBar>,
    val recordedDays: Int,
    /** Days on which every exercise was completed. */
    val fullyCompletedDays: Int,
    val averagePercentage: Int?,
) {
    companion object {
        /** [from] must be the first day of the period. */
        fun create(period: StatsPeriod, from: LocalDate, workouts: List<DailyWorkout>): WorkoutStats {
            val to = period.shift(from, 1).minusDays(1)
            val recorded = workouts.filter { it.date in from..to && it.exercises.isNotEmpty() }
            val bars = if (period == StatsPeriod.YEAR) {
                val byMonth = recorded.groupBy { it.date.monthValue }
                (1..12).map { StatsBar(from.withMonth(it), byMonth[it]?.averageFraction()) }
            } else {
                val byDate = recorded.associateBy { it.date }
                generateSequence(from) { it.plusDays(1) }.takeWhile { it <= to }
                    .map { StatsBar(it, byDate[it]?.fraction) }
                    .toList()
            }
            return WorkoutStats(
                period = period,
                from = from,
                to = to,
                bars = bars,
                recordedDays = recorded.size,
                fullyCompletedDays = recorded.count { it.pendingExercises == 0 },
                averagePercentage = recorded.averageFraction()?.toPercentage(),
            )
        }

        private fun List<DailyWorkout>.averageFraction(): Float? =
            if (isEmpty()) null else map { it.fraction }.average().toFloat()
    }
}

/** Rounded down like [DailyWorkout.percentage], so 100 always means everything was completed. */
private fun Float.toPercentage(): Int =
    if (this >= 1f) 100 else (this * 100 + 0.001f).toInt().coerceIn(0, 99)
