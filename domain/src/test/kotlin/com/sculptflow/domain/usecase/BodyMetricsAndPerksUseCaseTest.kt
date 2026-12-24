package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.inUnit
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BarbellPlateCalculator
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.BodyMetricsRepository
import com.sculptflow.domain.repository.ExerciseRepository
import com.sculptflow.domain.repository.PerksRepository
import com.sculptflow.domain.repository.StrengthGoalRepository
import com.sculptflow.domain.repository.WorkoutLogRepository
import java.time.YearMonth
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.math.roundToInt

class BodyMetricsAndPerksUseCaseTest {

    @Test
    fun `body metrics compute chronological trends delta and goal`() {
        val repo = mockk<BodyMetricsRepository>(relaxed = true)
        val useCase = ObserveBodyMetricsUseCase(repo)

        val entries = listOf(
            BodyMetricEntry(id = "2", dateIso = "2026-12-10", weightKg = 57.2, waistCm = 67.5),
            BodyMetricEntry(id = "1", dateIso = "2026-12-01", weightKg = 58.7, waistCm = 69.0)
        )
        val trends = useCase.computeTrends(
            entries = entries,
            goals = mapOf(BodyMetricType.WEIGHT to 56.0)
        )

        val weightTrend = trends.first { it.type == BodyMetricType.WEIGHT }
        assertEquals(2, weightTrend.points.size)
        assertEquals(57.2, weightTrend.latestValue)
        assertEquals(-1.5, weightTrend.overallDelta)
        assertEquals(56.0, weightTrend.goalValue)
    }

    @Test
    fun `boyfriend perks catalog has exact approved rewards`() {
        val titles = BoyfriendPerksCatalog.definitions.associate { it.id to it.defaultTitle }
        assertEquals(
            mapOf(
                "perk_streak_7" to "Iced coffee or smoothie",
                "perk_streak_15" to "Chocolate, your favorite",
                "perk_streak_30" to "Dessert date",
                "perk_streak_45" to "Cheat meal, your pick",
                "perk_streak_60" to "Movie and snack night",
                "perk_streak_90" to "One wish, anything",
                "perk_total_25" to "Snack delivery",
                "perk_total_50" to "Breakfast in bed",
                "perk_total_100" to "Flowers at your door",
                "perk_total_150" to "Something sparkly",
                "perk_total_200" to "New gym outfit",
                "perk_total_250" to "Manicure and pedicure",
                "perk_total_300" to "A day out and a bnb stay",
                "perk_total_365" to "Fancy dinner date",
                "perk_first_goal" to "A handwritten letter",
                "perk_records_10" to "You win every argument",
                "perk_comeback" to "Your favorite meal, delivered",
                "perk_birthday" to "One extra birthday present",
                "perk_lifted_100000" to "A framed photo of us"
            ),
            titles
        )
    }

