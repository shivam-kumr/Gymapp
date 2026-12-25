package com.sculptflow.app.presentation.onboarding

import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.backup.toBackup
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.ProfileSetupAnswers
import com.sculptflow.domain.model.SetupReminder
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Setup answers land in the same places More, Body check-in and Reminders use, and in backups. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class ProfileSetupSaverTest {

    private val container get() = ApplicationProvider.getApplicationContext<SculptFlowApp>().container

    private val everything = ProfileSetupAnswers(
        weightUnit = WeightUnit.KG,
        lengthUnit = LengthUnit.IN,
        heightCm = 163.0,
        ageYears = 24,
        weightKg = 58.2,
        measurementsCm = mapOf(BodyMetricType.WAIST to 68.0, BodyMetricType.HIP_GLUTES to 96.0, BodyMetricType.NECK to 31.5),
        goalFocus = BodyGoalFocus.GLUTE_STRENGTH,
        targetWeightKg = 60.0,
        activityLevel = ActivityLevel.ACTIVE,
        reminder = SetupReminder(enabled = true, hour = 18, minute = 30),
        cycleAware = true,
        lastPeriodStartIso = LocalDate.now().minusDays(5).toString()
    )

    @Test
    fun everyAnswerIsSavedWhereTheAppReadsIt() = runBlocking {
        container.profileSetupSaver.save(everything)

        val prefs = container.preferencesStore.state.value
        assertEquals(WeightUnit.KG, prefs.weightUnit)
        assertEquals(LengthUnit.IN, prefs.lengthUnit)
        assertEquals(163.0, prefs.userHeightCm!!, 0.01)
        assertEquals(24, prefs.userAgeYears)
        assertEquals(BodyGoalFocus.GLUTE_STRENGTH, prefs.goalFocus)
        assertEquals(ActivityLevel.ACTIVE, prefs.activityLevel)
        assertEquals(60.0, prefs.metricGoals[BodyMetricType.WEIGHT]!!, 0.01)
        assertTrue(prefs.gymReminderEnabled)
        assertEquals(18, prefs.gymReminderHour)
        assertEquals(30, prefs.gymReminderMinute)

        val checkIns = container.bodyMetricsRepository.getAllMetricsOnce()
        assertEquals(1, checkIns.size)
        val entry = checkIns.single()
        assertEquals(ProfileSetupSaver.CHECK_IN_ID_PREFIX + LocalDate.now(), entry.id)
        assertEquals(LocalDate.now().toString(), entry.dateIso)
        assertEquals(58.2, entry.weightKg!!, 0.01)
        assertEquals(68.0, entry.waistCm!!, 0.01)
        assertEquals(96.0, entry.hipGlutesCm!!, 0.01)
        assertEquals(31.5, entry.neckCm!!, 0.01)
        assertNull(entry.thighCm)

        assertTrue(container.cycleRepository.currentSettings().enabled)
        assertEquals(
            listOf(everything.lastPeriodStartIso),
            container.cycleRepository.getPeriodStartsOnce().map { it.dateIso }
        )

        // The same settings go into the backup file, as they always have.
        val backup = prefs.toBackup()
        assertEquals(163.0, backup.heightCm!!, 0.01)
        assertEquals(24, backup.ageYears)
        assertEquals(BodyGoalFocus.GLUTE_STRENGTH.name, backup.goalFocus)
    }

    @Test
    fun savingAgainTheSameDayUpdatesTheSameCheckIn() = runBlocking {
        container.profileSetupSaver.save(everything)
        container.profileSetupSaver.save(everything.copy(weightKg = 59.0))
        val checkIns = container.bodyMetricsRepository.getAllMetricsOnce()
        assertEquals(1, checkIns.size)
        assertEquals(59.0, checkIns.single().weightKg!!, 0.01)
    }

    @Test
    fun skippedQuestionsLeaveThePhoneAsItWas() = runBlocking {
        val store = container.preferencesStore
        store.setUserHeightCm(170.0)
        store.setUserProfile(30, ActivityLevel.LIGHT, BodyGoalFocus.LEAN_TONE)
        store.setReminderConfig(true, 7, 15, true)

        container.profileSetupSaver.save(ProfileSetupAnswers(weightUnit = WeightUnit.LBS), checkInId = "none")

        val prefs = store.state.value
        assertEquals(WeightUnit.LBS, prefs.weightUnit)
        assertEquals(170.0, prefs.userHeightCm!!, 0.01)
        assertEquals(30, prefs.userAgeYears)
        assertEquals(ActivityLevel.LIGHT, prefs.activityLevel)
        assertEquals(BodyGoalFocus.LEAN_TONE, prefs.goalFocus)
        assertTrue(prefs.gymReminderEnabled)
        assertEquals(7, prefs.gymReminderHour)
        assertTrue(container.bodyMetricsRepository.getAllMetricsOnce().isEmpty())
        assertFalse(container.cycleRepository.currentSettings().enabled)
    }

    @Test
    fun oneAnswerOnlyChangesThatOne() = runBlocking {
        val store = container.preferencesStore
        store.setUserProfile(30, ActivityLevel.LIGHT, BodyGoalFocus.LEAN_TONE)

        container.profileSetupSaver.save(ProfileSetupAnswers(goalFocus = BodyGoalFocus.MAINTAIN), checkInId = "goal")

        val prefs = store.state.value
        assertEquals(30, prefs.userAgeYears)
        assertEquals(ActivityLevel.LIGHT, prefs.activityLevel)
        assertEquals(BodyGoalFocus.MAINTAIN, prefs.goalFocus)
    }

    @Test
    fun startingAnswersCarryWhatThePhoneAlreadyHas() {
        val store = container.preferencesStore
        store.setUserHeightCm(158.0)
        store.setUserProfile(27, ActivityLevel.ACTIVE, BodyGoalFocus.LEAN_TONE)
        store.setLengthUnit(LengthUnit.IN)
        val start = ProfileSetupSaver.startingAnswers(store.state.value, cycleOn = false)
        assertEquals(158.0, start.heightCm!!, 0.01)
        assertEquals(27, start.ageYears)
        assertEquals(ActivityLevel.ACTIVE, start.activityLevel)
        assertEquals(BodyGoalFocus.LEAN_TONE, start.goalFocus)
        assertEquals(LengthUnit.IN, start.lengthUnit)
        assertNull(start.weightKg)
        assertNull(start.cycleAware)
    }

    @Test
    fun aNewPhoneStartsWithNoAnswers() {
        val start = ProfileSetupSaver.startingAnswers(container.preferencesStore.state.value, cycleOn = false)
        assertNull(start.heightCm)
        assertNull(start.ageYears)
        assertNull(start.goalFocus)
        assertNull(start.activityLevel)
        assertNull(start.reminder)
        assertFalse(start.hasAnything)
    }
}
