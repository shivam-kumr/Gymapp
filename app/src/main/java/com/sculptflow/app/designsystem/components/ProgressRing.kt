package com.sculptflow.app.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.RollingNumericContent
import com.sculptflow.app.designsystem.theme.SculptMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fittr-inspired fine-tick radial progress gauge (`02_my_health.png` / `34_light_my_plan.png`)
 * combining crisp outer track progress with an architectural hairline inner tick ring.
 */
@Composable
fun AnimatedWorkoutProgressRing(
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 8.dp,
    showDoneLabel: Boolean = true
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current

    val isDone = total > 0 && completed >= total
    val targetFraction = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction * 260f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
        label = "ringSweep"
    )

    val closureScale = remember { Animatable(1f) }

    LaunchedEffect(isDone) {
        if (isDone && !reducedMotion) {
            closureScale.snapTo(1f)
            closureScale.animateTo(1.06f, SculptMotion.bouncySpring())
            closureScale.animateTo(1f, SculptMotion.gentleSpring())
        } else {
            closureScale.snapTo(1f)
        }
    }

    val trackColor = if (darkTheme) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val tickColor = if (darkTheme) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.20f)
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = closureScale.value
                scaleY = closureScale.value
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.65f
            val arcSize = androidx.compose.ui.geometry.Size(
                width = this.size.width - inset * 2f,
                height = this.size.height - inset * 2f
            )
            val arcTopLeft = Offset(inset, inset)
            val startDeg = 140f
            val fullSweepDeg = 260f

            // Inner Fittr hairline tick marks (kept on larger rings so compact rings stay crisp).
            if (showDoneLabel) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val tickOuterR = (this.size.width / 2f) - strokePx * 1.35f
                val tickInnerR = tickOuterR - 3.dp.toPx()
                val tickCount = 36
                for (i in 0..tickCount) {
                    val frac = i.toFloat() / tickCount.toFloat()
                    val deg = startDeg + frac * fullSweepDeg
                    val rad = Math.toRadians(deg.toDouble())
                    val active = animatedSweep >= (frac * fullSweepDeg) && animatedSweep > 1f
                    drawLine(
                        color = if (active) accent.primary.copy(alpha = 0.72f) else tickColor,
                        start = Offset(
                            cx + (cos(rad) * tickInnerR).toFloat(),
                            cy + (sin(rad) * tickInnerR).toFloat()
                        ),
                        end = Offset(
                            cx + (cos(rad) * tickOuterR).toFloat(),
                            cy + (sin(rad) * tickOuterR).toFloat()
                        ),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            drawArc(
                color = trackColor,
                startAngle = startDeg,
                sweepAngle = fullSweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0.5f) {
                drawArc(
                    color = accent.primary,
                    startAngle = startDeg,
                    sweepAngle = animatedSweep.coerceIn(0f, fullSweepDeg),
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RollingNumericContent(
                targetState = completed,
                label = "ringCompletedCount",
                ascendingByComparison = { old, new -> new >= old }
            ) { value ->
                Text(
                    text = "$value/$total",
                    style = if (showDoneLabel) {
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        )
                    } else {
                        MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (showDoneLabel) {
                Text(
                    text = "DONE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        letterSpacing = 0.1.sp,
                        lineHeight = 10.sp
                    ),
                    color = accent.text,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
