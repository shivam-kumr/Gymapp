package com.sculptflow.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val dateIso: String,
    val dayType: String,
    val completedStretchIdsCsv: String = "",
    val notes: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val status: String = "WORKOUT",
    val swappedExercisesCsv: String = "",
    val cyclePhaseTag: String = ""
)

@Entity(
    tableName = "exercise_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["dateIso"],
            childColumns = ["dateIso"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["exerciseId"])
    ]
)
data class ExerciseLogEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val exerciseId: String,
    val exerciseName: String,
    val dayType: String,
    val muscleGroup: String,
    val isCompleted: Boolean,
    val weightKg: Double? = null,
    val completedSets: Int? = null,
    val completedReps: String? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = System.currentTimeMillis(),
    val setsCsv: String = "",
    /** EffortRating name (EASY / RIGHT / HARD) or empty when not rated. Added in schema v6. */
    val effort: String = ""
)

@Entity(
    tableName = "routine_additions",
    indices = [
        Index(value = ["dayType", "exerciseId"], unique = true)
    ]
)
data class RoutineAdditionEntity(
    @PrimaryKey val id: String,
    val dayType: String,
    val exerciseId: String,
    val orderIndex: Int = 0,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)
