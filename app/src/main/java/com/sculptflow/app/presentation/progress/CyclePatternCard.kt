package com.sculptflow.app.presentation.progress

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.CycleBucketStat
import com.sculptflow.domain.model.CyclePattern
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Her own performance by cycle day, compared only with her usual for the same lifts. Until there
 * are two full cycles and enough workouts, it says so plainly instead of guessing.
 */
@Composable
fun CyclePatternCard(
    pattern: CyclePattern?,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Your cycle pattern",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (pattern == null || !pattern.isReady) {
                SculptEmptyState(
                    icon = Icons.Rounded.Spa,
                    title = pattern?.headline ?: "Not enough data yet",
                    message = pattern?.detail
                        ?: "Log your period starts in Settings and keep training. Your pattern shows up after two full cycles.",
                    compact = true
                )
                if (pattern != null) {
                    Text(
                        text = "${pattern.completedCycles.coerceAtMost(CyclePattern.MIN_COMPLETED_CYCLES)} of " +
                            "${CyclePattern.MIN_COMPLETED_CYCLES} full cycles logged · ${pattern.sessionsAnalyzed} weighted workouts so far",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = pattern.headline,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pattern.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val maxAbs = pattern.buckets
                    .filter { it.hasEnoughData }
                    .mapNotNull { stat -> stat.relativePercent?.let { abs(it) } }
                    .maxOrNull()
                    ?.coerceAtLeast(5.0) ?: 5.0
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pattern.buckets.forEach { stat ->
                        BucketRow(stat = stat, maxAbs = maxAbs, reducedMotion = reducedMotion)
                    }
                }
                Text(
                    text = "Compared with your usual on the same lifts, from ${pattern.completedCycles} cycles and " +
                        "${pattern.sessionsAnalyzed} workouts. Only you see this.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BucketRow(stat: CycleBucketStat, maxAbs: Double, reducedMotion: Boolean) {
    val value = stat.relativePercent.takeIf { stat.hasEnoughData }
    val fraction = ((value ?: 0.0) / maxAbs).toFloat().coerceIn(-1f, 1f)
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = SculptMotion.normalTween(reducedMotion),
        label = "cycleBucket${stat.bucket.name}"
    )
    val valueText = when {
        value == null -> "Not enough yet"
        value.roundToInt() == 0 -> "Your usual"
        value > 0 -> "+${value.roundToInt()}%"
        else -> "−${abs(value).roundToInt()}%"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${stat.bucket.label}: $valueText" }
    ) {
        Text(
            text = stat.bucket.label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(78.dp)
        )
        // Diverging bar: below her usual grows left, above grows right.
        Row(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                if (animated < 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(-animated)
                            .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                            .background(SculptPalette.GluteRose)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outline)
            )
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (animated > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animated)
                            .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                            .background(SculptPalette.SuccessGreen)
                    )
                }
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.width(92.dp)
        )
    }
}
