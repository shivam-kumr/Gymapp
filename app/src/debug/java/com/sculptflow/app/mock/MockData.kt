package com.sculptflow.app.mock

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import com.sculptflow.app.data.local.GymDatabase
import com.sculptflow.app.data.repository.ExerciseRepositoryImpl
import com.sculptflow.app.data.repository.WorkoutLogRepositoryImpl
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

/** Swaps the real data for mock history and back. Both calls block: never use the main thread. */
object MockData {

    fun load(context: Context, today: LocalDate = LocalDate.now()): String = runBlocking {
        val history = MockHistory.generate(ExerciseRepositoryImpl(context), today)
        val live = open(context, LIVE_DB)
        try {
            if (!context.getDatabasePath(SAVED_DB).exists()) {
                // Written under another name first: a half-made copy must never pass for the real one.
                context.deleteDatabase(PARTIAL_DB)
                val copy = open(context, PARTIAL_DB)
                try {
                    copyAll(live, copy)
                    copy.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                } finally {
                    copy.close()
                }
                check(context.getDatabasePath(PARTIAL_DB).renameTo(context.getDatabasePath(SAVED_DB))) {
                    "could not save the real data"
                }
            }
            live.withTransaction {
                WorkoutLogRepositoryImpl(live.workoutDao()).restoreFullBackup(
                    logs = history.logs,
                    bodyMetrics = history.bodyMetrics,
                    perkRecords = emptyList(),
                    replaceBodyAndPerks = true,
                    routineAdditions = emptyList(),
                    replaceRoutineAdditions = true
                )
                live.goalDao().replaceAllGoals(history.goals)
            }
        } finally {
            live.close()
        }
        "Mock data loaded: ${history.logs.count { it.hasWorkoutActivity }} sessions from " +
            "${history.logs.first().dateIso}, ${history.bodyMetrics.size} check-ins, ${history.goals.size} goals"
    }

    fun remove(context: Context): String = runBlocking {
        check(context.getDatabasePath(SAVED_DB).exists()) { "no mock data is loaded" }
        val live = open(context, LIVE_DB)
        val saved = open(context, SAVED_DB)
        try {
            copyAll(saved, live)
        } finally {
            saved.close()
            live.close()
        }
        context.deleteDatabase(SAVED_DB)
        "Mock data removed, the data from before is back"
    }

    private suspend fun copyAll(from: GymDatabase, to: GymDatabase) {
        val sessions = from.workoutDao().getAllSessionsOnce()
        val metrics = from.workoutDao().getAllBodyMetricsOnce()
        val perks = from.workoutDao().getAllPerksOnce()
        val additions = from.workoutDao().getAllRoutineAdditionsOnce()
        val goals = from.goalDao().getGoalsOnce()
        to.withTransaction {
            to.workoutDao().replaceAllBackupDataAtomically(
                sessions = sessions.map { it.session },
                logs = sessions.flatMap { it.exercises },
                bodyMetrics = metrics,
                perks = perks,
                routineAdditions = additions
            )
            to.goalDao().replaceAllGoals(goals)
        }
    }

    private fun open(context: Context, name: String): GymDatabase =
        Room.databaseBuilder(context, GymDatabase::class.java, name)
            .addMigrations(*GymDatabase.ALL_MIGRATIONS)
            .build()

    private const val LIVE_DB = "sculpt_peach_gym.db"
    private const val SAVED_DB = "real_data_before_mock.db"
    private const val PARTIAL_DB = "real_data_before_mock.partial.db"
}
