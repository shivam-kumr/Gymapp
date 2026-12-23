package com.sculptflow.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutSessionEntity::class,
        ExerciseLogEntity::class,
        BodyMetricEntity::class,
        BoyfriendPerkEntity::class,
        RoutineAdditionEntity::class,
        StrengthGoalEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun goalDao(): GoalDao

    companion object {
        val MIGRATION_1_2: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(1, 2) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE workout_sessions ADD COLUMN status TEXT NOT NULL DEFAULT 'WORKOUT'"
                    )
                    db.execSQL(
                        "ALTER TABLE workout_sessions ADD COLUMN swappedExercisesCsv TEXT NOT NULL DEFAULT ''"
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `body_metrics` (
                            `id` TEXT NOT NULL,
                            `dateIso` TEXT NOT NULL,
                            `weightKg` REAL,
                            `waistCm` REAL,
                            `hipGlutesCm` REAL,
                            `thighCm` REAL,
                            `armCm` REAL,
                            `notes` TEXT NOT NULL,
                            `loggedAtEpochMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_body_metrics_dateIso` ON `body_metrics` (`dateIso`)"
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `boyfriend_perks` (
                            `perkId` TEXT NOT NULL,
                            `customTitle` TEXT,
                            `customSubtitle` TEXT,
                            `unlockedDateIso` TEXT,
                            `isScratched` INTEGER NOT NULL,
                            `isClaimed` INTEGER NOT NULL,
                            PRIMARY KEY(`perkId`)
                        )
                        """.trimIndent()
                    )
                }
            }

        val MIGRATION_2_3: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(2, 3) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE workout_sessions ADD COLUMN cyclePhaseTag TEXT NOT NULL DEFAULT ''"
                    )
                    db.execSQL(
                        "ALTER TABLE body_metrics ADD COLUMN neckCm REAL"
                    )
                }
            }

        val MIGRATION_3_4: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(3, 4) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE exercise_logs ADD COLUMN setsCsv TEXT NOT NULL DEFAULT ''"
                    )
                    db.execSQL(
                        "ALTER TABLE body_metrics ADD COLUMN photoUri TEXT"
                    )
                }
            }

        val MIGRATION_4_5: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(4, 5) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `routine_additions` (
                            `id` TEXT NOT NULL,
                            `dayType` TEXT NOT NULL,
                            `exerciseId` TEXT NOT NULL,
                            `orderIndex` INTEGER NOT NULL,
                            `addedAtEpochMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_routine_additions_dayType_exerciseId` ON `routine_additions` (`dayType`, `exerciseId`)"
                    )
                }
            }

        /** v6: one-tap effort rating per exercise per day. Existing rows read as "not rated". */
        val MIGRATION_5_6: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(5, 6) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        "ALTER TABLE exercise_logs ADD COLUMN effort TEXT NOT NULL DEFAULT ''"
                    )
                }
            }

        /** v7: strength goals with a finish line. A new table only; nothing existing changes. */
        val MIGRATION_6_7: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(6, 7) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `strength_goals` (
                            `id` TEXT NOT NULL,
                            `prGroupId` TEXT NOT NULL,
                            `exerciseId` TEXT NOT NULL,
                            `exerciseName` TEXT NOT NULL,
                            `targetWeightKg` REAL NOT NULL,
                            `targetDateIso` TEXT,
                            `createdDateIso` TEXT NOT NULL,
                            `startWeightKg` REAL,
                            `achievedDateIso` TEXT,
                            `createdAtEpochMs` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_strength_goals_prGroupId` ON `strength_goals` (`prGroupId`)"
                    )
                }
            }

        /** Perks remember the day they were claimed. */
        val MIGRATION_7_8: androidx.room.migration.Migration =
            object : androidx.room.migration.Migration(7, 8) {
                override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE `boyfriend_perks` ADD COLUMN `claimedDateIso` TEXT")
                }
            }

        val ALL_MIGRATIONS: Array<androidx.room.migration.Migration>
            get() = arrayOf(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8
            )

        fun create(context: Context): GymDatabase = Room.databaseBuilder(
            context.applicationContext,
            GymDatabase::class.java,
            "sculpt_peach_gym.db"
        )
            .addMigrations(*ALL_MIGRATIONS)
            .build()
    }
}
