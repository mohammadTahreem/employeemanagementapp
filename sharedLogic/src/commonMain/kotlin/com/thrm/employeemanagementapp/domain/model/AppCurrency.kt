package com.thrm.employeemanagementapp.domain.model

import kotlin.math.roundToLong

/**
 * Centralized currency configuration for the entire application.
 * Change [DEFAULT] or switch the active [AppCurrency] via preferences to update
 * every monetary display across Android, iOS, and PDF exports.
 */
enum class AppCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
) {
    USD("USD", "$", "US Dollar ($)"),
    INR("INR", "₹", "Indian Rupee (₹)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)"),
    ;

    fun format(amount: Double): String {
        val roundedCents = (amount * 100.0).roundToLong()
        val whole = roundedCents / 100
        val cents = (roundedCents % 100).let { if (it < 0) -it else it }
        val wholeFormatted = formatWithCommas(whole)
        return if (cents == 0L) {
            "$symbol$wholeFormatted"
        } else {
            val centsStr = cents.toString().padStart(2, '0')
            "$symbol$wholeFormatted.$centsStr"
        }
    }

    private fun formatWithCommas(value: Long): String {
        val negative = value < 0
        val digits = (if (negative) -value else value).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            sb.append(digits[i])
            count++
            if (count % 3 == 0 && i != 0) {
                sb.append(',')
            }
        }
        if (negative) sb.append('-')
        return sb.reverse().toString()
    }

    companion object {
        val DEFAULT: AppCurrency = USD

        fun fromCode(code: String?): AppCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEFAULT
    }
}
