package com.sculptflow.app.presentation.progress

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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.MuscleBalanceAxis
import com.sculptflow.domain.model.MuscleGroup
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
                        text = "This Week",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last 7 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            day.isRestDay -> Color(0xFF818CF8).copy(alpha = 0.22f)
                            day.isStreakFrozen -> Color(0xFF38BDF8).copy(alpha = 0.22f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.55f else 0.72f)
                        }
                        val numColor = when {
                            day.hasWorkout -> Color.White
                            day.isRestDay -> Color(0xFF818CF8)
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
                                color = if (day.isToday) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(boxBg)
                                    .then(
                                        if (day.isToday && !day.hasWorkout) {
                                            Modifier.border(
                                                1.3.dp,
                                                accentColor,
                                                RoundedCornerShape(10.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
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
                        value = if (summary.weekVolumeKg >= 1000.0) {
                            "%.1fk kg".format(summary.weekVolumeKg / 1000.0)
                        } else {
                            "${summary.weekVolumeKg.roundToInt()} kg"
                        },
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
                    Text(
                        text = "Muscle Stimulus",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LegendDotLabel(color = accentColor, label = "7d Worked")
                        LegendDotLabel(
                            color = MaterialTheme.colorScheme.outline,
                            label = "Rested"
                        )
                    }
                }

                FrontBackMuscleSilhouettes(
                    stimulusByMuscle = summary.stimulusByMuscle,
                    accentColor = accentColor,
                    darkTheme = darkTheme
                )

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
                        text = "Muscle Balance",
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
                        text = "Log sets in Train to illuminate targeted muscle groups",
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
private fun FrontBackMuscleSilhouettes(
    stimulusByMuscle: Map<MuscleGroup, Float>,
    accentColor: Color,
    darkTheme: Boolean
) {
    val idleFill = if (darkTheme) Color(0xFF232833) else Color(0xFFE7EBF2)
    val bodyStroke = MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)

    fun colorFor(group: MuscleGroup): Color {
        val fullBodyScore = (stimulusByMuscle[MuscleGroup.FULL_BODY] ?: 0f) * 0.72f
        val score = maxOf(stimulusByMuscle[group]?.coerceIn(0f, 1f) ?: 0f, fullBodyScore)
        return if (score <= 0.02f) {
            idleFill
        } else {
            accentColor.copy(alpha = (0.30f + 0.65f * score).coerceIn(0.3f, 0.95f))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // FRONT VIEW
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                val cx = size.width / 2f
                val h = size.height
                val outlineW = 1.1.dp.toPx()

                // Head & neck collar
                val headR = h * 0.062f
                val headY = headR + 4.dp.toPx()
                drawCircle(color = idleFill, radius = headR, center = Offset(cx, headY))
                drawCircle(color = bodyStroke, radius = headR, center = Offset(cx, headY), style = Stroke(outlineW))

                val shoulderY = headY + headR + h * 0.045f
                val chestColor = colorFor(MuscleGroup.CHEST)
                val shoulderColor = colorFor(MuscleGroup.SHOULDERS)
                val bicepColor = colorFor(MuscleGroup.BICEPS)
                val coreColor = colorFor(MuscleGroup.ABS_CORE)
                val forearmColor = colorFor(MuscleGroup.FOREARMS)
                val quadColor = colorFor(MuscleGroup.QUADS)

                // Shoulders (sculpted capped deltoids)
                val chestTopY = shoulderY + h * 0.01f
                val chestBotY = shoulderY + h * 0.125f
                val chestW = h * 0.21f
                listOf(-1f, 1f).forEach { dir ->
                    val shCx = cx + dir * (chestW * 0.56f)
                    drawTaperedMuscle(
                        topCenter = Offset(shCx - dir * 3.dp.toPx(), shoulderY),
                        bottomCenter = Offset(shCx + dir * 2.dp.toPx(), shoulderY + h * 0.092f),
                        topHalfW = h * 0.036f,
                        midHalfW = h * 0.048f,
                        botHalfW = h * 0.026f,
                        fill = shoulderColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                    // Sculpted Left / Right Pectoral halves
                    drawPecHalf(
                        cx = cx,
                        dir = dir,
                        topY = chestTopY,
                        botY = chestBotY,
                        halfW = chestW * 0.49f,
                        fill = chestColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }

                // Tapered Athletic Midriff / Core V-taper
                val coreTop = chestBotY + 3.dp.toPx()
                val coreBot = coreTop + h * 0.165f
                drawTaperedMuscle(
                    topCenter = Offset(cx, coreTop),
                    bottomCenter = Offset(cx, coreBot),
                    topHalfW = chestW * 0.42f,
                    midHalfW = chestW * 0.34f,
                    botHalfW = chestW * 0.43f,
                    fill = coreColor,
                    stroke = bodyStroke,
                    strokeW = outlineW
                )

                // Tapered Biceps + Forearms
                val armTopY = shoulderY + h * 0.095f
                val armMidY = armTopY + h * 0.132f
                val armBotY = armMidY + h * 0.125f
                listOf(-1f, 1f).forEach { dir ->
                    val upperCx = cx + dir * (chestW * 0.62f)
                    val foreCx = cx + dir * (chestW * 0.68f)
                    drawTaperedMuscle(
                        topCenter = Offset(upperCx, armTopY),
                        bottomCenter = Offset(upperCx + dir * 2.dp.toPx(), armMidY),
                        topHalfW = h * 0.028f,
                        midHalfW = h * 0.034f,
                        botHalfW = h * 0.022f,
                        fill = bicepColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                    drawTaperedMuscle(
                        topCenter = Offset(foreCx, armMidY + 2.dp.toPx()),
                        bottomCenter = Offset(foreCx + dir * 3.dp.toPx(), armBotY),
                        topHalfW = h * 0.025f,
                        midHalfW = h * 0.027f,
                        botHalfW = h * 0.014f,
                        fill = forearmColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }

                // Contoured Athletic Quads & Shins
                val legTop = coreBot + 3.dp.toPx()
                val legMid = legTop + h * 0.215f
                val legBot = legMid + h * 0.175f
                listOf(-1f, 1f).forEach { dir ->
                    val quadCx = cx + dir * (h * 0.056f)
                    val shinCx = cx + dir * (h * 0.050f)
                    drawTaperedMuscle(
                        topCenter = Offset(quadCx, legTop),
                        bottomCenter = Offset(shinCx, legMid),
                        topHalfW = h * 0.046f,
                        midHalfW = h * 0.050f,
                        botHalfW = h * 0.030f,
                        fill = quadColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                    drawTaperedMuscle(
                        topCenter = Offset(shinCx, legMid + 3.dp.toPx()),
                        bottomCenter = Offset(shinCx, legBot),
                        topHalfW = h * 0.028f,
                        midHalfW = h * 0.032f,
                        botHalfW = h * 0.017f,
                        fill = idleFill,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }
            }
            Text(
                text = "Front",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // BACK VIEW
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                val cx = size.width / 2f
                val h = size.height
                val outlineW = 1.1.dp.toPx()

                val headR = h * 0.062f
                val headY = headR + 4.dp.toPx()
                drawCircle(color = idleFill, radius = headR, center = Offset(cx, headY))
                drawCircle(color = bodyStroke, radius = headR, center = Offset(cx, headY), style = Stroke(outlineW))

                val shoulderY = headY + headR + h * 0.045f
                val backColor = colorFor(MuscleGroup.BACK)
                val shoulderColor = colorFor(MuscleGroup.SHOULDERS)
                val tricepColor = colorFor(MuscleGroup.TRICEPS)
                val forearmBackColor = colorFor(MuscleGroup.FOREARMS)
                val gluteColor = colorFor(MuscleGroup.GLUTES)
                val hamColor = colorFor(MuscleGroup.HAMSTRINGS)
                val calfColor = colorFor(MuscleGroup.CALVES)

                // Rear deltoids & V-taper Lats/Upper Back
                val backW = h * 0.22f
                val backBotY = shoulderY + h * 0.21f
                listOf(-1f, 1f).forEach { dir ->
                    val shCx = cx + dir * (backW * 0.54f)
                    drawTaperedMuscle(
                        topCenter = Offset(shCx - dir * 3.dp.toPx(), shoulderY),
                        bottomCenter = Offset(shCx + dir * 2.dp.toPx(), shoulderY + h * 0.092f),
                        topHalfW = h * 0.036f,
                        midHalfW = h * 0.048f,
                        botHalfW = h * 0.026f,
                        fill = shoulderColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }

                drawTaperedMuscle(
                    topCenter = Offset(cx, shoulderY + 2.dp.toPx()),
                    bottomCenter = Offset(cx, backBotY),
                    topHalfW = backW * 0.50f,
                    midHalfW = backW * 0.45f,
                    botHalfW = backW * 0.34f,
                    fill = backColor,
                    stroke = bodyStroke,
                    strokeW = outlineW
                )

                // Twin Sculpted Glute curves
                val gluteTop = backBotY + 3.dp.toPx()
                val gluteBot = gluteTop + h * 0.115f
                listOf(-1f, 1f).forEach { dir ->
                    val gCx = cx + dir * (h * 0.048f)
                    drawTaperedMuscle(
                        topCenter = Offset(gCx, gluteTop),
                        bottomCenter = Offset(gCx + dir * 2.dp.toPx(), gluteBot),
                        topHalfW = h * 0.042f,
                        midHalfW = h * 0.052f,
                        botHalfW = h * 0.044f,
                        fill = gluteColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }

                // Triceps & Forearms
                val armTopY = shoulderY + h * 0.095f
                val armMidY = armTopY + h * 0.132f
                val armBotY = armMidY + h * 0.125f
                listOf(-1f, 1f).forEach { dir ->
                    val upperCx = cx + dir * (backW * 0.61f)
                    val foreCx = cx + dir * (backW * 0.66f)
                    drawTaperedMuscle(
                        topCenter = Offset(upperCx, armTopY),
                        bottomCenter = Offset(upperCx + dir * 2.dp.toPx(), armMidY),
                        topHalfW = h * 0.028f,
                        midHalfW = h * 0.034f,
                        botHalfW = h * 0.022f,
                        fill = tricepColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                    drawTaperedMuscle(
                        topCenter = Offset(foreCx, armMidY + 2.dp.toPx()),
                        bottomCenter = Offset(foreCx + dir * 3.dp.toPx(), armBotY),
                        topHalfW = h * 0.025f,
                        midHalfW = h * 0.027f,
                        botHalfW = h * 0.014f,
                        fill = forearmBackColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }

                // Hamstrings + Diamond Calves
                val legTop = gluteBot + 3.dp.toPx()
                val legMid = legTop + h * 0.185f
                val legBot = legMid + h * 0.165f
                listOf(-1f, 1f).forEach { dir ->
                    val hamCx = cx + dir * (h * 0.054f)
                    val calfCx = cx + dir * (h * 0.050f)
                    drawTaperedMuscle(
                        topCenter = Offset(hamCx, legTop),
                        bottomCenter = Offset(calfCx, legMid),
                        topHalfW = h * 0.044f,
                        midHalfW = h * 0.047f,
                        botHalfW = h * 0.029f,
                        fill = hamColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                    drawTaperedMuscle(
                        topCenter = Offset(calfCx, legMid + 3.dp.toPx()),
                        bottomCenter = Offset(calfCx, legBot),
                        topHalfW = h * 0.026f,
                        midHalfW = h * 0.038f,
                        botHalfW = h * 0.016f,
                        fill = calfColor,
                        stroke = bodyStroke,
                        strokeW = outlineW
                    )
                }
            }
            Text(
                text = "Back",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun DrawScope.drawTaperedMuscle(
    topCenter: Offset,
    bottomCenter: Offset,
    topHalfW: Float,
    midHalfW: Float,
    botHalfW: Float,
    fill: Color,
    stroke: Color,
    strokeW: Float
) {
    val midY = (topCenter.y + bottomCenter.y) / 2f
    val midX = (topCenter.x + bottomCenter.x) / 2f
    val path = Path().apply {
        moveTo(topCenter.x, topCenter.y)
        quadraticTo(
            topCenter.x + topHalfW,
            topCenter.y,
            midX + midHalfW,
            midY
        )
        quadraticTo(
            bottomCenter.x + botHalfW,
            bottomCenter.y,
            bottomCenter.x,
            bottomCenter.y
        )
        quadraticTo(
            bottomCenter.x - botHalfW,
            bottomCenter.y,
            midX - midHalfW,
            midY
        )
        quadraticTo(
            topCenter.x - topHalfW,
            topCenter.y,
            topCenter.x,
            topCenter.y
        )
        close()
    }
    drawPath(path = path, color = fill)
    drawPath(
        path = path,
        color = stroke,
        style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawPecHalf(
    cx: Float,
    dir: Float,
    topY: Float,
    botY: Float,
    halfW: Float,
    fill: Color,
    stroke: Color,
    strokeW: Float
) {
    val innerX = cx + dir * 2.dp.toPx()
    val outerX = cx + dir * halfW
    val path = Path().apply {
        moveTo(innerX, topY + (botY - topY) * 0.14f)
        quadraticTo((innerX + outerX) / 2f, topY, outerX, topY + (botY - topY) * 0.25f)
        quadraticTo(outerX - dir * halfW * 0.08f, botY, innerX + dir * halfW * 0.25f, botY)
        quadraticTo(innerX, botY - (botY - topY) * 0.12f, innerX, topY + (botY - topY) * 0.14f)
        close()
    }
    drawPath(path = path, color = fill)
    drawPath(
        path = path,
        color = stroke,
        style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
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
