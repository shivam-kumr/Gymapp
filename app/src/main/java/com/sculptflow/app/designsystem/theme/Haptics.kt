package com.sculptflow.app.designsystem.theme

import android.os.Build
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * One place for the app's haptic vocabulary, so every "done" feels the same everywhere.
 * On Android 11+ (and 14+ for Confirm) this uses the semantic types added in Compose UI 1.8,
 * which map to the device's tuned click effects. Older phones keep the stronger LongPress
 * pulse so a completion never becomes silent.
 */
object SculptHaptics {
    /** A set or exercise was ticked as done (or un-ticked). */
    fun completion(haptic: HapticFeedback, nowDone: Boolean) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (nowDone) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
        } else {
            if (nowDone) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
        }
        haptic.performHapticFeedback(type)
    }

    /** A bigger moment landed: workout finished, perk revealed, check-in saved. */
    fun confirm(haptic: HapticFeedback) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackType.Confirm
        } else {
            HapticFeedbackType.LongPress
        }
        haptic.performHapticFeedback(type)
    }
}
