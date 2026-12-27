package com.sculptflow.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.data.local.BodyMetricEntity
import com.sculptflow.app.data.local.BoyfriendPerkEntity
import com.sculptflow.app.data.local.GymDatabase
import com.sculptflow.app.data.local.RoutineAdditionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class AppStartupAndMigrationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_launchesAndRendersAllMainTabsAndModalsWithoutCrashing() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1_000L)
        composeRule.waitForIdle()

        // Dismiss the first-open WelcomeScreen overlay introduced in v0.7.0
        // The dishé welcome page comes first; "Start your journey" opens the "about you" setup
        // ("Skip setup"), then the tour ("Skip").
        if (composeRule.onAllNodesWithText("Start your journey").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Start your journey").performClick()
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
        }
        if (composeRule.onAllNodesWithText("Skip setup").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip setup").performClick()
            composeRule.mainClock.advanceTimeBy(500L)
            composeRule.waitForIdle()
        }
        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()
        }

        // Verify Train screen initial launch elements
        composeRule.onNodeWithText("Train").assertExists()
        composeRule.onNodeWithText("Calendar").assertExists()
        composeRule.onNodeWithText("Progress").assertExists()
        composeRule.onNodeWithText("More").assertExists()

        // Verify 1-Tap Hydration Tracker pill & sheet (#5)
        // On this small test screen it can land under the floating bar; bring it clear before tapping.
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 120f) }
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Hydration").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Daily hydration").assertExists()
        composeRule.onNodeWithText("+500 ml").performClick()
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.onNodeWithText("Done").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0.5 L").assertExists()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        // Verify quick date switcher for missed yesterday weights (#15)
        composeRule.onNodeWithText("Today").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Yesterday", substring = true).onFirst().performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        // The screen state is built on a background thread, which waitForIdle does not see.
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithText("Editing Yesterday").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Editing Yesterday").assertExists()
        composeRule.onNodeWithText("Back to Today").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()

        // Open an exercise guide modal on Pull Day, verify ordered sections & save (#12, #13)
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Lat Pulldown (Shoulder Width)"))
        // On this small test screen the thumbnail can land under the floating bar; bring it clear before tapping.
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 160f) }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasContentDescription("Form guide for Lat Pulldown (Shoulder Width)")).onFirst().performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        // The screen state is built on a background thread, which waitForIdle does not see.
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("How to perform", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("How to perform").assertExists()
        composeRule.onNodeWithText("YouTube").assertExists()
        composeRule.onNodeWithText("Log sets").assertExists()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Push"))
        composeRule.waitForIdle()

        // Switch through splits & verify separated Pre/Post tabs on Stretch (#14)
        composeRule.onAllNodesWithText("Push").onFirst().performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Legs & Peach").onFirst().performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Stretch").onFirst().performClick()
        // Wait for the background Stretch day load to emit before scrolling to Pre-workout.
        composeRule.waitUntil(5_000L) {
            composeRule.mainClock.advanceTimeBy(100L)
            composeRule.onAllNodesWithText("of 11 stretches", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Pre-workout", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        val verticalScroll = hasScrollToNodeAction() and
            androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
            )
        composeRule.onAllNodes(verticalScroll).onFirst()
            .performScrollToNode(hasText("Pre-workout", substring = true))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pre-workout", substring = true, useUnmergedTree = true).assertExists()
        // On this small test screen the tabs land under the floating bar; bring them clear before tapping.
        composeRule.onAllNodes(verticalScroll).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 200f) }
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        // The screen state is built on a background thread, which waitForIdle does not see.
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Post-workout", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Post-workout", substring = true, useUnmergedTree = true).performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Train") and isSelected()).assertExists()

        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Cardio").onFirst().performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        // Navigate Calendar -> Progress -> More -> Form Library
        composeRule.onNodeWithText("Calendar").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Monthly streak freezes").assertExists()

        composeRule.onNodeWithText("Progress").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        // Verify Wrapped modal moved cleanly into Progress + Stats 3-tab split & Hevy Muscle Radar
        composeRule.onNodeWithText("Stats").assertExists()
        composeRule.onNodeWithText("Body").assertExists()
        composeRule.onNodeWithText("Perks").assertExists()
        composeRule.onNodeWithText("Weekly volume").assertExists()
        composeRule.onNodeWithText("Muscles, last 7 days").assertExists()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Workout milestones"))
        composeRule.onNodeWithText("Workout milestones").assertExists()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wrapped").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Total volume lifted").assertExists()
        composeRule.onNodeWithContentDescription("Close Wrapped").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        // Switch to Body tab -> graphs, ranges, MIN/LATEST/MAX & insights ONLY (no inline history/delete)
        composeRule.onNodeWithText("Body").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.waitUntil(10_000L) {
            composeRule.onAllNodesWithText("Body check-ins").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Body check-ins").assertExists()
        composeRule.onNodeWithText("Min").assertExists()
        composeRule.onNodeWithText("Latest").assertExists()
        composeRule.onNodeWithText("Max").assertExists()
        composeRule.onNodeWithText("1M").assertExists()
        composeRule.onNodeWithText("Check-in history").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Delete check-in").assertDoesNotExist()

        // "+ Log" shortcut navigates to More -> Body Check-In manager with calendar & Fittr dial
        composeRule.onNodeWithText("Log").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Body check-in").onFirst().assertExists()
        composeRule.onNodeWithText("Weight & Measurements").assertDoesNotExist()

        // Interact with Fittr dial nudge, expand calendar, switch to yesterday & save check-in
        composeRule.onNodeWithContentDescription("Increase").performClick()
        composeRule.onNodeWithContentDescription("Pick any date").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithContentDescription("Previous day").performClick()
        composeRule.waitForIdle()

        // Switch to Fittr vertical Height picker, adjust height & verify save + BMI unlock
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("checkin_metric_tabs"))
        composeRule.onNodeWithTag("checkin_metric_tabs")
            .performScrollToNode(hasText("Height"))
        composeRule.onNodeWithText("Height").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        // Adjust the open height ruler via its accessibility progress action & verify save + BMI unlock
        composeRule.onAllNodesWithText("163", substring = true).onFirst().assertExists()
        composeRule.onNodeWithContentDescription("Height").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Height")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(45f) } // 120 + 45 = 165 cm
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("165", substring = true).onFirst().assertExists()
        composeRule.waitUntil(5_000L) {
            composeRule.onAllNodesWithText("Saved").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Saved").assertExists()
        composeRule.onNodeWithText("Save check-in").performClick()
        composeRule.mainClock.advanceTimeBy(4_500L)
        composeRule.waitForIdle()

        // History & Delete exist exclusively inside More -> Body Check-In
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Check-in history"))
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("1 logged").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back to Progress -> Body to verify saved Height unlocked BMI insight
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Body mass index (BMI)"))
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Body mass index (BMI)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Body mass index (BMI)").assertExists()

        // Re-open More -> Body Check-In, verify persisted Height (165 cm) & delete check-in cleanly
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Log").performClick()
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("checkin_metric_tabs"))
        composeRule.onNodeWithTag("checkin_metric_tabs")
            .performScrollToNode(hasText("Height"))
        composeRule.onNodeWithText("Height").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("165", substring = true).onFirst().assertExists()

        // Let transient snackbar auto-dismiss and lift list past bottom navigation bar
        composeRule.mainClock.advanceTimeBy(4_500L)
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasContentDescription("Delete check-in"))
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performTouchInput { swipeUp(startY = bottom * 0.7f, endY = top + (bottom - top) * 0.25f) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Check-in history").assertExists()
        composeRule.onNodeWithContentDescription("Delete check-in").assertExists()
        // Delete via confirmation modal and confirm entry count resets to 0
        composeRule.onNodeWithContentDescription("Delete check-in").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Remove check-in?").assertExists()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("0 logged").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate back cleanly to Progress
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        // Switch to Perks tab and verify locked/unscratched treats remain hidden (#2)
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performSemanticsAction(SemanticsActions.ScrollToIndex) { it(0) }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Perks").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Boyfriend perks").assertExists()
        composeRule.onAllNodesWithText("Secret treat locked").onFirst().assertExists()
        composeRule.onNodeWithText("Chocolate, your favorite").assertDoesNotExist()
        composeRule.onNodeWithText("Dessert date").assertDoesNotExist()
        composeRule.onNodeWithText("A handwritten letter").assertDoesNotExist()
        composeRule.onNodeWithText("Snack delivery").assertDoesNotExist()
        composeRule.onNodeWithText("One wish, anything").assertDoesNotExist()
        composeRule.onNodeWithText("Workout milestones").assertDoesNotExist()
        composeRule.onNodeWithText("Days in a row").assertExists()
        composeRule.onNodeWithText("Memory shelf").assertExists()
        composeRule.onNodeWithText("Surprises").assertDoesNotExist()

        composeRule.onNodeWithText("More").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
        // Boyfriend perk customization MUST NOT exist in Settings (#3)
        composeRule.onNodeWithText("Boyfriend perks ladder").assertDoesNotExist()
        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Daily gym reminder"))
        composeRule.onNodeWithText("Daily gym reminder").assertExists()

        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasText("Exercise library and form guide"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Exercise library and form guide")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            composeRule.onAllNodesWithText("Form library").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Form library").assertExists()

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Train").performClick()
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.waitForIdle()
    }

    @Test
    fun roomMigration_1_to_2_preservesLegacySessionsAndValidatesSchema() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        // Seed exact v1 database matching schemas/.../1.json
        val helper = object : SQLiteOpenHelper(context, dbName, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_sessions` (`dateIso` TEXT NOT NULL, `dayType` TEXT NOT NULL, `completedStretchIdsCsv` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`dateIso`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercise_logs` (`id` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `dayType` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `weightKg` REAL, `completedSets` INTEGER, `completedReps` TEXT, `notes` TEXT NOT NULL, `loggedAtEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`dateIso`) REFERENCES `workout_sessions`(`dateIso`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_exercise_logs_dateIso` ON `exercise_logs` (`dateIso`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_exercise_logs_exerciseId` ON `exercise_logs` (`exerciseId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"
                )
                db.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'd3034422f53b52b2eb00332fd13a3914')"
                )
                db.execSQL(
                    "INSERT INTO `workout_sessions` (`dateIso`,`dayType`,`completedStretchIdsCsv`,`notes`,`updatedAtEpochMs`) VALUES ('2026-11-28','PULL','stretch_1','','1732752000000')"
                )
                db.execSQL(
                    "INSERT INTO `exercise_logs` (`id`,`dateIso`,`exerciseId`,`exerciseName`,`dayType`,`muscleGroup`,`isCompleted`,`weightKg`,`completedSets`,`completedReps`,`notes`,`loggedAtEpochMs`) VALUES ('2026-11-28_pullups','2026-11-28','pullups','Pull-Ups','PULL','BACK',1,10.0,3,'10-12','','1732752000000')"
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()

        val roomDb = Room.databaseBuilder(context, GymDatabase::class.java, dbName)
            .addMigrations(
                GymDatabase.MIGRATION_1_2,
                GymDatabase.MIGRATION_2_3,
                GymDatabase.MIGRATION_3_4,
                GymDatabase.MIGRATION_4_5,
                GymDatabase.MIGRATION_5_6,
                GymDatabase.MIGRATION_6_7,
                GymDatabase.MIGRATION_7_8
            )
            .allowMainThreadQueries()
            .build()

        try {
            val dao = roomDb.workoutDao()
            val sessions = dao.getAllSessionsOnce()
            assertEquals(1, sessions.size)
            assertEquals("WORKOUT", sessions.first().session.status)
            assertEquals("", sessions.first().session.swappedExercisesCsv)
            assertEquals("", sessions.first().session.cyclePhaseTag)
            assertEquals(1, sessions.first().exercises.size)
            // v6 column arrives empty ("not rated") on rows from the oldest schema too.
            assertEquals("", sessions.first().exercises.first().effort)

            dao.upsertBodyMetric(
                BodyMetricEntity(
                    id = "bm_1",
                    dateIso = "2026-12-04",
                    weightKg = 56.5,
                    neckCm = 31.5,
                    loggedAtEpochMs = 1733270400000L
                )
            )
            dao.upsertPerk(
                BoyfriendPerkEntity(
                    perkId = "streak_15_chocolate",
                    unlockedDateIso = "2026-12-04",
                    isScratched = false,
                    isClaimed = false
                )
            )
            assertTrue(dao.getAllBodyMetricsOnce().isNotEmpty())
            assertEquals(1, dao.getAllPerksOnce().size)

            dao.upsertRoutineAddition(
                RoutineAdditionEntity(
                    id = "PULL__fittr_228",
                    dayType = "PULL",
                    exerciseId = "fittr_228",
                    orderIndex = 1
                )
            )
            assertEquals(1, dao.getMaxAdditionOrder("PULL"))
            dao.deleteRoutineAddition("PULL", "fittr_228")
            assertEquals(0, dao.getMaxAdditionOrder("PULL"))
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
