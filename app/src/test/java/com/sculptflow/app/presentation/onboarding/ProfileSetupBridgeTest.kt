package com.sculptflow.app.presentation.onboarding

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.runner.JUnitCore

/** Gradle runs JUnit 5; this starts the Robolectric setup tests. */
class ProfileSetupBridgeTest {
    @Test
    fun runProfileSetupRobolectricSuite() {
        val result = JUnitCore.runClasses(
            ProfileSetupSaverTest::class.java,
            ProfileSetupFlowTest::class.java
        )
        val details = buildString {
            appendLine("Run count: ${result.runCount}, Failures: ${result.failureCount}")
            result.failures.forEachIndexed { idx, failure ->
                appendLine("--- Failure ${idx + 1}: ${failure.testHeader} ---")
                appendLine(failure.trace)
            }
        }
        assertTrue(result.wasSuccessful() && result.runCount == 9, details)
    }
}
