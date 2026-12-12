package com.thrm.employeemanagementapp.domain.model

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Pure Kotlin Multiplatform date & file-size formatters.
 */
object Formatters {
    private val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    /**
     * Formats epoch milliseconds into `DD MMM YYYY` (e.g. `12 Dec 2026`).
     */
    fun formatDateDdMmmYyyy(epochMillis: Long, timeZone: TimeZone = TimeZone.UTC): String {
        val localDate = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone).date
        val day = localDate.day.toString().padStart(2, '0')
        val month = monthNames[localDate.month.number - 1]
        val year = localDate.year.toString()
        return "$day $month $year"
    }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> {
                val kb = ((bytes * 10L) / 1024L) / 10.0
                "$kb KB"
            }
            else -> {
                val mbTenths = (bytes * 10L) / (1024L * 1024L)
                "${mbTenths / 10}.${mbTenths % 10} MB"
            }
        }
    }
}
