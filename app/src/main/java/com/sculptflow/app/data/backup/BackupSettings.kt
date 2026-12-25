package com.sculptflow.app.data.backup

import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.data.local.UserPreferences
import com.sculptflow.domain.model.BodyMetricType
import kotlinx.serialization.Serializable

/**
 * Her settings, from schema 6. Anything missing or unknown leaves the phone's own value alone.
 * Not in here: today's water, and Health Connect, which needs its access allowed on each phone.
 */
@Serializable
data class BackupSettingsDto(
    val themeMode: String? = null,
    val defaultRestSeconds: Int? = null,
    val autoStartRestTimer: Boolean? = null,
    val keepScreenAwake: Boolean? = null,
    val bodyGoals: Map<String, Double>? = null,
    val heightCm: Double? = null,
    val ageYears: Int? = null,
    /** From 1.1.0; older backups simply don't have it. */
    val birthDateIso: String? = null,
    val activityLevel: String? = null,
    val goalFocus: String? = null,
    val weightUnit: String? = null,
    val lengthUnit: String? = null,
    val gymReminderEnabled: Boolean? = null,
    val gymReminderHour: Int? = null,
    val gymReminderMinute: Int? = null,
    val streakSaverEnabled: Boolean? = null
)

fun UserPreferences.toBackup() = BackupSettingsDto(
    themeMode = themeMode.name,
    defaultRestSeconds = defaultRestSeconds,
    autoStartRestTimer = autoStartRestTimer,
    keepScreenAwake = keepScreenAwake,
    bodyGoals = metricGoals.mapNotNull { (type, goal) -> goal?.let { type.name to it } }.toMap(),
    heightCm = userHeightCm,
    ageYears = userAgeYears,
    birthDateIso = userBirthDateIso,
    activityLevel = activityLevel.name,
    goalFocus = goalFocus.name,
    weightUnit = weightUnit.name,
    lengthUnit = lengthUnit.name,
    gymReminderEnabled = gymReminderEnabled,
    gymReminderHour = gymReminderHour,
    gymReminderMinute = gymReminderMinute,
    streakSaverEnabled = streakSaverEnabled
)

fun PreferencesStore.restore(backup: BackupSettingsDto) {
    val now = state.value
    named(backup.themeMode, now.themeMode).let(::setThemeMode)
    backup.defaultRestSeconds?.let(::setDefaultRestSeconds)
    backup.autoStartRestTimer?.let(::setAutoStartRestTimer)
    backup.keepScreenAwake?.let(::setKeepScreenAwake)
    backup.bodyGoals?.let { goals -> BodyMetricType.entries.forEach { setBodyMetricGoal(it, goals[it.name]) } }
    backup.heightCm?.let(::setUserHeightCm)
    setUserProfile(
        ageYears = backup.ageYears ?: now.userAgeYears,
        activityLevel = named(backup.activityLevel, now.activityLevel),
        goalFocus = named(backup.goalFocus, now.goalFocus)
    )
    backup.birthDateIso?.let(::setUserBirthDate)
    named(backup.weightUnit, now.weightUnit).let(::setWeightUnit)
    named(backup.lengthUnit, now.lengthUnit).let(::setLengthUnit)
    setReminderConfig(
        gymReminderEnabled = backup.gymReminderEnabled ?: now.gymReminderEnabled,
        hour = backup.gymReminderHour ?: now.gymReminderHour,
        minute = backup.gymReminderMinute ?: now.gymReminderMinute,
        streakSaverEnabled = backup.streakSaverEnabled ?: now.streakSaverEnabled
    )
}

private inline fun <reified T : Enum<T>> named(name: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: fallback
