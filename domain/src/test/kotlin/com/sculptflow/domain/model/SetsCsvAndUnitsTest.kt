package com.sculptflow.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Locale

class SetsCsvAndUnitsTest {

    @Test
    fun `lbs weights survive a save and reload without collapsing`() {
        val typedLbs = 100.0
        val kg = WeightUnit.LBS.toKg(typedLbs)
        val csv = serializeSetsCsv(listOf(WorkoutSetEntry(setNumber = 1, weightKg = kg, reps = 10)))
        val reloaded = parseSetsCsv(csv).single()
        assertEquals("100", WeightUnit.LBS.formatValue(reloaded.weightKg!!))
        assertEquals(10, reloaded.reps)
    }

    @Test
    fun `whole and decimal kg values keep a compact csv form`() {
        val csv = serializeSetsCsv(
            listOf(
                WorkoutSetEntry(setNumber = 1, weightKg = 20.0, reps = 12, isCompleted = true),
                WorkoutSetEntry(setNumber = 2, weightKg = 22.5, reps = 10)
            )
        )
        assertEquals("1:20:12:1|2:22.5:10:0", csv)
    }

    @Test
    fun `formatted weights always use a dot so they parse back in every locale`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("22.5", WeightUnit.KG.formatValue(22.5))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
