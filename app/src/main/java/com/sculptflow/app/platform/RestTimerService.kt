package com.sculptflow.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sculptflow.app.MainActivity
import com.sculptflow.app.SculptFlowApp

class RestTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val controller = (application as? SculptFlowApp)?.container?.restTimerController
        when (intent?.action) {
            ACTION_SUBTRACT_15 -> {
                controller?.adjust(-15)
                if (controller?.state?.value?.isRunning != true) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_ADD_30 -> {
                controller?.adjust(30)
                return START_NOT_STICKY
            }
            ACTION_SKIP -> {
                controller?.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val remaining = intent?.getIntExtra(EXTRA_REMAINING_SECONDS, 0) ?: 0
                val total = intent?.getIntExtra(EXTRA_TOTAL_SECONDS, remaining.coerceAtLeast(1)) ?: 1
                val label = intent?.getStringExtra(EXTRA_LABEL) ?: "Rest Timer"
                val nextExercise = intent?.getStringExtra(EXTRA_NEXT_EXERCISE)

                if (remaining <= 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }

                val notification = buildOngoingNotification(
                    context = this,
                    remainingSeconds = remaining,
                    totalSeconds = total,
                    label = label,
                    nextExerciseName = nextExercise
                )
                startForeground(NOTIFICATION_ID_ACTIVE, notification)
                return START_NOT_STICKY
            }
        }
    }

    private fun buildOngoingNotification(
        context: Context,
        remainingSeconds: Int,
        totalSeconds: Int,
        label: String,
        nextExerciseName: String?
    ): Notification {
        val formattedTime = formatMinSec(remainingSeconds)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subText = if (!nextExerciseName.isNullOrBlank()) {
            "Next: $nextExerciseName"
        } else {
            "Tap to return to your workout"
        }

        val minus15Pending = serviceActionPendingIntent(context, ACTION_SUBTRACT_15, 1)
        val plus30Pending = serviceActionPendingIntent(context, ACTION_ADD_30, 2)
        val skipPending = serviceActionPendingIntent(context, ACTION_SKIP, 3)

        return NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$label • $formattedTime")
            .setContentText(subText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(totalSeconds.coerceAtLeast(1), (totalSeconds - remainingSeconds).coerceAtLeast(0), false)
            .setContentIntent(contentPending)
            .addAction(0, "-15s", minus15Pending)
            .addAction(0, "+30s", plus30Pending)
            .addAction(0, "Skip", skipPending)
            .build()
    }

    private fun serviceActionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, RestTimerService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_SYNC = "com.sculptflow.app.action.TIMER_SYNC"
        const val ACTION_SUBTRACT_15 = "com.sculptflow.app.action.TIMER_MINUS_15"
        const val ACTION_ADD_30 = "com.sculptflow.app.action.TIMER_PLUS_30"
        const val ACTION_SKIP = "com.sculptflow.app.action.TIMER_SKIP"

        const val EXTRA_REMAINING_SECONDS = "remaining_seconds"
        const val EXTRA_TOTAL_SECONDS = "total_seconds"
        const val EXTRA_LABEL = "label"
        const val EXTRA_NEXT_EXERCISE = "next_exercise"

        private const val CHANNEL_ONGOING = "rest_timer_ongoing"
        private const val CHANNEL_DONE = "rest_timer_done"
        private const val NOTIFICATION_ID_ACTIVE = 5001
        private const val NOTIFICATION_ID_DONE = 5002

        fun ensureChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ONGOING) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ONGOING,
                        "Workout Rest Timer",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Live countdown timer while screen is locked or switched apps"
                        setShowBadge(false)
                    }
                )
            }
            if (manager.getNotificationChannel(CHANNEL_DONE) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_DONE,
                        "Rest Complete Alerts",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Notifies when your rest or cardio timer reaches zero"
                    }
                )
            }
        }

        fun postFinishedNotification(context: Context, label: String) {
            ensureChannels(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPending = PendingIntent.getActivity(
                context,
                10,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("$label finished!")
                .setContentText("Ready for your next set.")
                .setAutoCancel(true)
                .setContentIntent(contentPending)
                .build()

            context.getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID_DONE, notification)
        }

        private fun formatMinSec(seconds: Int): String {
            val m = seconds / 60
            val s = seconds % 60
            return "%02d:%02d".format(m, s)
        }
    }
}
