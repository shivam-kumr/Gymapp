package com.sculptflow.app.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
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

        syncForegroundService()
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
            syncForegroundService()
        }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        _state.value = RestTimerState()
        stopForegroundService()
    }

    private fun launchCountdownLoop() {
        timerJob = scope.launch {
            while (isActive) {
                val msLeft = endElapsedMs - SystemClock.elapsedRealtime()
                val secLeft = ((msLeft + 999L) / 1000L).toInt().coerceAtLeast(0)
                val current = _state.value
                if (secLeft != current.remainingSeconds) {
                    _state.value = current.copy(remainingSeconds = secLeft)
                    if (secLeft > 0) {
                        syncForegroundService()
                    }
                }
                if (secLeft <= 0) {
                    val finishedLabel = current.label
                    _state.value = RestTimerState()
                    stopForegroundService()
                    signalCompletionFeedback(finishedLabel)
                    _completedEvents.tryEmit("$finishedLabel finished!")
                    break
                }
                delay(250L)
            }
        }
    }

    private fun syncForegroundService() {
        if (!hasNotificationPermission()) return
        val current = _state.value
        if (!current.isRunning) return
        val intent = Intent(appContext, RestTimerService::class.java).apply {
            action = RestTimerService.ACTION_SYNC
            putExtra(RestTimerService.EXTRA_REMAINING_SECONDS, current.remainingSeconds)
            putExtra(RestTimerService.EXTRA_TOTAL_SECONDS, current.totalSeconds)
            putExtra(RestTimerService.EXTRA_LABEL, current.label)
            putExtra(RestTimerService.EXTRA_NEXT_EXERCISE, current.nextExerciseName)
        }
        runCatching {
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    private fun stopForegroundService() {
        runCatching {
            appContext.stopService(Intent(appContext, RestTimerService::class.java))
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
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

        if (hasNotificationPermission()) {
            RestTimerService.postFinishedNotification(appContext, label)
        }
    }
}
