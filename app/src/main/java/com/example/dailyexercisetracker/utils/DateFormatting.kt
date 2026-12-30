package com.example.dailyexercisetracker.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatFullDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

/** For example "Wed, 30 Dec 2026". */
fun formatShortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))

/** For example "28 Dec 2026 – 3 Jan 2027"; the first year is left out when both are the same. */
fun formatDateRange(from: LocalDate, to: LocalDate): String {
    val fromPattern = if (from.year == to.year) "d MMM" else "d MMM yyyy"
    return from.format(DateTimeFormatter.ofPattern(fromPattern)) + " – " +
        to.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
}

fun formatMonth(month: YearMonth): String = month.format(DateTimeFormatter.ofPattern("LLLL yyyy"))

/** Calendar rows of seven cells for [month]; cells outside the month are null. */
fun monthGrid(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val leadingBlanks = Math.floorMod(month.atDay(1).dayOfWeek.value - firstDayOfWeek.value, 7)
    val days = List<LocalDate?>(leadingBlanks) { null } +
        (1..month.lengthOfMonth()).map { month.atDay(it) }
    return days.chunked(7) { week -> week + List(7 - week.size) { null } }
}
