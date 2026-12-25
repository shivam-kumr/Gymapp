package com.sculptflow.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class PlateLoadingTest {

    private fun check(expected: PlateLoading, name: String, asset: String = "") =
        assertEquals(expected, PlateLoading.of(name, asset), name)

    @Test
    fun `her routine gets plates only where plates go on`() {
        check(PlateLoading.NONE, "Bodyweight Squats", "Bodyweight_Squat")
        check(PlateLoading.NONE, "Bodyweight HIIT Finisher", "Bodyweight_Squat")
        check(PlateLoading.PLATE_MACHINE, "Leg Press", "Leg_Press")
        check(PlateLoading.NONE, "Lat Pulldown (Shoulder Width)", "Wide-Grip_Lat_Pulldown")
        check(PlateLoading.NONE, "Seated Rowing", "Seated_Cable_Rows")
        check(PlateLoading.NONE, "Reverse Lunges", "Dumbbell_Lunges")
        check(PlateLoading.NONE, "Incline / Flat Dumbbell or Barbell Press", "Incline_Dumbbell_Press")
        check(PlateLoading.BARBELL, "Glute Bridges / Glute Circuit", "Barbell_Glute_Bridge")
        check(PlateLoading.BARBELL, "Deficit Romanian Deadlifts", "Romanian_Deadlift_from_Deficit")
        check(PlateLoading.NONE, "Paused Stiff-Legged Dumbbell Deadlifts", "Stiff-Legged_Dumbbell_Deadlift")
        check(PlateLoading.PLATE_MACHINE, "V-Squat Machine Good Mornings", "Good_Morning")
        check(PlateLoading.NONE, "Leg Extensions", "Leg_Extensions")
        check(PlateLoading.NONE, "Pec Dec Butterfly", "Butterfly")
        check(PlateLoading.BARBELL, "Hip Thrust")
    }

    @Test
    fun `the library's equipment words are read in the right order`() {
        check(PlateLoading.SMITH, "Smith machine barbell bench press")
        check(PlateLoading.EZ_BAR, "Reverse ez bar curl")
        check(PlateLoading.EZ_BAR, "z bar bicep curl")
        check(PlateLoading.BARBELL, "Barbell Hack Squat")
        check(PlateLoading.PLATE_MACHINE, "Reverse Hack Squat")
        check(PlateLoading.PLATE_MACHINE, "Hip Thrust Machine")
        check(PlateLoading.PLATE_MACHINE, "Lever Seated Rear Delt Row (plate loaded)")
        check(PlateLoading.PLATE_MACHINE, "T-Bar Row")
        check(PlateLoading.NONE, "Machine Chest Press")
        check(PlateLoading.NONE, "Leg Press with Resistance Band")
        check(PlateLoading.NONE, "Cable Bar Squats")
        check(PlateLoading.NONE, "Kettlebell Romanian Deadlift")
        check(PlateLoading.NONE, "Overhead Military Press / DB Shoulder Press")
        check(PlateLoading.NONE, "Straight bar cable curl")
        check(PlateLoading.NONE, "Jump Squat")
        check(PlateLoading.BARBELL, "Close grip bench press")
        check(PlateLoading.BARBELL, "Deadlift")
    }

    @Test
    fun `her own switch wins over the guess`() {
        assertEquals(PlateLoading.NONE, PlateLoading.resolve("Leg Press", "", shownOverride = false))
        assertEquals(PlateLoading.BARBELL, PlateLoading.resolve("Leg Extensions", "", shownOverride = true))
        assertEquals(PlateLoading.PLATE_MACHINE, PlateLoading.resolve("Leg Press", "", shownOverride = true))
        assertFalse(PlateLoading.NONE.usesPlates)
    }

    @Test
    fun `a machine with no bar counts only the plates`() {
        val sled = BarbellPlateCalculator.compute(100.0, barWeightKg = 0.0)
        assertEquals(50.0, sled.perSideKg)
        assertEquals(100.0, sled.achievedTotalKg)
        assertFalse(sled.warmupSteps.any { it.label == "Empty bar" })
        val ez = BarbellPlateCalculator.compute(20.0, barWeightKg = 10.0)
        assertEquals(5.0, ez.perSideKg)
    }
}
