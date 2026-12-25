package com.sculptflow.app.presentation.onboarding

import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.data.local.UserPreferences
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.ProfileSetupAnswers
import com.sculptflow.domain.model.SetupReminder
import com.sculptflow.domain.repository.CycleRepository
import java.time.LocalDate

/**
 * Writes the setup answers to the places the app already reads them from, so nothing new is
 * stored and everything shows up (and can be changed) in More exactly as if she had typed it there:
 *
 * - units, height, age, goal, activity, target weight, gym reminder → [PreferencesStore]
 *   (the same values More › Goals and profile, Body check-in and Reminders save; all in backups)
 * - today's weight and tape measurements → one body check-in, like Body check-in saves
 * - cycle-aware training → the private cycle store, exactly like the switch in More
 *
 * A question she skipped is left alone: the phone keeps what it had.
 */
class ProfileSetupSaver(
    private val prefs: PreferencesStore,
    private val saveCheckIn: suspend (BodyMetricEntry) -> Unit,
    private val cycle: CycleRepository,
    private val onRemindersChanged: (UserPreferences) -> Unit,
    private val onCycleChanged: suspend () -> Unit,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val now: () -> Long = { System.currentTimeMillis() }
) {

    /**
     * Saves [answers] and returns what was actually kept (out-of-range values dropped). The check-in
     * id is one per day, so saving again (Back from the tour and Show me around again, or setup
     * again after the app was closed mid-tour) updates that check-in instead of adding a second.
     */
    suspend fun save(answers: ProfileSetupAnswers, checkInId: String? = null): ProfileSetupAnswers {
        val day = today()
        val clean = answers.sanitized(day)

        prefs.setWeightUnit(clean.weightUnit)
        prefs.setLengthUnit(clean.lengthUnit)
        clean.heightCm?.let(prefs::setUserHeightCm)
        if (clean.ageYears != null || clean.activityLevel != null || clean.goalFocus != null) {
            val current = prefs.state.value
            prefs.setUserProfile(
                ageYears = clean.ageYears ?: current.userAgeYears,
                activityLevel = clean.activityLevel ?: current.activityLevel,
                goalFocus = clean.goalFocus ?: current.goalFocus
            )
        }
        clean.birthDateIso?.let(prefs::setUserBirthDate)
        clean.targetWeightKg?.let { prefs.setBodyMetricGoal(BodyMetricType.WEIGHT, it) }
        clean.reminder?.let { reminder ->
            prefs.setReminderConfig(
                gymReminderEnabled = reminder.enabled,
                hour = reminder.hour,
                minute = reminder.minute,
                streakSaverEnabled = prefs.state.value.streakSaverEnabled
            )
            onRemindersChanged(prefs.state.value)
        }

        clean.toCheckIn(id = checkInId ?: "$CHECK_IN_ID_PREFIX$day", dateIso = day.toString(), loggedAtEpochMs = now())?.let { saveCheckIn(it) }

        when (clean.cycleAware) {
            true -> {
                cycle.setEnabled(true)
                clean.lastPeriodStartIso?.let { cycle.logPeriodStart(it) }
                runCatching { onCycleChanged() }
            }
            false -> if (cycle.currentSettings().enabled) cycle.setEnabled(false)
            null -> Unit
        }
        return clean
    }

    companion object {
        const val CHECK_IN_ID_PREFIX = "profile-setup-"

        /**
         * Where setup starts: whatever the phone already has (units, height, age, goal, activity,
         * reminder, cycle switch), so opening it again never shows blank answers she already gave.
         * Weight and measurements always start empty: they become a new check-in.
         */
        fun startingAnswers(prefs: UserPreferences, cycleOn: Boolean): ProfileSetupAnswers =
            ProfileSetupAnswers(
                weightUnit = prefs.weightUnit,
                lengthUnit = prefs.lengthUnit,
                heightCm = prefs.userHeightCm,
                ageYears = prefs.userAgeYears,
                birthDateIso = prefs.userBirthDateIso,
                goalFocus = prefs.goalFocus.takeIf { prefs.userAgeYears != null || it != BodyGoalFocus.MAINTAIN },
                targetWeightKg = prefs.metricGoals[BodyMetricType.WEIGHT],
                activityLevel = prefs.activityLevel.takeIf { prefs.userAgeYears != null || it != ActivityLevel.MODERATE },
                reminder = if (prefs.gymReminderEnabled) {
                    SetupReminder(enabled = true, hour = prefs.gymReminderHour, minute = prefs.gymReminderMinute)
                } else {
                    null
                },
                cycleAware = if (cycleOn) true else null
            )
    }
}
