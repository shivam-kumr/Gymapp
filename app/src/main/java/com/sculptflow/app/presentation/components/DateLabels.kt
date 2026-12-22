package com.sculptflow.app.presentation.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** "Mon, Dec 22", with the year only when it is not this one. Never shows a raw 2026-12-22. */
fun prettyDateLabel(dateIso: String, today: LocalDate = LocalDate.now()): String {
    val date = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return dateIso
    val pattern = if (date.year == today.year) "EEE, MMM d" else "MMM d, yyyy"
    return date.format(DateTimeFormatter.ofPattern(pattern))
}
