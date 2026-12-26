package com.sculptflow.domain.model

enum class WorkoutDayType(
    val label: String,
    val shortLabel: String,
    val isGymLiftDay: Boolean = true
) {
    STRETCH("Stretch", "Stretch", isGymLiftDay = false),
    PULL("Pull Day", "Pull"),
    PUSH("Push Day", "Push"),
    LEGS("Legs & Peach", "Legs & Peach"),
    PEACH_A("Legs & Peach", "Legs & Peach"),
    PEACH_B("Legs & Peach", "Legs & Peach"),
    REST_CARDIO("Cardio", "Cardio", isGymLiftDay = false)
}

enum class SessionStatus {
    WORKOUT,
    REST_DAY,
    STREAK_FREEZE
}

enum class StretchPhase(val label: String) {
    PRE_WORKOUT("Pre-workout warm-up"),
    POST_WORKOUT("Post-workout cooldown")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class MuscleGroup(val label: String) {
    BACK("Back"),
    BICEPS("Biceps"),
    SHOULDERS("Shoulders"),
    CHEST("Chest"),
    TRICEPS("Triceps"),
    ABS_CORE("Abs & Core"),
    FOREARMS("Forearms"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    CALVES("Calves"),
    FULL_BODY("Full Body"),
    CARDIO("Cardio & HIIT"),
    REHAB_MOBILITY("Rehab & Mobility"),
    YOGA("Yoga"),
    STRETCH_SCAPULA("Scapula Warm-Up"),
    STRETCH_BACK("Back Cooldown"),
    STRETCH_HIP("Hip Mobility")
}

enum class SetMethodology(val label: String, val shortTag: String) {
    STRAIGHT("Straight Sets", "Straight"),
    PYRAMID("Pyramid Sets", "Pyramid"),
    SUPER_SET("Super Set (S/S)", "Super Set"),
    DROP_SET("Drop Set", "Drop Set"),
    DOUBLE_DROP_SET("Double Drop Set", "2× Drop"),
    REP_OUT("Rep Out Set", "Rep Out"),
    REST_PAUSE("Rest-Pause Set", "Rest-Pause"),
    TEMPO("Tempo Controlled", "Tempo"),
    TIMED_HOLD("Timed Hold / Cardio", "Timed")
}

data class Exercise(
    val id: String,
    val name: String,
    val dayType: WorkoutDayType,
    val muscleGroup: MuscleGroup,
    val setsAndReps: String,
    val isMustPerform: Boolean,
    val methodology: SetMethodology,
    val restPeriodLabel: String,
    val defaultRestSeconds: Int,
    val guidance: String,
    val formCues: List<String>,
    val assetFolder: String,
    val youtubeUrl: String,
    val youtubeAuthor: String,
    val supersetPartnerName: String? = null,
    val isPrePostStretch: Boolean = false,
    val stretchPhase: StretchPhase? = null,
    val defaultSets: Int = 3,
    val defaultReps: Int = 12,
    val defaultDurationMinutes: Int = 0,
    val orderIndex: Int = 0,
    val prGroupId: String = id,
    val thumbnailUrl: String = "",
    val categoryLabel: String? = null,
    val isCatalogExtra: Boolean = false
)

data class RoutineExerciseAddition(
    val id: String,
    val dayType: WorkoutDayType,
    val exerciseId: String,
    val orderIndex: Int = 0,
    val addedAtEpochMs: Long = 0L
)

enum class UnifiedSplitTab(val label: String) {
    STRETCH("Stretch"),
    PULL("Pull"),
    PUSH("Push"),
    LEGS_PEACH("Legs & Peach"),
    REST_CARDIO("Cardio")
}

fun WorkoutDayType.toUnifiedTab(): UnifiedSplitTab = when (this) {
    WorkoutDayType.STRETCH -> UnifiedSplitTab.STRETCH
    WorkoutDayType.PULL -> UnifiedSplitTab.PULL
    WorkoutDayType.PUSH -> UnifiedSplitTab.PUSH
    WorkoutDayType.LEGS,
    WorkoutDayType.PEACH_A,
    WorkoutDayType.PEACH_B -> UnifiedSplitTab.LEGS_PEACH
    WorkoutDayType.REST_CARDIO -> UnifiedSplitTab.REST_CARDIO
}

data class WorkoutSetEntry(
    val setNumber: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val isCompleted: Boolean = false,
    /** True when [weightKg] was filled automatically by whole-card tick, so unticking restores it cleanly. */
    val autoFilledWeight: Boolean = false,
    /** True when [reps] was filled automatically by whole-card tick, so unticking restores it cleanly. */
    val autoFilledReps: Boolean = false
) {
    /** True when both fields were filled automatically by whole-card tick. */
    val autoFilled: Boolean
        get() = autoFilledWeight && autoFilledReps
}

fun parseSetsCsv(raw: String): List<WorkoutSetEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.split("|").mapIndexedNotNull { idx, token ->
        val parts = token.split(":")
        if (parts.size < 4) return@mapIndexedNotNull null
        val setNo = parts[0].toIntOrNull() ?: (idx + 1)
        val weight = parts[1].takeIf { it.isNotBlank() }?.toDoubleOrNull()
        val reps = parts[2].takeIf { it.isNotBlank() }?.toIntOrNull()
        val done = parts[3] == "1"
        val flag = parts.getOrNull(4)
        val autoFilledWeight = flag == "a" || flag == "w"
        val autoFilledReps = flag == "a" || flag == "r"
        WorkoutSetEntry(
            setNumber = setNo,
            weightKg = weight,
            reps = reps,
            isCompleted = done,
            autoFilledWeight = autoFilledWeight,
            autoFilledReps = autoFilledReps
        )
    }
}

fun serializeSetsCsv(sets: List<WorkoutSetEntry>): String =
    sets.sortedBy { it.setNumber }.joinToString("|") { set ->
        // Keep 3 decimals so lbs entries (stored as kg) round-trip exactly to what was typed.
        val w = set.weightKg?.let { kg ->
            if (kg % 1.0 == 0.0) {
                kg.toLong().toString()
            } else {
                java.math.BigDecimal.valueOf(kg)
                    .setScale(3, java.math.RoundingMode.HALF_UP)
                    .stripTrailingZeros()
                    .toPlainString()
            }
        }.orEmpty()
        val r = set.reps?.toString().orEmpty()
        val d = if (set.isCompleted) "1" else "0"
        val flag = when {
            set.autoFilledWeight && set.autoFilledReps -> ":a"
            set.autoFilledWeight -> ":w"
            set.autoFilledReps -> ":r"
            else -> ""
        }
        "${set.setNumber}:$w:$r:$d$flag"
    }

data class ExerciseLogEntry(
    val id: String,
    val dateIso: String,
    val exerciseId: String,
    val exerciseName: String,
    val dayType: WorkoutDayType,
    val muscleGroup: MuscleGroup,
    val isCompleted: Boolean,
    val weightKg: Double? = null,
    val completedSets: Int? = null,
    val completedReps: String? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = 0L,
    val setsDetail: List<WorkoutSetEntry> = emptyList(),
    /** How the exercise felt today (Easy / Right / Hard), or null when she didn't rate it. */
    val effort: EffortRating? = null
) {
    /**
     * The whole exercise is done: every planned set is ticked, or it was ticked as a whole.
     * [isCompleted] only says that something was logged, so 2 of 4 sets still count for volume
     * and records without the exercise reading as finished.
     */
    val isFullyLogged: Boolean
        get() = isCompleted && setsDetail.all { it.isCompleted }

    /**
     * Weight moved in this exercise, from the sets that were really ticked. Falls back to
     * sets x average reps x weight for entries saved without per-set detail.
     */
    fun volumeKg(defaultSets: Int, defaultReps: Int): Double {
        if (muscleGroup == MuscleGroup.CARDIO) return 0.0
        val reps = averageReps(completedReps) ?: defaultReps
        val weight = weightKg ?: 0.0
        val ticked = setsDetail.filter { it.isCompleted }
        return if (ticked.isNotEmpty()) {
            ticked.sumOf { (it.weightKg ?: weight) * (it.reps ?: reps) }
        } else {
            (completedSets ?: defaultSets) * reps * weight
        }
    }
}

/** Average of the numbers in a reps label such as "12,10,8", or null when there are none. */
fun averageReps(label: String?): Int? =
    label?.let { raw -> Regex("\\d+").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList() }
        ?.takeIf { it.isNotEmpty() }
        ?.average()
        ?.toInt()

/** "11" when every set matched, otherwise "12, 10, 8". */
fun compactReps(label: String?): String {
    val values = label.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
    return if (values.distinct().size == 1) values.first() else values.joinToString(", ")
}

/** Readable sets and reps: "3 × 11" when every set matched, otherwise "12, 10, 8 reps". */
fun setsRepsLabel(sets: Int?, reps: String?): String {
    val values = reps.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
    return when {
        values.isEmpty() -> sets?.let { if (it == 1) "1 set" else "$it sets" }.orEmpty()
        values.distinct().size > 1 -> "${values.joinToString(", ")} reps"
        else -> "${sets ?: values.size} × ${values.first()}"
    }
}

private fun WorkoutDayType.mergedSplit(): WorkoutDayType = when (this) {
    WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
    else -> this
}

/**
 * Which split a day belongs to. With nothing logged yet it follows the tab she picked. Once there
 * is work logged, one extra exercise from another split never renames the day: the label only
 * moves when the other split has more exercises logged.
 */
fun resolveDayType(
    current: WorkoutDayType,
    requested: WorkoutDayType,
    loggedTypes: List<WorkoutDayType>
): WorkoutDayType {
    if (loggedTypes.isEmpty() || current.mergedSplit() == requested.mergedSplit()) return requested
    val forRequested = loggedTypes.count { it.mergedSplit() == requested.mergedSplit() }
    val forCurrent = loggedTypes.count { it.mergedSplit() == current.mergedSplit() }
    return if (forRequested > forCurrent) requested else current
}

enum class CycleEnergyTag(val label: String, val guidance: String) {
    PERIOD("Period", "Honor lower energy & expect normal +0.5-1.5 kg scale water shifts."),
    FOLLICULAR("Follicular", "Rising energy window - great week for progressive overload."),
    OVULATION("Peak phase", "Strength peak window - prioritize key lifts and crisp form."),
    LUTEAL("Luteal", "Warmth & slightly faster fatigue are normal - pace rests generously."),
    LOW_ENERGY("Low energy", "Machine swaps or an active rest day protect consistency cleanly.")
}

data class DailyWorkoutLog(
    val dateIso: String,
    val dayType: WorkoutDayType,
    val entries: List<ExerciseLogEntry>,
    val completedStretchIds: Set<String> = emptySet(),
    val notes: String = "",
    val status: SessionStatus = SessionStatus.WORKOUT,
    val swappedExerciseIds: Map<String, String> = emptyMap(),
    val cyclePhaseTag: CycleEnergyTag? = null
) {
    val completedExercises: List<ExerciseLogEntry>
        get() = entries.filter { it.isCompleted }

    val completedCount: Int
        get() = completedExercises.size

    val isRestDay: Boolean
        get() = status == SessionStatus.REST_DAY

    val isStreakFrozen: Boolean
        get() = status == SessionStatus.STREAK_FREEZE

    val hasWorkoutActivity: Boolean
        get() = status == SessionStatus.WORKOUT && (completedCount > 0 || completedStretchIds.isNotEmpty())

    val hasAnyActivity: Boolean
        get() = hasWorkoutActivity
}

data class StreakFreezeSummary(
    val yearMonth: String = "",
    val monthlyAllowance: Int = 3,
    val usedThisMonth: Int = 0,
    val freezesRemaining: Int = 3,
    val frozenDates: Set<String> = emptySet(),
    val restDates: Set<String> = emptySet(),
    val missedYesterdayDateIso: String? = null
)

data class AttendanceStats(
    val totalGymDays: Int = 0,
    val thisMonthGymDays: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val pushCount: Int = 0,
    val pullCount: Int = 0,
    val legsAndPeachCount: Int = 0,
    val cardioCount: Int = 0,
    val restDayCount: Int = 0,
    val freezeCount: Int = 0,
    val freezeSummary: StreakFreezeSummary = StreakFreezeSummary(),
    val lastWorkoutDateIso: String? = null,
    val lastWorkoutDayType: WorkoutDayType? = null
)

data class TrainingTerm(
    val title: String,
    val badge: String,
    val description: String
)

data class PersonalBest(
    val exerciseId: String,
    val exerciseName: String,
    val maxWeightKg: Double,
    val repsLabel: String,
    val dateIso: String
)

data class PreviousPerformanceHint(
    val prGroupId: String,
    val weightKg: Double?,
    val repsLabel: String?,
    val dateIso: String,
    /** How the last two sessions of this movement felt, newest first (only the ones she rated or logged). */
    val recentEfforts: List<PastEffort> = emptyList()
) {
    fun formatLabel(): String = buildString {
        append("Last: ")
        weightKg?.let { kg ->
            append(if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else "$kg kg")
        }
        if (!repsLabel.isNullOrBlank()) {
            if (weightKg != null) append(" × ")
            append(repsLabel)
        }
    }

    fun shouldSuggestWeightBump(targetDefaultReps: Int): Boolean {
        val loggedReps = repsLabel?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() } ?: return false
        return weightKg != null && weightKg > 0.0 && loggedReps >= targetDefaultReps
    }
}