    @Test
    fun `syncBoyfriendPerks unlocks earned milestone and skips already scratched cards`() = runTest {
        val logRepo = mockk<WorkoutLogRepository>(relaxed = true)
        val perksRepo = mockk<PerksRepository>(relaxed = true)
        val statsUseCase = ObserveAttendanceStatsUseCase(logRepo)

        val today = LocalDate.of(2026, 12, 15)
        val fifteenDayLogs = (1L..15L).map { day ->
            val d = LocalDate.of(2026, 12, day.toInt()).toString()
            DailyWorkoutLog(
                dateIso = d,
                dayType = WorkoutDayType.PULL,
                status = SessionStatus.WORKOUT,
                entries = listOf(
                    ExerciseLogEntry(
                        id = "${d}__ex",
                        dateIso = d,
                        exerciseId = "pull_lat_pulldown",
                        exerciseName = "Lat Pulldown",
                        dayType = WorkoutDayType.PULL,
                        muscleGroup = MuscleGroup.BACK,
                        isCompleted = true
                    )
                )
            )
        }

        coEvery { logRepo.getAllLogsOnce() } returns fifteenDayLogs
        every { logRepo.observeAllLogs() } returns flowOf(fifteenDayLogs)
        coEvery { perksRepo.getAllPerkRecordsOnce() } returns listOf(
            PerkRecord(
                perkId = "perk_streak_7",
                unlockedDateIso = "2026-12-07",
                isScratched = true,
                isClaimed = true
            )
        )
        every { perksRepo.observePerkRecords() } returns flowOf(
            listOf(
                PerkRecord(
                    perkId = "perk_streak_7",
                    unlockedDateIso = "2026-12-07",
                    isScratched = true,
                    isClaimed = true
                )
            )
        )

        val goalRepo = mockk<StrengthGoalRepository>(relaxed = true)
        every { goalRepo.observeGoals() } returns flowOf(emptyList())
        val ledger = PerkLedger(statsUseCase, mockk<ExerciseRepository> { every { getExerciseById(any()) } returns null })
        val syncUseCase = SyncBoyfriendPerksUseCase(logRepo, goalRepo, perksRepo, ledger)
        val pendingScratch = syncUseCase(today)

        assertEquals(listOf("perk_streak_15"), pendingScratch.map { it.id })
        coVerify { perksRepo.ensureUnlocked("perk_streak_15", "2026-12-15") }

        val observePerks = ObserveBoyfriendPerksUseCase(logRepo, goalRepo, perksRepo, ledger)
        val uiPerks = observePerks(today).first()
        assertTrue(uiPerks.first { it.id == "perk_streak_7" }.isClaimed)
        assertTrue(uiPerks.first { it.id == "perk_streak_15" }.isUnlocked)
        assertFalse(uiPerks.first { it.id == "perk_streak_30" }.isUnlocked)
    }

    @Test
    fun `body range stats filter timeframes compute min latest max and percent delta`() {
        val repo = mockk<BodyMetricsRepository>(relaxed = true)
        val useCase = ObserveBodyMetricsUseCase(repo)
        val refToday = LocalDate.of(2026, 12, 10)
        val entries = listOf(
            BodyMetricEntry(id = "e1", dateIso = "2026-10-01", weightKg = 62.0),
            BodyMetricEntry(id = "e2", dateIso = "2026-11-25", weightKg = 60.0),
            BodyMetricEntry(id = "e3", dateIso = "2026-12-05", weightKg = 59.0),
            BodyMetricEntry(id = "e4", dateIso = "2026-12-10", weightKg = 58.0)
        )

        val sevenDay = useCase.computeRangeStats(
            entries = entries,
            type = BodyMetricType.WEIGHT,
            timeframe = BodyTimeframe.SEVEN_DAYS,
            goals = mapOf(BodyMetricType.WEIGHT to 56.0),
            referenceDate = refToday
        )
        assertEquals(2, sevenDay.filteredPoints.size)
        assertEquals(58.0, sevenDay.minValue)
        assertEquals(58.0, sevenDay.latestValue)
        assertEquals(59.0, sevenDay.maxValue)
        assertEquals(-1.0, sevenDay.periodDelta)
        assertEquals(-1.7, sevenDay.periodDeltaPercent)

        val custom = useCase.computeRangeStats(
            entries = entries,
            type = BodyMetricType.WEIGHT,
            timeframe = BodyTimeframe.CUSTOM,
            customStartIso = "2026-10-01",
            customEndIso = "2026-12-06",
            referenceDate = refToday
        )
        assertEquals(3, custom.filteredPoints.size)
        assertEquals(62.0, custom.maxValue)
        assertEquals(59.0, custom.latestValue)
        assertEquals(-3.0, custom.periodDelta)
    }

