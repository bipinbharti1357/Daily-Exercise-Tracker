package com.example.dailyexercisetracker.utils

import com.example.dailyexercisetracker.domain.repository.DateProvider
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

class SystemDateProvider @Inject constructor() : DateProvider {
    override fun today(): LocalDate = LocalDate.now()

    // Checks regularly rather than sleeping until midnight, so manual clock and time zone
    // changes are noticed too. Only runs while a screen is collecting.
    override fun observeToday(): Flow<LocalDate> = flow {
        while (true) {
            emit(today())
            delay(CHECK_INTERVAL_MS)
        }
    }.distinctUntilChanged()

    private companion object {
        const val CHECK_INTERVAL_MS = 15_000L
    }
}