/** One past session's rating. [onHarderCycleDay] is filled in only while cycle-aware training is on. */
data class PastEffort(
    val dateIso: String,
    val effort: EffortRating?,
    val onHarderCycleDay: Boolean = false
)

data class WeeklyVolumePoint(
    val weekLabel: String,
    val volumeKg: Double,
    val sessionsCount: Int
)

data class ExerciseProgression(
    val prGroupId: String,
    val exerciseName: String,
    val previousWeightKg: Double,
    val latestWeightKg: Double,
    val weightDeltaKg: Double,
    val latestReps: String,
    val latestDateIso: String
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val progressLabel: String,
    val progressFraction: Float,
    val isUnlocked: Boolean
)

data class WeekDayActivitySquare(
    val dateIso: String,
    val dayLetter: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val hasWorkout: Boolean,
    val isRestDay: Boolean,
    val isStreakFrozen: Boolean
)

data class MuscleBalanceAxis(
    val label: String,
    val currentScore: Float,
    val previousScore: Float
)

data class WeeklyMuscleMapSummary(
    val weekDays: List<WeekDayActivitySquare>,
    val stimulusByMuscle: Map<MuscleGroup, Float>,
    val radarAxes: List<MuscleBalanceAxis>,
    val weekWorkoutsCount: Int,
    val weekVolumeKg: Double,
    val weekSetsCount: Int,
    /** Completed working sets per muscle group over the last 7 days. */
    val setsByMuscle: Map<MuscleGroup, Int> = emptyMap(),
    /** Exercise names trained per muscle group over the last 7 days. */
    val exercisesByMuscle: Map<MuscleGroup, List<String>> = emptyMap()
)

