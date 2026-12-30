package com.example.dailyexercisetracker.data.reminder

import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderDelayTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val reminder = LocalTime.of(19, 0)

    private fun at(day: Int, hour: Int) = ZonedDateTime.of(2026, 3, day, hour, 0, 0, 0, zone)

    @Test
    fun `later today`() = assertEquals(Duration.ofHours(2), delayUntilNext(reminder, at(10, 17)))

    @Test
    fun `tomorrow when the time has passed or is now`() {
        assertEquals(Duration.ofHours(23), delayUntilNext(reminder, at(10, 20)))
        assertEquals(Duration.ofHours(24), delayUntilNext(reminder, at(10, 19)))
    }

    @Test
    fun `accounts for the shorter day when daylight saving starts`() =
        assertEquals(Duration.ofHours(22), delayUntilNext(reminder, at(28, 20)))
}