    @Test
    fun `health evaluations compute BMI waist-height and waist-hip bands accurately`() {
        val repo = mockk<BodyMetricsRepository>(relaxed = true)
        val useCase = ObserveBodyMetricsUseCase(repo)

        val evals = useCase.computeHealthEvaluations(
            latestWeightKg = 58.0,
            userHeightCm = 163.0,
            latestWaistCm = 68.0,
            latestHipCm = 94.0,
            latestNeckCm = 32.0
        )
        assertEquals(5, evals.size)
        val bmi = evals.first { it.id == "bmi" }
        assertEquals("21.8", bmi.valueFormatted)
        assertEquals("Standard", bmi.statusLabel)

        val whtr = evals.first { it.id == "whtr" }
        assertEquals("0.42", whtr.valueFormatted)
        assertEquals("Healthy", whtr.statusLabel)

        val whr = evals.first { it.id == "whr" }
        assertEquals("0.72", whr.valueFormatted)
        assertEquals("Standard", whr.statusLabel)

        val spread = evals.first { it.id == "sculpt_spread" }
        assertEquals("+26.0", spread.valueFormatted)
        assertEquals("Sculpted", spread.statusLabel)

        val navyBf = evals.first { it.id == "navy_bf" }
        assertEquals("%", navyBf.unitLabel)
        assertTrue(navyBf.valueFormatted.toDouble() in 18.0..32.0)
    }

    @Test
    fun `7D moving average date diff metabolic targets plate calculator and wrapped compute accurately`() {
        val repo = mockk<BodyMetricsRepository>(relaxed = true)
        val useCase = ObserveBodyMetricsUseCase(repo)
        val entries = listOf(
            BodyMetricEntry(id = "a", dateIso = "2026-12-01", weightKg = 60.0, waistCm = 70.0, hipGlutesCm = 94.0),
            BodyMetricEntry(id = "b", dateIso = "2026-12-03", weightKg = 59.0, waistCm = 69.5, hipGlutesCm = 94.5),
            BodyMetricEntry(id = "c", dateIso = "2026-12-06", weightKg = 58.0, waistCm = 68.5, hipGlutesCm = 95.5)
        )
        val stats = useCase.computeRangeStats(entries, BodyMetricType.WEIGHT, BodyTimeframe.ALL)
        assertEquals(3, stats.movingAverage7DPoints.size)
        assertEquals(60.0, stats.movingAverage7DPoints[0].value)
        assertEquals(59.0, stats.movingAverage7DPoints[2].value)

        val diff = useCase.computeDateComparison(entries, "2026-12-01", "2026-12-06")!!
        val weightRow = diff.rows.first { it.label == "Weight" }
        assertEquals(-2.0, weightRow.deltaValue)
        val spreadRow = diff.rows.first { it.label == "Glutes - Waist" }
        assertEquals(24.0, spreadRow.fromValue)
        assertEquals(27.0, spreadRow.toValue)
        assertEquals(3.0, spreadRow.deltaValue)

        val targets = useCase.computeMetabolicTargets(
            weightKg = 58.0,
            heightCm = 163.0,
            ageYears = 25,
            activityLevel = ActivityLevel.MODERATE,
            goalFocus = BodyGoalFocus.GLUTE_STRENGTH
        )!!
        assertEquals(1313, targets.bmrKcal)
        assertEquals(2035, targets.tdeeKcal)
        assertEquals(2255, targets.targetKcal)
        assertEquals(2500, targets.hydrationTargetMl)

        val plates = BarbellPlateCalculator.compute(targetWeightKg = 60.0, barWeightKg = 20.0)
        assertEquals(listOf(20.0), plates.platesPerSide)
        assertEquals(60.0, plates.achievedTotalKg)
        assertTrue(plates.warmupSteps.size == 3)

        val logRepo = mockk<WorkoutLogRepository>(relaxed = true)
        val exRepo = mockk<ExerciseRepository>(relaxed = true)
        every { exRepo.getAllExercises() } returns emptyList()
        every { exRepo.getAllStretches() } returns emptyList()
        val progressUc = ObserveProgressAndAchievementsUseCase(
            exerciseRepository = exRepo,
            workoutLogRepository = logRepo,
            attendanceStatsUseCase = ObserveAttendanceStatsUseCase(logRepo)
        )
        val sampleLogs = listOf(
            DailyWorkoutLog(
                dateIso = "2026-12-05",
                dayType = WorkoutDayType.PEACH_A,
                status = SessionStatus.WORKOUT,
                entries = listOf(
                    ExerciseLogEntry(
                        id = "e1",
                        dateIso = "2026-12-05",
                        exerciseId = "hip_thrust",
                        exerciseName = "Barbell Hip Thrust",
                        dayType = WorkoutDayType.PEACH_A,
                        muscleGroup = MuscleGroup.GLUTES,
                        isCompleted = true,
                        weightKg = 80.0,
                        completedSets = 3,
                        completedReps = "10"
                    )
                )
            )
        )
        val series = progressUc.computeExerciseStrengthSeries(sampleLogs, "hip_thrust")!!
        assertEquals(80.0, series.bestWeightKg)
        assertEquals(106.7, series.bestEstimated1RmKg)

        val wrapped = progressUc.computeMonthlyWrapped(sampleLogs, YearMonth.of(2026, 12), unlockedPerksCount = 1)
        assertEquals(1, wrapped.workoutDays)
        assertEquals(2400.0, wrapped.totalVolumeKg)
        assertEquals("Barbell Hip Thrust", wrapped.bestLiftName)
        assertEquals(1, wrapped.unlockedPerksCount)
    }

