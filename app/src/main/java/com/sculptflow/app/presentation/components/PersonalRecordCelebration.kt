package com.sculptflow.app.presentation.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.CelebrationBurst
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.usecase.PersonalRecordHit
import com.sculptflow.domain.usecase.PersonalRecordKind
import kotlinx.coroutines.delay

/**
 * Personal-record moment: a confetti burst, a short two-note chime (only when the phone's
 * ringer is on) and a confirm haptic, with a card that drops in from the top, says exactly
 * what was beaten, and leaves by itself so the workout is never blocked.
 */
@Composable
fun PersonalRecordCelebration(
    hit: PersonalRecordHit?,
    weightUnit: WeightUnit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    var visible by remember(hit) { mutableStateOf(hit != null) }

    LaunchedEffect(hit) {
        if (hit == null) return@LaunchedEffect
        visible = true
        SculptHaptics.confirm(haptic)
        playRecordChime(context)
        delay(3_600L)
        visible = false
        delay(400L)
        onDismiss()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CelebrationBurst(trigger = hit)
        AnimatedVisibility(
            visible = visible && hit != null,
            enter = if (reducedMotion) {
                fadeIn()
            } else {
                slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                    fadeIn() + scaleIn(initialScale = 0.92f)
            },
            exit = if (reducedMotion) fadeOut() else slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val record = hit ?: return@AnimatedVisibility
            val interaction = remember { MutableInteractionSource() }
            Surface(
                shape = SculptShapes.CardRadius,
                color = MaterialTheme.colorScheme.inverseSurface,
                border = BorderStroke(1.dp, SculptPalette.CardioPrimary.copy(alpha = 0.6f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(interactionSource = interaction, indication = null) {
                        visible = false
                        onDismiss()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SculptPalette.CardioPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "New personal record",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SculptPalette.CardioPrimary.asText()
                        )
                        Text(
                            text = record.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            maxLines = 1
                        )
                        Text(
                            text = describe(record, weightUnit),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}

private fun describe(hit: PersonalRecordHit, unit: WeightUnit): String {
    fun f(kg: Double) = "${unit.formatValue(kg)} ${unit.suffix}"
    return when (hit.kind) {
        PersonalRecordKind.HEAVIEST_WEIGHT ->
            "${f(hit.weightKg)} × ${hit.reps}, heaviest yet (was ${f(hit.previousBestKg)})"
        PersonalRecordKind.BEST_ESTIMATED_1RM ->
            "${f(hit.weightKg)} × ${hit.reps}, best est. 1RM ${f(hit.estimated1RmKg)} (was ${f(hit.previousBestKg)})"
    }
}

private fun playRecordChime(context: Context) {
    runCatching {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
        tone.startTone(ToneGenerator.TONE_PROP_ACK, 260)
        Thread {
            Thread.sleep(500L)
            tone.release()
        }.start()
    }
}
