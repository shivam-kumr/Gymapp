package com.sculptflow.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sculptflow.app.MainActivity
import com.sculptflow.app.SculptFlowApp

/**
 * The one foreground service behind the ongoing notification. It shows either the live workout
 * (exercise, set, planned weight × reps, rest countdown, with a Done button) or, outside a live
 * workout, the plain rest timer as before. What to show always comes from [LiveWorkoutCoordinator];
 * the service only renders it and forwards button presses.
 */
class RestTimerService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = (application as? SculptFlowApp)?.container
        val controller = container?.restTimerController
        when (intent?.action) {
            ACTION_SUBTRACT_15 -> controller?.adjust(-15)
            ACTION_ADD_30 -> controller?.adjust(30)
            ACTION_SKIP -> controller?.stop()
            ACTION_LOG_SET -> container?.liveWorkout?.logNextSetFromNotification()
            ACTION_FINISH -> container?.liveWorkout?.finish(showSummary = true)
        }

        val content = container?.liveWorkout?.currentContent()
        // Always enter the foreground once: Android requires it after startForegroundService(),
        // even when there turns out to be nothing left to show.
        val notification = if (content != null) {
            buildNotification(this, content)
        } else {
            NotificationCompat.Builder(this, CHANNEL_ONGOING)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Sculpt & Peach")
                .setSilent(true)
                .build()
        }
        runCatching { startForeground(NOTIFICATION_ID_ACTIVE, notification) }
        isRunning = true
        if (content == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "com.sculptflow.app.action.TIMER_SYNC"
        const val ACTION_SUBTRACT_15 = "com.sculptflow.app.action.TIMER_MINUS_15"
        const val ACTION_ADD_30 = "com.sculptflow.app.action.TIMER_PLUS_30"
        const val ACTION_SKIP = "com.sculptflow.app.action.TIMER_SKIP"
        const val ACTION_LOG_SET = "com.sculptflow.app.action.LIVE_LOG_SET"
        const val ACTION_FINISH = "com.sculptflow.app.action.LIVE_FINISH"

        /** Action and extra on the activity intent the notification opens. */
        const val ACTION_OPEN_LIVE_WORKOUT = "com.sculptflow.app.action.OPEN_LIVE_WORKOUT"
        const val EXTRA_EXERCISE_ID = "exercise_id"

        /**
         * Default importance, but with no sound or vibration: a low-importance channel is folded
         * into the "silent" group on many phones, where the workout is easy to miss. A channel's
         * importance can't be raised after it exists, so this is a new id and the old one goes.
         */
        private const val CHANNEL_ONGOING = "live_workout"
        private const val CHANNEL_ONGOING_OLD = "rest_timer_ongoing"
        private const val CHANNEL_DONE = "rest_timer_done"
        private const val NOTIFICATION_ID_ACTIVE = 5001
        private const val NOTIFICATION_ID_DONE = 5002
        private const val NOTIFICATION_ID_SUMMARY = 5003

        /** Brand accent for the small icon tint (Peach). */
        private const val ACCENT_COLOR = 0xFFE86F48.toInt()

        @Volatile
        var isRunning: Boolean = false
            private set

        fun ensureChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.deleteNotificationChannel(CHANNEL_ONGOING_OLD)
            // Re-creating an existing channel only refreshes its name and description.
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ONGOING,
                    "Live workout",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(false)
                    description = "Your current set and rest countdown while the screen is locked"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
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

        fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }

        /** Shows or refreshes the ongoing notification, starting the service only when needed. */
        fun show(context: Context, content: WorkoutNotificationContent) {
            val app = context.applicationContext
            if (!hasNotificationPermission(app)) return
            if (isRunning) {
                // Refreshing a running foreground service's notification needs no new service
                // start, which keeps updates working while the app is in the background.
                runCatching {
                    app.getSystemService(NotificationManager::class.java)
                        ?.notify(NOTIFICATION_ID_ACTIVE, buildNotification(app, content))
                }
            } else {
                runCatching {
                    ContextCompat.startForegroundService(
                        app,
                        Intent(app, RestTimerService::class.java).setAction(ACTION_SYNC)
                    )
                }
            }
        }

        fun hide(context: Context) {
            val app = context.applicationContext
            if (isRunning) {
                runCatching { app.stopService(Intent(app, RestTimerService::class.java)) }
            }
            runCatching { NotificationManagerCompat.from(app).cancel(NOTIFICATION_ID_ACTIVE) }
        }

        fun buildNotification(context: Context, content: WorkoutNotificationContent): Notification {
            val builder = NotificationCompat.Builder(context, CHANNEL_ONGOING)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setColor(ACCENT_COLOR)
                .setContentTitle(content.title)
                .setContentText(content.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content.text))
                .setOngoing(true)
                // No setSilent here: it would send it back to the silent group. The channel has no
                // sound or vibration, so updates stay quiet anyway.
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                // The content is limited to the exercise, set, planned load and rest, so it is safe
                // to show in full on the lock screen.
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppPendingIntent(context, content.focusExerciseId, requestCode = 0))

            when {
                content.isResting -> builder.setProgress(
                    content.restTotalSeconds.coerceAtLeast(1),
                    (content.restTotalSeconds - content.restRemainingSeconds).coerceAtLeast(0),
                    false
                )
                content.progressMax > 0 -> builder.setProgress(content.progressMax, content.progressDone, false)
            }

            if (content.showDone) {
                builder.addAction(0, "Done", serviceActionPendingIntent(context, ACTION_LOG_SET, 4))
            }
            if (content.showRestControls) {
                if (!content.isLiveWorkout) {
                    builder.addAction(0, "-15s", serviceActionPendingIntent(context, ACTION_SUBTRACT_15, 1))
                }
                builder.addAction(0, "+30s", serviceActionPendingIntent(context, ACTION_ADD_30, 2))
                builder.addAction(
                    0,
                    if (content.isLiveWorkout) "Skip rest" else "Skip",
                    serviceActionPendingIntent(context, ACTION_SKIP, 3)
                )
            }
            if (content.showEdit) {
                builder.addAction(0, "Edit", openAppPendingIntent(context, content.focusExerciseId, requestCode = 6))
            }
            if (content.showFinish) {
                builder.addAction(0, "Finish workout", serviceActionPendingIntent(context, ACTION_FINISH, 5))
                builder.addAction(0, "Open", openAppPendingIntent(context, null, requestCode = 7))
            }
            return builder.build()
        }

        private fun openAppPendingIntent(context: Context, exerciseId: String?, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_LIVE_WORKOUT
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (exerciseId != null) putExtra(EXTRA_EXERCISE_ID, exerciseId)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun serviceActionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, RestTimerService::class.java).apply { this.action = action }
            return PendingIntent.getService(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun postFinishedNotification(context: Context, label: String) {
            if (!hasNotificationPermission(context)) return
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
                .setColor(ACCENT_COLOR)
                .setContentTitle("$label finished!")
                .setContentText("Ready for your next set.")
                .setAutoCancel(true)
                // The alert has done its job after a couple of minutes; don't leave it behind.
                .setTimeoutAfter(120_000L)
                .setContentIntent(contentPending)
                .build()

            context.getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID_DONE, notification)
        }

        fun cancelFinishedNotification(context: Context) {
            runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID_DONE)
            }
        }

        /** The small summary that replaces the live notification when she finishes. */
        fun postSummaryNotification(context: Context, title: String, text: String) {
            if (!hasNotificationPermission(context)) return
            ensureChannels(context)
            val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setColor(ACCENT_COLOR)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppPendingIntent(context, null, requestCode = 8))
                .build()
            runCatching {
                context.getSystemService(NotificationManager::class.java)
                    ?.notify(NOTIFICATION_ID_SUMMARY, notification)
            }
        }
    }
}
