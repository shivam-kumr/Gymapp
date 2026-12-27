package com.sculptflow.app.presentation.train

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WorkoutDayType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class LiveSwapFilterTest {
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

    @Test
    fun swapSheetOpensAndReplacesExerciseOutsideActiveMuscleFilter() {
        val vm = TrainViewModel(app.container)
        val collectJob = CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            vm.uiState.collect { }
        }
        try {
            awaitState(vm) { it.isLoaded }
            vm.onEvent(TrainEvent.SelectDayType(WorkoutDayType.LEGS))
            val fullLegs = awaitState(vm) {
                it.selectedDayType == WorkoutDayType.LEGS && it.planExercises.size >= 5
            }
            val filterMuscle = MuscleGroup.CALVES.takeIf { it in fullLegs.availableMuscles }
                ?: fullLegs.availableMuscles.first()
            vm.onEvent(TrainEvent.SelectMuscleFilter(filterMuscle))
            val filtered = awaitState(vm) {
                it.selectedMuscleFilter == filterMuscle && it.exercises.size < it.planExercises.size
            }

            // Pick a non-stretch exercise outside the active muscle filter (simulates Live Workout).
            val target = filtered.planExercises.firstOrNull { ex ->
                !ex.isPrePostStretch &&
                    ex.muscleGroup != filterMuscle &&
                    filtered.exercises.none { it.id == ex.id } &&
                    app.container.exerciseRepository.getSwapAlternatives(ex.id).isNotEmpty()
            }
            assertNotNull("Expected an exercise outside $filterMuscle with swap alternatives", target)
            target!!

            vm.onEvent(TrainEvent.OpenSwapSheet(target))
            val sheetOpen = awaitState(vm) { it.swapSheetExercise != null }
            assertEquals(target.id, sheetOpen.swapSheetExercise?.id)
            assertTrue("Expected swap options for ${target.name}", sheetOpen.swapOptions.isNotEmpty())
            assertTrue(
                "Train list must remain filtered to $filterMuscle",
                sheetOpen.exercises.all { it.muscleGroup == filterMuscle }
            )

            // Perform swap from the sheet and confirm original mapping is preserved under the filter.
            val replacement = sheetOpen.swapOptions.first().exercise
            vm.onEvent(
                TrainEvent.SwapExercise(
                    originalExerciseId = target.id,
                    replacementExercise = replacement,
                    fromSwapSheet = true
                )
            )
            val afterSwap = awaitState(vm) {
                it.swapSheetExercise == null && it.planExercises.any { ex -> ex.id == replacement.id }
            }
            assertNull(afterSwap.swapSheetExercise)
            assertEquals(target.id, afterSwap.swappedOriginalByDisplayedId[replacement.id]?.id)

            // Re-opening the swap sheet for the replacement while the filter is still active also works.
            vm.onEvent(TrainEvent.OpenSwapSheet(replacement))
            val reopen = awaitState(vm) { it.swapSheetExercise?.id == replacement.id }
            assertEquals(replacement.id, reopen.swapSheetExercise?.id)
            assertEquals(target.id, reopen.swappedOriginalByDisplayedId[replacement.id]?.id)
        } finally {
            collectJob.cancel()
        }
    }
}

/** Gradle runs JUnit 5; this starts the Robolectric class above. */
class LiveSwapFilterBridgeTest {
    @org.junit.jupiter.api.Test
    fun runLiveSwapFilterTests() {
        val result = JUnitCore.runClasses(LiveSwapFilterTest::class.java)
        j5AssertTrue(
            result.wasSuccessful() && result.runCount == 1,
            result.failures.joinToString("\n") { it.trace }
        )
    }
}
