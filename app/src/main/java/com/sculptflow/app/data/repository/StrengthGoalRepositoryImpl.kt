package com.sculptflow.app.data.repository

import com.sculptflow.app.data.local.GoalDao
import com.sculptflow.app.data.local.StrengthGoalEntity
import com.sculptflow.domain.model.StrengthGoal
import com.sculptflow.domain.repository.StrengthGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StrengthGoalRepositoryImpl(private val dao: GoalDao) : StrengthGoalRepository {
    override fun observeGoals(): Flow<List<StrengthGoal>> =
        dao.observeGoals().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getGoalsOnce(): List<StrengthGoal> = dao.getGoalsOnce().map { it.toDomain() }

    override suspend fun upsertGoal(goal: StrengthGoal) = dao.upsertGoal(goal.toEntity())

    override suspend fun deleteGoal(id: String) = dao.deleteGoal(id)

    override suspend fun markAchieved(id: String, dateIso: String) = dao.markAchieved(id, dateIso)

    override suspend fun replaceAllGoals(goals: List<StrengthGoal>) =
        dao.replaceAllGoals(goals.map { it.toEntity() })
}

internal fun StrengthGoalEntity.toDomain() = StrengthGoal(
    id = id,
    prGroupId = prGroupId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    targetWeightKg = targetWeightKg,
    targetDateIso = targetDateIso,
    createdDateIso = createdDateIso,
    startWeightKg = startWeightKg,
    achievedDateIso = achievedDateIso,
    createdAtEpochMs = createdAtEpochMs
)

internal fun StrengthGoal.toEntity() = StrengthGoalEntity(
    id = id,
    prGroupId = prGroupId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    targetWeightKg = targetWeightKg,
    targetDateIso = targetDateIso,
    createdDateIso = createdDateIso,
    startWeightKg = startWeightKg,
    achievedDateIso = achievedDateIso,
    createdAtEpochMs = createdAtEpochMs
)
