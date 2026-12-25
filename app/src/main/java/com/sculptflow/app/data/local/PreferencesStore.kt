package com.sculptflow.app.data.local

import android.content.Context
import com.sculptflow.app.platform.ProfilePhotoStore
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutDayType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.Locale

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultRestSeconds: Int = 90,
    val autoStartRestTimer: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val metricGoals: Map<BodyMetricType, Double?> = emptyMap(),
    val userHeightCm: Double? = null,
    val userAgeYears: Int? = null,
    /** Her birthday, when she gave one; [userAgeYears] then follows it and grows on her birthday. */
    val userBirthDateIso: String? = null,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val goalFocus: BodyGoalFocus = BodyGoalFocus.MAINTAIN,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val hydrationDateIso: String = LocalDate.now().toString(),
    val hydrationMl: Int = 0,
    val gymReminderEnabled: Boolean = false,
    val gymReminderHour: Int = 19,
    val gymReminderMinute: Int = 0,
    val streakSaverEnabled: Boolean = true,
    val hasSeenWelcome: Boolean = false,
    val batteryPromptDismissed: Boolean = false,
    /** "avatar:<id>" for one of the drawn avatars, [PROFILE_PHOTO] for her own photo, or null. */
    val profilePicture: String? = null,
    /** Changes whenever her photo changes, so the screen shows the new one. */
    val profilePhotoStamp: Long = 0L,
    /**
     * Built-in exercises she took out of a day's routine, as "DAY__exerciseId" (Legs for both
     * Legs & Peach days). Only the plan changes: her logged history for them stays.
     */
    val removedRoutineExercises: Set<String> = emptySet(),
    /** The day she closed the cycle note; it stays closed for the rest of that day. */
    val cycleNoteDismissedIso: String? = null,
    /**
     * Her own Plates switch per exercise id, from the guide: true shows the Plates helper, false
     * hides it. Exercises not in here follow the equipment in their name (see PlateLoading).
     */
    val plateOverrides: Map<String, Boolean> = emptyMap()
)

/** Closing the cycle note hides it for the rest of that day only. */
const val CYCLE_NOTE_QUIET_DAYS = 1L

const val PROFILE_PHOTO = "photo"
const val PROFILE_AVATAR_PREFIX = "avatar:"

