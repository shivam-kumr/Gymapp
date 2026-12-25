package com.sculptflow.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ProfileSetupTest {

    private val today = LocalDate.of(2026, 12, 25)

    @Test
    fun `steps run in order and Back from the first goes to the welcome page`() {
        assertEquals(ProfileSetupStep.BODY, ProfileSetupStep.ordered.first())
        assertEquals(ProfileSetupStep.READY, ProfileSetupStep.ordered.last())
        assertNull(ProfileSetupStep.previous(ProfileSetupStep.BODY))
        assertEquals(ProfileSetupStep.BIRTHDAY, ProfileSetupStep.next(ProfileSetupStep.BODY))
        assertEquals(ProfileSetupStep.WEIGHT, ProfileSetupStep.next(ProfileSetupStep.BIRTHDAY))
        assertEquals(ProfileSetupStep.CYCLE, ProfileSetupStep.previous(ProfileSetupStep.READY))
        assertNull(ProfileSetupStep.next(ProfileSetupStep.READY))
    }

    @Test
    fun `progress fills to the end on Ready`() {
        assertEquals(1f / 8f, ProfileSetupStep.progress(ProfileSetupStep.BODY), 0.0001f)
        assertEquals(1f, ProfileSetupStep.progress(ProfileSetupStep.READY), 0.0001f)
    }

    @Test
    fun `measurement list is every tape measurement but not weight`() {
        assertFalse(BodyMetricType.WEIGHT in SetupMeasurementTypes)
        assertEquals(BodyMetricType.entries.size - 1, SetupMeasurementTypes.size)
    }

    @Test
    fun `nothing answered saves nothing`() {
        val answers = ProfileSetupAnswers().sanitized(today)
        assertFalse(answers.hasAnything)
        assertNull(answers.toCheckIn("id", today.toString(), 1L))
        assertTrue(answers.summaryLines().isEmpty())
    }

    @Test
    fun `out of range answers are dropped, not stretched`() {
        val answers = ProfileSetupAnswers(
            heightCm = 260.0,
            ageYears = 9,
            weightKg = 12.0,
            measurementsCm = mapOf(BodyMetricType.WAIST to 500.0, BodyMetricType.ARM to 28.04),
            targetWeightKg = 400.0,
            reminder = SetupReminder(enabled = true, hour = 3, minute = 0)
        ).sanitized(today)
        assertNull(answers.heightCm)
        assertNull(answers.ageYears)
        assertNull(answers.weightKg)
        assertNull(answers.targetWeightKg)
        assertNull(answers.reminder)
        assertEquals(mapOf(BodyMetricType.ARM to 28.0), answers.measurementsCm)
    }

    @Test
    fun `weight never sneaks into the measurement map`() {
        val answers = ProfileSetupAnswers(measurementsCm = mapOf(BodyMetricType.WEIGHT to 60.0)).sanitized(today)
        assertTrue(answers.measurementsCm.isEmpty())
    }

    @Test
    fun `check-in carries weight and every measurement`() {
        val answers = ProfileSetupAnswers(
            weightKg = 57.4,
            measurementsCm = mapOf(
                BodyMetricType.WAIST to 68.0,
                BodyMetricType.HIP_GLUTES to 96.5,
                BodyMetricType.THIGH to 54.0,
                BodyMetricType.ARM to 27.0,
                BodyMetricType.NECK to 32.0
            )
        ).sanitized(today)
        val entry = answers.toCheckIn("setup-1", "2026-12-25", 99L)!!
        assertEquals("setup-1", entry.id)
        assertEquals("2026-12-25", entry.dateIso)
        assertEquals(57.4, entry.weightKg)
        assertEquals(68.0, entry.waistCm)
        assertEquals(96.5, entry.hipGlutesCm)
        assertEquals(54.0, entry.thighCm)
        assertEquals(27.0, entry.armCm)
        assertEquals(32.0, entry.neckCm)
        assertEquals(99L, entry.loggedAtEpochMs)
        assertEquals(ProfileSetupAnswers.CHECK_IN_NOTE, entry.notes)
    }

    @Test
    fun `measurements alone still make a check-in`() {
        val entry = ProfileSetupAnswers(measurementsCm = mapOf(BodyMetricType.WAIST to 70.0))
            .sanitized(today)
            .toCheckIn("x", today.toString(), 0L)!!
        assertNull(entry.weightKg)
        assertEquals(70.0, entry.waistCm)
    }

    @Test
    fun `period date is kept only when cycle-aware training is on and the date is recent`() {
        val on = ProfileSetupAnswers(cycleAware = true, lastPeriodStartIso = "2026-12-10").sanitized(today)
        assertEquals("2026-12-10", on.lastPeriodStartIso)

        val off = ProfileSetupAnswers(cycleAware = false, lastPeriodStartIso = "2026-12-10").sanitized(today)
        assertNull(off.lastPeriodStartIso)

        val future = ProfileSetupAnswers(cycleAware = true, lastPeriodStartIso = "2026-12-26").sanitized(today)
        assertNull(future.lastPeriodStartIso)

        val old = ProfileSetupAnswers(cycleAware = true, lastPeriodStartIso = "2026-08-01").sanitized(today)
        assertNull(old.lastPeriodStartIso)

        val junk = ProfileSetupAnswers(cycleAware = true, lastPeriodStartIso = "not a date").sanitized(today)
        assertNull(junk.lastPeriodStartIso)
    }

    @Test
    fun `turning cycle-aware off is an answer worth saving`() {
        assertTrue(ProfileSetupAnswers(cycleAware = false).hasAnything)
    }

    @Test
    fun `summary shows her units`() {
        val metric = ProfileSetupAnswers(
            heightCm = 163.0,
            ageYears = 24,
            weightKg = 58.0,
            measurementsCm = mapOf(BodyMetricType.WAIST to 68.0, BodyMetricType.NECK to 32.0),
            goalFocus = BodyGoalFocus.GLUTE_STRENGTH,
            targetWeightKg = 60.0,
            activityLevel = ActivityLevel.MODERATE,
            reminder = SetupReminder(enabled = true, hour = 18, minute = 30),
            cycleAware = true
        ).summaryLines().toMap()
        assertEquals("163 cm", metric["Height"])
        assertEquals("24", metric["Age"])
        assertEquals("58 kg", metric["Weight"])
        assertEquals("2 saved", metric["Measurements"])
        assertEquals("Build glutes and strength", metric["Goal"])
        assertEquals("60 kg", metric["Target weight"])
        assertEquals("3-5 workouts a week", metric["Training"])
        assertEquals("6:30 PM", metric["Gym reminder"])
        assertEquals("On", metric["Cycle-aware training"])

        val imperial = ProfileSetupAnswers(
            weightUnit = WeightUnit.LBS,
            lengthUnit = LengthUnit.IN,
            heightCm = 163.0,
            weightKg = 58.0
        ).summaryLines().toMap()
        assertEquals("5'4\"", imperial["Height"])
        assertEquals("127.9 lbs", imperial["Weight"])
    }

    @Test
    fun `reminder off reads Off and midnight-noon edges read right`() {
        assertEquals("Off", ProfileSetupAnswers(reminder = SetupReminder(false)).summaryLines().toMap()["Gym reminder"])
        assertEquals("12:00 PM", ProfileSetupAnswers.formatClock(12, 0))
        assertEquals("12:05 AM", ProfileSetupAnswers.formatClock(0, 5))
        assertEquals("7:00 AM", ProfileSetupAnswers.formatClock(7, 0))
    }
}
