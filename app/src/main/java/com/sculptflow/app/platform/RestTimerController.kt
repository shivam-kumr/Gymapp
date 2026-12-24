package com.sculptflow.app.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class RestTimerState(
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val label: String = "Rest Timer",
    val nextExerciseName: String? = null
) {
    val isRunning: Boolean get() = remainingSeconds > 0
}

class RestTimerController(
    private val context: Context
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private val _completedEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val completedEvents: SharedFlow<String> = _completedEvents.asSharedFlow()

    private var timerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var finishedElapsedMs: Long? = null

    fun start(
        seconds: Int,
        label: String = "Rest Timer",
        nextExerciseName: String? = null
    ) {
        timerJob?.cancel()
        if (seconds <= 0) {
            stop()
            return
        }

        endElapsedMs = SystemClock.elapsedRealtime() + seconds * 1_000L
        _state.value = RestTimerState(
            remainingSeconds = seconds,
            totalSeconds = seconds,
            label = label,
            nextExerciseName = nextExerciseName
        )
        scheduleDoneAlarm(seconds, label)

        // The ongoing notification follows [state]; LiveWorkoutCoordinator renders it.
        launchCountdownLoop()
    }

    fun adjust(deltaSeconds: Int) {
        val current = _state.value
        if (!current.isRunning) return
        val nextRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(0, 7200)
        if (nextRemaining <= 0) {
            stop()
        } else {
            val nextTotal = maxOf(current.totalSeconds, nextRemaining)
            endElapsedMs = SystemClock.elapsedRealtime() + nextRemaining * 1_000L
            _state.value = current.copy(
                remainingSeconds = nextRemaining,
                totalSeconds = nextTotal
            )
            scheduleDoneAlarm(nextRemaining, current.label)
        }
    }

    /** Another set was ticked while resting: the countdown goes on, only "Next" changes. */
    fun updateNext(nextExerciseName: String?) {
        val current = _state.value
        if (current.isRunning) _state.value = current.copy(nextExerciseName = nextExerciseName)
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        cancelDoneAlarm()
        _state.value = RestTimerState()
    }

    private fun doneAlarmPendingIntent(label: String): PendingIntent {
        val intent = Intent(appContext, RestDoneReceiver::class.java)
            .putExtra(RestDoneReceiver.EXTRA_LABEL, label)
        return PendingIntent.getBroadcast(
            appContext,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun scheduleDoneAlarm(seconds: Int, label: String) {
        runCatching {
            val am = appContext.getSystemService(AlarmManager::class.java) ?: return
            val endAtMillis = System.currentTimeMillis() + seconds * 1_000L
            val pi = doneAlarmPendingIntent(label)
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMillis, pi)
            }
        }
    }

    private fun cancelDoneAlarm() {
        runCatching {
            val am = appContext.getSystemService(AlarmManager::class.java) ?: return
            am.cancel(doneAlarmPendingIntent("Rest Timer"))
        }
    }

    private fun launchCountdownLoop() {
        timerJob = scope.launch {
            while (isActive) {
                val msLeft = endElapsedMs - SystemClock.elapsedRealtime()
                val secLeft = ((msLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
                val current = _state.value
                if (secLeft != current.remainingSeconds) {
                    _state.value = current.copy(remainingSeconds = secLeft)
                }
                if (secLeft <= 0) {
                    finish(current.label)
                    break
                }
                delay(250L)
            }
        }
    }

    private fun finish(label: String) {
        cancelDoneAlarm()
        finishedElapsedMs = SystemClock.elapsedRealtime()
        _state.value = RestTimerState()
        signalCompletionFeedback(label)
        _completedEvents.tryEmit("$label finished!")
    }

    /**
     * The backup alarm went off. It usually beats the countdown loop by a fraction of a second, so
     * both must not announce the same rest. Returns false only when this process never saw the rest
     * end (Android had killed the app), and the receiver has to announce it.
     */
    fun onDoneAlarm(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (_state.value.isRunning) {
            // Early means an older rest's alarm, or a clock change: the countdown finishes by itself.
            if (endElapsedMs - now <= ALARM_EARLY_MS) {
                timerJob?.cancel()
                timerJob = null
                finish(_state.value.label)
            }
            return true
        }
        return finishedElapsedMs?.let { now - it < JUST_FINISHED_MS } ?: false
    }

    private companion object {
        const val ALARM_REQUEST_CODE = 42
        const val ALARM_EARLY_MS = 1_000L
        const val JUST_FINISHED_MS = 10_000L
    }

    private fun signalCompletionFeedback(label: String) {
        // Gentle vibration
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 220), -1)
            )
        }

        // Brief chime that ducks Spotify / Apple Music rather than killing playback
        runCatching {
            val audioManager = appContext.getSystemService(AudioManager::class.java)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            audioManager?.requestAudioFocus(focusRequest)

            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(appContext, uri)?.apply {
                audioAttributes = attrs
            }
            ringtone?.play()

            scope.launch {
                delay(1_400L)
                runCatching { ringtone?.stop() }
                runCatching { audioManager?.abandonAudioFocusRequest(focusRequest) }
            }
        }

        RestTimerService.postFinishedNotification(appContext, label)
    }
}
