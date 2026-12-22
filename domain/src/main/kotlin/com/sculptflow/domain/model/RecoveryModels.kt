package com.sculptflow.domain.model

/** Steps and sleep for one calendar day, read from Health Connect. Null means no data that day. */
data class DailyActivity(
    val dateIso: String,
    val steps: Long? = null,
    /** Sleep that ended on this day's morning, in minutes. */
    val sleepMinutes: Int? = null
)

/** What the Body tab and Train show about her recovery. Only filled when she has connected. */
data class RecoverySummary(
    /** The night that ended this morning (or the latest night in the last two days). */
    val lastNightSleepMinutes: Int? = null,
    val sleepAverageMinutes: Int? = null,
    val stepsToday: Long? = null,
    val stepsAverage: Long? = null,
    /** Oldest first, 7 days ending today. */
    val days: List<DailyActivity> = emptyList(),
    /** A soft, optional line for a short night. Never a rule and never shown on the widget. */
    val note: String? = null
) {
    val hasAnyData: Boolean
        get() = days.any { it.steps != null || it.sleepMinutes != null }
}

enum class HealthConnectStatus {
    /** Health Connect isn't on this phone (or the Android version is too old). */
    NOT_INSTALLED,
    /** Installed, but she hasn't turned the link on in this app. */
    OFF,
    /** Turned on, but access to steps or sleep was not granted. */
    NEEDS_PERMISSION,
    CONNECTED
}
