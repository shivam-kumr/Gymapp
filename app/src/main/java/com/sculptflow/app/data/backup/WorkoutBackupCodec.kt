package com.sculptflow.app.data.backup

import com.sculptflow.domain.model.StrengthGoal

import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PeriodStart
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.domain.model.PerkRecord
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.parseSetsCsv
import com.sculptflow.domain.model.serializeSetsCsv
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 4,
    val exportedAtEpochMs: Long,
    val sessions: List<BackupSessionDto>,
    val bodyMetrics: List<BackupBodyMetricDto> = emptyList(),
    val perks: List<BackupPerkDto> = emptyList(),
    val routineAdditions: List<BackupRoutineAdditionDto> = emptyList(),
    /** Only present when she switched on "Include cycle data in backups". */
    val cycle: BackupCycleDto? = null,
    /** Strength goals, from schema 5 (v0.9.0). */
    val goals: List<BackupGoalDto> = emptyList(),
    /** From schema 6 (v0.10.0). */
    val settings: BackupSettingsDto? = null
)

@Serializable
data class BackupGoalDto(
    val id: String,
    val prGroupId: String,
    val exerciseId: String,
    val exerciseName: String,
    val targetWeightKg: Double,
    val targetDateIso: String? = null,
    val createdDateIso: String,
    val startWeightKg: Double? = null,
    val achievedDateIso: String? = null,
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class BackupCycleDto(
    val enabled: Boolean = false,
    val periodStarts: List<BackupPeriodStartDto> = emptyList()
)

@Serializable
data class BackupPeriodStartDto(
    val dateIso: String,
    val source: String = "MANUAL",
    val loggedAtEpochMs: Long = 0L
)

@Serializable
data class BackupRoutineAdditionDto(
    val id: String = "",
    val dayType: String,
    val exerciseId: String,
    val orderIndex: Int = 0,
    val addedAtEpochMs: Long = 0L
)

@Serializable
data class BackupSessionDto(
    val dateIso: String,
    val dayType: String,
    val completedStretchIds: List<String> = emptyList(),
    val notes: String = "",
    val entries: List<BackupEntryDto> = emptyList(),
    val status: String = "WORKOUT",
    val swappedExercises: Map<String, String> = emptyMap(),
    val cyclePhaseTag: String = ""
)

@Serializable
data class BackupEntryDto(
    val id: String,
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
    val loggedAtEpochMs: Long = 0L,
    val setsCsv: String = "",
    val effort: String = ""
)

@Serializable
data class BackupBodyMetricDto(
    val id: String,
    val dateIso: String,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val hipGlutesCm: Double? = null,
    val thighCm: Double? = null,
    val armCm: Double? = null,
    val neckCm: Double? = null,
    val notes: String = "",
    val loggedAtEpochMs: Long = 0L,
    val photoUri: String? = null
)

@Serializable
data class BackupPerkDto(
    val perkId: String,
    val customTitle: String? = null,
    val customSubtitle: String? = null,
    val unlockedDateIso: String? = null,
    val isScratched: Boolean = false,
    val isClaimed: Boolean = false,
    val claimedDateIso: String? = null
)

data class FullBackupBundle(
    val logs: List<DailyWorkoutLog>,
    val bodyMetrics: List<BodyMetricEntry>,
    val perkRecords: List<PerkRecord>,
    /** False for older workouts-only backups that never carried check-ins or perks. */
    val includesBodyAndPerks: Boolean = true,
    val routineAdditions: List<RoutineExerciseAddition> = emptyList(),
    /** False for older v1/v2 backups created before routine_additions existed. */
    val includesRoutineAdditions: Boolean = false,
    /** Cycle data, only when the file was exported with it switched on. Null leaves the phone's as is. */
    val cycle: CycleBackup? = null,
    val goals: List<StrengthGoal> = emptyList(),
    /** False for backups made before goals existed, so restoring them keeps the phone's goals. */
    val includesGoals: Boolean = false,
    /** Null for backups made before settings were in the file. */
    val settings: BackupSettingsDto? = null,
    /** Unknown/unrecognized enum values or skipped entries encountered during decode. */
    val warnings: List<String> = emptyList()
)

data class CycleBackup(
    val enabled: Boolean,
    val periodStarts: List<PeriodStart>
)

/**
 * Thrown during preflight backup validation when a file contains unsupported categories that
 * cannot be mapped without corrupting historical records. Callers must leave local data untouched.
 */
class BackupCompatibilityException(val issues: List<String>) :
    IllegalArgumentException("Unsupported backup categories: ${issues.joinToString("; ")}")

object WorkoutBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(logs: List<DailyWorkoutLog>): String =
        encodeFull(logs = logs, bodyMetrics = emptyList(), perkRecords = emptyList())

    fun encodeFull(
        logs: List<DailyWorkoutLog>,
        bodyMetrics: List<BodyMetricEntry>,
        perkRecords: List<PerkRecord>,
        routineAdditions: List<RoutineExerciseAddition> = emptyList(),
        /** Pass only when she opted in; null keeps her period starts out of the file. */
        cycle: CycleBackup? = null,
        goals: List<StrengthGoal> = emptyList(),
        settings: BackupSettingsDto? = null
    ): String {
        val payload = BackupPayload(
            schemaVersion = 6,
            exportedAtEpochMs = System.currentTimeMillis(),
            sessions = logs.map { log ->
                BackupSessionDto(
                    dateIso = log.dateIso,
                    dayType = log.dayType.name,
                    completedStretchIds = log.completedStretchIds.sorted(),
                    notes = log.notes,
                    status = log.status.name,
                    swappedExercises = log.swappedExerciseIds,
                    // Respect includeInBackup: never leak cyclePhaseTag when cycle data is excluded.
                    cyclePhaseTag = if (cycle != null) log.cyclePhaseTag?.name.orEmpty() else "",
                    entries = log.entries.map { entry ->
                        BackupEntryDto(
                            id = entry.id,
                            dateIso = entry.dateIso,
                            exerciseId = entry.exerciseId,
                            exerciseName = entry.exerciseName,
                            dayType = entry.dayType.name,
                            muscleGroup = entry.muscleGroup.name,
                            isCompleted = entry.isCompleted,
                            weightKg = entry.weightKg,
                            completedSets = entry.completedSets,
                            completedReps = entry.completedReps,
                            notes = entry.notes,
                            loggedAtEpochMs = entry.loggedAtEpochMs,
                            setsCsv = serializeSetsCsv(entry.setsDetail),
                            effort = entry.effort?.name.orEmpty()
                        )
                    }
                )
            },
            bodyMetrics = bodyMetrics.map { m ->
                BackupBodyMetricDto(
                    id = m.id,
                    dateIso = m.dateIso,
                    weightKg = m.weightKg,
                    waistCm = m.waistCm,
                    hipGlutesCm = m.hipGlutesCm,
                    thighCm = m.thighCm,
                    armCm = m.armCm,
                    neckCm = m.neckCm,
                    notes = m.notes,
                    loggedAtEpochMs = m.loggedAtEpochMs,
                    photoUri = m.photoUri
                )
            },
            perks = perkRecords.map { p ->
                BackupPerkDto(
                    perkId = p.perkId,
                    customTitle = p.customTitle,
                    customSubtitle = p.customSubtitle,
                    unlockedDateIso = p.unlockedDateIso,
                    isScratched = p.isScratched,
                    isClaimed = p.isClaimed,
                    claimedDateIso = p.claimedDateIso
                )
            },
            routineAdditions = routineAdditions.map { a ->
                BackupRoutineAdditionDto(
                    id = a.id.ifBlank { "${a.dayType.name}__${a.exerciseId}" },
                    dayType = a.dayType.name,
                    exerciseId = a.exerciseId,
                    orderIndex = a.orderIndex,
                    addedAtEpochMs = a.addedAtEpochMs
                )
            },
            cycle = cycle?.let { c ->
                BackupCycleDto(
                    enabled = c.enabled,
                    periodStarts = c.periodStarts.map { start ->
                        BackupPeriodStartDto(
                            dateIso = start.dateIso,
                            source = start.source.name,
                            loggedAtEpochMs = start.loggedAtEpochMs
                        )
                    }
                )
            },
            goals = goals.map { g ->
                BackupGoalDto(
                    id = g.id,
                    prGroupId = g.prGroupId,
                    exerciseId = g.exerciseId,
                    exerciseName = g.exerciseName,
                    targetWeightKg = g.targetWeightKg,
                    targetDateIso = g.targetDateIso,
                    createdDateIso = g.createdDateIso,
                    startWeightKg = g.startWeightKg,
                    achievedDateIso = g.achievedDateIso,
                    createdAtEpochMs = g.createdAtEpochMs
                )
            },
            settings = settings
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<List<DailyWorkoutLog>> =
        decodeFull(rawJson).map { it.logs }

    fun decodeFull(rawJson: String): Result<FullBackupBundle> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        val topLevelKeys = json.parseToJsonElement(rawJson).jsonObject.keys
        val includesBodyAndPerks = "bodyMetrics" in topLevelKeys || "perks" in topLevelKeys
        val includesRoutineAdditions = "routineAdditions" in topLevelKeys
        val includesGoals = "goals" in topLevelKeys
        val warnings = mutableListOf<String>()
        val compatibilityIssues = mutableListOf<String>()

        // Preflight validation: never silently reclassify unknown categories into Pull/Back/Workout
        // or drop unknown entries, because re-exporting would permanently corrupt historical data.
        payload.sessions.forEach { s ->
            if (runCatching { WorkoutDayType.valueOf(s.dayType) }.isFailure) {
                compatibilityIssues += "${s.dateIso}: unsupported workout day '${s.dayType}'"
            }
            if (runCatching { SessionStatus.valueOf(s.status) }.isFailure) {
                compatibilityIssues += "${s.dateIso}: unsupported session status '${s.status}'"
            }
            if (s.cyclePhaseTag.isNotBlank() && runCatching { CycleEnergyTag.valueOf(s.cyclePhaseTag) }.isFailure) {
                compatibilityIssues += "${s.dateIso}: unsupported cycle tag '${s.cyclePhaseTag}'"
            }
            s.entries.forEach { e ->
                if (runCatching { WorkoutDayType.valueOf(e.dayType) }.isFailure) {
                    compatibilityIssues += "${e.dateIso} ${e.exerciseName}: unsupported day '${e.dayType}'"
                }
                if (runCatching { MuscleGroup.valueOf(e.muscleGroup) }.isFailure) {
                    compatibilityIssues += "${e.dateIso} ${e.exerciseName}: unsupported muscle '${e.muscleGroup}'"
                }
            }
        }
        payload.routineAdditions.forEach { a ->
            if (runCatching { WorkoutDayType.valueOf(a.dayType) }.isFailure) {
                compatibilityIssues += "Custom exercise '${a.exerciseId}': unsupported day '${a.dayType}'"
            }
        }
        if (compatibilityIssues.isNotEmpty()) {
            throw BackupCompatibilityException(compatibilityIssues)
        }

        val logs = payload.sessions.map { s ->
            val dayType = WorkoutDayType.valueOf(s.dayType)
            val status = SessionStatus.valueOf(s.status)
            val cyclePhase = s.cyclePhaseTag.takeIf { it.isNotBlank() }?.let { CycleEnergyTag.valueOf(it) }
            DailyWorkoutLog(
                dateIso = s.dateIso,
                dayType = dayType,
                completedStretchIds = s.completedStretchIds.toSet(),
                notes = s.notes,
                status = status,
                swappedExerciseIds = s.swappedExercises,
                cyclePhaseTag = cyclePhase,
                entries = s.entries.map { e ->
                    ExerciseLogEntry(
                        id = e.id,
                        dateIso = e.dateIso,
                        exerciseId = e.exerciseId,
                        exerciseName = e.exerciseName,
                        dayType = WorkoutDayType.valueOf(e.dayType),
                        muscleGroup = MuscleGroup.valueOf(e.muscleGroup),
                        isCompleted = e.isCompleted,
                        weightKg = e.weightKg,
                        completedSets = e.completedSets,
                        completedReps = e.completedReps,
                        notes = e.notes,
                        loggedAtEpochMs = e.loggedAtEpochMs,
                        setsDetail = parseSetsCsv(e.setsCsv),
                        effort = EffortRating.fromStorage(e.effort)
                    )
                }
            )
        }
        val metrics = payload.bodyMetrics.map { m ->
            BodyMetricEntry(
                id = m.id,
                dateIso = m.dateIso,
                weightKg = m.weightKg,
                waistCm = m.waistCm,
                hipGlutesCm = m.hipGlutesCm,
                thighCm = m.thighCm,
                armCm = m.armCm,
                neckCm = m.neckCm,
                notes = m.notes,
                loggedAtEpochMs = m.loggedAtEpochMs,
                photoUri = m.photoUri
            )
        }
        val perks = payload.perks.map { p ->
            PerkRecord(
                perkId = p.perkId,
                customTitle = p.customTitle,
                customSubtitle = p.customSubtitle,
                unlockedDateIso = p.unlockedDateIso,
                isScratched = p.isScratched,
                isClaimed = p.isClaimed,
                claimedDateIso = p.claimedDateIso
            )
        }
        val additions = payload.routineAdditions.map { a ->
            val day = WorkoutDayType.valueOf(a.dayType)
            RoutineExerciseAddition(
                id = a.id.ifBlank { "${day.name}__${a.exerciseId}" },
                dayType = day,
                exerciseId = a.exerciseId,
                orderIndex = a.orderIndex,
                addedAtEpochMs = a.addedAtEpochMs
            )
        }
        FullBackupBundle(
            logs = logs,
            bodyMetrics = metrics,
            perkRecords = perks,
            includesBodyAndPerks = includesBodyAndPerks,
            routineAdditions = additions,
            includesRoutineAdditions = includesRoutineAdditions,
            goals = payload.goals
                .filter { it.targetWeightKg > 0.0 && it.id.isNotBlank() }
                .map { g ->
                    StrengthGoal(
                        id = g.id,
                        prGroupId = g.prGroupId,
                        exerciseId = g.exerciseId,
                        exerciseName = g.exerciseName,
                        targetWeightKg = g.targetWeightKg,
                        targetDateIso = g.targetDateIso,
                        createdDateIso = g.createdDateIso,
                        startWeightKg = g.startWeightKg,
                        achievedDateIso = g.achievedDateIso,
                        createdAtEpochMs = g.createdAtEpochMs
                    )
                },
            includesGoals = includesGoals,
            settings = payload.settings,
            cycle = payload.cycle?.let { c ->
                CycleBackup(
                    enabled = c.enabled,
                    periodStarts = c.periodStarts
                        .filter { runCatching { java.time.LocalDate.parse(it.dateIso) }.isSuccess }
                        .map { p ->
                            PeriodStart(
                                dateIso = p.dateIso,
                                source = PeriodStartSource.fromStorage(p.source),
                                loggedAtEpochMs = p.loggedAtEpochMs
                            )
                        }
                )
            },
            warnings = warnings
        )
    }
}
