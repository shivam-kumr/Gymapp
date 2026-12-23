package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.layout.aspectRatio
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.presentation.components.formatVolume
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.app.designsystem.components.MuscleAnatomyMap
import com.sculptflow.app.designsystem.components.AnatomyArt
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedContent
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.MuscleBalanceAxis
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WeeklyMuscleMapSummary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Hevy + Fittr Stats Intelligence card:
 * 1) 7-Day Activity Squares + Weekly Workout/Volume/Sets Summary
 * 2) Front & Back 7-Day Muscle Stimulus Diagram
 * 3) 6-Axis Muscle Balance Radar (Current 30d vs Previous 30d)
 */
@Composable
fun WeeklyMuscleAnatomyAndRadarCard(
    summary: WeeklyMuscleMapSummary?,
    accentColor: Color,
    darkTheme: Boolean,
    weightUnit: WeightUnit = WeightUnit.KG,
    modifier: Modifier = Modifier
) {
    if (summary == null) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 7-DAY STREAK & ACTIVITY SQUARES + WEEKLY METRICS
        LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Last 7 days",
                        style = SculptText.CardTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 7-day squares
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    summary.weekDays.forEach { day ->
                        val boxBg = when {
                            day.hasWorkout -> accentColor
                            day.isRestDay -> SculptPalette.RestLavender.copy(alpha = 0.25f)
                            day.isStreakFrozen -> SculptPalette.InfoBlue.copy(alpha = 0.85f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.55f else 0.72f)
                        }
                        val numColor = when {
                            day.hasWorkout -> readableOn(accentColor)
                            day.isStreakFrozen -> readableOn(SculptPalette.InfoBlue)
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = day.dayLetter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (day.isToday) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(SculptShapes.InnerThumbRadius)
                                    .background(boxBg)
                                    .then(
                                        if (day.isToday && !day.hasWorkout) {
                                            Modifier.border(
                                                1.3.dp,
                                                accentColor,
                                                SculptShapes.InnerThumbRadius
                                            )
                                        } else if (day.isRestDay && !day.hasWorkout) {
                                            Modifier.border(
                                                1.2.dp,
                                                SculptPalette.RestLavender.copy(alpha = 0.65f),
                                                SculptShapes.InnerThumbRadius
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = numColor
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                )

                // Hairline 3-column summary row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeeklySummaryStatCell(
                        label = "Workouts",
                        value = summary.weekWorkoutsCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    WeeklySummaryStatCell(
                        label = "Volume",
                        value = formatVolume(summary.weekVolumeKg, weightUnit),
                        modifier = Modifier.weight(1f)
                    )
                    WeeklySummaryStatCell(
                        label = "Sets",
                        value = summary.weekSetsCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. HEVY MUSCLE ANATOMY DIAGRAM + 6-AXIS MUSCLE BALANCE RADAR
        LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Muscles, last 7 days",
                            style = SculptText.CardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap a muscle to see what trained it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                var selectedMuscle by remember { mutableStateOf<MuscleGroup?>(null) }
                val intensity = remember(summary) { weeklyMuscleIntensity(summary) }

                MuscleAnatomyMap(
                    intensityByGroup = intensity,
                    selectedGroup = selectedMuscle,
                    onSelectGroup = { selectedMuscle = it },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                MuscleSetsLegend(accentColor = accentColor)

                AnimatedContent(
                    targetState = selectedMuscle,
                    transitionSpec = {
                        (fadeIn(tween(180)) + expandVertically()) togetherWith
                            (fadeOut(tween(120)) + shrinkVertically())
                    },
                    label = "muscleDetail"
                ) { muscle ->
                    if (muscle != null) {
                        MuscleWeekDetail(
                            muscle = muscle,
                            sets = summary.setsByMuscle[muscle] ?: 0,
                            exercises = summary.exercisesByMuscle[muscle].orEmpty(),
                            accentColor = accentColor
                        )
                    } else {
                        Spacer(modifier = Modifier.height(0.dp))
                    }
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Muscle balance",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LegendDotLabel(color = accentColor, label = "Current 30d")
                        LegendDotLabel(color = Color(0xFF94A3B8), label = "Prev 30d")
                    }
                }

                MuscleBalanceRadarChart(
                    axes = summary.radarAxes,
                    accentColor = accentColor
                )

                if (summary.stimulusByMuscle.isEmpty()) {
                    Text(
                        text = "Log a few sets in Train and the muscles you work will light up here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklySummaryStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MuscleBalanceRadarChart(
    axes: List<MuscleBalanceAxis>,
    accentColor: Color
) {
    if (axes.size < 3) return
    val density = LocalDensity.current
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val prevColor = Color(0xFF94A3B8)

    val labelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 11.5.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = (size.minDimension / 2f) - 30.dp.toPx()
        val count = axes.size
        val stepAngle = (2.0 * PI) / count

        fun vertexFor(index: Int, frac: Float): Offset {
            val angle = -PI / 2.0 + index * stepAngle
            val r = maxR * frac.coerceIn(0.05f, 1f)
            return Offset(
                x = cx + (cos(angle) * r).toFloat(),
                y = cy + (sin(angle) * r).toFloat()
            )
        }

        // Subtle hexagonal guide rings & radial spokes
        listOf(0.33f, 0.66f, 1.0f).forEach { ringFrac ->
            val path = Path().apply {
                for (i in 0 until count) {
                    val pt = vertexFor(i, ringFrac)
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(path = path, color = ringColor, style = Stroke(width = 0.9.dp.toPx()))
        }

        for (i in 0 until count) {
            val outer = vertexFor(i, 1f)
            drawLine(color = ringColor, start = Offset(cx, cy), end = outer, strokeWidth = 0.8.dp.toPx())
            val labelR = maxR + 17.dp.toPx()
            val angle = -PI / 2.0 + i * stepAngle
            val lx = cx + (cos(angle) * labelR).toFloat()
            val ly = cy + (sin(angle) * labelR).toFloat() + 4.dp.toPx()
            drawContext.canvas.nativeCanvas.drawText(axes[i].label, lx, ly, labelPaint)
        }

        // Previous 30d dashed polygon
        if (axes.any { it.previousScore > 0.02f }) {
            val prevPath = Path().apply {
                for (i in 0 until count) {
                    val pt = vertexFor(i, axes[i].previousScore.coerceAtLeast(0.10f))
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
                close()
            }
            drawPath(
                path = prevPath,
                color = prevColor.copy(alpha = 0.8f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
            )
        }

        // Current 30d filled polygon + solid accent outline + vertex dots
        val currentPoints = axes.mapIndexed { idx, axis ->
            vertexFor(idx, axis.currentScore.coerceAtLeast(0.14f))
        }
        val currPath = Path().apply {
            currentPoints.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
            close()
        }
        val hasCurrentData = axes.any { it.currentScore > 0.02f }
        drawPath(
            path = currPath,
            color = accentColor.copy(alpha = if (hasCurrentData) 0.24f else 0.08f)
        )
        drawPath(
            path = currPath,
            color = accentColor.copy(alpha = if (hasCurrentData) 1f else 0.35f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (hasCurrentData) {
            currentPoints.forEach { pt ->
                drawCircle(color = accentColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
    }
}

/** Weekly shading: 12+ working sets is fully lit; a light touch still shows. */
private fun weeklyMuscleIntensity(summary: WeeklyMuscleMapSummary): Map<MuscleGroup, Float> {
    val sets = summary.setsByMuscle
    if (sets.isEmpty()) return summary.stimulusByMuscle
    val fullBody = sets[MuscleGroup.FULL_BODY] ?: 0
    return AnatomyArt.MappedGroups.associateWith { group ->
        val count = (sets[group] ?: 0) + (fullBody * 0.5f).toInt()
        if (count <= 0) 0f else (count / FULL_WEEK_SETS).coerceIn(0.15f, 1f)
    }.filterValues { it > 0f }
}

private const val FULL_WEEK_SETS = 12f

@Composable
private fun MuscleSetsLegend(accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "0 sets",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            accentColor.copy(alpha = 0.45f),
                            accentColor
                        )
                    )
                )
        )
        Text(
            text = "12+ sets",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MuscleWeekDetail(
    muscle: MuscleGroup,
    sets: Int,
    exercises: List<String>,
    accentColor: Color
) {
    Surface(
        shape = SculptShapes.CardRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = muscle.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (sets == 1) "1 set" else "$sets sets",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (sets > 0) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = when {
                    sets == 0 -> "Not trained in the last 7 days."
                    sets < 10 -> "Building up. Around 10 to 20 hard sets a week is a common target for growth."
                    sets <= 20 -> "Right in the usual growth range for a week."
                    else -> "A big week for this muscle. Recovery matters as much as the next set."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (exercises.isNotEmpty()) {
                Text(
                    text = exercises.take(5).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
            }
        }
    }
}
