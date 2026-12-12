package com.thrm.employeemanagementapp.domain.validation

/**
 * Normalizes phone numbers by stripping formatting characters and country/trunk prefixes.
 */
object PhoneNormalizer {
    private val stripRegex = Regex("[\\s()\\-+]")

    /**
     * Normalizes a raw phone string for validation and duplicate detection.
     *
     * Strips whitespace, parentheses, hyphens, and `+`, then strips a leading `91`
     * (when `+91` was provided or length > 10) or leading `0` (when length > 10) so valid
     * 10-digit local numbers starting with `91` (e.g. `9123456789`) are preserved intact.
     *
     * Time complexity: O(L) where L = length of [raw]
     * Space complexity: O(L)
     */
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus91 = trimmed.startsWith("+91")
        var cleaned = trimmed.replace(stripRegex, "")
        if ((hasPlus91 || cleaned.length > 10) && cleaned.startsWith("91")) {
            cleaned = cleaned.removePrefix("91")
        }
        if (cleaned.length > 10 && cleaned.startsWith("0")) {
            cleaned = cleaned.removePrefix("0")
        }
        return cleaned
    }
}
