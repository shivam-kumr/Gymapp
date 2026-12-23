package com.sculptflow.domain.usecase

import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.WorkoutDayType

/** What the home screen widget is showing. Plain data, so the widget never touches the database. */
data class TodayWidgetSnapshot(
    val dateIso: String,
    val state: State,
    /** The split for today: what she already logged, or what the app suggests. */
    val dayType: WorkoutDayType,
    /** "Pull Day", "Legs & Peach", "Rest day". */
    val title: String,
    /** One short line under the title, for example "6 exercises · about 52 min". */
    val subtitle: String,
    val exerciseCount: Int,
    val doneCount: Int,
    /** Up to three of the next open exercises, in order. */
    val upNext: List<String>,
    val streakDays: Int,
    /** Label for the main button: "Start", "Resume", "View". */
    val actionLabel: String
) {
    enum class State { READY, IN_PROGRESS, DONE, REST_DAY, FROZEN }

    val progress: Float
        get() = if (exerciseCount <= 0) 0f else (doneCount.toFloat() / exerciseCount).coerceIn(0f, 1f)
}

/**
 * Builds the widget's snapshot. Today's split follows the same rules as Train: a day with work
 * logged keeps its split, otherwise the suggestion. A running live workout reads as "Resume".
 */
object TodayWidgetPlanner {

    fun plan(
        todayIso: String,
        todayLog: DailyWorkoutLog?,
        suggested: WorkoutDayType,
        exercisesFor: (WorkoutDayType) -> List<Exercise>,
        streakDays: Int,
        defaultRestSeconds: Int,
        liveSessionRunning: Boolean,
        /** Name of an exercise by id, for swaps that have no log yet. */
        nameOf: (String) -> String? = { null }
    ): TodayWidgetSnapshot {
        val dayType = normalize(todayLog?.dayType ?: suggested)
        val title = when (dayType) {
            WorkoutDayType.REST_CARDIO -> "Cardio Day"
            else -> dayType.label
        }

        if (todayLog?.isRestDay == true) {
            return TodayWidgetSnapshot(
                dateIso = todayIso,
                state = TodayWidgetSnapshot.State.REST_DAY,
                dayType = dayType,
                title = "Rest day",
                subtitle = "Recovery counts. Back at it tomorrow.",
                exerciseCount = 0,
                doneCount = 0,
                upNext = emptyList(),
                streakDays = streakDays,
                actionLabel = "Open"
            )
        }
        if (todayLog?.isStreakFrozen == true) {
            return TodayWidgetSnapshot(
                dateIso = todayIso,
                state = TodayWidgetSnapshot.State.FROZEN,
                dayType = dayType,
                title = "Streak freeze",
                subtitle = "Your streak is safe today.",
                exerciseCount = 0,
                doneCount = 0,
                upNext = emptyList(),
                streakDays = streakDays,
                actionLabel = "Open"
            )
        }

        val swaps = todayLog?.swappedExerciseIds.orEmpty()
        val baseList = exercisesFor(dayType)
        val shown = baseList.map { base -> swaps[base.id]?.let { id -> base.copy(id = id) } ?: base }
        val names = baseList.associate { base -> (swaps[base.id] ?: base.id) to base.name }
        val entries: Map<String, ExerciseLogEntry> = todayLog?.entries?.associateBy { it.exerciseId }.orEmpty()
        val stretchesDone = todayLog?.completedStretchIds.orEmpty()
        fun isDone(ex: Exercise): Boolean = if (dayType == WorkoutDayType.STRETCH) {
            ex.id in stretchesDone
        } else {
            entries[ex.id]?.isFullyLogged == true
        }
        val done = shown.count(::isDone)
        val open = shown.filterNot(::isDone)
        val upNext = open.take(3).map { ex ->
            entries[ex.id]?.exerciseName ?: nameOf(ex.id) ?: names[ex.id] ?: ex.name
        }
        val anyLogged = shown.any { entries[it.id]?.isCompleted == true } ||
            todayLog?.completedStretchIds?.isNotEmpty() == true
        val minutes = LiveWorkoutPlanner.estimatedMinutesLeft(baseList, emptyMap(), defaultRestSeconds)

        val state = when {
            shown.isNotEmpty() && done == shown.size -> TodayWidgetSnapshot.State.DONE
            liveSessionRunning || anyLogged -> TodayWidgetSnapshot.State.IN_PROGRESS
            else -> TodayWidgetSnapshot.State.READY
        }
        val subtitle = when (state) {
            TodayWidgetSnapshot.State.DONE -> "All ${shown.size} done. Nice work."
            TodayWidgetSnapshot.State.IN_PROGRESS -> "$done of ${shown.size} done" +
                (upNext.firstOrNull()?.let { " · next: $it" } ?: "")
            else -> buildString {
                append(if (shown.size == 1) "1 exercise" else "${shown.size} exercises")
                if (minutes > 0) append(" · about $minutes min")
            }
        }
        return TodayWidgetSnapshot(
            dateIso = todayIso,
            state = state,
            dayType = dayType,
            title = title,
            subtitle = subtitle,
            exerciseCount = shown.size,
            doneCount = done,
            upNext = upNext,
            streakDays = streakDays,
            actionLabel = when (state) {
                TodayWidgetSnapshot.State.DONE -> "View"
                TodayWidgetSnapshot.State.IN_PROGRESS -> "Resume"
                else -> "Start"
            }
        )
    }

    /** The streak widget's one-line caption. "Done" only when every exercise in today's plan is. */
    fun streakCaption(plan: TodayWidgetSnapshot, hasWorkoutActivity: Boolean, suggestedLabel: String): String =
        when (plan.state) {
            TodayWidgetSnapshot.State.REST_DAY -> "Rest Day Logged"
            TodayWidgetSnapshot.State.FROZEN -> "Streak freeze active"
            TodayWidgetSnapshot.State.DONE -> "${plan.dayType.label} Done"
            else -> if (hasWorkoutActivity) {
                "${plan.dayType.label} · ${plan.doneCount} of ${plan.exerciseCount}"
            } else {
                "Today: $suggestedLabel"
            }
        }

    private fun normalize(type: WorkoutDayType): WorkoutDayType = when (type) {
        WorkoutDayType.PEACH_A, WorkoutDayType.PEACH_B -> WorkoutDayType.LEGS
        else -> type
    }
}
