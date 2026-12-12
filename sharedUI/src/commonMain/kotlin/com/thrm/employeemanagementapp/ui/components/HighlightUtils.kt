package com.thrm.employeemanagementapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/**
 * Highlights all case-insensitive occurrences of [query] inside [text] for search results.
 */
fun highlightMatch(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightContent: Color,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        var startIndex = 0
        while (startIndex < text.length) {
            val matchIndex = text.indexOf(trimmed, startIndex = startIndex, ignoreCase = true)
            if (matchIndex < 0) break
            addStyle(
                style = SpanStyle(
                    background = highlightBackground,
                    color = highlightContent,
                    fontWeight = FontWeight.Bold,
                ),
                start = matchIndex,
                end = matchIndex + trimmed.length,
            )
            startIndex = matchIndex + trimmed.length
        }
    }
}
