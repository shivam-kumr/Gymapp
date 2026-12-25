package com.sculptflow.app.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.domain.model.LengthUnit
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * An open ruler that runs edge to edge on the page, with no card around it: the big number sits
 * on top, a fixed coral pointer marks the middle, and the ruler slides under it. A flick glides and
 * lands on a whole step with a soft tick; the numbers under the ticks are always readable, because
 * the pointer stops above them.
 *
 * Steps are counted from 0 to [stepCount]; the caller turns a step into her value.
 */
@Composable
internal fun OpenScaleRuler(
    stepCount: Int,
    selectedStep: Int,
    onStepChange: (Int) -> Unit,
    readout: String,
    unit: String,
    labelFor: (Int) -> String?,
    isMajor: (Int) -> Boolean,
    isMid: (Int) -> Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    accentColor: Color = DisheBrand.Coral,
    tickColor: Color = DisheBrand.Sand,
    readoutColor: Color = DisheBrand.Sand,
    unitColor: Color = DisheBrand.Stone
) {
    val playTick = rememberScaleTick()
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Float>()
    val density = LocalDensity.current
    val pxPerStep = with(density) { 11.dp.toPx() }
    val measurer = rememberTextMeasurer()
    val labelStyle = remember(tickColor) {
        TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = tickColor)
    }

    val offset = remember { Animatable(selectedStep.coerceIn(0, stepCount).toFloat()) }
    var moving by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onStepChange)

    // A value set from outside (a unit switch, a default) moves the ruler there.
    LaunchedEffect(selectedStep, stepCount) {
        val target = selectedStep.coerceIn(0, stepCount).toFloat()
        if (!moving && abs(offset.value - target) > 0.01f) {
            if (reducedMotion) offset.snapTo(target) else offset.animateTo(target, tween(220, easing = FastOutSlowInEasing))
        }
    }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = readout,
                style = TextStyle(
                    fontFamily = DisheBrand.Sora,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 56.sp,
                    lineHeight = 60.sp,
                    fontFeatureSettings = "tnum",
                    color = readoutColor
                )
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = unitColor),
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(top = 8.dp)
                .semantics {
                    this.contentDescription = contentDescription
                    stateDescription = "$readout $unit".trim()
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = selectedStep.toFloat(),
                        range = 0f..stepCount.toFloat(),
                        steps = (stepCount - 1).coerceAtLeast(0)
                    )
                    setProgress { target ->
                        latestOnChange(target.roundToInt().coerceIn(0, stepCount))
                        true
                    }
                }
                .pointerInput(stepCount, pxPerStep) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        moving = true
                        val tracker = VelocityTracker()
                        var position = offset.value
                        var lastTick = position.roundToInt()
                        try {
                            horizontalDrag(down.id) { change ->
                                val dx = change.positionChange().x
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                // Dragging left brings bigger numbers to the pointer.
                                position = (position - dx / pxPerStep).coerceIn(0f, stepCount.toFloat())
                                val snapTo = position
                                scope.launch { offset.snapTo(snapTo) }
                                val tick = position.roundToInt()
                                if (tick != lastTick) {
                                    lastTick = tick
                                    playTick()
                                    latestOnChange(tick)
                                }
                            }
                            val velocity = -tracker.calculateVelocity().x
                            scope.launch {
                                try {
                                    val start = position
                                    val rest = if (!reducedMotion && abs(velocity) > MIN_FLING_PX_PER_SEC) {
                                        flingRestTick(decay, start, velocity, pxPerStep, stepCount)
                                    } else {
                                        start.roundToInt().coerceIn(0, stepCount)
                                    }
                                    if (reducedMotion) {
                                        offset.snapTo(rest.toFloat())
                                    } else {
                                        var prev = start.roundToInt()
                                        offset.animateTo(
                                            rest.toFloat(),
                                            tween(glideDurationMs(abs(rest - start)), easing = GlideEasing)
                                        ) {
                                            val tick = value.roundToInt().coerceIn(0, stepCount)
                                            if (tick != prev) {
                                                prev = tick
                                                playTick()
                                                latestOnChange(tick)
                                            }
                                        }
                                    }
                                    latestOnChange(rest)
                                } finally {
                                    moving = false
                                }
                            }
                        } catch (cancelled: Exception) {
                            moving = false
                            throw cancelled
                        }
                    }
                }
        ) {
            val cx = size.width / 2f
            val current = offset.value
            val halfSpan = cx / pxPerStep + 2f
            val first = floor(current - halfSpan).toInt().coerceAtLeast(0)
            val last = ceil(current + halfSpan).toInt().coerceAtMost(stepCount)
            val minor = 14.dp.toPx()
            val mid = 22.dp.toPx()
            val major = 32.dp.toPx()
            val labelTop = 42.dp.toPx()
            for (i in first..last) {
                val x = cx + (i - current) * pxPerStep
                // Ticks fade towards the screen edges; everything near the pointer stays crisp.
                val edge = (abs(x - cx) / cx).coerceIn(0f, 1f)
                val alpha = (1f - edge * edge * 0.85f).coerceIn(0.15f, 1f)
                val length = when {
                    isMajor(i) -> major
                    isMid(i) -> mid
                    else -> minor
                }
                drawLine(
                    color = tickColor.copy(alpha = alpha * if (isMajor(i)) 0.95f else 0.5f),
                    start = Offset(x, 0f),
                    end = Offset(x, length),
                    strokeWidth = (if (isMajor(i)) 2.dp else 1.2.dp).toPx(),
                    cap = StrokeCap.Round
                )
                labelFor(i)?.let { text ->
                    val layout = measurer.measure(text, labelStyle)
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(x - layout.size.width / 2f, labelTop),
                        alpha = alpha
                    )
                }
            }
            // The pointer: a coral line with a dot on top, ending above the numbers.
            drawLine(
                color = accentColor,
                start = Offset(cx, 0f),
                end = Offset(cx, major + 4.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = Offset(cx, 0f))
        }
    }
}

