package com.sculptflow.app.platform

import com.sculptflow.app.di.AppContainer
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.usecase.LiveWorkoutPlan
import com.sculptflow.domain.usecase.LiveWorkoutPlanner
import com.sculptflow.domain.usecase.LogPlannedSetResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * App-wide owner of the live workout. It outlives the screens, so the lock-screen notification
 * keeps working when the app is closed, and it keeps the notification and the app in step both
 * ways:
 *  - app -> notification: the notification is rebuilt from the day's log in the database, so a set
 *    ticked in the app shows up on the lock screen straight away;
 *  - notification -> app: "Done" writes the set through [LogPlannedSetUseCase] (the same repository
 *    calls the live screen makes) and starts the shared rest timer, and [focusRequests] moves the
 *    live screen to the exercise the notification is on.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveWorkoutCoordinator(private val container: AppContainer) {

    data class Session(
        val dateIso: String,
        val dayType: WorkoutDayType,
        val startedAtMs: Long
    )

    /** Ask the live screen to show this exercise. [token] makes repeated requests distinct. */
    data class FocusRequest(val exerciseId: String, val token: Long)

    /** Ask the app to open the live workout (from a notification tap), optionally at an exercise. */
    data class OpenRequest(
        val exerciseId: String?,
        val token: Long,
        /** From the home screen widget: also switch Train to the session's split. */
        val alignDayType: Boolean = false
    )

    private val appContext = container.appContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val logMutex = Mutex()

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val plan = MutableStateFlow<LiveWorkoutPlan?>(null)
    private val weightUnit = MutableStateFlow(WeightUnit.KG)
    private val preferredExerciseId = MutableStateFlow<String?>(null)

    private val _focusRequests = MutableStateFlow<FocusRequest?>(null)
    val focusRequests: StateFlow<FocusRequest?> = _focusRequests.asStateFlow()

    private val _openRequests = MutableStateFlow<OpenRequest?>(null)
    val openRequests: StateFlow<OpenRequest?> = _openRequests.asStateFlow()

    private var tokenCounter = 0L

    @Volatile
    private var latestContent: WorkoutNotificationContent? = null

    @Volatile
    private var lastActivityMs = 0L

    private val dayLog: Flow<DailyWorkoutLog?> = _session.flatMapLatest { s ->
        if (s == null) flowOf(null) else container.observeDailySession(s.dateIso)
    }

    private data class Inputs(
        val session: Session?,
        val plan: LiveWorkoutPlan?,
        val log: DailyWorkoutLog?,
        val timer: RestTimerState,
        val unit: WeightUnit,
        val preferredId: String?
    )

    init {
        scope.launch {
            val prefsFlow = combine(weightUnit, preferredExerciseId) { unit, pref -> unit to pref }
            combine(
                _session,
                plan,
                dayLog,
                container.restTimerController.state,
                prefsFlow
            ) { s, p, log, timer, prefs ->
                Inputs(s, p, log, timer, prefs.first, prefs.second)
            }.collect { inputs ->
                val content = buildContent(inputs)
                latestContent = content
                if (content == null) {
                    RestTimerService.hide(appContext)
                } else {
                    RestTimerService.show(appContext, content)
                }
            }
        }
        // The "Today" widget shows Resume while a session runs, so redraw it when one starts or ends.
        scope.launch {
            // Not for the initial "no session": the app already refreshes the widgets at launch.
            _session.drop(1).collect { _ ->
                runCatching { com.sculptflow.app.platform.widget.TodayWidgetData.refreshWidgets(appContext) }
            }
        }
        // Any change to the day's log (from the app or the notification) counts as activity.
        scope.launch {
            dayLog.collect { if (_session.value != null) lastActivityMs = System.currentTimeMillis() }
        }
        // If the app stays open past midnight, close a session that was for "today" quietly.
        scope.launch {
            var previousToday = container.today.value
            container.today.collect { newToday ->
                if (newToday != previousToday) {
                    val active = _session.value
                    if (active != null && active.dateIso == previousToday.toString()) {
                        finishInternal(showSummary = false)
                    }
                    previousToday = newToday
                }
            }
        }
        // A forgotten session shouldn't leave a notification up all day.
        scope.launch {
            while (true) {
                delay(60_000L)
                val active = _session.value ?: continue
                val idleMs = System.currentTimeMillis() - lastActivityMs
                if (!container.restTimerController.state.value.isRunning && idleMs > IDLE_TIMEOUT_MS) {
                    if (_session.value == active) finishInternal(showSummary = false)
                }
            }
        }
    }

    private fun buildContent(inputs: Inputs): WorkoutNotificationContent? {
        val s = inputs.session
        val timer = inputs.timer
        if (s != null) {
            val activePlan = inputs.plan?.takeIf { it.dateIso == s.dateIso }
                ?: return WorkoutNotificationContent(
                    title = s.dayType.label,
                    text = if (timer.isRunning) "Rest ${WorkoutNotificationFormatter.clock(timer.remainingSeconds)}" else "Workout in progress",
                    restRemainingSeconds = timer.remainingSeconds,
                    restTotalSeconds = timer.totalSeconds,
                    showRestControls = timer.isRunning,
                    isLiveWorkout = true
                )
            val focus = LiveWorkoutPlanner.focus(activePlan, inputs.log, inputs.preferredId)
            val target = focus?.let { LiveWorkoutPlanner.nextTarget(activePlan, it, inputs.log) }
            return WorkoutNotificationFormatter.liveContent(
                target = target,
                workoutDone = LiveWorkoutPlanner.isWorkoutDone(activePlan, inputs.log),
                restRemainingSeconds = timer.remainingSeconds,
                restTotalSeconds = timer.totalSeconds,
                unit = inputs.unit,
                dayLabel = "workout"
            )
        }
        if (timer.isRunning) {
            return WorkoutNotificationFormatter.restOnlyContent(
                label = timer.label,
                remainingSeconds = timer.remainingSeconds,
                totalSeconds = timer.totalSeconds,
                nextExerciseName = timer.nextExerciseName
            )
        }
        return null
    }

    /** Re-posts the current notification, e.g. right after notifications were allowed. */
    fun refreshNotification() {
        latestContent?.let { RestTimerService.show(appContext, it) }
    }

    /** What the ongoing notification should show right now, or null when nothing is running. */
    fun currentContent(): WorkoutNotificationContent? = latestContent

    fun isActiveFor(dateIso: String): Boolean = _session.value?.dateIso == dateIso

    /** Starts (or keeps) the live session for a day. Called when the live workout screen opens. */
    fun start(dateIso: String, dayType: WorkoutDayType) {
        val current = _session.value
        if (current != null && current.dateIso == dateIso) {
            if (current.dayType != dayType) _session.value = current.copy(dayType = dayType)
            return
        }
        lastActivityMs = System.currentTimeMillis()
        preferredExerciseId.value = null
        plan.value = null
        _session.value = Session(dateIso = dateIso, dayType = dayType, startedAtMs = lastActivityMs)
    }

    /** The app pushes the exercise list (with last-time hints and rests) whenever it changes. */
    fun updatePlan(newPlan: LiveWorkoutPlan, unit: WeightUnit) {
        val active = _session.value ?: return
        if (newPlan.dateIso != active.dateIso) return
        weightUnit.value = unit
        if (plan.value != newPlan) plan.value = newPlan
        if (active.dayType != newPlan.dayType) _session.value = active.copy(dayType = newPlan.dayType)
    }

    /** She swiped to another exercise in the app; "Done" now acts on that one. */
    fun setFocus(exerciseId: String) {
        if (_session.value == null) return
        if (preferredExerciseId.value != exerciseId) {
            preferredExerciseId.value = exerciseId
            lastActivityMs = System.currentTimeMillis()
        }
    }

    fun logNextSetFromNotification() {
        scope.launch { logNextSet() }
    }

    /** Logs the next planned set exactly as the live screen would, then starts the rest timer. */
    suspend fun logNextSet(): LogPlannedSetResult = logMutex.withLock {
        val active = _session.value ?: return LogPlannedSetResult.NothingToLog
        val activePlan = plan.value?.takeIf { it.dateIso == active.dateIso }
            ?: return LogPlannedSetResult.NothingToLog
        val result = runCatching { container.logPlannedSet(activePlan, preferredExerciseId.value) }
            .getOrElse { return LogPlannedSetResult.NothingToLog }
        if (result is LogPlannedSetResult.Logged) {
            lastActivityMs = System.currentTimeMillis()
            RestTimerService.cancelFinishedNotification(appContext)
            val autoRest = container.preferencesStore.state.value.autoStartRestTimer
            val nextUp = result.nextTarget?.let { next ->
                if (next.exerciseId == result.logged.exerciseId) {
                    "Set ${next.setNumber} of ${next.totalSets} · ${next.exerciseName}"
                } else {
                    next.exerciseName
                }
            }
            when {
                result.restSeconds > 0 && autoRest -> container.restTimerController.start(
                    seconds = result.restSeconds,
                    label = "Rest",
                    nextExerciseName = nextUp
                )
                result.workoutFinished -> container.restTimerController.stop()
                else -> container.restTimerController.updateNext(nextUp)
            }
            val nextId = result.nextTarget?.exerciseId
            if (nextId != null && nextId != preferredExerciseId.value) {
                preferredExerciseId.value = nextId
                _focusRequests.value = FocusRequest(nextId, ++tokenCounter)
            }
            runCatching { container.syncBoyfriendPerks() }
            runCatching { SculptWidgetUpdater.refreshSnapshot(appContext, container) }
        }
        result
    }

    /** Ends the session: clears the ongoing notification and, if asked, posts a short summary. */
    fun finish(showSummary: Boolean) {
        scope.launch { finishInternal(showSummary) }
    }

    private suspend fun finishInternal(showSummary: Boolean) {
        val active = _session.value ?: return
        val log = runCatching { container.observeDailySession(active.dateIso).first() }.getOrNull()
        _session.value = null
        plan.value = null
        preferredExerciseId.value = null
        container.restTimerController.stop()
        RestTimerService.cancelFinishedNotification(appContext)
        if (!showSummary || log == null) return

        val completed = log.entries.filter { it.isCompleted }
        val sets = completed.sumOf { entry ->
            val ticked = entry.setsDetail.count { it.isCompleted }
            when {
                ticked > 0 -> ticked
                entry.muscleGroup == MuscleGroup.CARDIO -> 0
                else -> entry.completedSets ?: 0
            }
        }
        val exercises = completed.size + if (active.dayType == WorkoutDayType.STRETCH) log.completedStretchIds.size else 0
        if (exercises == 0) return
        val minutes = ((System.currentTimeMillis() - active.startedAtMs) / 60_000L).coerceAtLeast(0L)
        RestTimerService.postSummaryNotification(
            context = appContext,
            title = "${active.dayType.label} done",
            text = WorkoutNotificationFormatter.summaryText(exercises, sets, minutes)
        )
    }

    /** A notification tap: open the live workout, at [exerciseId] when given. */
    fun requestOpenInApp(exerciseId: String?, alignDayType: Boolean = false) {
        if (_session.value == null) return
        val token = ++tokenCounter
        if (exerciseId != null) {
            preferredExerciseId.value = exerciseId
            _focusRequests.value = FocusRequest(exerciseId, token)
        }
        _openRequests.value = OpenRequest(exerciseId, token, alignDayType)
    }

    fun consumeOpenRequest(token: Long) {
        if (_openRequests.value?.token == token) _openRequests.value = null
    }

    companion object {
        private const val IDLE_TIMEOUT_MS = 3L * 60L * 60L * 1000L
    }
}
