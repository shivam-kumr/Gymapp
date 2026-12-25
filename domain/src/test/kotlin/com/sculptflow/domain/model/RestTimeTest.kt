package com.sculptflow.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals

class RestTimeTest {
    @Test
    fun secondsUpToNinetyThenMinutes() {
        assertEquals("30s", formatRestSeconds(30))
        assertEquals("90s", formatRestSeconds(90))
        assertEquals("1:45 min", formatRestSeconds(105))
        assertEquals("2 min", formatRestSeconds(120))
        assertEquals("2:15 min", formatRestSeconds(135))
        assertEquals("4 min", formatRestSeconds(240))
        assertEquals("0s", formatRestSeconds(-5))
    }

    @Test
    fun reminderStaysBetweenFiveAndElevenAtNight() {
        assertEquals(5 * 60, clampReminderMinutes(4 * 60 + 50))
        assertEquals(7 * 60 + 7, clampReminderMinutes(7 * 60 + 7))
        assertEquals(22 * 60 + 59, clampReminderMinutes(23 * 60 + 30))
    }
}
