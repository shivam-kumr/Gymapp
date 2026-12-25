package com.sculptflow.app.presentation.progress

import com.sculptflow.app.designsystem.theme.SculptText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.domain.model.RecoverySummary
import com.sculptflow.domain.usecase.RecoverySummarizer
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Sleep and steps for the last 7 days, read from Health Connect. Shown on the Body tab only while
 * she has connected it; nothing here is stored by the app.
 */
@Composable
internal fun RecoveryCard(summary: RecoverySummary) {
    val accent = LocalSplitAccent.current
    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (summary.hasHeartData) "Sleep, steps and heart" else "Sleep and steps",
                    style = SculptText.CardTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Health Connect",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!summary.hasAnyData) {
                Text(
                    text = "No steps or sleep this week yet. They come from Fit or your watch's app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RecoveryTile(
                    icon = Icons.Rounded.Bedtime,
                    tint = accent.text,
                    label = "Last night",
                    value = summary.lastNightSleepMinutes?.let(RecoverySummarizer::formatSleep) ?: "No data",
                    caption = summary.sleepAverageMinutes?.let { "Week avg ${RecoverySummarizer.formatSleep(it)}" },
                    modifier = Modifier.weight(1f)
                )
                RecoveryTile(
                    icon = Icons.Rounded.DirectionsWalk,
                    tint = SculptPalette.GoldAccent.asText(),
                    label = "Steps today",
                    value = summary.stepsToday?.let(RecoverySummarizer::formatSteps) ?: "No data",
                    caption = summary.stepsAverage?.let { "Daily avg ${RecoverySummarizer.formatSteps(it)}" },
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.hasHeartData) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RecoveryTile(
                        icon = Icons.Rounded.Favorite,
                        tint = SculptPalette.GluteRose.asText(),
                        label = "Resting heart",
                        value = summary.restingHeartRateToday?.let { "$it bpm" } ?: "No data",
                        caption = summary.restingHeartRateAverage?.let { "Usually $it bpm" },
                        modifier = Modifier.weight(1f)
                    )
                    RecoveryTile(
                        icon = Icons.Rounded.MonitorHeart,
                        tint = accent.text,
                        label = "HRV",
                        value = summary.hrvToday?.let { "$it ms" } ?: "No data",
                        caption = summary.hrvAverage?.let { "Usually $it ms" },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SleepWeekBars(summary = summary, color = accent.primary)

            summary.note?.let { note ->
                Surface(shape = SculptShapes.InnerThumbRadius, color = accent.softContainer) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.onSoftContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecoveryTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    caption: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = SculptShapes.InnerThumbRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Seven slim bars of sleep, today on the right, with the day's initial under each. */
@Composable
private fun SleepWeekBars(summary: RecoverySummary, color: Color) {
    val maxMinutes = (summary.days.mapNotNull { it.sleepMinutes }.maxOrNull() ?: 0).coerceAtLeast(8 * 60)
    val today = LocalDate.now().toString()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        summary.days.forEach { day ->
            val fraction = (day.sleepMinutes ?: 0).toFloat() / maxMinutes
            val date = runCatching { LocalDate.parse(day.dateIso) }.getOrNull()
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height((52f * fraction).coerceAtLeast(if (day.sleepMinutes != null) 4f else 2f).dp)
                        .clip(SculptShapes.PillRadius)
                        .background(
                            when {
                                day.sleepMinutes == null -> MaterialTheme.colorScheme.surfaceVariant
                                day.dateIso == today -> color
                                else -> color.copy(alpha = 0.45f)
                            }
                        )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = date?.dayOfWeek?.getDisplayName(TextStyle.NARROW, Locale.getDefault()) ?: "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (day.dateIso == today) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
