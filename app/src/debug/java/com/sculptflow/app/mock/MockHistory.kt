package com.sculptflow.app.mock

import com.sculptflow.app.data.local.StrengthGoalEntity
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.EffortRating
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.WorkoutSetEntry
import com.sculptflow.domain.repository.ExerciseRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt
import kotlin.random.Random

/** About ten months of believable training, up to yesterday. Same day and seed, same history. */
class MockHistory(
    val logs: List<DailyWorkoutLog>,
    val bodyMetrics: List<BodyMetricEntry>,
    val goals: List<StrengthGoalEntity>
) {
    companion object {
        const val WEEKS = 43

        /** Weeks away from the gym (holiday, exams, a cold). */
        private val missedWeeks = setOf(9, 18, 19, 28, 37)

        private val plateauWeeks = (13..16) + (30..33)

        fun generate(repo: ExerciseRepository, today: LocalDate, seed: Int = 91): MockHistory =
            Generator(repo, today, Random(seed)).build()

        fun isMissed(week: Int): Boolean = week in missedWeeks
    }

    /** Start weight, weight per step, and how many good sessions she needs before moving up. */
    private class Lift(val startKg: Double, val stepKg: Double, val sessionsPerStep: Int)

    private class Generator(
        private val repo: ExerciseRepository,
        private val today: LocalDate,
        private val random: Random
    ) {
        private val lifts = mapOf(
            "pull_lat_pulldown" to Lift(20.0, 2.5, 4),
            "pull_v_grip_pulldown" to Lift(20.0, 2.5, 4),
            "pull_seated_row" to Lift(20.0, 2.5, 4),
            "pull_single_arm_db_row" to Lift(7.5, 1.0, 5),
            "pull_reverse_pec_deck" to Lift(10.0, 2.5, 8),
            "pull_bicep_hammer_alt" to Lift(4.0, 1.0, 8),
            "push_db_shoulder_press" to Lift(5.0, 1.0, 6),
            "push_incline_flat_press" to Lift(7.5, 1.0, 5),
            "push_db_side_raises" to Lift(3.0, 1.0, 10),
            "push_pec_dec_butterfly" to Lift(12.5, 2.5, 7),
            "push_triceps_pushdown" to Lift(10.0, 2.5, 6),
            "push_single_arm_overhead_ext" to Lift(4.0, 1.0, 9),
            "legs_leg_press" to Lift(50.0, 5.0, 3),
            "legs_leg_extensions" to Lift(20.0, 2.5, 4),
            "legs_abductors_adductors" to Lift(25.0, 2.5, 4),
            "legs_calf_raises" to Lift(20.0, 2.5, 5),
            "peach_a_tempo_leg_curl" to Lift(17.5, 2.5, 5),
            "peach_a_deficit_rdl" to Lift(15.0, 2.5, 4),
            "peach_a_split_stance_rdl" to Lift(8.0, 1.0, 5),
            "peach_a_barbell_glute_bridge" to Lift(30.0, 5.0, 3),
            "peach_b_prone_leg_curl" to Lift(15.0, 2.5, 6),
            "peach_b_paused_stiff_dl" to Lift(8.0, 1.0, 5),
            "peach_b_reverse_lunges" to Lift(6.0, 1.0, 6),
            "fittr_2501" to Lift(15.0, 2.5, 4),
            "fittr_32120" to Lift(10.0, 2.5, 6),
            "swap_seated_adductors" to Lift(25.0, 2.5, 5),
            "fittr_293" to Lift(30.0, 5.0, 4)
        )

        /** What she picks when the machine is taken. The first is used often enough to be "usual". */
        private val swaps = mapOf(
            "legs_leg_press" to "fittr_293",
            "push_incline_flat_press" to "fittr_2501",
            "pull_bicep_hammer_alt" to "fittr_32120",
            "legs_abductors_adductors" to "swap_seated_adductors"
        )

        private val sessionsDone = HashMap<String, Int>()

        fun build(): MockHistory {
            val firstMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .minusWeeks(WEEKS.toLong())
            val logs = mutableListOf<DailyWorkoutLog>()
            // The current week too, but only up to yesterday, so today is free to try things on.
            for (week in 0..WEEKS) {
                val monday = firstMonday.plusWeeks(week.toLong())
                logs += week(week, monday).filter { it.dateIso < today.toString() }
            }
            return MockHistory(logs, bodyMetrics(firstMonday), goals(firstMonday, logs))
        }

        private fun week(week: Int, monday: LocalDate): List<DailyWorkoutLog> {
            if (isMissed(week)) return emptyList()
            // Pull, Push, Legs on fixed days, then cardio, a second leg day or stretching.
            val plan = mutableMapOf(
                0 to WorkoutDayType.PULL,
                2 to WorkoutDayType.PUSH,
                4 to WorkoutDayType.LEGS,
                5 to when (week % 4) {
                    0, 2 -> WorkoutDayType.REST_CARDIO
                    1 -> WorkoutDayType.LEGS
                    else -> WorkoutDayType.STRETCH
                }
            )
            if (random.nextInt(100) < 22) plan.remove(plan.keys.random(random))
            return (0..6).mapNotNull { offset ->
                val date = monday.plusDays(offset.toLong())
                val day = plan[offset]
                when {
                    day != null -> session(week, date, day)
                    // Rest days are tapped most of the time, not always.
                    random.nextInt(100) < 85 -> DailyWorkoutLog(
                        dateIso = date.toString(),
                        dayType = WorkoutDayType.REST_CARDIO,
                        entries = emptyList(),
                        status = SessionStatus.REST_DAY
                    )
                    else -> null
                }
            }
        }

        private fun session(week: Int, date: LocalDate, day: WorkoutDayType): DailyWorkoutLog {
            val dateIso = date.toString()
            val stretches = repo.getMandatoryStretchesForDay(day).map { it.id }
            val doneStretches = when {
                day == WorkoutDayType.STRETCH -> stretches.filter { random.nextInt(100) < 85 }
                random.nextInt(100) < 45 -> stretches.shuffled(random).take(random.nextInt(2, 6))
                else -> emptyList()
            }.toSet()
            if (day == WorkoutDayType.STRETCH) {
                return DailyWorkoutLog(dateIso, day, emptyList(), completedStretchIds = doneStretches)
            }
            if (day == WorkoutDayType.REST_CARDIO) {
                val cardio = repo.getExercisesForDay(day).filter { it.muscleGroup == MuscleGroup.CARDIO }
                val pick = if (random.nextInt(100) < 70) cardio.first() else cardio.random(random)
                val minutes = (15 + week / 3 + random.nextInt(-3, 8)).coerceIn(12, 40)
                return DailyWorkoutLog(
                    dateIso, day,
                    listOf(entry(pick, date, 0).copy(completedSets = minutes, completedReps = "$minutes mins")),
                    completedStretchIds = doneStretches
                )
            }

            val planned = repo.getExercisesForDay(day)
            // Key lifts nearly every time; the rest when there is time. Legs & Peach is a long list.
            val keep = if (day == WorkoutDayType.LEGS) 60 to 30 else 95 to 65
            val done = planned.filter { random.nextInt(100) < if (it.isMustPerform) keep.first else keep.second }
                .ifEmpty { planned.take(3) }
            val used = linkedMapOf<String, String>()
            val entries = done.mapIndexed { index, original ->
                val swapped = swaps[original.id]
                    ?.takeIf { random.nextInt(100) < 14 }
                    ?.let { repo.getExerciseById(it) }
                if (swapped != null) used[original.id] = swapped.id
                lift(swapped ?: original, week, date, index)
            }
            return DailyWorkoutLog(
                dateIso = dateIso,
                dayType = day,
                entries = entries,
                completedStretchIds = doneStretches,
                notes = if (random.nextInt(100) < 12) listOf("Good session", "Short on time", "Gym was packed").random(random) else "",
                swappedExerciseIds = used
            )
        }

        private fun lift(exercise: Exercise, week: Int, date: LocalDate, index: Int): ExerciseLogEntry {
            val lift = lifts[exercise.id]
            val before = sessionsDone.getOrDefault(exercise.id, 0)
            sessionsDone[exercise.id] = before + 1
            // Every ninth week is lighter, and so is the first week back after a break.
            val light = week % 9 == 8 || isMissed(week - 1)
            // Two plateaus: she comes in, but nothing moves up.
            if (week in plateauWeeks) sessionsDone[exercise.id] = before
            val steps = lift?.let { before / it.sessionsPerStep } ?: 0
            val justMovedUp = lift != null && before > 0 && before % lift.sessionsPerStep == 0
            val weight = lift?.let {
                val full = it.startKg + steps * it.stepKg
                if (light) (full * 0.85 / it.stepKg).roundToInt() * it.stepKg else full
            }
            val setCount = exercise.defaultSets.coerceIn(1, 5)
            val target = exercise.defaultReps.coerceAtLeast(5)
            val cutShort = random.nextInt(100) < 6
            val sets = (1..setCount).map { number ->
                val tired = if (number >= 3) random.nextInt(0, 3) else random.nextInt(0, 2)
                WorkoutSetEntry(
                    setNumber = number,
                    weightKg = weight,
                    reps = (target - tired - if (justMovedUp) 2 else 0).coerceAtLeast(4),
                    isCompleted = !(cutShort && number == setCount && setCount > 1)
                )
            }
            val ticked = sets.filter { it.isCompleted }
            val effort = when {
                random.nextInt(100) < 25 -> null
                light -> EffortRating.EASY
                justMovedUp || week in plateauWeeks -> EffortRating.HARD
                random.nextInt(100) < 20 -> EffortRating.EASY
                else -> EffortRating.RIGHT
            }
            return entry(exercise, date, index).copy(
                weightKg = weight,
                completedSets = ticked.size,
                completedReps = ticked.mapNotNull { it.reps }.joinToString(","),
                setsDetail = sets,
                effort = effort
            )
        }

        private fun entry(exercise: Exercise, date: LocalDate, index: Int) = ExerciseLogEntry(
            id = "${date}__${exercise.id}",
            dateIso = date.toString(),
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            dayType = exercise.dayType,
            muscleGroup = exercise.muscleGroup,
            isCompleted = true,
            loggedAtEpochMs = millis(date, 18, index * 6)
        )

        private fun bodyMetrics(start: LocalDate): List<BodyMetricEntry> {
            val list = mutableListOf<BodyMetricEntry>()
            var date = start.plusDays(1)
            val total = WEEKS * 7.0
            while (date < today) {
                val t = (date.toEpochDay() - start.toEpochDay()) / total
                fun value(from: Double, to: Double, noise: Double) =
                    ((from + (to - from) * t + (random.nextDouble() - 0.5) * 2 * noise) * 10).roundToInt() / 10.0
                val withTape = list.size % 2 == 0
                list += BodyMetricEntry(
                    id = "mock-$date",
                    dateIso = date.toString(),
                    weightKg = value(62.5, 59.0, 0.5),
                    waistCm = if (withTape) value(74.0, 69.5, 0.4) else null,
                    hipGlutesCm = if (withTape) value(94.0, 97.0, 0.4) else null,
                    thighCm = if (withTape) value(55.0, 56.5, 0.3) else null,
                    armCm = if (withTape) value(26.5, 27.6, 0.2) else null,
                    loggedAtEpochMs = millis(date, 8, 0)
                )
                date = date.plusDays(random.nextLong(7, 15))
            }
            return list
        }

        /** One goal already reached, one she is close to, one that is a stretch. */
        private fun goals(start: LocalDate, logs: List<DailyWorkoutLog>): List<StrengthGoalEntity> {
            fun best(id: String): Double =
                logs.flatMap { it.entries }.filter { it.exerciseId == id }.maxOf { it.weightKg ?: 0.0 }
            fun goal(id: String, target: Double, created: LocalDate, due: LocalDate?): StrengthGoalEntity {
                val exercise = requireNotNull(repo.getExerciseById(id))
                val sessions = logs.flatMap { it.entries }.filter { it.exerciseId == id }
                return StrengthGoalEntity(
                    id = "mock-goal-$id",
                    prGroupId = exercise.prGroupId,
                    exerciseId = id,
                    exerciseName = exercise.name,
                    targetWeightKg = target,
                    targetDateIso = due?.toString(),
                    createdDateIso = created.toString(),
                    startWeightKg = sessions.filter { it.dateIso <= created.toString() }.maxOfOrNull { it.weightKg ?: 0.0 },
                    achievedDateIso = sessions.filter { it.dateIso > created.toString() }
                        .firstOrNull { (it.weightKg ?: 0.0) >= target }?.dateIso,
                    createdAtEpochMs = millis(created, 20, 0)
                )
            }
            return listOf(
                goal("legs_leg_press", best("legs_leg_press") - 10.0, start.plusWeeks(6), null),
                goal("peach_a_barbell_glute_bridge", best("peach_a_barbell_glute_bridge") + 10.0, today.minusWeeks(10), today.plusWeeks(8)),
                goal("pull_lat_pulldown", best("pull_lat_pulldown") + 10.0, today.minusWeeks(5), today.plusWeeks(6))
            )
        }

        private fun millis(date: LocalDate, hour: Int, minute: Int): Long =
            date.atTime(hour, 0).plusMinutes(minute.toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
