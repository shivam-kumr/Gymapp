package com.sculptflow.app.presentation.progress

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.domain.model.BodyMetricPoint
import com.sculptflow.domain.model.CycleEnergyTag
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun ScrubbableBezierMetricChart(
    points: List<BodyMetricPoint>,
    movingAvgPoints: List<BodyMetricPoint>,
    cycleTagsByDate: Map<String, CycleEnergyTag>,
    goalCanonical: Double?,
    convertToDisplay: (Double) -> Double,
    formatDisplay: (Double) -> String,
    unitStr: String,
    accentColor: Color,
    darkTheme: Boolean,
    scrubbedIndex: Int?,
    onScrubIndexChange: (Int?) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val drawProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(points, goalCanonical, reducedMotion) {
        if (reducedMotion) {
            drawProgress.snapTo(1f)
        } else {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }

    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val labelArgb = if (darkTheme) {
        MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    } else {
        Color(0xFF4F5A6E).toArgb()
    }
    val tooltipBgColor = if (darkTheme) SculptPalette.SurfaceMutedDark else SculptPalette.InkPrimaryLight
    val tooltipFgColor = Color.White
    val dotFillColor = if (darkTheme) SculptPalette.SurfaceDark else Color.White

    val axisLabelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.RIGHT
        }
    }
    val dateLabelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.CENTER
        }
    }
    val tooltipPaint = remember(tooltipFgColor, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tooltipFgColor.toArgb()
            textSize = with(density) { 11.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val displayValues = remember(points) { points.map { convertToDisplay(it.value) } }
    val goalDisplay = goalCanonical?.let(convertToDisplay)
    val allY = remember(displayValues, goalDisplay) {
        if (goalDisplay != null) displayValues + goalDisplay else displayValues
    }
    val rawMin = allY.minOrNull() ?: 0.0
    val rawMax = allY.maxOrNull() ?: 1.0
    val pad = ((rawMax - rawMin).coerceAtLeast(1.5)) * 0.18
    val minY = (rawMin - pad).coerceAtLeast(0.0)
    val maxY = rawMax + pad
    val spanY = (maxY - minY).coerceAtLeast(0.5)

    fun nearestIndexForX(touchX: Float, leftPad: Float, chartWidth: Float): Int {
        if (points.size <= 1) return 0
        val fraction = ((touchX - leftPad) / chartWidth.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .pointerInput(points) {
                val leftPad = 38.dp.toPx()
                val rightPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                detectTapGestures(
                    onTap = { pos ->
                        val idx = nearestIndexForX(pos.x, leftPad, chartW)
                        onScrubIndexChange(if (scrubbedIndex == idx) null else idx)
                    }
                )
            }
            .pointerInput(points) {
                val leftPad = 38.dp.toPx()
                val rightPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                // Sideways only, so scrolling the page over the chart still scrolls the page.
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        onScrubIndexChange(nearestIndexForX(offset.x, leftPad, chartW))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onScrubIndexChange(nearestIndexForX(change.position.x, leftPad, chartW))
                    },
                    onDragEnd = { onScrubIndexChange(null) },
                    onDragCancel = { onScrubIndexChange(null) }
                )
            }
    ) {
        val leftPad = 38.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 30.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        fun yForVal(v: Double): Float {
            val frac = ((v - minY) / spanY).toFloat().coerceIn(0f, 1f)
            return topPad + chartH - (frac * chartH)
        }

        // 3 clean horizontal gridlines with Y labels
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = topPad + chartH - frac * chartH
            val valAtLine = minY + frac * spanY
            drawLine(
                color = axisColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx()
            )
            val txt = if (abs(valAtLine - valAtLine.roundToInt()) < 0.05) {
                valAtLine.roundToInt().toString()
            } else {
                "%.1f".format(valAtLine)
            }
            drawContext.canvas.nativeCanvas.drawText(
                txt,
                leftPad - 6.dp.toPx(),
                y + 3.5.dp.toPx(),
                axisLabelPaint
            )
        }

        // HealthifyMe-style shaded target zone band (±3.5% around target goal)
        goalDisplay?.let { g ->
            val bandTop = yForVal(g * 1.035).coerceIn(topPad, topPad + chartH)
            val bandBottom = yForVal(g * 0.965).coerceIn(topPad, topPad + chartH)
            if (bandBottom > bandTop + 2f) {
                drawRect(
                    color = SculptPalette.SuccessGreen.copy(alpha = if (darkTheme) 0.12f else 0.09f),
                    topLeft = Offset(leftPad, bandTop),
                    size = Size(chartW, bandBottom - bandTop)
                )
            }
        }

        // Dashed Target Goal Line
        goalDisplay?.let { g ->
            val gy = yForVal(g)
            drawLine(
                color = SculptPalette.CardioPrimary,
                start = Offset(leftPad, gy),
                end = Offset(size.width - rightPad, gy),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }

        // Compute XY coordinates
        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (idx.toFloat() / (points.size - 1)) * chartW
            }
            Offset(x, yForVal(convertToDisplay(pt.value)))
        }

        if (coords.size >= 2) {
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, topPad + chartH)
                lineTo(coords.first().x, topPad + chartH)
                close()
            }

            clipRect(right = leftPad + chartW * drawProgress.value + 16.dp.toPx()) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            accentColor.copy(alpha = 0.02f)
                        ),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Dashed 7-day rolling moving-average trend line
                if (movingAvgPoints.size == coords.size && movingAvgPoints.size >= 2) {
                    val avgCoords = movingAvgPoints.mapIndexed { idx, pt ->
                        Offset(coords[idx].x, yForVal(convertToDisplay(pt.value)))
                    }
                    val avgPath = Path().apply {
                        moveTo(avgCoords.first().x, avgCoords.first().y)
                        for (i in 0 until avgCoords.lastIndex) {
                            val p0 = avgCoords[i]
                            val p1 = avgCoords[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    drawPath(
                        path = avgPath,
                        color = SculptPalette.InfoBlue,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    )
                }
            }
        }

        // X-axis boundary dates (first & last), clamped cleanly to chart bounds with no overlap.
        if (coords.isNotEmpty()) {
            val firstTxt = formatCompactAxisDate(points.first().dateIso)
            val firstHalf = dateLabelPaint.measureText(firstTxt) / 2f
            val firstX = coords.first().x.coerceIn(leftPad + firstHalf, (size.width - rightPad - firstHalf).coerceAtLeast(leftPad + firstHalf))
            drawContext.canvas.nativeCanvas.drawText(
                firstTxt,
                firstX,
                size.height - 4.dp.toPx(),
                dateLabelPaint
            )
            if (points.size > 1) {
                val lastTxt = formatCompactAxisDate(points.last().dateIso)
                val lastHalf = dateLabelPaint.measureText(lastTxt) / 2f
                val lastX = coords.last().x.coerceIn(leftPad + lastHalf, (size.width - rightPad - lastHalf).coerceAtLeast(leftPad + lastHalf))
                if (lastX - lastHalf >= firstX + firstHalf + 8.dp.toPx()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        lastTxt,
                        lastX,
                        size.height - 4.dp.toPx(),
                        dateLabelPaint
                    )
                }
            }
        }

        // Point nodes & active scrub crosshair + marker tooltip
        val activeIdx = scrubbedIndex?.coerceIn(0, coords.lastIndex)
        coords.forEachIndexed { idx, pt ->
            val pointReveal = (idx.toFloat() / coords.lastIndex.coerceAtLeast(1))
            if (drawProgress.value >= pointReveal - 0.06f) {
                val isActive = idx == activeIdx
                if (isActive) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.55f),
                        start = Offset(pt.x, topPad),
                        end = Offset(pt.x, topPad + chartH),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.24f),
                        radius = 11.dp.toPx(),
                        center = pt
                    )
                }
                if (cycleTagsByDate.containsKey(points[idx].dateIso)) {
                    drawCircle(
                        color = SculptPalette.GluteRose.copy(alpha = 0.35f),
                        radius = 8.5.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = accentColor,
                    radius = if (isActive) 5.5.dp.toPx() else if (coords.size <= 14) 4.dp.toPx() else 2.8.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotFillColor,
                    radius = if (isActive) 2.6.dp.toPx() else if (coords.size <= 14) 1.8.dp.toPx() else 1.2.dp.toPx(),
                    center = pt
                )
            }
        }

        // Floating InsightsMarkerView Pill Tooltip above scrubbed point
        if (activeIdx != null) {
            val activeCoord = coords[activeIdx]
            val activeData = points[activeIdx]
            val cycleSuffix = cycleTagsByDate[activeData.dateIso]?.let { " · ${it.label}" }.orEmpty()
            val label = "${formatDisplay(activeData.value)} $unitStr · ${formatCompactAxisDate(activeData.dateIso)}$cycleSuffix"
            val pillW = (tooltipPaint.measureText(label) + 20.dp.toPx()).coerceAtLeast(72.dp.toPx())
            val pillH = 22.dp.toPx()
            val clampedLeft = (activeCoord.x - pillW / 2f)
                .coerceIn(leftPad, (size.width - rightPad - pillW).coerceAtLeast(leftPad))
            val pillTop = (activeCoord.y - pillH - 12.dp.toPx()).coerceAtLeast(2.dp.toPx())

            drawRoundRect(
                color = tooltipBgColor,
                topLeft = Offset(clampedLeft, pillTop),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
            drawContext.canvas.nativeCanvas.drawText(
                label,
                clampedLeft + pillW / 2f,
                pillTop + pillH / 2f + 4.dp.toPx(),
                tooltipPaint
            )
        }
    }
}
