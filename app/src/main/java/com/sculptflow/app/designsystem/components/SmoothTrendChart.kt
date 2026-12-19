package com.sculptflow.app.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptPalette

/** One point of a trend line. [secondary] draws as a quieter dashed companion line. */
data class TrendPoint(
    val label: String,
    val value: Double,
    val secondary: Double? = null,
    val isHighlight: Boolean = false,
    val detail: String = ""
)

/**
 * The app's single line-chart style: a smooth (monotone, never overshooting) curve with a soft
 * fade fill, optional dashed companion line, gold markers on highlighted points (personal
 * records) and press-and-drag scrubbing with a readout above the chart. Used for strength
 * progress so every trend in the app reads the same way.
 */
@Composable
fun SmoothTrendChart(
    points: List<TrendPoint>,
    formatValue: (Double) -> String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 170.dp,
    lineColor: Color = LocalSplitAccent.current.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    highlightColor: Color = SculptPalette.CardioPrimary
) {
    if (points.size < 2) return
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
    val reveal = remember(points) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(points) {
        if (!reducedMotion) reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    val allValues = points.map { it.value } + points.mapNotNull { it.secondary }
    val rawMin = allValues.min()
    val rawMax = allValues.max()
    val pad = (rawMax - rawMin).coerceAtLeast(rawMax * 0.08).coerceAtLeast(1.0) * 0.18
    val minV = (rawMin - pad).coerceAtLeast(0.0)
    val maxV = rawMax + pad
    val span = (maxV - minV).coerceAtLeast(0.001)

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val surface = MaterialTheme.colorScheme.surface
    val selected = points[selectedIndex.coerceIn(0, points.lastIndex)]

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = formatValue(selected.value),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(modifier = Modifier.padding(bottom = 3.dp)) {
                Text(
                    text = selected.label + if (selected.isHighlight) "  ·  PR" else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (selected.isHighlight) highlightColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selected.detail.isNotBlank()) {
                    Text(
                        text = selected.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        fun indexAt(x: Float): Int {
                            val left = 8.dp.toPx()
                            val w = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                            val f = ((x - left) / w).coerceIn(0f, 1f)
                            return (f * points.lastIndex + 0.5f).toInt().coerceIn(0, points.lastIndex)
                        }
                        detectTapGestures { offset -> selectedIndex = indexAt(offset.x) }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            val left = 8.dp.toPx()
                            val w = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                            val f = ((change.position.x - left) / w).coerceIn(0f, 1f)
                            val idx = (f * points.lastIndex + 0.5f).toInt().coerceIn(0, points.lastIndex)
                            if (idx != selectedIndex) {
                                selectedIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
            ) {
                val left = 8.dp.toPx()
                val right = 8.dp.toPx()
                val top = 10.dp.toPx()
                val bottom = 10.dp.toPx()
                val w = (size.width - left - right).coerceAtLeast(1f)
                val h = (size.height - top - bottom).coerceAtLeast(1f)

                fun xAt(i: Int) = left + w * i / points.lastIndex.toFloat()
                fun yAt(v: Double) = top + h - (((v - minV) / span).toFloat().coerceIn(0f, 1f) * h)

                listOf(0f, 0.5f, 1f).forEach { f ->
                    val y = top + h * f
                    drawLine(
                        color = gridColor,
                        start = Offset(left, y),
                        end = Offset(size.width - right, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx()))
                    )
                }

                val primary = points.indices.map { Offset(xAt(it), yAt(points[it].value)) }
                val line = monotonePath(primary)

                clipRect(right = left + w * reveal.value + right) {
                    val fill = monotonePath(primary).apply {
                        lineTo(primary.last().x, top + h)
                        lineTo(primary.first().x, top + h)
                        close()
                    }
                    drawPath(
                        fill,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.26f), lineColor.copy(alpha = 0f)),
                            startY = top,
                            endY = top + h
                        )
                    )

                    val secondaryPts = points.indices.mapNotNull { i ->
                        points[i].secondary?.let { Offset(xAt(i), yAt(it)) }
                    }
                    if (secondaryPts.size >= 2) {
                        drawPath(
                            monotonePath(secondaryPts),
                            color = secondaryColor.copy(alpha = 0.7f),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                            )
                        )
                    }

                    drawPath(
                        line,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    points.forEachIndexed { i, p ->
                        if (p.isHighlight) {
                            drawCircle(surface, radius = 7.dp.toPx(), center = primary[i])
                            drawCircle(highlightColor, radius = 5.dp.toPx(), center = primary[i])
                        }
                    }
                }

                val sel = primary[selectedIndex.coerceIn(0, primary.lastIndex)]
                drawLine(
                    color = lineColor.copy(alpha = 0.35f),
                    start = Offset(sel.x, top),
                    end = Offset(sel.x, top + h),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawCircle(surface, radius = 7.dp.toPx(), center = sel)
                drawCircle(lineColor, radius = 5.dp.toPx(), center = sel)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Fritsch–Carlson monotone cubic: smooth like a spline, but never dips below or above the real
 * values between two points, so a chart never invents a drop that did not happen.
 */
private fun monotonePath(pts: List<Offset>): Path {
    val path = Path()
    if (pts.isEmpty()) return path
    path.moveTo(pts[0].x, pts[0].y)
    if (pts.size == 1) return path
    val n = pts.size
    val dx = FloatArray(n - 1) { pts[it + 1].x - pts[it].x }
    val slope = FloatArray(n - 1) { i -> if (dx[i] == 0f) 0f else (pts[i + 1].y - pts[i].y) / dx[i] }
    val tangent = FloatArray(n)
    tangent[0] = slope[0]
    tangent[n - 1] = slope[n - 2]
    for (i in 1 until n - 1) {
        tangent[i] = if (slope[i - 1] * slope[i] <= 0f) 0f else (slope[i - 1] + slope[i]) / 2f
    }
    for (i in 0 until n - 1) {
        if (slope[i] == 0f) {
            tangent[i] = 0f
            tangent[i + 1] = 0f
        } else {
            val a = tangent[i] / slope[i]
            val b = tangent[i + 1] / slope[i]
            val s = a * a + b * b
            if (s > 9f) {
                val t = 3f / kotlin.math.sqrt(s)
                tangent[i] = t * a * slope[i]
                tangent[i + 1] = t * b * slope[i]
            }
        }
    }
    for (i in 0 until n - 1) {
        val third = dx[i] / 3f
        path.cubicTo(
            pts[i].x + third, pts[i].y + tangent[i] * third,
            pts[i + 1].x - third, pts[i + 1].y - tangent[i + 1] * third,
            pts[i + 1].x, pts[i + 1].y
        )
    }
    return path
}
