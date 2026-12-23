package com.sculptflow.app.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sculptflow.app.MainActivity
import com.sculptflow.app.R
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.widget.TodayWidgetData
import com.sculptflow.domain.model.BoyfriendPerksCatalog
import com.sculptflow.domain.usecase.TodayWidgetPlanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class SculptStreakWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, SculptStreakWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateAllWidgets(appContext, manager, ids)
            }
        }

        private fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefs = context.getSharedPreferences("sculpt_prefs", Context.MODE_PRIVATE)
            val split = prefs.getString(PreferencesStore.KEY_WIDGET_SPLIT, "Pull Day") ?: "Pull Day"
            val streak = prefs.getInt(PreferencesStore.KEY_WIDGET_STREAK, 0)
            val freezes = prefs.getInt(PreferencesStore.KEY_WIDGET_FREEZES, 3)
            val perkHint = prefs.getString(
                PreferencesStore.KEY_WIDGET_PERK,
                "$freezes/3 freezes • Tap to train"
            ) ?: "$freezes/3 freezes • Tap to train"

            val launchPi = PendingIntent.getActivity(
                context,
                3001,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_sculpt_streak).apply {
                    setTextViewText(R.id.widget_split_title, split)
                    setTextViewText(R.id.widget_streak, "${streak}d streak")
                    setTextViewText(R.id.widget_perk_status, perkHint)
                    setOnClickPendingIntent(R.id.widget_root, launchPi)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

object SculptWidgetUpdater {
    fun refreshSnapshot(context: Context, container: AppContainer) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val logs = container.workoutLogRepository.getAllLogsOnce()
                val today = LocalDate.now()
                val stats = container.observeAttendanceStats.computeStats(logs, today)
                val suggested = container.suggestTodayWorkout(logs, today)
                val todayLog = logs.firstOrNull { it.dateIso == today.toString() }
                // Same rules as the "Today" widget, so the two never disagree about "done".
                val plan = TodayWidgetData.build(container)
                val splitCaption = TodayWidgetPlanner.streakCaption(
                    plan = plan,
                    hasWorkoutActivity = todayLog?.hasWorkoutActivity == true,
                    suggestedLabel = suggested.label
                )
                val nextTarget = BoyfriendPerksCatalog.definitions.firstOrNull {
                    it.streakTargetDays > stats.currentStreakDays
                }
                val perkHint = if (nextTarget != null) {
                    val left = (nextTarget.streakTargetDays - stats.currentStreakDays).coerceAtLeast(1)
                    "${left}d to ${nextTarget.streakTargetDays}-Day Treat • ${stats.freezeSummary.freezesRemaining}/3 freezes"
                } else {
                    "All streak perks unlocked • ${stats.freezeSummary.freezesRemaining}/3 freezes"
                }

                container.preferencesStore.saveWidgetSnapshot(
                    splitLabel = splitCaption,
                    streakDays = stats.currentStreakDays,
                    freezesRemaining = stats.freezeSummary.freezesRemaining,
                    nextPerkCaption = perkHint
                )
                SculptStreakWidgetProvider.requestRefresh(context)
            }
            // The "Today" widget reads the same data; keep it in step.
            runCatching { TodayWidgetData.refreshWidgets(context) }
        }
    }
}
