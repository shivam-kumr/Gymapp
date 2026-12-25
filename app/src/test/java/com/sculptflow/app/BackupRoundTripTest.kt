package com.sculptflow.app

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.data.backup.toBackup
import com.sculptflow.app.presentation.more.MoreEffect
import com.sculptflow.app.presentation.more.MoreViewModel
import com.sculptflow.app.presentation.train.TrainEvent
import com.sculptflow.app.presentation.train.TrainViewModel
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class BackupRoundTripTest {

    private val container get() = ApplicationProvider.getApplicationContext<SculptFlowApp>().container

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for $what" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    @Test
    fun settingsAndTheCycleSwitchComeBackOnANewPhone() {
        val store = container.preferencesStore
        val viewModel = MoreViewModel(container)
        val messages = mutableListOf<String>()
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch { viewModel.effects.collect { if (it is MoreEffect.StatusMessage) messages += it.message } }
        fun restore(raw: String) {
            val before = messages.size
            viewModel.restoreBackupJson(raw)
            waitUntil("the restore") { messages.size > before }
        }
        try {
            val newPhone = store.state.value.toBackup()
            val withoutCycle = runBlocking { viewModel.exportBackupJson() }

            store.setThemeMode(AppThemeMode.DARK)
            store.setDefaultRestSeconds(120)
            store.setAutoStartRestTimer(true)
            store.setKeepScreenAwake(true)
            store.setBodyMetricGoal(BodyMetricType.WEIGHT, 55.5)
            store.setUserHeightCm(163.0)
            store.setUserProfile(27, ActivityLevel.entries.last(), BodyGoalFocus.entries.last())
            store.setWeightUnit(WeightUnit.LBS)
            store.setLengthUnit(LengthUnit.entries.last())
            store.setReminderConfig(true, 18, 25, false)
            store.setProfilePicture("avatar:panda")
            store.removeRoutineExercise(com.sculptflow.domain.model.WorkoutDayType.PEACH_A, "hip_thrust")
            container.cycleRepository.setEnabled(true)
            container.cycleRepository.setIncludeInBackup(true)
            val hers = store.state.value.toBackup()
            val file = runBlocking { viewModel.exportBackupJson() }

            restore(withoutCycle)
            assertNotEquals(hers, store.state.value.toBackup())
            assertEquals(newPhone.themeMode, store.state.value.toBackup().themeMode)
            assertTrue("a file without cycle data leaves it alone", container.cycleRepository.currentSettings().includeInBackup)
            container.cycleRepository.setEnabled(false)
            container.cycleRepository.setIncludeInBackup(false)

            restore(file)
            assertEquals(hers, store.state.value.toBackup())
            assertTrue(container.cycleRepository.currentSettings().includeInBackup)
            assertTrue(container.cycleRepository.currentSettings().enabled)

            // Backups from before settings were in the file change none of them.
            restore("""{"schemaVersion": 5, "exportedAtEpochMs": 1, "sessions": []}""")
            assertEquals(hers, store.state.value.toBackup())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aTimerStartedByHandShowsTheNextSetAfterEveryTick() {
        val viewModel = TrainViewModel(container)
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch { viewModel.uiState.collect { } }
        try {
            waitUntil("today's plan") { viewModel.uiState.value.exercises.isNotEmpty() }
            assertFalse(viewModel.uiState.value.autoStartRestTimer)
            val lift = viewModel.uiState.value.exercises.first { it.defaultSets >= 3 && !it.isPrePostStretch }
            fun tick(count: Int) = viewModel.onEvent(
                TrainEvent.SaveExerciseSets(
                    lift, (1..3).map { WorkoutSetEntry(it, 20.0, 10, isCompleted = it <= count) }
                )
            )
            fun next() = container.restTimerController.state.value.nextExerciseName
            viewModel.onEvent(TrainEvent.StartTimer(600, "Rest", "Set 2 of 3 · ${lift.name}"))
            tick(2)
            waitUntil("set 3") { next() == "Set 3 of 3 · ${lift.name}" }
            waitUntil("the save") { viewModel.uiState.value.logEntriesByExerciseId[lift.id] != null }
            tick(3)
            waitUntil("the next exercise") { next()?.contains(lift.name) == false }
            assertTrue("the countdown keeps going", container.restTimerController.state.value.isRunning)
        } finally {
            container.restTimerController.stop()
            scope.cancel()
        }
    }
}