data class ProgressSummary(
    val totalVolumeKg: Double = 0.0,
    val totalSetsLogged: Int = 0,
    val totalCardioMinutes: Int = 0,
    val weeklyVolumeBars: List<WeeklyVolumePoint> = emptyList(),
    val progressions: List<ExerciseProgression> = emptyList(),
    val muscleCounts: List<Pair<MuscleGroup, Int>> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val weeklyMuscleSummary: WeeklyMuscleMapSummary? = null
)

enum class BodyMetricType(
    val label: String,
    val unit: String,
    val stepSmall: Double,
    val stepLarge: Double,
    val defaultSeedValue: Double,
    val minValue: Double,
    val maxValue: Double
) {
    WEIGHT("Weight", "kg", 0.1, 0.5, 58.0, 30.0, 200.0),
    WAIST("Waist", "cm", 0.5, 1.0, 68.0, 40.0, 160.0),
    HIP_GLUTES("Glutes / Hips", "cm", 0.5, 1.0, 96.0, 55.0, 180.0),
    THIGH("Thigh", "cm", 0.5, 1.0, 54.0, 30.0, 110.0),
    ARM("Arm", "cm", 0.2, 0.5, 27.0, 15.0, 65.0),
    NECK("Neck", "cm", 0.5, 1.0, 32.0, 22.0, 50.0)
}

