package com.sculptflow.app.presentation.onboarding

import android.os.Looper
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sculptflow.app.MainActivity
import com.sculptflow.app.SculptFlowApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A brand-new phone: welcome page → "about you" setup → tour → the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class, qualifiers = "w360dp-h780dp-xxhdpi")
class ProfileSetupFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val container get() = (rule.activity.application as SculptFlowApp).container

    private fun settle(ms: Long = 600L) {
        rule.mainClock.advanceTimeBy(ms)
        rule.waitForIdle()
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000L) {
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tap(text: String) {
        waitFor(text)
        rule.onNodeWithText(text).performClick()
        settle()
    }

    private fun pressBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    @Test
    fun nextAllTheWayKeepsTheNumbersShownAndEndsInTheApp() {
        settle(1_000L)
        tap("Start your journey")
        waitFor("How tall")
        tap("Next") // height as shown
        waitFor("birthday?")
        tap("Next") // birthday as shown
        waitFor("weigh today")
        tap("Next") // weight as shown
        waitFor("Your measurements")
        tap("Next") // none added
        waitFor("working towards")
        tap("Build glutes and strength") // a goal card moves on by itself
        waitFor("How often do")
        tap("3 to 5 workouts a week")
        tap("Next")
        waitFor("Train with")
        tap("Next") // cycle left as it was
        waitFor("starting point")
        assertTrue(rule.onAllNodesWithText("Calories").fetchSemanticsNodes().isNotEmpty())
        tap("Show me around")
        tap("Skip")
        waitFor("Train")

        // Saving runs in the background: wait for the check-in to land.
        val deadline = System.currentTimeMillis() + 10_000
        while (runBlocking { container.bodyMetricsRepository.getAllMetricsOnce() }.isEmpty()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for the check-in" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        val prefs = container.preferencesStore.state.value
        assertEquals(163.0, prefs.userHeightCm!!, 0.01)
        assertEquals(24, prefs.userAgeYears)
        assertTrue(prefs.userBirthDateIso!!.endsWith("-10-12"))
        assertEquals(58.0, runBlocking { container.bodyMetricsRepository.getAllMetricsOnce() }.single().weightKg!!, 0.01)
        assertTrue(prefs.hasSeenWelcome)
    }

    @Test
    fun backStepsThroughSetupToTheWelcomePage() {
        settle(1_000L)
        tap("Start your journey")
        waitFor("How tall")
        tap("Next")
        waitFor("birthday?")
        tap("Next")
        waitFor("weigh today")
        pressBack()
        waitFor("birthday?")
        pressBack()
        waitFor("How tall")
        pressBack()
        waitFor("Start your journey")
        assertTrue(rule.onAllNodesWithText("Restore from backup").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun backFromTheTourReturnsToTheLastSetupPage() {
        settle(1_000L)
        tap("Start your journey")
        tap("Skip setup")
        waitFor("Skip")
        pressBack()
        waitFor("Show me around")
    }
}
