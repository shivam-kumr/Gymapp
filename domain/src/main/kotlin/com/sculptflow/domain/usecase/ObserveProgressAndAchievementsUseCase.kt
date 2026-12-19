package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.Achievement
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseProgression
import com.sculptflow.domain.model.ExerciseStrengthPoint
import com.sculptflow.domain.model.ExerciseStrengthSeries
import com.sculptflow.domain.model.MonthlyWrappedSummary
import com.sculptflow.domain.model.MuscleBalanceAxis
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.ProgressSummary
import com.sculptflow.domain.model.WeekDayActivitySquare
import com.sculptflow.domain.model.WeeklyMuscleMapSummary
import com.sculptflow.domain.model.WeeklyVolumePoint
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.toUnifiedTab
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

class ObserveProgressAndAchievementsUseCase(
    private val exerciseRepository: ExerciseRepository,
    private val workoutLogRepository: WorkoutLogRepository,
    private val attendanceStatsUseCase: ObserveAttendanceStatsUseCase
) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<ProgressSummary> =
        workoutLogRepository.observeAllLogs().map { logs ->
            compute(logs, today)
        }

    fun compute(logs: List<DailyWorkoutLog>, today: LocalDate = LocalDate.now()): ProgressSummary {
        val activeLogs = logs.filter { it.hasAnyActivity }
        // Streak badges must count freeze and rest days exactly like Train and Calendar do.
        val stats = attendanceStatsUseCase.computeStats(logs, today)
        val catalogExercises = runCatching { exerciseRepository.getCatalogExercises() }
            .getOrElse { exerciseRepository.getAllExercises() }
        val catalogMap = (catalogExercises + exerciseRepository.getAllStretches())
            .associateBy { it.id }

        var totalVolume = 0.0
        var totalSets = 0
        var totalCardioMins = 0
        val muscleMap = mutableMapOf<MuscleGroup, Int>()

        // Track chronological weighted entries per prGroupId for progression deltas
        data class TimedLift(val dateIso: String, val name: String, val weightKg: Double, val reps: String)
        val liftHistoryByGroup = mutableMapOf<String, MutableList<TimedLift>>()

        val volumeByWeekStart = mutableMapOf<LocalDate, Pair<Double, MutableSet<String>>>()

        activeLogs.forEach { dayLog ->
            val date = runCatching { LocalDate.parse(dayLog.dateIso) }.getOrNull()
            val weekStart = date?.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

            dayLog.completedExercises.forEach { entry ->
                val ex = catalogMap[entry.exerciseId]
                if (entry.muscleGroup == MuscleGroup.CARDIO) {
                    val mins = entry.completedSets ?: ex?.defaultDurationMinutes ?: 15
                    totalCardioMins += mins
                } else {
                    val sets = entry.completedSets ?: ex?.defaultSets ?: 3
                    val reps = parseAverageReps(entry.completedReps) ?: ex?.defaultReps ?: 10
                    val weight = entry.weightKg ?: 0.0
                    val completedPerSet = entry.setsDetail.filter { it.isCompleted }
                    val (entrySets, entryVolume) = if (completedPerSet.isNotEmpty()) {
                        val vol = completedPerSet.sumOf { setItem ->
                            val w = setItem.weightKg ?: weight
                            val r = setItem.reps ?: reps
                            w * r
                        }
                        completedPerSet.size to vol
                    } else {
                        sets to (sets * reps * weight)
                    }
                    totalSets += entrySets
                    totalVolume += entryVolume

                    if (weekStart != null) {
                        val existing = volumeByWeekStart[weekStart] ?: (0.0 to mutableSetOf())
                        existing.second.add(dayLog.dateIso)
                        volumeByWeekStart[weekStart] = (existing.first + entryVolume) to existing.second
                    }

                    if (weight > 0.0) {
                        val groupId = ex?.prGroupId ?: entry.exerciseId
                        liftHistoryByGroup.getOrPut(groupId) { mutableListOf() }
                            .add(
                                TimedLift(
                                    dateIso = dayLog.dateIso,
                                    name = entry.exerciseName,
                                    weightKg = weight,
                                    reps = entry.completedReps ?: "$reps"
                                )
                            )
                    }
                }

                if (entry.muscleGroup != MuscleGroup.CARDIO) {
                    muscleMap[entry.muscleGroup] = (muscleMap[entry.muscleGroup] ?: 0) + 1
                }
            }
        }

        // Last 6 weeks volume bars
        val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val formatter = DateTimeFormatter.ofPattern("MMM d")
        val weeklyBars = (5 downTo 0).map { offset ->
            val weekMonday = currentMonday.minusWeeks(offset.toLong())
            val data = volumeByWeekStart[weekMonday]
            WeeklyVolumePoint(
                weekLabel = weekMonday.format(formatter),
                volumeKg = data?.first ?: 0.0,
                sessionsCount = data?.second?.size ?: 0
            )
        }

        // Progressive overload wins (latest > first or latest > previous)
        val progressions = liftHistoryByGroup.mapNotNull { (groupId, history) ->
            val sorted = history.sortedBy { it.dateIso }
            if (sorted.size < 2) return@mapNotNull null
            val first = sorted.first()
            val latest = sorted.last()
            val delta = latest.weightKg - first.weightKg
            if (delta <= 0.0) return@mapNotNull null
            ExerciseProgression(
                prGroupId = groupId,
                exerciseName = latest.name,
                previousWeightKg = first.weightKg,
                latestWeightKg = latest.weightKg,
                weightDeltaKg = delta,
                latestReps = latest.reps,
                latestDateIso = latest.dateIso
            )
        }.sortedByDescending { it.weightDeltaKg }

        val totalStretchesDone = activeLogs.sumOf { it.completedStretchIds.size }
        val completedSplits = activeLogs.map { it.dayType }.toSet()
        val hasAllThreeSplits = (WorkoutDayType.PULL in completedSplits) &&
            (WorkoutDayType.PUSH in completedSplits) &&
            (WorkoutDayType.LEGS in completedSplits ||
                WorkoutDayType.PEACH_A in completedSplits ||
                WorkoutDayType.PEACH_B in completedSplits)

        val achievements = listOf(
            milestone(
                id = "first_workout",
                title = "First Rep Logged",
                description = "Complete your very first gym session.",
                current = stats.totalGymDays,
                target = 1
            ),
            milestone(
                id = "five_days",
                title = "Routine Builder",
                description = "Show up to train on 5 separate days.",
                current = stats.totalGymDays,
                target = 5
            ),
            milestone(
                id = "fifteen_days",
                title = "Gym Regular",
                description = "Log 15 total training days.",
                current = stats.totalGymDays,
                target = 15
            ),
            milestone(
                id = "streak_3",
                title = "Momentum Spark",
                description = "Hit a 3-day training streak.",
                current = stats.longestStreakDays,
                target = 3
            ),
            milestone(
                id = "streak_7",
                title = "Unstoppable Week",
                description = "Reach a 7-day consistency streak.",
                current = stats.longestStreakDays,
                target = 7
            ),
            milestone(
                id = "vol_1000",
                title = "1,000 kg Club",
                description = "Lift 1,000 kg cumulative volume (sets × reps × kg).",
                current = totalVolume.toInt(),
                target = 1000
            ),
            milestone(
                id = "vol_5000",
                title = "5,000 kg Powerhouse",
                description = "Lift 5,000 kg cumulative training volume.",
                current = totalVolume.toInt(),
                target = 5000
            ),
            Achievement(
                id = "balanced_trio",
                title = "Balanced Athlete",
                description = "Complete Pull, Push, and Legs & Peach sessions.",
                progressLabel = if (hasAllThreeSplits) "3 / 3 splits" else "${listOf(WorkoutDayType.PULL in completedSplits, WorkoutDayType.PUSH in completedSplits, (WorkoutDayType.LEGS in completedSplits || WorkoutDayType.PEACH_A in completedSplits || WorkoutDayType.PEACH_B in completedSplits)).count { it }} / 3 splits",
                progressFraction = listOf(
                    WorkoutDayType.PULL in completedSplits,
                    WorkoutDayType.PUSH in completedSplits,
                    WorkoutDayType.LEGS in completedSplits || WorkoutDayType.PEACH_A in completedSplits || WorkoutDayType.PEACH_B in completedSplits
                ).count { it } / 3f,
                isUnlocked = hasAllThreeSplits
            ),
            milestone(
                id = "pr_breaker",
                title = "Progressive Overload",
                description = "Increase your working weight on an exercise.",
                current = progressions.size,
                target = 1
            ),
            milestone(
                id = "stretch_devotee",
                title = "Mobility Devotee",
                description = "Complete 10 pre/post-workout stretches.",
                current = totalStretchesDone,
                target = 10
            )
        )

        val weeklyMuscleSummary = computeWeeklyMuscleSummary(
            allLogs = logs,
            catalogMap = catalogMap,
            today = today
        )

        return ProgressSummary(
            totalVolumeKg = totalVolume,
            totalSetsLogged = totalSets,
            totalCardioMinutes = totalCardioMins,
            weeklyVolumeBars = weeklyBars,
            progressions = progressions,
            muscleCounts = muscleMap.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value },
            achievements = achievements,
            weeklyMuscleSummary = weeklyMuscleSummary
        )
    }

    private fun computeWeeklyMuscleSummary(
        allLogs: List<DailyWorkoutLog>,
        catalogMap: Map<String, com.sculptflow.domain.model.Exercise>,
        today: LocalDate
    ): WeeklyMuscleMapSummary {
        val logByDate = allLogs.associateBy { it.dateIso }
        val weekDates = (6L downTo 0L).map { today.minusDays(it) }
        val weekDays = weekDates.map { date ->
            val iso = date.toString()
            val log = logByDate[iso]
            WeekDayActivitySquare(
                dateIso = iso,
                dayLetter = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                dayOfMonth = date.dayOfMonth,
                isToday = date == today,
                hasWorkout = log?.hasWorkoutActivity == true,
                isRestDay = log?.isRestDay == true,
                isStreakFrozen = log?.isStreakFrozen == true
            )
        }

        val weekStartIso = weekDates.first().toString()
        val todayIso = today.toString()
        val weekMuscleSets = mutableMapOf<MuscleGroup, Int>()
        val weekMuscleExercises = mutableMapOf<MuscleGroup, LinkedHashSet<String>>()
        var weekWorkouts = 0
        var weekVol = 0.0
        var weekSets = 0

        val currentStart = today.minusDays(29).toString()
        val prevStart = today.minusDays(59).toString()
        val prevEnd = today.minusDays(30).toString()
        val curRadar = mutableMapOf<String, Int>()
        val prevRadar = mutableMapOf<String, Int>()

        allLogs.filter { it.hasWorkoutActivity }.forEach { dayLog ->
            val inLast7 = dayLog.dateIso in weekStartIso..todayIso
            val inCurrent30 = dayLog.dateIso in currentStart..todayIso
            val inPrev30 = dayLog.dateIso in prevStart..prevEnd
            if (inLast7) weekWorkouts += 1

            dayLog.completedExercises.forEach { entry ->
                val ex = catalogMap[entry.exerciseId]
                val completedPerSet = entry.setsDetail.filter { it.isCompleted }
                val sets = completedPerSet.size.takeIf { it > 0 }
                    ?: entry.completedSets
                    ?: ex?.defaultSets
                    ?: 3
                val axis = radarAxisFor(entry.muscleGroup)

                if (inLast7) {
                    if (entry.muscleGroup == MuscleGroup.CARDIO) {
                        weekMuscleSets[MuscleGroup.CARDIO] = (weekMuscleSets[MuscleGroup.CARDIO] ?: 0) + 1
                    } else {
                        weekSets += sets
                        weekMuscleSets[entry.muscleGroup] = (weekMuscleSets[entry.muscleGroup] ?: 0) + sets
                        weekMuscleExercises.getOrPut(entry.muscleGroup) { linkedSetOf() }
                            .add(entry.exerciseName)
                        val repsFallback = parseAverageReps(entry.completedReps) ?: ex?.defaultReps ?: 10
                        val weightFallback = entry.weightKg ?: 0.0
                        weekVol += if (completedPerSet.isNotEmpty()) {
                            completedPerSet.sumOf { s -> (s.weightKg ?: weightFallback) * (s.reps ?: repsFallback) }
                        } else {
                            sets * repsFallback * weightFallback
                        }
                    }
                }
                if (inCurrent30) curRadar[axis] = (curRadar[axis] ?: 0) + sets
                if (inPrev30) prevRadar[axis] = (prevRadar[axis] ?: 0) + sets
            }
        }

        val maxWeekMuscleSets = weekMuscleSets.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val stimulus = weekMuscleSets.mapValues { (_, count) ->
            (count.toFloat() / maxWeekMuscleSets.coerceAtLeast(6).toFloat()).coerceIn(0.25f, 1f)
        }

        val axisOrder = listOf("Back", "Chest", "Core", "Legs", "Arms", "Shoulders")
        val maxAxisVal = (curRadar.values + prevRadar.values).maxOrNull()?.coerceAtLeast(1) ?: 1
        val radar = axisOrder.map { axis ->
            MuscleBalanceAxis(
                label = axis,
                currentScore = ((curRadar[axis] ?: 0).toFloat() / maxAxisVal.toFloat()).coerceIn(0f, 1f),
                previousScore = ((prevRadar[axis] ?: 0).toFloat() / maxAxisVal.toFloat()).coerceIn(0f, 1f)
            )
        }

        return WeeklyMuscleMapSummary(
            weekDays = weekDays,
            stimulusByMuscle = stimulus,
            radarAxes = radar,
            weekWorkoutsCount = weekWorkouts,
            weekVolumeKg = weekVol,
            weekSetsCount = weekSets,
            setsByMuscle = weekMuscleSets.filterKeys { it != MuscleGroup.CARDIO },
            exercisesByMuscle = weekMuscleExercises.mapValues { (_, names) -> names.toList() }
        )
    }

    private fun radarAxisFor(muscle: MuscleGroup): String = when (muscle) {
        MuscleGroup.BACK, MuscleGroup.STRETCH_BACK, MuscleGroup.STRETCH_SCAPULA -> "Back"
        MuscleGroup.CHEST -> "Chest"
        MuscleGroup.SHOULDERS, MuscleGroup.REHAB_MOBILITY -> "Shoulders"
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS -> "Arms"
        MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES, MuscleGroup.STRETCH_HIP -> "Legs"
        MuscleGroup.ABS_CORE, MuscleGroup.FULL_BODY, MuscleGroup.YOGA, MuscleGroup.CARDIO -> "Core"
    }

    private fun milestone(
        id: String,
        title: String,
        description: String,
        current: Int,
        target: Int
    ): Achievement {
        val clamped = current.coerceAtMost(target)
        return Achievement(
            id = id,
            title = title,
            description = description,
            progressLabel = "$clamped / $target",
            progressFraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f),
            isUnlocked = current >= target
        )
    }

    private fun parseAverageReps(repsRaw: String?): Int? {
        if (repsRaw.isNullOrBlank()) return null
        val nums = Regex("\\d+").findAll(repsRaw).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return null
        return nums.average().toInt().coerceAtLeast(1)
    }

    fun computeExerciseStrengthSeries(
        logs: List<DailyWorkoutLog>,
        targetPrGroupOrExerciseId: String
    ): ExerciseStrengthSeries? {
        val catalogMap = (exerciseRepository.getAllExercises() + exerciseRepository.getAllStretches())
            .associateBy { it.id }
        val resolvedGroup = catalogMap[targetPrGroupOrExerciseId]?.prGroupId ?: targetPrGroupOrExerciseId

        val points = logs
            .filter { it.hasAnyActivity }
            .sortedBy { it.dateIso }
            .flatMap { day ->
                day.completedExercises.mapNotNull { entry ->
                    val exGroup = catalogMap[entry.exerciseId]?.prGroupId ?: entry.exerciseId
                    val weight = entry.weightKg
                    if (exGroup != resolvedGroup && entry.exerciseId != targetPrGroupOrExerciseId) {
                        return@mapNotNull null
                    }
                    if (weight == null || weight <= 0.0) return@mapNotNull null
                    val reps = parseAverageReps(entry.completedReps)
                        ?: catalogMap[entry.exerciseId]?.defaultReps
                        ?: 10
                    val epley1Rm = StrengthMath.estimatedOneRepMaxKg(weight, reps)
                    ExerciseStrengthPoint(
                        dateIso = day.dateIso,
                        weightKg = ((weight * 10.0).roundToInt() / 10.0),
                        repsCount = reps,
                        repsLabel = entry.completedReps?.takeIf { it.isNotBlank() } ?: "$reps reps",
                        estimated1RmKg = epley1Rm
                    ) to entry.exerciseName
                }
            }
            .associateBy { it.first.dateIso }
            .values
            .sortedBy { it.first.dateIso }

        if (points.isEmpty()) return null
        val displayName = catalogMap[resolvedGroup]?.name ?: points.last().second
        var runningBest = 0.0
        val seriesPoints = points.map { it.first }.mapIndexed { index, point ->
            val isRecord = index > 0 && point.estimated1RmKg > runningBest + 0.05
            runningBest = maxOf(runningBest, point.estimated1RmKg)
            point.copy(isPersonalRecord = isRecord)
        }
        return ExerciseStrengthSeries(
            prGroupId = resolvedGroup,
            exerciseName = displayName,
            points = seriesPoints,
            bestWeightKg = seriesPoints.maxOf { it.weightKg },
            bestEstimated1RmKg = seriesPoints.maxOf { it.estimated1RmKg }
        )
    }

    fun computeMonthlyWrapped(
        logs: List<DailyWorkoutLog>,
        month: YearMonth,
        unlockedPerksCount: Int
    ): MonthlyWrappedSummary {
        val ymPrefix = month.toString()
        val monthLogs = logs.filter { it.dateIso.startsWith(ymPrefix) }
        val workoutLogs = monthLogs.filter { it.hasWorkoutActivity }
        val restDays = monthLogs.count { it.isRestDay }
        val frozenDays = monthLogs.count { it.isStreakFrozen }

        val catalogMap = (exerciseRepository.getAllExercises() + exerciseRepository.getAllStretches())
            .associateBy { it.id }

        var volumeKg = 0.0
        var bestLiftName: String? = null
        var bestLiftWeight: Double? = null
        val splitFreq = mutableMapOf<String, Int>()

        workoutLogs.forEach { day ->
            val splitLabel = day.dayType.toUnifiedTab().label
            splitFreq[splitLabel] = (splitFreq[splitLabel] ?: 0) + 1
            day.completedExercises.forEach { entry ->
                val ex = catalogMap[entry.exerciseId]
                if (entry.muscleGroup != MuscleGroup.CARDIO) {
                    val sets = entry.completedSets ?: ex?.defaultSets ?: 3
                    val reps = parseAverageReps(entry.completedReps) ?: ex?.defaultReps ?: 10
                    val w = entry.weightKg ?: 0.0
                    volumeKg += sets * reps * w
                    if (w > 0.0 && (bestLiftWeight == null || w > bestLiftWeight!!)) {
                        bestLiftWeight = w
                        bestLiftName = entry.exerciseName
                    }
                }
            }
        }

        val stats = attendanceStatsUseCase.computeStats(
            logs = monthLogs,
            today = month.atEndOfMonth()
        )
        val favoriteSplit = splitFreq.maxByOrNull { it.value }?.key
        val roundedVol = ((volumeKg * 10.0).roundToInt() / 10.0)
        val carsMoved = (roundedVol / 1400.0)
        val analogy = when {
            roundedVol >= 2800.0 -> "Equal to lifting ~${"%.1f".format(carsMoved)} compact cars!"
            roundedVol >= 1000.0 -> "Equal to moving an entire grand piano+"
            roundedVol > 0.0 -> "Every rep builds your strength base"
            else -> "Log exercise weights to reveal total tonnage moved!"
        }
        val title = "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}"

        return MonthlyWrappedSummary(
            yearMonth = ymPrefix,
            monthTitle = title,
            workoutDays = workoutLogs.size,
            restDays = restDays,
            frozenDays = frozenDays,
            totalVolumeKg = roundedVol,
            tonnageAnalogy = analogy,
            favoriteSplitLabel = favoriteSplit,
            bestLiftName = bestLiftName,
            bestLiftWeightKg = bestLiftWeight,
            longestStreakDays = stats.longestStreakDays,
            unlockedPerksCount = unlockedPerksCount
        )
    }
}