data class BodyMetricEntry(
    val id: String,
    val dateIso: String,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipGlutesCm: Double? = null,
    val thighCm: Double? = null,
    val armCm: Double? = null,
    val neckCm: Double? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = 0L,
    val photoUri: String? = null
) {
    fun valueFor(type: BodyMetricType): Double? = when (type) {
        BodyMetricType.WEIGHT -> weightKg
        BodyMetricType.WAIST -> waistCm
        BodyMetricType.HIP_GLUTES -> hipGlutesCm
        BodyMetricType.THIGH -> thighCm
        BodyMetricType.ARM -> armCm
        BodyMetricType.NECK -> neckCm
    }
}

data class BodyMetricPoint(
    val dateIso: String,
    val value: Double
)

data class BodyMetricTrend(
    val type: BodyMetricType,
    val points: List<BodyMetricPoint>,
    val latestValue: Double?,
    val overallDelta: Double?,
    val goalValue: Double? = null
)

/** How a perk is earned. */
enum class PerkKind {
    /** Gym days in a row. Starts a new round after the last one. */
    STREAK,

    /** Every gym day ever logged; never resets. */
    TOTAL_DAYS,

    /** The first strength goal she reaches. */
    FIRST_GOAL,

    /** New personal bests. */
    RECORDS,

