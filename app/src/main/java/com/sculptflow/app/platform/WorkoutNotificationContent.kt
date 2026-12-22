package com.sculptflow.app.platform

import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.LiveSetTarget

/**
 * Everything the ongoing workout notification shows. It is deliberately small because it is
 * visible on the lock screen: the exercise, which set, the planned weight and reps, and the rest
 * countdown. Nothing else from the app (no body data, no cycle data, no perks) ever goes in here.
 */
data class WorkoutNotificationContent(
    val title: String,
    val text: String,
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 0,
    /** Determinate progress for the bar when not resting, e.g. sets done of planned. */
    val progressDone: Int = 0,
    val progressMax: Int = 0,
    val showDone: Boolean = false,
    val showEdit: Boolean = false,
    val showRestControls: Boolean = false,
    val showFinish: Boolean = false,
    /** Exercise to open in the app when she taps the notification or Edit. */
    val focusExerciseId: String? = null,
    /** False for the plain rest timer outside a live workout. */
    val isLiveWorkout: Boolean = false
) {
    val isResting: Boolean get() = restRemainingSeconds > 0
}

/** Pure text formatting so it can be unit tested without Android. */
object WorkoutNotificationFormatter {

    fun clock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        return "%d:%02d".format(safe / 60, safe % 60)
    }

    fun weightText(kg: Double, unit: WeightUnit): String = "${unit.formatValue(kg)} ${unit.suffix}"

    /** "Set 2 of 4 · 12.5 kg × 10", "Set 1 of 3 · 12 reps", or a one-tap line for cardio and mobility. */
    fun plannedLine(target: LiveSetTarget, unit: WeightUnit): String {
        if (!target.isResistance) {
            return if (target.durationMinutes > 0) {
                "${target.durationMinutes} min · tap Done when you finish"
            } else {
                "Tap Done when you finish"
            }
        }
        // Local copies: smart casts don't work on properties declared in the domain module.
        val weight = target.weightKg?.takeIf { it > 0.0 }
        val reps = target.reps
        val load = when {
            weight != null && reps != null -> "${weightText(weight, unit)} × $reps"
            weight != null -> weightText(weight, unit)
            reps != null -> "$reps reps"
            else -> null
        }
        val set = "Set ${target.setNumber} of ${target.totalSets}"
        return if (load != null) "$set · $load" else set
    }

    fun liveContent(
        target: LiveSetTarget?,
        workoutDone: Boolean,
        restRemainingSeconds: Int,
        restTotalSeconds: Int,
        unit: WeightUnit,
        dayLabel: String
    ): WorkoutNotificationContent {
        val resting = restRemainingSeconds > 0
        if (target == null || workoutDone) {
            return WorkoutNotificationContent(
                title = "All sets done",
                text = "Finish your $dayLabel to see your summary.",
                showFinish = true,
                isLiveWorkout = true
            )
        }
        val line = plannedLine(target, unit)
        return if (resting) {
            WorkoutNotificationContent(
                title = "Rest ${clock(restRemainingSeconds)}",
                text = "Next: ${target.exerciseName} · $line",
                restRemainingSeconds = restRemainingSeconds,
                restTotalSeconds = restTotalSeconds.coerceAtLeast(restRemainingSeconds),
                showDone = true,
                showRestControls = true,
                focusExerciseId = target.exerciseId,
                isLiveWorkout = true
            )
        } else {
            WorkoutNotificationContent(
                title = target.exerciseName,
                text = line,
                progressDone = (target.setNumber - 1).coerceAtLeast(0),
                progressMax = target.totalSets,
                showDone = true,
                showEdit = true,
                focusExerciseId = target.exerciseId,
                isLiveWorkout = true
            )
        }
    }

    /** The plain rest timer used outside a live workout (unchanged behaviour). */
    fun restOnlyContent(
        label: String,
        remainingSeconds: Int,
        totalSeconds: Int,
        nextExerciseName: String?
    ): WorkoutNotificationContent = WorkoutNotificationContent(
        title = "$label · ${clock(remainingSeconds)}",
        text = if (!nextExerciseName.isNullOrBlank()) "Next: $nextExerciseName" else "Tap to return to your workout",
        restRemainingSeconds = remainingSeconds,
        restTotalSeconds = totalSeconds.coerceAtLeast(remainingSeconds),
        showRestControls = true
    )

    /** Short summary posted when she finishes: "6 exercises · 18 sets · 52 min". */
    fun summaryText(exercises: Int, sets: Int, minutes: Long): String = buildList {
        add(if (exercises == 1) "1 exercise" else "$exercises exercises")
        if (sets > 0) add(if (sets == 1) "1 set" else "$sets sets")
        if (minutes > 0) add("$minutes min")
    }.joinToString(" · ")
}
