package com.sculptflow.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasImeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.input.ImeAction
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Machine taken?" on Train: suggestions, then any exercise from the whole library. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class, qualifiers = "w360dp-h780dp-xxhdpi")
class SwapPickerFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun settle(ms: Long = 600L) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    /** Lists and sheets are filled from a background thread, which waitForIdle does not see. */
    private fun waitFor(text: String) = rule.waitUntil(10_000L) {
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    /** Waits for the control and clicks it directly, so a list that is still settling can't move it away. */
    private fun click(text: String) {
        rule.waitUntil(10_000L) {
            rule.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodes(hasText(text) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        settle()
    }

    private fun search(text: String) {
        rule.onNode(hasImeAction(ImeAction.Search)).performTextReplacement(text)
        settle()
    }

    @Test
    fun suggestionsThenAnyExerciseFromTheLibrary() {
        settle(1_000L)
        // The dishé welcome page comes first; "Start your journey" opens the tour with "Skip".
        if (rule.onAllNodesWithText("Start your journey").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Start your journey").performClick()
            rule.mainClock.advanceTimeBy(500L)
            rule.waitForIdle()
        }
        if (rule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Skip").performClick()
            settle()
        }
        val lat = "Lat Pulldown (Shoulder Width)"
        // The day's list loads in the background, so try until the exercise is there.
        rule.waitUntil(10_000L) {
            runCatching {
                rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(lat))
            }.isSuccess
        }
        rule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 480f) }
        settle()
        click("Sets")
        click("Swap")

        waitFor("Machine taken?")
        rule.onNodeWithText("Assisted Pull-Ups (Band / Machine)").assertExists()
        rule.onNodeWithText("Cable One Arm Pulldown").assertExists()
        click("Choose from all exercises")
        waitFor("V-Grip Pulldown")

        // Already in today's plan: shown, but can't be picked.
        search("v grip")
        waitFor("Already in today's plan")
        rule.onNode(hasText("Already in today's plan", substring = true) and isNotEnabled()).assertExists()

        search("zzzz")
        waitFor("Nothing matches")
        search("db goblet")
        waitFor("Dumbbell Goblet Squats")
        click("Dumbbell Goblet Squats")

        // The sheet is closed and the squat stands in for the pulldown today.
        rule.waitUntil(10_000L) {
            rule.onAllNodes(hasImeAction(ImeAction.Search) and hasText("db goblet")).fetchSemanticsNodes().isEmpty() &&
                rule.onAllNodes(hasContentDescription("Form guide for Dumbbell Goblet Squats")).fetchSemanticsNodes().isNotEmpty()
        }
    }
}

/** Gradle runs JUnit 5; this starts the Robolectric class above. */
class SwapPickerFlowBridgeTest {
    @org.junit.jupiter.api.Test
    fun runSwapPickerFlow() {
        val result = JUnitCore.runClasses(SwapPickerFlowTest::class.java)
        assertTrue(result.wasSuccessful() && result.runCount == 1, result.failures.joinToString("\n") { it.trace })
    }
}
