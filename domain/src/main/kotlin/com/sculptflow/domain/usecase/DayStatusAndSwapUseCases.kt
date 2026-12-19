package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.RoutineExerciseAddition
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.repository.WorkoutLogRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

sealed interface SetDayStatusOutcome {
    data object Updated : SetDayStatusOutcome
    data object MonthlyFreezeLimitReached : SetDayStatusOutcome
    data object FreezeOnlyAllowedInCurrentMonth : SetDayStatusOutcome
}

class SetDayStatusUseCase(
    private val workoutLogRepository: WorkoutLogRepository,
    private val observeAttendanceStatsUseCase: ObserveAttendanceStatsUseCase
) {
    suspend operator fun invoke(
        dateIso: String,
        status: SessionStatus,
        notes: String = "",
        today: LocalDate = LocalDate.now()
    ): SetDayStatusOutcome {
        if (status == SessionStatus.STREAK_FREEZE) {
            val targetDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
                ?: return SetDayStatusOutcome.FreezeOnlyAllowedInCurrentMonth
            val currentMonth = YearMonth.from(today)
            val targetMonth = YearMonth.from(targetDate)
            // Yesterday is always rescuable, even when it falls in last month (the 1st case).
            val isYesterday = targetDate == today.minusDays(1)
            if ((targetMonth != currentMonth && !isYesterday) || targetDate.isAfter(today)) {
                return SetDayStatusOutcome.FreezeOnlyAllowedInCurrentMonth
            }

            val allLogs = workoutLogRepository.getAllLogsOnce()
            val stats = observeAttendanceStatsUseCase.computeStats(allLogs, today)
            val alreadyFrozenHere = dateIso in stats.freezeSummary.frozenDates
            val remainingForTargetMonth =
                observeAttendanceStatsUseCase.freezesRemainingInMonth(allLogs, targetMonth)
            if (!alreadyFrozenHere && remainingForTargetMonth <= 0) {
                return SetDayStatusOutcome.MonthlyFreezeLimitReached
            }
        }

        workoutLogRepository.setDayStatus(dateIso = dateIso, status = status, notes = notes)
        return SetDayStatusOutcome.Updated
    }
}

class SwapExerciseForDateUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(
        dateIso: String,
        dayType: WorkoutDayType,
        originalExerciseId: String,
        replacementExerciseId: String?
    ) {
        workoutLogRepository.swapExerciseForDate(
            dateIso = dateIso,
            dayType = dayType,
            originalExerciseId = originalExerciseId,
            replacementExerciseId = replacementExerciseId
        )
    }
}

class SetCyclePhaseUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(
        dateIso: String,
        dayTypeFallback: WorkoutDayType,
        cyclePhaseTag: CycleEnergyTag?
    ) {
        workoutLogRepository.setCyclePhaseForDate(
            dateIso = dateIso,
            dayTypeFallback = dayTypeFallback,
            cyclePhaseTag = cyclePhaseTag
        )
    }
}

class ObserveRoutineAdditionsUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    operator fun invoke(): Flow<List<RoutineExerciseAddition>> =
        workoutLogRepository.observeRoutineAdditions()
}

class AddExerciseToRoutineUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dayType: WorkoutDayType, exerciseId: String) {
        workoutLogRepository.addExerciseToRoutine(dayType = dayType, exerciseId = exerciseId)
    }
}

class RemoveExerciseFromRoutineUseCase(
    private val workoutLogRepository: WorkoutLogRepository
) {
    suspend operator fun invoke(dayType: WorkoutDayType, exerciseId: String) {
        workoutLogRepository.removeExerciseFromRoutine(dayType = dayType, exerciseId = exerciseId)
    }
}
