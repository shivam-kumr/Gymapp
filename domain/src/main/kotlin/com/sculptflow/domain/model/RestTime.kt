package com.sculptflow.domain.model

/**
 * A rest time as she reads it: seconds up to 90 ("90s"), minutes after that ("2 min", "1:45 min"),
 * because "135s" takes a moment to work out.
 */
fun formatRestSeconds(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    if (s <= 90) return "${s}s"
    val minutes = s / 60
    val rest = s % 60
    return if (rest == 0) "$minutes min" else "$minutes:${rest.toString().padStart(2, '0')} min"
}

/** A reminder time in minutes after midnight, kept where reminders can go off (5:00 to 22:59). */
fun clampReminderMinutes(totalMinutes: Int): Int = totalMinutes.coerceIn(REMINDER_EARLIEST_MIN, REMINDER_LATEST_MIN)

const val REMINDER_EARLIEST_MIN = 5 * 60
const val REMINDER_LATEST_MIN = 22 * 60 + 59
