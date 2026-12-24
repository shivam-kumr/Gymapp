package com.sculptflow.app

import com.sculptflow.app.data.local.DayLabelRepositoryTest
import com.sculptflow.app.data.local.RoomMigration5To6Test
import com.sculptflow.app.data.local.RoomMigration6To7Test
import com.sculptflow.app.data.local.RoomMigration7To8Test
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.runner.JUnitCore

class AppStartupAndMigrationBridgeTest {
    @Test
    fun runRobolectricStartupAndMigrationSuite() {
        val result = JUnitCore.runClasses(
            AppStartupAndMigrationTest::class.java,
            RoomMigration5To6Test::class.java,
            RoomMigration6To7Test::class.java,
            RoomMigration7To8Test::class.java,
            DayLabelRepositoryTest::class.java,
            SurprisePerkPopUpTest::class.java,
            BackupRoundTripTest::class.java,
            RestoreDrillTest::class.java,
            CycleSyncTest::class.java,
            AutoBackupTest::class.java,
            RestDoneAlarmTest::class.java
        )
        val details = buildString {
            appendLine("Run count: ${result.runCount}, Failures: ${result.failureCount}")
            result.failures.forEachIndexed { idx, failure ->
                appendLine("--- Failure ${idx + 1}: ${failure.testHeader} ---")
                appendLine(failure.trace)
            }
        }
        assertTrue(result.wasSuccessful() && result.runCount >= 6, details)
    }
}