    /** The first workout after a week or more away. */
    COMEBACK,

    /** A workout on her birthday; comes back every year. */
    BIRTHDAY,

    /** Every kilo she ever lifted, added up. */
    TOTAL_LIFTED_KG
}

data class PerkDefinition(
    val id: String,
    val kind: PerkKind,
    val target: Int,
    val defaultTitle: String,
    val defaultSubtitle: String,
    /** Meant to be kept for the right moment, so an unclaimed one doesn't look forgotten. */
    val savedForLater: Boolean = false
)

data class PerkRecord(
    val perkId: String,
    val customTitle: String? = null,
    val customSubtitle: String? = null,
    val unlockedDateIso: String? = null,
    val isScratched: Boolean = false,
    val isClaimed: Boolean = false,
    val claimedDateIso: String? = null
)

data class BoyfriendPerk(
    /** Definition id, with "@2" and so on added from the second streak round, or "@2027" for a birthday. */
    val id: String,
    val kind: PerkKind,
    val target: Int,
    val title: String,
    val subtitle: String,
    val isUnlocked: Boolean,
    val isScratched: Boolean,
    val isClaimed: Boolean,
    val unlockedDateIso: String? = null,
    /** Days, personal bests or kilos counted towards [target] so far. */
    val progress: Int = 0,
    val round: Int = 1,
    val savedForLater: Boolean = false,
    /** Null when it isn't claimed, or was claimed before the app kept this date. */
    val claimedDateIso: String? = null
) {
    val definitionId: String
        get() = id.substringBefore('@')

    /** Never shown or hinted at until it is earned. */
    val isSurprise: Boolean
        get() = kind != PerkKind.STREAK && kind != PerkKind.TOTAL_DAYS

    val isReadyToScratch: Boolean
        get() = isUnlocked && !isScratched

    /**
     * Whether an unopened card may open by itself or show in the recap on [todayIso]. The birthday one
     * only does on the birthday; any other day it waits on the Perks tab.
     */
    fun canPopUpOn(todayIso: String): Boolean =
        isReadyToScratch && (kind != PerkKind.BIRTHDAY || unlockedDateIso == todayIso)

    val remaining: Int
        get() = (target - progress).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (target <= 0) 1f else (progress.toFloat() / target).coerceIn(0f, 1f)
}

/** The locked perk she is closest to. */
fun List<BoyfriendPerk>.nextToEarn(): BoyfriendPerk? =
    filter { !it.isUnlocked }.minByOrNull { it.remaining }

/** Perks unlocked within the given calendar year and month (ISO date prefix match). */
fun List<BoyfriendPerk>.countUnlockedIn(month: java.time.YearMonth): Int {
    val prefix = month.toString()
    return count { perk -> perk.isUnlocked && perk.unlockedDateIso?.startsWith(prefix) == true }
}
