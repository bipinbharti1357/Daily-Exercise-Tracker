package com.example.dailyexercisetracker.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthGridTest {
    @Test
    fun `every day sits under its weekday`() {
        DayOfWeek.entries.forEach { firstDay ->
            (1..12).forEach { month ->
                val yearMonth = YearMonth.of(2026, month)
                val grid = monthGrid(yearMonth, firstDay)
                assertTrue(grid.all { it.size == 7 })
                assertEquals((1..yearMonth.lengthOfMonth()).map(yearMonth::atDay), grid.flatten().filterNotNull())
                grid.forEach { week ->
                    week.forEachIndexed { column, date ->
                        if (date != null) assertEquals(firstDay.plus(column.toLong()), date.dayOfWeek)
                    }
                }
            }
        }
    }

    @Test
    fun `leading cells are blank`() {
        // 1 March 2026 is a Sunday.
        val firstWeek = monthGrid(YearMonth.of(2026, 3), DayOfWeek.MONDAY).first()
        assertEquals(List(6) { null } + LocalDate.of(2026, 3, 1), firstWeek)
    }
}
