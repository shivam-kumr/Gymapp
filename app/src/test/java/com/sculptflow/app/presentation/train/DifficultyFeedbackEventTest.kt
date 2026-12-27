package com.sculptflow.app.presentation.train

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.jupiter.api.Assertions.assertTrue as j5AssertTrue
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class DifficultyFeedbackEventTest {
    private val app get() = ApplicationProvider.getApplicationContext<SculptFlowApp>()

    private fun awaitState(
        vm: TrainViewModel,
        timeoutMs: Long = 10_000L,
        predicate: (TrainUiState) -> Boolean
    ): TrainUiState {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val s = vm.uiState.value
            if (predicate(s)) return s
            Thread.sleep(20)
        }
        return vm.uiState.value
    }

    private fun waitForEffects(
        list: MutableList<TrainEffect>,
        minSize: Int,
        timeoutMs: Long = 5_000L
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (list.size < minSize && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    @Test
    fun hardEmitsOnceAndDismissesOnRatingChangeOrExerciseSwitch() {
        val vm = TrainViewModel(app.container)
        val effects = mutableListOf<TrainEffect>()
        val stateJob = CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.uiState.collect { }
        }
        val effectJob = CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.effects.collect { effects += it }
        }
        try {
            val loaded = awaitState(vm) { it.isLoaded && it.planExercises.isNotEmpty() }
            val ex = loaded.planExercises.first { !it.isPrePostStretch && it.muscleGroup != MuscleGroup.CARDIO }
            val other = loaded.planExercises.first { it.id != ex.id }

            // Seed one completed set and two open planned sets (bodyweight reps so no history required).
            val sets = listOf(
                WorkoutSetEntry(1, weightKg = null, reps = ex.defaultReps, isCompleted = true),
                WorkoutSetEntry(2, weightKg = null, reps = null, isCompleted = false),
                WorkoutSetEntry(3, weightKg = null, reps = null, isCompleted = false)
            )
            vm.onEvent(TrainEvent.SaveExerciseSets(ex, sets, startRestIfNewlyCompleted = false))
            awaitState(vm) { it.logEntriesByExerciseId[ex.id]?.setsDetail?.any { s -> s.isCompleted } == true }
            effects.clear()

            // 1. First tap on Hard emits DifficultyAdjusted.
            vm.onEvent(TrainEvent.SetExerciseEffort(ex, EffortRating.HARD))
            waitForEffects(effects, 1)
            val adjusted = effects.filterIsInstance<TrainEffect.DifficultyAdjusted>()
            assertEquals("Expected one DifficultyAdjusted event", 1, adjusted.size)
            assertEquals(ex.id, adjusted.first().exerciseId)
            assertTrue(adjusted.first().message.contains("eased"))

            awaitState(vm) { it.logEntriesByExerciseId[ex.id]?.effort == EffortRating.HARD }
            effects.clear()

            // 2. Duplicate Hard tap emits nothing.
            vm.onEvent(TrainEvent.SetExerciseEffort(ex, EffortRating.HARD))
            Thread.sleep(150)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(effects.filterIsInstance<TrainEffect.DifficultyAdjusted>().isEmpty())

            // 3. Tapping Right dismisses feedback instead of showing DifficultyAdjusted.
            vm.onEvent(TrainEvent.SetExerciseEffort(ex, EffortRating.RIGHT))
            waitForEffects(effects, 1)
            assertTrue(effects.any { it is TrainEffect.DismissDifficultyFeedback })
            assertTrue(effects.filterIsInstance<TrainEffect.DifficultyAdjusted>().isEmpty())

            awaitState(vm) { it.logEntriesByExerciseId[ex.id]?.effort == EffortRating.RIGHT }
            effects.clear()

            // 4. Switching exercises emits DismissDifficultyFeedback(null).
            vm.onEvent(TrainEvent.LiveFocusChanged(ex.id))
            vm.onEvent(TrainEvent.LiveFocusChanged(other.id))
            waitForEffects(effects, 1)
            assertTrue(effects.any { it is TrainEffect.DismissDifficultyFeedback && it.exerciseId == null })
        } finally {
            stateJob.cancel()
            effectJob.cancel()
        }
    }

    @Test
    fun hardDoesNotEmitWhenAllRemainingSetsAreManualOrCompleted() {
        val vm = TrainViewModel(app.container)
        val effects = mutableListOf<TrainEffect>()
        val stateJob = CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.uiState.collect { }
        }
        val effectJob = CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.effects.collect { effects += it }
        }
        try {
            vm.onEvent(TrainEvent.SelectDayType(WorkoutDayType.PUSH))
            val loaded = awaitState(vm) { it.selectedDayType == WorkoutDayType.PUSH && it.planExercises.isNotEmpty() }
            val ex = loaded.planExercises.first { !it.isPrePostStretch && it.muscleGroup != MuscleGroup.CARDIO }

            val allManual = listOf(
                WorkoutSetEntry(1, weightKg = 20.0, reps = 10, isCompleted = true),
                WorkoutSetEntry(2, weightKg = 20.0, reps = 10, isCompleted = false)
            )
            vm.onEvent(TrainEvent.SaveExerciseSets(ex, allManual, startRestIfNewlyCompleted = false))
            awaitState(vm) { it.logEntriesByExerciseId[ex.id]?.setsDetail?.size == 2 }
            effects.clear()

            vm.onEvent(TrainEvent.SetExerciseEffort(ex, EffortRating.HARD))
            Thread.sleep(200)
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(effects.filterIsInstance<TrainEffect.DifficultyAdjusted>().isEmpty())
        } finally {
            stateJob.cancel()
            effectJob.cancel()
        }
    }
}

/** Gradle runs JUnit 5; this starts the Robolectric class above. */
class DifficultyFeedbackEventBridgeTest {
    @org.junit.jupiter.api.Test
    fun runDifficultyFeedbackEventTests() {
        val result = JUnitCore.runClasses(DifficultyFeedbackEventTest::class.java)
        j5AssertTrue(
            result.wasSuccessful() && result.runCount == 2,
            result.failures.joinToString("\n") { it.trace }
        )
    }
}
