package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.AttendanceStats
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.StreakFreezeSummary
import com.sculptflow.domain.model.WorkoutDayType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

/**
 * Computes attendance counts, split breakdown, monthly non-rollable Streak Freezes
 * (max 3 per calendar month), planned Rest Days, and missed-yesterday rescue eligibility.
 */
class ObserveAttendanceStatsUseCase(
    private val workoutLogRepository: WorkoutLogRepositoryCompat = UnusedCompat
) {
    // Primary constructor matching existing injection sites
    constructor(workoutLogRepository: com.sculptflow.domain.repository.WorkoutLogRepository) : this(
        RepositoryAdapter(workoutLogRepository)
    )

    interface WorkoutLogRepositoryCompat {
        fun observeAllLogs(): Flow<List<DailyWorkoutLog>>
    }

    private class RepositoryAdapter(
        private val repo: com.sculptflow.domain.repository.WorkoutLogRepository
    ) : WorkoutLogRepositoryCompat {
        override fun observeAllLogs(): Flow<List<DailyWorkoutLog>> = repo.observeAllLogs()
    }

    private object UnusedCompat : WorkoutLogRepositoryCompat {
        override fun observeAllLogs(): Flow<List<DailyWorkoutLog>> =
            kotlinx.coroutines.flow.flowOf(emptyList())
    }

    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<AttendanceStats> =
        workoutLogRepository.observeAllLogs().map { logs ->
            computeStats(logs, today)
        }

    fun computeStats(logs: List<DailyWorkoutLog>, today: LocalDate): AttendanceStats {
        val workoutLogs = logs.filter { it.hasWorkoutActivity }
        val freezeLogs = logs.filter { it.isStreakFrozen }
        val restLogs = logs.filter { it.isRestDay }

        val workoutDates = workoutLogs
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .distinct()
            .sorted()

        val freezeDates = freezeLogs
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { it !in workoutDates }
            .distinct()
            .sorted()

        val restDates = restLogs
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { it !in workoutDates && it !in freezeDates }
            .distinct()
            .sorted()

        val currentMonth = YearMonth.from(today)
        val thisMonthCount = workoutDates.count { YearMonth.from(it) == currentMonth }

        // Strictly non-rollable: each calendar month has its own 3-freeze cap.
        val validFreezeDates = enforceMonthlyFreezeCap(freezeDates, MONTHLY_FREEZE_ALLOWANCE)
        val usedThisMonth = validFreezeDates.count { YearMonth.from(it) == currentMonth }
        val freezesRemaining = (MONTHLY_FREEZE_ALLOWANCE - usedThisMonth).coerceAtLeast(0)

        val (currentStreak, longestStreak) = calculateProtectedStreaks(
            workoutDates = workoutDates.toSet(),
            freezeDates = validFreezeDates,
            restDates = restDates.toSet(),
            today = today
        )

        val yesterday = today.minusDays(1)
        val activeBridgeSet = workoutDates.toSet() + validFreezeDates
        // On the 1st of a month, yesterday belongs to the previous month: a freeze for it is
        // charged to that month's allowance, so the streak can still be rescued.
        val yesterdayMonth = YearMonth.from(yesterday)
        val freezesLeftForYesterday = (
            MONTHLY_FREEZE_ALLOWANCE - validFreezeDates.count { YearMonth.from(it) == yesterdayMonth }
            ).coerceAtLeast(0)
        val canRescueYesterday =
            freezesLeftForYesterday > 0 &&
                yesterday !in workoutDates &&
                yesterday !in freezeDates &&
                yesterday !in restDates &&
                hasWorkoutInChainEndingAt(
                    endDate = yesterday.minusDays(1),
                    workoutSet = workoutDates.toSet(),
                    freezeSet = validFreezeDates
                )

        val latestWorkout = workoutLogs.maxByOrNull { it.dateIso }

        return AttendanceStats(
            totalGymDays = workoutDates.size,
            thisMonthGymDays = thisMonthCount,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            pushCount = workoutLogs.count { it.dayType == WorkoutDayType.PUSH },
            pullCount = workoutLogs.count { it.dayType == WorkoutDayType.PULL },
            legsAndPeachCount = workoutLogs.count {
                it.dayType == WorkoutDayType.LEGS ||
                    it.dayType == WorkoutDayType.PEACH_A ||
                    it.dayType == WorkoutDayType.PEACH_B
            },
            cardioCount = workoutLogs.count { it.dayType == WorkoutDayType.REST_CARDIO },
            restDayCount = restDates.size,
            freezeCount = freezeDates.size,
            freezeSummary = StreakFreezeSummary(
                yearMonth = currentMonth.toString(),
                monthlyAllowance = MONTHLY_FREEZE_ALLOWANCE,
                usedThisMonth = usedThisMonth,
                freezesRemaining = freezesRemaining,
                frozenDates = freezeDates.map { it.toString() }.toSet(),
                restDates = restDates.map { it.toString() }.toSet(),
                missedYesterdayDateIso = if (canRescueYesterday) yesterday.toString() else null
            ),
            lastWorkoutDateIso = latestWorkout?.dateIso,
            lastWorkoutDayType = latestWorkout?.dayType
        )
    }

    /** Freezes still available in [month], using the same cap rules as [computeStats]. */
    fun freezesRemainingInMonth(logs: List<DailyWorkoutLog>, month: YearMonth): Int {
        val workoutDates = logs.filter { it.hasWorkoutActivity }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .toSet()
        val freezeDates = logs.filter { it.isStreakFrozen }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { it !in workoutDates }
            .distinct()
            .sorted()
        val used = enforceMonthlyFreezeCap(freezeDates, MONTHLY_FREEZE_ALLOWANCE)
            .count { YearMonth.from(it) == month }
        return (MONTHLY_FREEZE_ALLOWANCE - used).coerceAtLeast(0)
    }

    private fun enforceMonthlyFreezeCap(
        sortedFreezeDates: List<LocalDate>,
        monthlyCap: Int
    ): Set<LocalDate> {
        val result = linkedSetOf<LocalDate>()
        val perMonthCount = mutableMapOf<YearMonth, Int>()
        sortedFreezeDates.forEach { date ->
            val ym = YearMonth.from(date)
            val used = perMonthCount.getOrDefault(ym, 0)
            if (used < monthlyCap) {
                result.add(date)
                perMonthCount[ym] = used + 1
            }
        }
        return result
    }

    private fun hasWorkoutInChainEndingAt(
        endDate: LocalDate,
        workoutSet: Set<LocalDate>,
        freezeSet: Set<LocalDate>
    ): Boolean {
        var cursor = endDate
        while (cursor in workoutSet || cursor in freezeSet) {
            if (cursor in workoutSet) return true
            cursor = cursor.minusDays(1)
        }
        return false
    }

    /** A gym day and how many gym days in a row it made. */
    data class StreakStep(val date: LocalDate, val days: Int)

    /** The streak on every gym day up to [today], counting only days after [after] when given. */
    fun streakSteps(logs: List<DailyWorkoutLog>, today: LocalDate, after: LocalDate? = null): List<StreakStep> {
        fun datesOf(matches: (DailyWorkoutLog) -> Boolean) = logs.filter(matches)
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { it <= today }
            .toSortedSet()
        val workouts = datesOf { it.hasWorkoutActivity }
        val freezes = enforceMonthlyFreezeCap(
            datesOf { it.isStreakFrozen }.filter { it !in workouts }, MONTHLY_FREEZE_ALLOWANCE
        )
        val rests = datesOf { it.isRestDay }.filter { it !in workouts && it !in freezes }
        fun Collection<LocalDate>.counted() = filter { after == null || it > after }.toSet()
        return walkStreak(workouts.counted(), freezes.counted(), rests.counted())
    }

    private fun walkStreak(
        workoutDates: Set<LocalDate>,
        freezeDates: Set<LocalDate>,
        restDates: Set<LocalDate>
    ): List<StreakStep> {
        val steps = mutableListOf<StreakStep>()
        var run = 0
        var consecutiveRestRun = 0
        var previous: LocalDate? = null
        for (date in (workoutDates + freezeDates + restDates).sorted()) {
            if (previous == null || previous.plusDays(1) != date) {
                run = 0
                consecutiveRestRun = 0
            }
            when (date) {
                in workoutDates -> {
                    consecutiveRestRun = 0
                    run += 1
                    steps += StreakStep(date, run)
                }
                in freezeDates -> consecutiveRestRun = 0
                else -> {
                    consecutiveRestRun += 1
                    if (consecutiveRestRun > MAX_CONSECUTIVE_REST_BRIDGE) run = 0
                }
            }
            previous = date
        }
        return steps
    }

    /**
     * Counts continuous WORKOUT days (+1 each) while letting STREAK_FREEZE days and planned
     * recovery REST_DAYs (up to 2 consecutive rest days) preserve streak chains without
     * inflating logged gym-day counts.
     */
    private fun calculateProtectedStreaks(
        workoutDates: Set<LocalDate>,
        freezeDates: Set<LocalDate>,
        restDates: Set<LocalDate>,
        today: LocalDate
    ): Pair<Int, Int> {
        if (workoutDates.isEmpty()) return 0 to 0

        val bestStreak = walkStreak(workoutDates, freezeDates, restDates).maxOfOrNull { it.days } ?: 0

        val activeBridgeDates = workoutDates + freezeDates + restDates
        val startCursor = when {
            today in activeBridgeDates -> today
            today.minusDays(1) in activeBridgeDates -> today.minusDays(1)
            else -> null
        }

        var currentStreak = 0
        if (startCursor != null) {
            var cursor: LocalDate = startCursor
            var restBridgeCount = 0
            while (cursor in activeBridgeDates) {
                when (cursor) {
                    in workoutDates -> {
                        restBridgeCount = 0
                        currentStreak += 1
                    }
                    in freezeDates -> {
                        restBridgeCount = 0
                    }
                    in restDates -> {
                        restBridgeCount += 1
                        if (restBridgeCount > MAX_CONSECUTIVE_REST_BRIDGE) {
                            break
                        }
                    }
                }
                cursor = cursor.minusDays(1)
            }
        }

        return currentStreak to maxOf(bestStreak, currentStreak)
    }

    companion object {
        const val MONTHLY_FREEZE_ALLOWANCE = 3
        private const val MAX_CONSECUTIVE_REST_BRIDGE = 2
    }
}
