package com.sculptflow.app.presentation.components

import com.sculptflow.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.roundToInt

/** Short enough for a stat tile, in her unit: "940 kg", "7.4k kg", "19k kg", "1.27M lbs". */
fun formatVolume(kg: Double, unit: WeightUnit): String {
    val value = unit.fromKg(kg)
    val number = when {
        value >= 999_500.0 -> "%.2fM".format(Locale.US, value / 1_000_000.0)
        value >= 9_950.0 -> "${(value / 1000.0).roundToInt()}k"
        value >= 999.5 -> "%.1fk".format(Locale.US, value / 1000.0)
        else -> "${value.roundToInt()}"
    }
    return "$number ${unit.suffix}"
}
