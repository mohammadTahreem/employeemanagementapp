package com.thrm.employeemanagementapp.domain.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

interface TimeProvider {
    fun nowMillis(): Long
    fun endOfTodayUtcMillis(): Long
}

class SystemTimeProvider : TimeProvider {
    override fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    override fun endOfTodayUtcMillis(): Long {
        val today: LocalDate = Instant.fromEpochMilliseconds(nowMillis())
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
        val startOfTodayUtc = today.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        return startOfTodayUtc + MILLIS_IN_DAY - 1L
    }

    private companion object {
        const val MILLIS_IN_DAY = 86_400_000L
    }
}
