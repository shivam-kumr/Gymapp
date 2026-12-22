package com.sculptflow.app.data.mapper

import com.sculptflow.app.data.local.ExerciseLogEntity
import com.sculptflow.app.data.local.SessionWithExercises
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.parseSetsCsv

fun ExerciseLogEntity.toDomain(): ExerciseLogEntry = ExerciseLogEntry(
    id = id,
    dateIso = dateIso,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    dayType = runCatching { WorkoutDayType.valueOf(dayType) }.getOrDefault(WorkoutDayType.PULL),
    muscleGroup = runCatching { MuscleGroup.valueOf(muscleGroup) }.getOrDefault(MuscleGroup.BACK),
    isCompleted = isCompleted,
    weightKg = weightKg,
    completedSets = completedSets,
    completedReps = completedReps,
    notes = notes,
    loggedAtEpochMs = loggedAtEpochMs,
    setsDetail = parseSetsCsv(setsCsv),
    effort = EffortRating.fromStorage(effort)
)

fun SessionWithExercises.toDomain(): DailyWorkoutLog {
    val stretchSet = session.completedStretchIdsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    return DailyWorkoutLog(
        dateIso = session.dateIso,
        dayType = runCatching { WorkoutDayType.valueOf(session.dayType) }
            .getOrDefault(WorkoutDayType.PULL),
        entries = exercises.map { it.toDomain() },
        completedStretchIds = stretchSet,
        notes = session.notes,
        status = runCatching { SessionStatus.valueOf(session.status) }
            .getOrDefault(SessionStatus.WORKOUT),
        swappedExerciseIds = parseSwapsCsv(session.swappedExercisesCsv),
        cyclePhaseTag = session.cyclePhaseTag.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { CycleEnergyTag.valueOf(raw) }.getOrNull()
        }
    )
}

fun parseSwapsCsv(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    val result = linkedMapOf<String, String>()
    raw.split("|").forEach { token ->
        val parts = token.split("=", limit = 2)
        if (parts.size == 2) {
            val orig = parts[0].trim()
            val rep = parts[1].trim()
            if (orig.isNotEmpty() && rep.isNotEmpty()) {
                result[orig] = rep
            }
        }
    }
    return result
}

fun serializeSwapsCsv(swaps: Map<String, String>): String =
    swaps.entries
        .filter { it.key.isNotBlank() && it.value.isNotBlank() }
        .joinToString("|") { "${it.key.trim()}=${it.value.trim()}" }
