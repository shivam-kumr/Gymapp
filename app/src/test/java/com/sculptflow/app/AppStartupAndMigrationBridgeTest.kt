package com.sculptflow.app

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.runner.JUnitCore

class AppStartupAndMigrationBridgeTest {
    @Test
    fun runRobolectricStartupAndMigrationSuite() {
        val result = JUnitCore.runClasses(AppStartupAndMigrationTest::class.java)
        val details = buildString {
            appendLine("Run count: ${result.runCount}, Failures: ${result.failureCount}")
            result.failures.forEachIndexed { idx, failure ->
                appendLine("--- Failure ${idx + 1}: ${failure.testHeader} ---")
                appendLine(failure.trace)
            }
        }
        assertTrue(result.wasSuccessful() && result.runCount >= 2, details)
    }
}