class PreferencesStore(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = context.getSharedPreferences("sculpt_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<UserPreferences> = _state.asStateFlow()

    /** Fun comparisons shown so far, oldest first, so she gets a different one each time. */
    var seenFunFacts: List<String>
        get() = prefs.getString(KEY_FUN_FACTS, null)?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        set(value) = prefs.edit().putString(KEY_FUN_FACTS, value.joinToString(",")).apply()

    private fun readState(): UserPreferences {
        val goals = BodyMetricType.entries.associateWith { type ->
            val raw = prefs.getString(goalKey(type), null)?.replace(',', '.')
            raw?.toDoubleOrNull()
        }
        val heightRaw = prefs.getString(KEY_HEIGHT_CM, null)?.replace(',', '.')?.toDoubleOrNull()
            ?.takeIf { it in 90.0..240.0 }
        val todayIso = LocalDate.now().toString()
        val savedHydrationDate = prefs.getString(KEY_HYDRATION_DATE, todayIso) ?: todayIso
        val hydrationVal = if (savedHydrationDate == todayIso) {
            prefs.getInt(KEY_HYDRATION_ML, 0).coerceIn(0, 6000)
        } else 0
        val birthDate = prefs.getString(KEY_BIRTH_DATE, null)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.takeIf { ageFrom(it) in 15..85 }
        val ageVal = birthDate?.let(::ageFrom) ?: prefs.getInt(KEY_AGE_YEARS, -1).takeIf { it in 15..85 }
        return UserPreferences(
            themeMode = runCatching {
                AppThemeMode.valueOf(
                    prefs.getString(KEY_THEME, AppThemeMode.SYSTEM.name)
                        ?: AppThemeMode.SYSTEM.name
                )
            }.getOrDefault(AppThemeMode.SYSTEM),
            defaultRestSeconds = prefs.getInt(KEY_REST_SECONDS, 90).coerceIn(30, 240),
            autoStartRestTimer = prefs.getBoolean(KEY_AUTO_REST, false),
            keepScreenAwake = prefs.getBoolean(KEY_KEEP_AWAKE, false),
            metricGoals = goals,
            userHeightCm = heightRaw,
            userAgeYears = ageVal,
            userBirthDateIso = birthDate?.toString(),
            activityLevel = runCatching {
                ActivityLevel.valueOf(prefs.getString(KEY_ACTIVITY_LEVEL, ActivityLevel.MODERATE.name) ?: ActivityLevel.MODERATE.name)
            }.getOrDefault(ActivityLevel.MODERATE),
            goalFocus = runCatching {
                BodyGoalFocus.valueOf(prefs.getString(KEY_GOAL_FOCUS, BodyGoalFocus.MAINTAIN.name) ?: BodyGoalFocus.MAINTAIN.name)
            }.getOrDefault(BodyGoalFocus.MAINTAIN),
            weightUnit = runCatching {
                WeightUnit.valueOf(prefs.getString(KEY_WEIGHT_UNIT, WeightUnit.KG.name) ?: WeightUnit.KG.name)
            }.getOrDefault(WeightUnit.KG),
            lengthUnit = runCatching {
                LengthUnit.valueOf(prefs.getString(KEY_LENGTH_UNIT, LengthUnit.CM.name) ?: LengthUnit.CM.name)
            }.getOrDefault(LengthUnit.CM),
            hydrationDateIso = todayIso,
            hydrationMl = hydrationVal,
            gymReminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
            gymReminderHour = prefs.getInt(KEY_REMINDER_HOUR, 19).coerceIn(5, 22),
            gymReminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            streakSaverEnabled = prefs.getBoolean(KEY_STREAK_SAVER, true),
            hasSeenWelcome = prefs.getBoolean(KEY_WELCOME_SEEN, false),
            batteryPromptDismissed = prefs.getBoolean(KEY_BATTERY_PROMPT_DISMISSED, false),
            profilePicture = prefs.getString(KEY_PROFILE_PICTURE, null)?.takeIf(::isUsablePicture),
            profilePhotoStamp = photoStamp(),
            removedRoutineExercises = prefs.getStringSet(KEY_REMOVED_ROUTINE, null)?.toSet().orEmpty(),
            cycleNoteDismissedIso = prefs.getString(KEY_CYCLE_NOTE_DISMISSED, null),
            plateOverrides = parsePlateOverrides(prefs.getStringSet(KEY_PLATE_OVERRIDES, null).orEmpty())
        )
    }

    /** She closed today's cycle note with its X. */
    fun dismissCycleNote(todayIso: String) {
        prefs.edit().putString(KEY_CYCLE_NOTE_DISMISSED, todayIso).apply()
        _state.value = _state.value.copy(cycleNoteDismissedIso = todayIso)
    }

    /** Her Plates switch for one exercise; null goes back to following its equipment. */
    fun setPlatesShown(exerciseId: String, shown: Boolean?) {
        if (exerciseId.isBlank() || exerciseId.contains('=')) return
        val next = if (shown == null) _state.value.plateOverrides - exerciseId else _state.value.plateOverrides + (exerciseId to shown)
        savePlateOverrides(next)
    }

    /** From a backup: replaces the whole list. */
    fun setPlateOverrides(overrides: Map<String, Boolean>) {
        savePlateOverrides(overrides.filterKeys { it.isNotBlank() && !it.contains('=') })
    }

    private fun savePlateOverrides(overrides: Map<String, Boolean>) {
        val raw = overrides.mapTo(HashSet()) { (id, shown) -> "$id=${if (shown) "on" else "off"}" }
        prefs.edit().putStringSet(KEY_PLATE_OVERRIDES, raw).apply()
        _state.value = _state.value.copy(plateOverrides = overrides)
    }

    private fun parsePlateOverrides(raw: Set<String>): Map<String, Boolean> = raw.mapNotNull { item ->
        val id = item.substringBeforeLast('=', "")
        when (item.substringAfterLast('=', "")) {
            "on" -> id to true
            "off" -> id to false
            else -> null
        }?.takeIf { it.first.isNotBlank() }
    }.toMap()

    /** Takes a built-in exercise out of [day]'s routine. Logged workouts are not touched. */
    fun removeRoutineExercise(day: WorkoutDayType, exerciseId: String) {
        saveRemovedRoutine(_state.value.removedRoutineExercises + routineKey(day, exerciseId))
    }

    /** Puts a built-in exercise back into [day]'s routine. */
    fun restoreRoutineExercise(day: WorkoutDayType, exerciseId: String) {
        val key = routineKey(day, exerciseId)
        if (key in _state.value.removedRoutineExercises) saveRemovedRoutine(_state.value.removedRoutineExercises - key)
    }

    /** Puts every built-in exercise she removed from [day] back. */
    fun restoreRoutineDay(day: WorkoutDayType) {
        val prefix = routineKey(day, "")
        saveRemovedRoutine(_state.value.removedRoutineExercises.filterNot { it.startsWith(prefix) }.toSet())
    }

    /** From a backup: replaces the whole list. */
    fun setRemovedRoutineExercises(keys: Set<String>) {
        saveRemovedRoutine(keys.filter { it.contains("__") }.toSet())
    }

    private fun saveRemovedRoutine(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_REMOVED_ROUTINE, HashSet(keys)).apply()
        _state.value = _state.value.copy(removedRoutineExercises = keys)
    }

    private fun photoStamp(): Long = ProfilePhotoStore.file(appContext).lastModified()

    /** An avatar id that looks right, or her photo when the file is really there. */
    private fun isUsablePicture(value: String): Boolean = when {
        value == PROFILE_PHOTO -> ProfilePhotoStore.exists(appContext)
        value.startsWith(PROFILE_AVATAR_PREFIX) -> value.removePrefix(PROFILE_AVATAR_PREFIX).matches(Regex("[a-z_]{1,32}"))
        else -> false
    }

    /**
     * Saves her profile picture choice; null goes back to the plain placeholder. A choice that can't
     * be shown (her photo when its file is missing) changes nothing.
     */
    fun setProfilePicture(value: String?) {
        if (value != null && !isUsablePicture(value)) return
        val usable = value
        val editor = prefs.edit()
        if (usable == null) editor.remove(KEY_PROFILE_PICTURE) else editor.putString(KEY_PROFILE_PICTURE, usable)
        editor.apply()
        _state.value = _state.value.copy(profilePicture = usable, profilePhotoStamp = photoStamp())
    }

    fun dismissBatteryPrompt() {
        prefs.edit().putBoolean(KEY_BATTERY_PROMPT_DISMISSED, true).apply()
        _state.value = _state.value.copy(batteryPromptDismissed = true)
    }

    fun markWelcomeSeen() {
        prefs.edit().putBoolean(KEY_WELCOME_SEEN, true).apply()
        _state.value = _state.value.copy(hasSeenWelcome = true)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setDefaultRestSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(30, 240)
        prefs.edit().putInt(KEY_REST_SECONDS, clamped).apply()
        _state.value = _state.value.copy(defaultRestSeconds = clamped)
    }

    fun setAutoStartRestTimer(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_REST, enabled).apply()
        _state.value = _state.value.copy(autoStartRestTimer = enabled)
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_AWAKE, enabled).apply()
        _state.value = _state.value.copy(keepScreenAwake = enabled)
    }

    fun setBodyMetricGoal(type: BodyMetricType, goalValue: Double?) {
        val editor = prefs.edit()
        if (goalValue == null || goalValue <= 0.0) {
            editor.remove(goalKey(type))
        } else {
            editor.putString(goalKey(type), String.format(Locale.US, "%.1f", goalValue))
        }
        editor.apply()
        val updatedGoals = _state.value.metricGoals.toMutableMap().apply {
            this[type] = goalValue?.takeIf { it > 0.0 }
        }
        _state.value = _state.value.copy(metricGoals = updatedGoals)
    }

    fun setUserHeightCm(heightCm: Double?) {
        val valid = heightCm?.takeIf { it in 90.0..240.0 }
        val editor = prefs.edit()
        if (valid == null) {
            editor.remove(KEY_HEIGHT_CM)
        } else {
            editor.putString(KEY_HEIGHT_CM, String.format(Locale.US, "%.1f", valid))
        }
        editor.apply()
        _state.value = _state.value.copy(userHeightCm = valid)
    }

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_WEIGHT_UNIT, unit.name).apply()
        _state.value = _state.value.copy(weightUnit = unit)
    }

    fun setLengthUnit(unit: LengthUnit) {
        prefs.edit().putString(KEY_LENGTH_UNIT, unit.name).apply()
        _state.value = _state.value.copy(lengthUnit = unit)
    }

    fun setUserProfile(
        ageYears: Int?,
        activityLevel: ActivityLevel,
        goalFocus: BodyGoalFocus
    ) {
        val validAge = ageYears?.takeIf { it in 15..85 }
        val editor = prefs.edit()
        if (validAge == null) editor.remove(KEY_AGE_YEARS) else editor.putInt(KEY_AGE_YEARS, validAge)
        // An age set by hand that doesn't match her saved birthday wins over the birthday.
        val birth = _state.value.userBirthDateIso
        val keepBirth = birth != null && validAge != null &&
            runCatching { ageFrom(LocalDate.parse(birth)) }.getOrNull() == validAge
        if (!keepBirth) editor.remove(KEY_BIRTH_DATE)
        editor.putString(KEY_ACTIVITY_LEVEL, activityLevel.name)
        editor.putString(KEY_GOAL_FOCUS, goalFocus.name)
        editor.apply()
        _state.value = _state.value.copy(
            userAgeYears = validAge,
            userBirthDateIso = if (keepBirth) birth else null,
            activityLevel = activityLevel,
            goalFocus = goalFocus
        )
    }

    /** Saves her birthday and the age it gives today; null forgets the birthday and keeps the age. */
    fun setUserBirthDate(birthDateIso: String?) {
        val birth = birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.takeIf { ageFrom(it) in 15..85 }
        val editor = prefs.edit()
        if (birth == null) {
            editor.remove(KEY_BIRTH_DATE).apply()
            _state.value = _state.value.copy(userBirthDateIso = null)
            return
        }
        val age = ageFrom(birth)
        editor.putString(KEY_BIRTH_DATE, birth.toString()).putInt(KEY_AGE_YEARS, age).apply()
        _state.value = _state.value.copy(userBirthDateIso = birth.toString(), userAgeYears = age)
    }

    private fun ageFrom(birth: LocalDate): Int = java.time.Period.between(birth, LocalDate.now()).years

    /** Resets the in-memory water counter when the calendar day has changed since it was read. */
    fun rolloverHydrationIfNewDay() {
        val todayIso = LocalDate.now().toString()
        val current = _state.value
        if (current.hydrationDateIso != todayIso) {
            _state.value = current.copy(hydrationDateIso = todayIso, hydrationMl = 0)
        }
    }

    fun addHydrationMl(deltaMl: Int) {
        val todayIso = LocalDate.now().toString()
        val currentBase = if (_state.value.hydrationDateIso == todayIso) _state.value.hydrationMl else 0
        val next = (currentBase + deltaMl).coerceIn(0, 6000)
        prefs.edit()
            .putString(KEY_HYDRATION_DATE, todayIso)
            .putInt(KEY_HYDRATION_ML, next)
            .apply()
        _state.value = _state.value.copy(hydrationDateIso = todayIso, hydrationMl = next)
    }

    fun setReminderConfig(
        gymReminderEnabled: Boolean,
        hour: Int,
        minute: Int,
        streakSaverEnabled: Boolean
    ) {
        val clampedHour = hour.coerceIn(5, 22)
        val clampedMin = minute.coerceIn(0, 59)
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, gymReminderEnabled)
            .putInt(KEY_REMINDER_HOUR, clampedHour)
            .putInt(KEY_REMINDER_MINUTE, clampedMin)
            .putBoolean(KEY_STREAK_SAVER, streakSaverEnabled)
            .apply()
        _state.value = _state.value.copy(
            gymReminderEnabled = gymReminderEnabled,
            gymReminderHour = clampedHour,
            gymReminderMinute = clampedMin,
            streakSaverEnabled = streakSaverEnabled
        )
    }

    fun saveWidgetSnapshot(
        splitLabel: String,
        streakDays: Int,
        freezesRemaining: Int,
        nextPerkCaption: String
    ) {
        prefs.edit()
            .putString(KEY_WIDGET_SPLIT, splitLabel)
            .putInt(KEY_WIDGET_STREAK, streakDays)
            .putInt(KEY_WIDGET_FREEZES, freezesRemaining)
            .putString(KEY_WIDGET_PERK, nextPerkCaption)
            .apply()
    }

    private fun goalKey(type: BodyMetricType): String = "metric_goal_${type.name.lowercase()}"

    companion object {
        private const val KEY_FUN_FACTS = "fun_facts_seen"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_REST_SECONDS = "default_rest_seconds"
        private const val KEY_AUTO_REST = "auto_start_rest_timer"
        private const val KEY_KEEP_AWAKE = "keep_screen_awake"
        private const val KEY_HEIGHT_CM = "user_height_cm"
        private const val KEY_AGE_YEARS = "user_age_years"
        private const val KEY_BIRTH_DATE = "user_birth_date"
        private const val KEY_ACTIVITY_LEVEL = "user_activity_level"
        private const val KEY_GOAL_FOCUS = "user_goal_focus"
        private const val KEY_WEIGHT_UNIT = "weight_unit"
        private const val KEY_LENGTH_UNIT = "length_unit"
        private const val KEY_HYDRATION_DATE = "hydration_date_iso"
        private const val KEY_HYDRATION_ML = "hydration_ml"
        private const val KEY_REMINDER_ENABLED = "gym_reminder_enabled"
        private const val KEY_REMINDER_HOUR = "gym_reminder_hour"
        private const val KEY_REMINDER_MINUTE = "gym_reminder_minute"
        private const val KEY_STREAK_SAVER = "streak_saver_enabled"
        private const val KEY_WELCOME_SEEN = "welcome_seen"
        private const val KEY_BATTERY_PROMPT_DISMISSED = "battery_prompt_dismissed"
        private const val KEY_PROFILE_PICTURE = "profile_picture"
        private const val KEY_REMOVED_ROUTINE = "removed_routine_exercises"
        private const val KEY_CYCLE_NOTE_DISMISSED = "cycle_note_dismissed_date"
        private const val KEY_PLATE_OVERRIDES = "plate_overrides"

        /** "LEGS__hip_thrust": both Legs & Peach days share the Legs routine, as routine additions do. */
        fun routineKey(day: WorkoutDayType, exerciseId: String): String {
            val shared = when (day) {
                WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
                else -> day
            }
            return "${shared.name}__$exerciseId"
        }
        const val KEY_WIDGET_SPLIT = "widget_split_label"
        const val KEY_WIDGET_STREAK = "widget_streak_days"
        const val KEY_WIDGET_FREEZES = "widget_freezes_left"
        const val KEY_WIDGET_PERK = "widget_next_perk"
    }
}
