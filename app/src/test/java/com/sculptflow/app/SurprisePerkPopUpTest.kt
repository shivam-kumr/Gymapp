package com.sculptflow.app

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.presentation.train.TrainEffect
import com.sculptflow.app.presentation.train.TrainEvent
import com.sculptflow.app.presentation.train.TrainViewModel
import com.sculptflow.domain.model.WorkoutSetEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

/** A surprise is nowhere until it is earned, and pops up with the very set that earns it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class SurprisePerkPopUpTest {

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for $what" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    @Test
    fun surprisePopsUpWithTheSecondSetThatReachesTheGoal() {
        val container = ApplicationProvider.getApplicationContext<SculptFlowApp>().container
        val viewModel = TrainViewModel(container)
        val scope = CoroutineScope(Dispatchers.Main)
        val popUps = mutableListOf<String>()
        scope.launch { viewModel.uiState.collect { } }
        scope.launch {
            viewModel.effects.collect { if (it is TrainEffect.OpenScratchCard) popUps += it.perk.id }
        }
        fun perkIds() = runBlocking { container.observeBoyfriendPerks().first().map { it.id } }
        try {
            waitUntil("today's plan") { viewModel.uiState.value.exercises.isNotEmpty() }
            val lift = viewModel.uiState.value.exercises.first { it.defaultSets >= 3 && !it.isPrePostStretch }
            runBlocking { container.saveStrengthGoal(lift, 40.0, null, LocalDate.now()) }

            fun log(vararg weights: Double) {
                val sets = (1..3).map { n ->
                    WorkoutSetEntry(n, weights.getOrElse(n - 1) { 40.0 }, 10, isCompleted = n <= weights.size)
                }
                viewModel.onEvent(TrainEvent.SaveExerciseSets(lift, sets, startRestIfNewlyCompleted = false))
                waitUntil("set ${weights.size}") {
                    viewModel.uiState.value.logEntriesByExerciseId[lift.id]
                        ?.setsDetail?.count { it.isCompleted } == weights.size
                }
            }

            log(30.0)
            assertTrue("nothing hints at it", perkIds().none { it == "perk_first_goal" })
            assertTrue(popUps.isEmpty())

            log(30.0, 40.0)
            waitUntil("the surprise") { popUps.isNotEmpty() }
            assertEquals("perk_first_goal", popUps.first())
            assertTrue("perk_first_goal" in perkIds())
        } finally {
            scope.cancel()
        }
    }
}
