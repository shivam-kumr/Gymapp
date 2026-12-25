package com.sculptflow.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ProfileSetupBirthdayTest {
    @Test
    fun `the wheel starts on her birthday in the year that makes her 24`() {
        val beforeBirthday = LocalDate.of(2026, 3, 1)
        val start = ProfileSetupAnswers.defaultBirthDate(beforeBirthday)
        assertEquals(LocalDate.of(2001, 10, 12), start)
        assertEquals(24, ProfileSetupAnswers.ageOn(start, beforeBirthday))
        val afterBirthday = LocalDate.of(2026, 12, 25)
        assertEquals(LocalDate.of(2002, 10, 12), ProfileSetupAnswers.defaultBirthDate(afterBirthday))
    }

    @Test
    fun `age follows the birthday`() {
        val today = LocalDate.of(2026, 12, 25)
        val clean = ProfileSetupAnswers(birthDateIso = "2000-12-26", ageYears = 40).sanitized(today)
        assertEquals(25, clean.ageYears)
        assertEquals("2000-12-26", clean.birthDateIso)
    }

    @Test
    fun `a birthday outside 15 to 85 is dropped, the age alone stays`() {
        val today = LocalDate.of(2026, 12, 25)
        val clean = ProfileSetupAnswers(birthDateIso = "2020-01-01", ageYears = 30).sanitized(today)
        assertNull(clean.birthDateIso)
        assertEquals(30, clean.ageYears)
    }

    @Test
    fun `ready page shows the birthday and the body fat estimate`() {
        val lines = ProfileSetupAnswers(
            heightCm = 163.0,
            birthDateIso = "2002-10-12",
            ageYears = 24,
            measurementsCm = mapOf(BodyMetricType.WAIST to 70.0, BodyMetricType.HIP_GLUTES to 96.0, BodyMetricType.NECK to 32.0)
        ).summaryLines().toMap()
        assertEquals("12 Oct 2002", lines["Birthday"])
        assertEquals("26.1%", lines["Body fat (tape estimate)"])
        assertTrue("Age" in lines)
    }
}
