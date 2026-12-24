package com.sculptflow.app

import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.sculptflow.app.platform.RestDoneReceiver
import com.sculptflow.app.platform.RestTimerController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = SculptFlowApp::class)
class RestDoneAlarmTest {
    @Before
    fun allowNotifications() = shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    private val app get() = ApplicationProvider.getApplicationContext<SculptFlowApp>()
    private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java))
    private fun alarm() = RestDoneReceiver().onReceive(app, Intent().putExtra(RestDoneReceiver.EXTRA_LABEL, "Rest"))
    private fun announced() = notifications.allNotifications.size

    @Test
    fun oneRestIsAnnouncedOnce() {
        val timer = app.container.restTimerController
        timer.start(60, "Rest")
        alarm()
        assertTrue("an early alarm leaves the countdown alone", timer.state.value.isRunning)

        ShadowSystemClock.advanceBy(Duration.ofSeconds(60))
        val before = announced()
        alarm()
        assertFalse(timer.state.value.isRunning)
        assertEquals(before + 1, announced())

        app.getSystemService(NotificationManager::class.java).cancelAll()
        alarm()
        assertEquals("a second alarm stays quiet", 0, announced())
    }

    @Test
    fun aRestEndingAfterAndroidKilledTheAppIsStillAnnounced() {
        // A new process: this timer has never run anything.
        assertFalse(RestTimerController(app).onDoneAlarm())
        alarm()
        assertEquals(1, announced())
    }
}