    @Test
    fun `comparing with a weight-only check-in uses her last measurement and says when`() {
        fun entry(date: String, weight: Double, waist: Double? = null, hips: Double? = null) =
            BodyMetricEntry(id = date, dateIso = date, weightKg = weight, waistCm = waist, hipGlutesCm = hips)
        val entries = listOf(
            entry("2026-11-01", 61.0, waist = 74.0, hips = 95.0),
            entry("2026-11-10", 60.5),
            entry("2026-12-10", 60.0, waist = 71.0, hips = 96.0),
            entry("2026-12-17", 59.5)
        )
        val useCase = ObserveBodyMetricsUseCase(mockk(relaxed = true))
        fun rows(from: String, to: String) = useCase.computeDateComparison(entries, from, to)!!.rows.associateBy { it.label }

        val latest = rows("2026-11-01", "2026-12-17")
        assertEquals(-1.5, latest.getValue("Weight").deltaValue)
        assertNull(latest.getValue("Weight").toMeasuredOnIso)
        val waist = latest.getValue(BodyMetricType.WAIST.label)
        assertEquals(-3.0, waist.deltaValue)
        assertEquals("2026-12-10", waist.toMeasuredOnIso)
        assertNull(waist.fromMeasuredOnIso)
        assertEquals(4.0, latest.getValue("Glutes - Waist").deltaValue)

        // Nothing was measured after the first check-in, so there is no change to claim, either way round.
        assertNull(rows("2026-11-01", "2026-11-10").getValue(BodyMetricType.WAIST.label).deltaValue)
        assertNull(rows("2026-11-10", "2026-11-01").getValue(BodyMetricType.WAIST.label).deltaValue)
    }

    @Test
    fun `weight and length unit conversions round cleanly`() {
        assertEquals("132.3", WeightUnit.LBS.formatValue(60.0))
        val backKg = WeightUnit.LBS.toKg(132.277)
        assertEquals(60.0, (backKg * 10.0).roundToInt() / 10.0)

        assertEquals(5 to 4, LengthUnit.cmToFeetInches(163.0))
        assertEquals(162.6, LengthUnit.feetInchesToCm(5, 4))
    }

    @Test
    fun `lengths in an evaluation follow her unit`() {
        val spread = com.sculptflow.domain.model.BodyHealthMetricEvaluation(
            id = "sculpt_spread", title = "Spread", valueFormatted = "+25.4", unitLabel = "cm",
            statusLabel = "", tone = com.sculptflow.domain.model.BodyEvaluationTone.OPTIMAL,
            evaluationSummary = "(101.6 cm vs 76.2 cm)", suggestionCopy = "",
            minScale = 0.0, maxScale = 1.0, markerValue = 0.0, bands = emptyList()
        )
        val inches = spread.inUnit(com.sculptflow.domain.model.LengthUnit.IN)
        assertEquals("+10", inches.valueFormatted)
        assertEquals("in", inches.unitLabel)
        assertEquals("(40 in vs 30 in)", inches.evaluationSummary)
        assertEquals("0.70", spread.copy(valueFormatted = "0.70", unitLabel = "ratio")
            .inUnit(com.sculptflow.domain.model.LengthUnit.IN).valueFormatted)
    }
}
