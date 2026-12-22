package com.sculptflow.domain.model

/**
 * One-tap feel rating for an exercise on a given day. It is a plain training log (useful on its
 * own) and the only thing that ever eases a target: the calendar never does.
 */
enum class EffortRating(val label: String) {
    EASY("Easy"),
    RIGHT("Right"),
    HARD("Hard");

    companion object {
        fun fromStorage(raw: String?): EffortRating? =
            raw?.takeIf { it.isNotBlank() }?.let { value -> entries.firstOrNull { it.name == value } }
    }
}

/** Where a logged period start came from. Only MANUAL exists today; the rest are hooks. */
enum class PeriodStartSource {
    MANUAL,
    HEALTH_CONNECT;

    companion object {
        fun fromStorage(raw: String?): PeriodStartSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

data class PeriodStart(
    val dateIso: String,
    val source: PeriodStartSource = PeriodStartSource.MANUAL,
    val loggedAtEpochMs: Long = 0L
)

/**
 * Cycle-aware training is opt-in. Everything it stores stays on the phone; the backup file only
 * carries it when [includeInBackup] is switched on explicitly.
 */
data class CycleSettings(
    val enabled: Boolean = false,
    val includeInBackup: Boolean = false
)

enum class CyclePhase(val label: String) {
    MENSTRUAL("Period"),
    FOLLICULAR("Follicular"),
    OVULATORY("Around ovulation"),
    LUTEAL("Luteal")
}

/**
 * Where today sits in her cycle, worked out only from the period starts she logged.
 *
 * @property cycleLengthDays her median cycle length, or 28 until two starts are logged.
 * @property lengthIsPersonal true once the length comes from her own logged cycles.
 * @property isStale true when the last logged start is so long ago that a start was probably
 *   missed; the app then asks for a fresh log instead of guessing.
 */
data class CycleEstimate(
    val todayIso: String,
    val lastStartIso: String,
    val cycleDay: Int,
    val cycleLengthDays: Int,
    val lengthIsPersonal: Boolean,
    val phase: CyclePhase,
    val daysUntilNextPeriod: Int,
    val loggedStarts: Int,
    val isStale: Boolean
)

/** A soft, non-prescriptive note for a likely harder day. Never shown outside the app screens. */
data class CycleDayNote(
    val isPersonal: Boolean,
    val title: String,
    val message: String
)

/** Cycle-day ranges used to read her own pattern. */
enum class CycleDayBucket(val label: String, val firstDay: Int, val lastDay: Int) {
    DAYS_1_3("Days 1–3", 1, 3),
    DAYS_4_7("Days 4–7", 4, 7),
    DAYS_8_13("Days 8–13", 8, 13),
    DAYS_14_17("Days 14–17", 14, 17),
    DAYS_18_24("Days 18–24", 18, 24),
    DAYS_25_PLUS("Day 25+", 25, 45);

    fun contains(cycleDay: Int): Boolean = cycleDay in firstDay..lastDay

    companion object {
        fun of(cycleDay: Int): CycleDayBucket? = entries.firstOrNull { it.contains(cycleDay) }
    }
}

/**
 * Her performance in one bucket, relative to her own usual for the same lifts.
 *
 * @property relativePercent average estimated-strength difference vs her usual, e.g. -4.2.
 * @property hardShare share of rated exercises she marked Hard, or null with no ratings.
 */
data class CycleBucketStat(
    val bucket: CycleDayBucket,
    val sessions: Int,
    val relativePercent: Double?,
    val hardShare: Double?,
    val ratedExercises: Int
) {
    val hasEnoughData: Boolean get() = sessions >= CyclePattern.MIN_SESSIONS_PER_BUCKET
}

data class CyclePattern(
    val completedCycles: Int,
    val sessionsAnalyzed: Int,
    val buckets: List<CycleBucketStat>,
    val isReady: Boolean,
    val headline: String,
    val detail: String,
    /** Buckets where her own data shows a dip or mostly-hard sessions. */
    val harderBuckets: Set<CycleDayBucket>
) {
    companion object {
        const val MIN_COMPLETED_CYCLES = 2
        const val MIN_SESSIONS_TOTAL = 6
        const val MIN_SESSIONS_PER_BUCKET = 3
        const val NOTABLE_DIP_PERCENT = 3.0

        fun notReady(completedCycles: Int, sessions: Int, buckets: List<CycleBucketStat> = emptyList()): CyclePattern {
            val cyclesLeft = (MIN_COMPLETED_CYCLES - completedCycles).coerceAtLeast(0)
            val detail = when {
                cyclesLeft > 0 -> {
                    val cycles = if (cyclesLeft == 1) "1 more full cycle" else "$cyclesLeft more full cycles"
                    "Keep logging your period starts and workouts. After $cycles, this shows how your own numbers move across your cycle."
                }
                else ->
                    "You have the cycles logged. A few more weighted workouts spread across your cycle and your pattern shows up here."
            }
            return CyclePattern(
                completedCycles = completedCycles,
                sessionsAnalyzed = sessions,
                buckets = buckets,
                isReady = false,
                headline = "Not enough data yet",
                detail = detail,
                harderBuckets = emptySet()
            )
        }
    }
}

data class CycleInsights(
    val settings: CycleSettings = CycleSettings(),
    val periodStarts: List<PeriodStart> = emptyList(),
    val estimate: CycleEstimate? = null,
    val todayNote: CycleDayNote? = null,
    val pattern: CyclePattern? = null
) {
    val enabled: Boolean get() = settings.enabled

    /** Targets may flex (only when she marks a lift Hard) while the feature is on. */
    val flexEnabled: Boolean get() = settings.enabled
}
