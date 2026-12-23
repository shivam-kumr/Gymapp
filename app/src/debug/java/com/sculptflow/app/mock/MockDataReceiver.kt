package com.sculptflow.app.mock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Process
import android.util.Log

/**
 * Loads or removes mock training history. Debug builds only (app/src/debug), run from a computer:
 *
 *     adb shell am broadcast -n com.sculptflow.app/.mock.MockDataReceiver --es do load
 *     adb shell am broadcast -n com.sculptflow.app/.mock.MockDataReceiver --es do remove
 *
 * "load" first copies the real workouts, check-ins, perks, routine changes and goals to a second
 * database, and "remove" puts them back. Loading again replaces the mock data and keeps that copy.
 * Settings, water, cycle data and Health Connect are never touched. The app closes afterwards, so
 * the next open reads everything fresh.
 */
class MockDataReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val action = intent.getStringExtra("do")
        val pending = goAsync()
        Thread {
            var changed = false
            val message = runCatching {
                when (action) {
                    "load" -> MockData.load(app).also { changed = true }
                    "remove" -> MockData.remove(app).also { changed = true }
                    else -> error("Use --es do load, or --es do remove")
                }
            }.getOrElse { "FAILED, nothing changed: ${it.message}" }
            Log.i(TAG, message)
            pending.resultData = message
            pending.finish()
            if (changed) {
                Thread.sleep(500)
                Process.killProcess(Process.myPid())
            }
        }.start()
    }

    private companion object {
        const val TAG = "MockData"
    }
}
