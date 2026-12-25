package com.sculptflow.domain.model

/** Steps and sleep for one calendar day, read from Health Connect. Null means no data that day. */
data class DailyActivity(
    val dateIso: String,
    val steps: Long? = null,
    /** Sleep that ended on this day's morning, in minutes. */
    val sleepMinutes: Int? = null,
    /** Resting heart rate a watch or ring saved for this day, beats a minute. */
    val restingHeartRateBpm: Int? = null,
    /** Heart rate variability (RMSSD) for this day, in milliseconds. */
    val hrvMs: Int? = null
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
    val note: String? = null,
    val restingHeartRateToday: Int? = null,
    val restingHeartRateAverage: Int? = null,
    val hrvToday: Int? = null,
    val hrvAverage: Int? = null
) {
    val hasAnyData: Boolean
        get() = days.any { it.steps != null || it.sleepMinutes != null } ||
            restingHeartRateToday != null || hrvToday != null

    val hasHeartData: Boolean
        get() = restingHeartRateToday != null || hrvToday != null
}

/** The newest weight her scale saved in Health Connect. */
data class ScaleWeight(
    val weightKg: Double,
    /** The day it was measured, in her time zone. */
    val dateIso: String,
    val measuredAtEpochMs: Long
)

enum class HealthConnectStatus {
    /** Health Connect isn't on this phone (or the Android version is too old). */
    NOT_INSTALLED,
    /** Installed, but she hasn't turned the link on in this app. */
    OFF,
    /** Turned on, but access to steps or sleep was not granted. */
    NEEDS_PERMISSION,
    CONNECTED
}