/**
 * Height on an open ruler: whole cm (labels every 10 cm), or whole inches when she uses ft · in
 * (labels on each foot and half foot). Always saves cm.
 */
@Composable
fun OpenHeightRuler(
    heightCm: Double,
    inFeetInches: Boolean,
    onHeightCmChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    minCm: Double = 120.0,
    maxCm: Double = 220.0,
    accentColor: Color = DisheBrand.Coral,
    tickColor: Color = DisheBrand.Sand,
    readoutColor: Color = DisheBrand.Sand,
    unitColor: Color = DisheBrand.Stone
) {
    if (inFeetInches) {
        val minIn = ceil(minCm / LengthUnit.INCH_TO_CM).toInt()
        val maxIn = floor(maxCm / LengthUnit.INCH_TO_CM).toInt()
        val inches = (heightCm / LengthUnit.INCH_TO_CM).roundToInt().coerceIn(minIn, maxIn)
        OpenScaleRuler(
            stepCount = maxIn - minIn,
            selectedStep = inches - minIn,
            onStepChange = { step ->
                val total = minIn + step
                onHeightCmChange(LengthUnit.feetInchesToCm(total / 12, total % 12))
            },
            readout = "${inches / 12}'${inches % 12}\"",
            unit = "",
            labelFor = { step ->
                val total = minIn + step
                when (total % 12) {
                    0 -> "${total / 12}'"
                    6 -> "${total / 12}'6\""
                    else -> null
                }
            },
            isMajor = { (minIn + it) % 6 == 0 },
            isMid = { (minIn + it) % 3 == 0 },
            contentDescription = "Height",
            modifier = modifier,
            accentColor = accentColor,
            tickColor = tickColor,
            readoutColor = readoutColor,
            unitColor = unitColor
        )
    } else {
        val min = minCm.roundToInt()
        val max = maxCm.roundToInt()
        val cm = heightCm.roundToInt().coerceIn(min, max)
        OpenScaleRuler(
            stepCount = max - min,
            selectedStep = cm - min,
            onStepChange = { step -> onHeightCmChange((min + step).toDouble()) },
            readout = "$cm",
            unit = "cm",
            labelFor = { step -> (min + step).takeIf { it % 10 == 0 }?.toString() },
            isMajor = { (min + it) % 10 == 0 },
            isMid = { (min + it) % 5 == 0 },
            contentDescription = "Height",
            modifier = modifier,
            accentColor = accentColor,
            tickColor = tickColor,
            readoutColor = readoutColor,
            unitColor = unitColor
        )
    }
}
