package com.sculptflow.app.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.sculptflow.app.SculptFlowApp

/**
 * Backup alarm for when a rest timer ends after the OS killed the foreground service process.
 * Cancelled whenever the timer completes normally, is skipped, or is stopped.
 */
class RestDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timer = (context.applicationContext as? SculptFlowApp)?.container?.restTimerController
        if (timer?.onDoneAlarm() == true) return
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Rest Timer"
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 220), -1))
        }
        RestTimerService.postFinishedNotification(context, label)
    }

    companion object {
        const val EXTRA_LABEL = "label"
    }
}
