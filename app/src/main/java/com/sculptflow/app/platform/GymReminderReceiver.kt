package com.sculptflow.app.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sculptflow.app.MainActivity
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.local.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar

object GymReminderScheduler {
    private const val ACTION_DAILY_REMINDER = "com.sculptflow.app.ACTION_DAILY_REMINDER"
    private const val ACTION_STREAK_SAVER = "com.sculptflow.app.ACTION_STREAK_SAVER"
    private const val REQ_DAILY = 1001
    private const val REQ_STREAK_SAVER = 1002
    internal const val CHANNEL_REMINDERS = "sculpt_reminders"

    /** Returns true if all enabled reminders were scheduled cleanly. */
    fun syncSchedules(context: Context, prefs: UserPreferences): Boolean {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return !(prefs.gymReminderEnabled || prefs.streakSaverEnabled)

        var ok = true
        if (prefs.gymReminderEnabled) {
            if (!scheduleDailyAlarm(
                    context = appContext,
                    alarmManager = alarmManager,
                    action = ACTION_DAILY_REMINDER,
                    requestCode = REQ_DAILY,
                    hour = prefs.gymReminderHour,
                    minute = prefs.gymReminderMinute
                )
            ) {
                ok = false
            }
        } else {
            cancelAlarm(appContext, alarmManager, ACTION_DAILY_REMINDER, REQ_DAILY)
        }

        if (prefs.streakSaverEnabled) {
            if (!scheduleDailyAlarm(
                    context = appContext,
                    alarmManager = alarmManager,
                    action = ACTION_STREAK_SAVER,
                    requestCode = REQ_STREAK_SAVER,
                    hour = 21,
                    minute = 30
                )
            ) {
                ok = false
            }
        } else {
            cancelAlarm(appContext, alarmManager, ACTION_STREAK_SAVER, REQ_STREAK_SAVER)
        }
        return ok
    }

    private fun scheduleDailyAlarm(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int,
        hour: Int,
        minute: Int
    ): Boolean {
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val pi = pendingIntentFor(context, action, requestCode)
        return runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pi)
        }.isSuccess
    }

    private fun cancelAlarm(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int
    ) {
        alarmManager.cancel(pendingIntentFor(context, action, requestCode))
    }

    private fun pendingIntentFor(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, GymReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_REMINDERS) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_REMINDERS,
                        "Training & Streak Reminders",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Optional daily workout cue and streak-saver nudge"
                    }
                )
            }
        }
    }
}

class GymReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val action = intent.action ?: return
        val app = appContext as? SculptFlowApp ?: return
        val container = app.container

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            GymReminderScheduler.syncSchedules(appContext, container.preferencesStore.state.value)
            return
        }

        // Re-schedule tomorrow's alarm immediately
        GymReminderScheduler.syncSchedules(appContext, container.preferencesStore.state.value)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val logs = container.workoutLogRepository.getAllLogsOnce()
                val today = LocalDate.now()
                val todayIso = today.toString()
                val todayLog = logs.firstOrNull { it.dateIso == todayIso }
                val hasLoggedToday = todayLog?.hasWorkoutActivity == true ||
                    todayLog?.isRestDay == true ||
                    todayLog?.isStreakFrozen == true
                val stats = container.observeAttendanceStats.computeStats(logs, today)
                val suggested = container.suggestTodayWorkout(logs, today)

                GymReminderScheduler.ensureChannel(appContext)
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return@launch

                val openIntent = PendingIntent.getActivity(
                    appContext,
                    2001,
                    Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                when (action) {
                    "com.sculptflow.app.ACTION_DAILY_REMINDER" -> {
                        if (!hasLoggedToday) {
                            val notification = NotificationCompat.Builder(
                                appContext,
                                GymReminderScheduler.CHANNEL_REMINDERS
                            )
                                .setSmallIcon(android.R.drawable.ic_menu_today)
                                .setContentTitle("Time for ${suggested.label}")
                                .setContentText(
                                    if (stats.currentStreakDays > 0) {
                                        "${stats.currentStreakDays}-day streak going strong - tap to start training."
                                    } else {
                                        "Ready to train? Tap to open your ${suggested.label} session."
                                    }
                                )
                                .setContentIntent(openIntent)
                                .setAutoCancel(true)
                                .build()
                            nm.notify(1001, notification)
                        }
                    }

                    "com.sculptflow.app.ACTION_STREAK_SAVER" -> {
                        if (!hasLoggedToday && stats.currentStreakDays > 0) {
                            val notification = NotificationCompat.Builder(
                                appContext,
                                GymReminderScheduler.CHANNEL_REMINDERS
                            )
                                .setSmallIcon(android.R.drawable.ic_dialog_info)
                                .setContentTitle("Protect your ${stats.currentStreakDays}-day streak")
                                .setContentText(
                                    "Log today's workout, mark a rest day, or use 1 of ${stats.freezeSummary.freezesRemaining} Freezes before midnight."
                                )
                                .setContentIntent(openIntent)
                                .setAutoCancel(true)
                                .build()
                            nm.notify(1002, notification)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
