package com.sculptflow.app.presentation.components

import com.sculptflow.app.designsystem.theme.SculptText
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import com.sculptflow.app.platform.TickSound
import com.sculptflow.app.designsystem.components.repeatingClickable
import android.os.SystemClock
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.BodyMeasurementGuideInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive curved ruler dial inspired by Fittr's WeightScale composable:
 * - Curved arc scale with 3-tier major/medium/minor ticks and centered numeric labels
 * - Inertial drag + spline fling decay + spring tick snapping + per-tick haptic feedback
 * - Optional Goal pin on the arc when a target value is set
 * - Flanking tactile Nudge buttons and tap-to-type exact decimal input fallback
 */
@Composable
fun CurvedMetricDialSlider(
    value: Double,
    onValueChange: (Double) -> Unit,
    minValue: Double,
    maxValue: Double,
    step: Double,
    unitLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    majorTickEverySteps: Int = 10,
    mediumTickEverySteps: Int = 5,
    goalValue: Double? = null,
    formattedReadout: String? = null,
    secondaryReadout: String? = null,
    allowManualTyping: Boolean = true
) {
    val playTick = rememberScaleTick()
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val totalSteps = remember(minValue, maxValue, step) {
        ((maxValue - minValue) / step).roundToInt().coerceAtLeast(1)
    }
    fun clampRoundValue(rawSteps: Double): Double {
        val clampedStep = rawSteps.roundToInt().coerceIn(0, totalSteps)
        val raw = minValue + clampedStep * step
        return ((raw * 100.0).roundToInt() / 100.0).coerceIn(minValue, maxValue)
    }

    val currentStepFromProp = remember(value, minValue, maxValue, step) {
        (((value - minValue) / step).toFloat()).coerceIn(0f, totalSteps.toFloat())
    }
    val animatedStep = remember { Animatable(currentStepFromProp) }
    var isDraggingOrFlinging by remember { mutableStateOf(false) }
    var isManualEditMode by remember { mutableStateOf(false) }
    var manualInput by remember(value) { mutableStateOf(formatDialDecimal(value, step)) }

    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestValue by rememberUpdatedState(value)

    LaunchedEffect(currentStepFromProp) {
        if (!isDraggingOrFlinging) {
            if (abs(animatedStep.value - currentStepFromProp) > 0.01f) {
                if (reducedMotion) {
                    animatedStep.snapTo(currentStepFromProp)
                } else {
                    animatedStep.animateTo(
                        targetValue = currentStepFromProp,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val pxPerStep = with(density) { (if (step >= 1.0) 13.dp else 11.dp).toPx() }
    val cardBgTint = MaterialTheme.colorScheme.surface
    val majorTickColor = MaterialTheme.colorScheme.onSurface
    val mediumTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val minorTickColor = MaterialTheme.colorScheme.outline.copy(alpha = if (darkTheme) 0.75f else 0.85f)
    val textColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()

    val labelPaint = remember(textColorArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColorArgb
            textSize = with(density) { 12.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Fittr Hero Numeric Display + Flanking Nudge Buttons (zero verbose subtitle clutter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NudgeStepButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease",
                enabled = value > minValue + 0.001,
                onClick = {
                    val prev = clampRoundValue(((latestValue - minValue) / step) - 1.0)
                    playTick()
                    latestOnValueChange(prev)
                }
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(SculptShapes.CardRadius)
                    .let { m ->
                        if (allowManualTyping) {
                            m.clickable {
                                manualInput = formatDialDecimal(value, step)
                                isManualEditMode = !isManualEditMode
                            }
                        } else m
                    }
                    .padding(vertical = 4.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = formattedReadout ?: formatDialDecimal(value, step),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = if (formattedReadout != null) 30.sp else 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                if (formattedReadout == null) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor.asText(),
                        modifier = Modifier.padding(bottom = 7.dp),
                        maxLines = 1
                    )
                }
            }

            NudgeStepButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase",
                enabled = value < maxValue - 0.001,
                onClick = {
                    val next = clampRoundValue(((latestValue - minValue) / step) + 1.0)
                    playTick()
                    latestOnValueChange(next)
                }
            )
        }

        // Optional inline manual entry box (CurvedWeightScaleEditable fallback)
        AnimatedVisibility(
            visible = isManualEditMode && allowManualTyping,
            enter = expandVertically(tween(200)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { raw -> manualInput = sanitizeRulerDecimal(raw) },
                    label = { Text("Exact ($unitLabel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            manualInput.toDoubleOrNull()?.let { parsed ->
                                val target = parsed.coerceIn(minValue, maxValue)
                                val snapped = clampRoundValue((target - minValue) / step)
                                latestOnValueChange(snapped)
                            }
                            isManualEditMode = false
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        manualInput.toDoubleOrNull()?.let { parsed ->
                            val target = parsed.coerceIn(minValue, maxValue)
                            val snapped = clampRoundValue((target - minValue) / step)
                            latestOnValueChange(snapped)
                            playTick()
                        }
                        isManualEditMode = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = readableOn(accentColor)
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Set", maxLines = 1, softWrap = false)
                }
            }
        }

        // Fittr Open Semi-Dome Protractor Scale Canvas (free of cramped inner boxes)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(SculptShapes.CardRadius)
                .pointerInput(minValue, maxValue, step, pxPerStep) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isDraggingOrFlinging = true
                        var lastSnappedTick = animatedStep.value.roundToInt()

                        try {
                            horizontalDrag(down.id) { change ->
                                val deltaX = change.positionChange().x
                                change.consume()

                                val deltaSteps = -deltaX / pxPerStep
                                val nextStep = (animatedStep.value + deltaSteps).coerceIn(
                                    0f,
                                    totalSteps.toFloat()
                                )
                                scope.launch { animatedStep.snapTo(nextStep) }

                                val currentTick = nextStep.roundToInt().coerceIn(0, totalSteps)
                                if (currentTick != lastSnappedTick) {
                                    lastSnappedTick = currentTick
                                    playTick()
                                    latestOnValueChange(clampRoundValue(currentTick.toDouble()))
                                }
                            }

                            // Like a kitchen scale: the dial stops where she lets go and settles on
                            // the nearest 0.1 in a short, soft move (no coasting past her number).
                            scope.launch {
                                try {
                                    val finalClamped = animatedStep.value
                                        .coerceIn(0f, totalSteps.toFloat())
                                        .roundToInt()
                                    val target = finalClamped.toFloat()
                                    if (!reducedMotion) {
                                        animatedStep.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(durationMillis = 140, easing = GlideEasing)
                                        )
                                    } else {
                                        animatedStep.snapTo(target)
                                    }
                                    latestOnValueChange(clampRoundValue(finalClamped.toDouble()))
                                } catch (_: CancellationException) {
                                    // Interrupted by subsequent touch drag
                                } finally {
                                    isDraggingOrFlinging = false
                                }
                            }
                        } catch (_: CancellationException) {
                            isDraggingOrFlinging = false
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                val centerX = size.width / 2f
                val degPerStep = 2.05f
                val arcRadius = size.width * 0.90f
                val arcCenterY = 34.dp.toPx() + arcRadius
                val currentPos = animatedStep.value.coerceIn(0f, totalSteps.toFloat())

                drawArc(
                    color = minorTickColor.copy(alpha = 0.50f),
                    startAngle = -140f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(centerX - arcRadius, arcCenterY - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                val visibleRangeSteps = 22
                val startTick = (currentPos - visibleRangeSteps).toInt().coerceAtLeast(0)
                val endTick = (currentPos + visibleRangeSteps).toInt().coerceAtMost(totalSteps)

                for (t in startTick..endTick) {
                    val deltaFromCenter = t - currentPos
                    val absDelta = abs(deltaFromCenter)
                    if (absDelta > 20f) continue

                    val alphaFade = (1f - (absDelta / 20f).pow(1.4f)).coerceIn(0.04f, 1f)
                    val angleDeg = -90.0 + deltaFromCenter * degPerStep
                    val angleRad = Math.toRadians(angleDeg)
                    val cosA = cos(angleRad)
                    val sinA = sin(angleRad)

                    val isMajor = t % majorTickEverySteps == 0
                    val isMedium = !isMajor && t % mediumTickEverySteps == 0

                    val tickLength = when {
                        isMajor -> 32.dp.toPx()
                        isMedium -> 21.dp.toPx()
                        else -> 12.dp.toPx()
                    }
                    val tickStroke = when {
                        isMajor -> 2.5.dp.toPx()
                        isMedium -> 1.7.dp.toPx()
                        else -> 1.1.dp.toPx()
                    }
                    val tickBaseColor = when {
                        isMajor -> majorTickColor
                        isMedium -> mediumTickColor
                        else -> minorTickColor
                    }

                    val outerX = (centerX + cosA * arcRadius).toFloat()
                    val outerY = (arcCenterY + sinA * arcRadius).toFloat()
                    val innerR = arcRadius - tickLength
                    val innerX = (centerX + cosA * innerR).toFloat()
                    val innerY = (arcCenterY + sinA * innerR).toFloat()

                    drawLine(
                        color = tickBaseColor.copy(alpha = tickBaseColor.alpha * alphaFade),
                        start = Offset(outerX, outerY),
                        end = Offset(innerX, innerY),
                        strokeWidth = tickStroke,
                        cap = StrokeCap.Round
                    )

                    if (isMajor) {
                        val labelR = arcRadius - tickLength - 20.dp.toPx()
                        val lx = (centerX + cosA * labelR).toFloat()
                        val ly = (arcCenterY + sinA * labelR).toFloat()
                        val tickNum = minValue + t * step
                        val labelStr = if (step >= 1.0) {
                            tickNum.roundToInt().toString()
                        } else {
                            if (abs(tickNum - tickNum.roundToInt()) < 0.05) {
                                tickNum.roundToInt().toString()
                            } else {
                                "%.1f".format(tickNum)
                            }
                        }
                        labelPaint.alpha = (255 * alphaFade).roundToInt().coerceIn(0, 255)
                        drawContext.canvas.nativeCanvas.drawText(labelStr, lx, ly, labelPaint)
                    }
                }

                // Draw optional Target Goal Marker Dot along the visible dome
                goalValue?.let { goal ->
                    val goalStep = ((goal - minValue) / step).toFloat()
                    val deltaGoal = goalStep - currentPos
                    if (abs(deltaGoal) <= 19f) {
                        val angleRad = Math.toRadians(-90.0 + deltaGoal * degPerStep)
                        val pinR = arcRadius + 9.dp.toPx()
                        val gx = (centerX + cos(angleRad) * pinR).toFloat()
                        val gy = (arcCenterY + sin(angleRad) * pinR).toFloat()
                        drawCircle(
                            color = SculptPalette.CardioPrimary,
                            radius = 4.5.dp.toPx(),
                            center = Offset(gx, gy)
                        )
                    }
                }

                // Soft horizontal fade scrim at left and right edges
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to cardBgTint.copy(alpha = 0.96f),
                        0.16f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to cardBgTint.copy(alpha = 0.96f)
                    )
                )

                // Stationary Accent Center Needle & Circular Crown Pin
                drawCenterDialNeedle(
                    centerX = centerX,
                    topY = 14.dp.toPx(),
                    bottomY = 63.dp.toPx(),
                    accentColor = accentColor
                )
            }
        }
    }
}

private fun DrawScope.drawCenterDialNeedle(
    centerX: Float,
    topY: Float,
    bottomY: Float,
    accentColor: Color
) {
    val glowWidth = 8.dp.toPx()
    drawLine(
        color = accentColor.copy(alpha = 0.22f),
        start = Offset(centerX, topY),
        end = Offset(centerX, bottomY),
        strokeWidth = glowWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accentColor,
        start = Offset(centerX, topY + 2.dp.toPx()),
        end = Offset(centerX, bottomY),
        strokeWidth = 3.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    val triRadius = 5.5.dp.toPx()
    val pointerPath = Path().apply {
        moveTo(centerX, topY + 7.dp.toPx())
        lineTo(centerX - triRadius, topY - 2.dp.toPx())
        lineTo(centerX + triRadius, topY - 2.dp.toPx())
        close()
    }
    drawPath(pointerPath, color = accentColor)
}

@Composable
private fun NudgeStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .sculptPressScale(interaction, 0.90f)
            .size(34.dp)
            .clip(CircleShape)
            // Held down, it keeps stepping and speeds up.
            .repeatingClickable(interactionSource = interaction, enabled = enabled, onStep = onClick),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(
            0.9.dp,
            if (enabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Fittr-style Vertical Height Picker with proportional figure silhouette on the left
 * and vertical scrollable ruler ticks + fixed horizontal center pointer on the right.
 */
@Composable
fun FittrVerticalHeightPicker(
    heightCm: Double,
    inFeetInches: Boolean,
    onHeightCmChange: (Double) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val playTick = rememberScaleTick()
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val decaySpec = rememberSplineBasedDecay<Float>()

    val minCm = 120.0
    val maxCm = 220.0
    val totalSteps = 100
    val currentStepFromProp = (heightCm - minCm).toFloat().coerceIn(0f, totalSteps.toFloat())
    val animatedCmOffset = remember { Animatable(currentStepFromProp) }
    var isDraggingOrFlinging by remember { mutableStateOf(false) }

    val latestOnChange by rememberUpdatedState(onHeightCmChange)
    val latestCm by rememberUpdatedState(heightCm)

    LaunchedEffect(currentStepFromProp) {
        if (!isDraggingOrFlinging) {
            if (abs(animatedCmOffset.value - currentStepFromProp) > 0.02f) {
                if (reducedMotion) {
                    animatedCmOffset.snapTo(currentStepFromProp)
                } else {
                    animatedCmOffset.animateTo(
                        targetValue = currentStepFromProp,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val pxPerCm = with(density) { 12.dp.toPx() }
    val rulerBgTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.42f else 0.55f)
    val majorColor = MaterialTheme.colorScheme.onSurface
    val mediumColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val minorColor = MaterialTheme.colorScheme.outline.copy(alpha = if (darkTheme) 0.75f else 0.85f)
    val labelArgb = MaterialTheme.colorScheme.onSurface.toArgb()

    val tickLabelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 12.sp.toPx() }
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isSubpixelText = true
        }
    }

    val displayedFeet = (heightCm / 2.54).roundToInt() / 12
    val displayedInches = (heightCm / 2.54).roundToInt() % 12

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (inFeetInches) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$displayedFeet",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 40.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ft",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor.asText(),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "$displayedInches",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 40.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "in",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor.asText(),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${heightCm.roundToInt()}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "cm",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor.asText(),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NudgeStepButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Decrease height",
                        enabled = heightCm > minCm + 0.1,
                        onClick = {
                            val prev = (latestCm - 1.0).coerceIn(minCm, maxCm).roundToInt().toDouble()
                            playTick()
                            latestOnChange(prev)
                        }
                    )
                    NudgeStepButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase height",
                        enabled = heightCm < maxCm - 0.1,
                        onClick = {
                            val next = (latestCm + 1.0).coerceIn(minCm, maxCm).roundToInt().toDouble()
                            playTick()
                            latestOnChange(next)
                        }
                    )
                }
            }

            // Right Column: Fittr Vertical Scrollable Ruler (250dp height, 1dp fine ticks)
            Box(
                modifier = Modifier
                    .width(142.dp)
                    .height(250.dp)
                    .clip(SculptShapes.CardRadius)
                    .background(rulerBgTint)
                    .border(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), SculptShapes.CardRadius)
                    .pointerInput(pxPerCm) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            isDraggingOrFlinging = true
                            val velocityTracker = VelocityTracker()
                            var lastTick = animatedCmOffset.value.roundToInt()

                            try {
                                verticalDrag(down.id) { change ->
                                    val deltaY = change.positionChange().y
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)

                                    val deltaSteps = deltaY / pxPerCm
                                    val nextStep = (animatedCmOffset.value + deltaSteps).coerceIn(
                                        0f,
                                        totalSteps.toFloat()
                                    )
                                    scope.launch { animatedCmOffset.snapTo(nextStep) }

                                    val currentTick = nextStep.roundToInt().coerceIn(0, totalSteps)
                                    if (currentTick != lastTick) {
                                        lastTick = currentTick
                                        playTick()
                                        latestOnChange((minCm + currentTick).coerceIn(minCm, maxCm))
                                    }
                                }

                                val velocityY = velocityTracker.calculateVelocity().y
                                scope.launch {
                                    try {
                                        // A flick glides on and settles softly on a whole cm, like a
                                        // ruler sliding to rest (about a second for a hard flick, no bounce).
                                        val start = animatedCmOffset.value.coerceIn(0f, totalSteps.toFloat())
                                        val snapped = if (!reducedMotion && abs(velocityY) > MIN_FLING_PX_PER_SEC) {
                                            flingRestTick(decaySpec, start, velocityY, pxPerCm, totalSteps)
                                        } else {
                                            start.roundToInt().coerceIn(0, totalSteps)
                                        }
                                        if (!reducedMotion) {
                                            var prevTick = start.roundToInt()
                                            animatedCmOffset.animateTo(
                                                targetValue = snapped.toFloat(),
                                                animationSpec = tween(
                                                    durationMillis = glideDurationMs(abs(snapped - start)),
                                                    easing = GlideEasing
                                                )
                                            ) {
                                                val tick = this.value.coerceIn(0f, totalSteps.toFloat()).roundToInt()
                                                if (tick != prevTick) {
                                                    prevTick = tick
                                                    playTick()
                                                    latestOnChange((minCm + tick).coerceIn(minCm, maxCm))
                                                }
                                            }
                                        } else {
                                            animatedCmOffset.snapTo(snapped.toFloat())
                                        }
                                        latestOnChange((minCm + snapped).coerceIn(minCm, maxCm))
                                    } catch (_: CancellationException) {
                                    } finally {
                                        isDraggingOrFlinging = false
                                    }
                                }
                            } catch (_: CancellationException) {
                                isDraggingOrFlinging = false
                            }
                        }
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    val centerY = size.height / 2f
                    val currentCmOffset = animatedCmOffset.value.coerceIn(0f, totalSteps.toFloat())
                    val startTick = (currentCmOffset - 12f).toInt().coerceAtLeast(0)
                    val endTick = (currentCmOffset + 12f).toInt().coerceAtMost(totalSteps)

                    for (t in startTick..endTick) {
                        val deltaCm = t - currentCmOffset
                        val y = centerY - deltaCm * pxPerCm
                        val fracFromEdge = abs(y - centerY) / (size.height / 2f)
                        val alphaFade = (1f - fracFromEdge.pow(1.6f)).coerceIn(0.05f, 1f)
                        val cmVal = (minCm + t).roundToInt()
                        val isMajor = cmVal % 10 == 0
                        val isMedium = !isMajor && cmVal % 5 == 0

                        val tickWidth = when {
                            isMajor -> 42.dp.toPx()
                            isMedium -> 26.dp.toPx()
                            else -> 15.dp.toPx()
                        }
                        val tickStroke = when {
                            isMajor -> 1.8.dp.toPx()
                            isMedium -> 1.3.dp.toPx()
                            else -> 1.0.dp.toPx()
                        }
                        val baseColor = when {
                            isMajor -> majorColor
                            isMedium -> mediumColor
                            else -> minorColor
                        }

                        drawLine(
                            color = baseColor.copy(alpha = baseColor.alpha * alphaFade),
                            start = Offset(0f, y),
                            end = Offset(tickWidth, y),
                            strokeWidth = tickStroke,
                            cap = StrokeCap.Round
                        )

                        if (isMajor) {
                            val txt = if (inFeetInches) {
                                val totIn = (cmVal / 2.54).roundToInt()
                                "${totIn / 12}'${totIn % 12}\""
                            } else {
                                cmVal.toString()
                            }
                            // Labels stay readable away from the edges and fade out under the pointer
                            // line, so it never draws through a number.
                            val distanceFromPointer = abs(y - centerY)
                            val clearOfPointer = (distanceFromPointer / 14.dp.toPx()).coerceIn(0f, 1f)
                            val labelAlpha = alphaFade.coerceAtLeast(if (fracFromEdge < 0.8f) 0.6f else 0f) * clearOfPointer
                            tickLabelPaint.alpha = (255 * labelAlpha).roundToInt().coerceIn(0, 255)
                            drawContext.canvas.nativeCanvas.drawText(
                                txt,
                                size.width - 14.dp.toPx(),
                                y + 4.dp.toPx(),
                                tickLabelPaint
                            )
                        }
                    }

                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to rulerBgTint.copy(alpha = 0.94f),
                            0.16f to Color.Transparent,
                            0.84f to Color.Transparent,
                            1.0f to rulerBgTint.copy(alpha = 0.94f)
                        )
                    )
                }
            }
        }

        // Fittr 2dp horizontal center indicator hairline across the scale
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(180.dp)
                .height(2.dp)
                .background(accentColor.copy(alpha = 0.92f))
        )
    }
}

/**
 * Compact Fittr `ll_calender` single-line date navigator + expandable month picker
 * allowing the user to log or edit body metrics for any past or current date.
 */
@Composable
fun AnyDateCalendarCard(
    selectedDateIso: String,
    loggedDateIsos: Set<String>,
    accentColor: Color,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    var visibleMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    var calendarExpanded by remember { mutableStateOf(false) }

    val dateLabel = remember(selectedDate, today) {
        when (selectedDate) {
            today -> "Today, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
            today.minusDays(1) -> "Yesterday, ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
            else -> selectedDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
        }
    }
    val hasSavedOnDate = selectedDateIso in loggedDateIsos
    val canStepForward = selectedDate.isBefore(today)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onSelectDate(selectedDate.minusDays(1).toString()) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val centerInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .sculptPressScale(centerInteraction, 0.96f)
                    .clip(SculptShapes.PillRadius)
                    .clickable(
                        interactionSource = centerInteraction,
                        indication = null
                    ) { calendarExpanded = !calendarExpanded },
                shape = SculptShapes.PillRadius,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (calendarExpanded) accentColor.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Pick any date",
                        tint = accentColor.asText(),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasSavedOnDate) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(SculptPalette.SuccessGreen)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (calendarExpanded) {
                            Icons.Rounded.KeyboardArrowUp
                        } else {
                            Icons.Rounded.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canStepForward) {
                        if (canStepForward) {
                            onSelectDate(selectedDate.plusDays(1).toString())
                        }
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (canStepForward) 1f else 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (canStepForward) MaterialTheme.colorScheme.outline
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next day",
                        tint = if (canStepForward) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = calendarExpanded,
            enter = expandVertically(
                animationSpec = if (reducedMotion) tween(0) else SculptMotion.gentleSpring()
            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
            exit = shrinkVertically(tween(180)) + fadeOut(SculptMotion.fastTween(reducedMotion))
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = SculptShapes.CardRadius,
                elevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    InlineMonthGridPicker(
                        visibleMonth = visibleMonth,
                        selectedDate = selectedDate,
                        today = today,
                        loggedDateIsos = loggedDateIsos,
                        accentColor = accentColor,
                        onPreviousMonth = { visibleMonth = visibleMonth.minusMonths(1) },
                        onNextMonth = {
                            val nextM = visibleMonth.plusMonths(1)
                            if (!nextM.atDay(1).isAfter(today)) {
                                visibleMonth = nextM
                            }
                        },
                        onJumpToday = {
                            visibleMonth = YearMonth.from(today)
                            onSelectDate(today.toString())
                            calendarExpanded = false
                        },
                        onPickDate = { picked ->
                            onSelectDate(picked.toString())
                            calendarExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineMonthGridPicker(
    visibleMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    loggedDateIsos: Set<String>,
    accentColor: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onPickDate: (LocalDate) -> Unit
) {
    val firstDay = visibleMonth.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value).coerceAtLeast(0)
    val totalDays = visibleMonth.lengthOfMonth()
    val totalCells = ((startOffset + totalDays + 6) / 7) * 7
    val canNextMonth = !visibleMonth.plusMonths(1).atDay(1).isAfter(today)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Text(
                    text = visibleMonth.format(
                        DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
                    ),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onNextMonth,
                    enabled = canNextMonth,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = if (canNextMonth) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        }
                    )
                }
            }

            if (selectedDate != today) {
                TextButton(onClick = onJumpToday) {
                    Text(
                        text = "Jump to today",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor.asText()
                    )
                }
            }
        }

        // Weekday headers (Mon..Sun)
        Row(modifier = Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dow ->
                Text(
                    text = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        for (rowIdx in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (colIdx in 0 until 7) {
                    val cellIdx = rowIdx * 7 + colIdx
                    val dayNum = cellIdx - startOffset + 1
                    if (dayNum < 1 || dayNum > totalDays) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val date = visibleMonth.atDay(dayNum)
                        val isFuture = date.isAfter(today)
                        val isSelected = date == selectedDate
                        val isTodayCell = date == today
                        val hasEntry = date.toString() in loggedDateIsos

                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isSelected -> accentColor
                                isTodayCell -> accentColor.copy(alpha = 0.14f)
                                else -> Color.Transparent
                            },
                            animationSpec = tween(150),
                            label = "calDayBg"
                        )
                        val fgColor = when {
                            isSelected -> readableOn(accentColor)
                            isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                            isTodayCell -> accentColor.asText()
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(bgColor)
                                .clickable(enabled = !isFuture) { onPickDate(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected || isTodayCell) {
                                            FontWeight.ExtraBold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = fgColor,
                                    maxLines = 1
                                )
                                if (hasEntry) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) readableOn(accentColor) else SculptPalette.SuccessGreen
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Fittr `progress_measurement_info_bottom_sheet` inspired guide modal explaining
 * anatomical tape placement and measurement timing consistency.
 */
@Composable
fun MeasurementGuideDialog(
    guide: BodyMeasurementGuideInfo,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accentColor.asText()
                    )
                }
            }
        },
        title = {
            Text(
                text = "How to measure ${guide.type.label}",
                style = SculptText.SheetTitle
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Placement",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor.asText()
                    )
                    Text(
                        text = guide.howToMeasure,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "For consistent numbers",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SculptPalette.SuccessGreen.asText()
                    )
                    Text(
                        text = guide.consistencyTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it", color = accentColor.asText(), fontWeight = FontWeight.Bold)
            }
        }
    )
}

internal fun sanitizeRulerDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if ((ch == '.' || ch == ',') && !hasDot) {
            sb.append('.')
            hasDot = true
        }
    }
    return sb.toString().take(6)
}

internal fun formatDialDecimal(value: Double, step: Double): String {
    return if (step >= 1.0 && abs(value - value.roundToInt()) < 0.05) {
        value.roundToInt().toString()
    } else if (abs(value - value.roundToInt()) < 0.05) {
        value.roundToInt().toString()
    } else {
        "%.1f".format(value)
    }
}

/** Below this a release is a drop, not a flick: the ruler just settles on the nearest tick. */
internal const val MIN_FLING_PX_PER_SEC = 250f

/** Ease-out with a long, soft end: the glide starts at finger speed and never overshoots. */
internal val GlideEasing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

/**
 * Where a flick at [velocityPxPerSec] from [startSteps] comes to rest, rounded to a whole tick.
 * The decay is worked out in pixels (the units Android's fling physics use) and only then turned
 * into ticks; working it out in ticks made a hard flick travel about one tick.
 */
internal fun flingRestTick(
    decay: DecayAnimationSpec<Float>,
    startSteps: Float,
    velocityPxPerSec: Float,
    pxPerStep: Float,
    totalSteps: Int
): Int {
    val endPx = decay.calculateTargetValue(startSteps * pxPerStep, velocityPxPerSec)
    return (endPx / pxPerStep).roundToInt().coerceIn(0, totalSteps)
}

/** Longer throws glide longer: about 0.3 s for a nudge, at most 1.1 s for a hard flick. */
internal fun glideDurationMs(distanceSteps: Float): Int =
    (280f + distanceSteps * 22f).roundToInt().coerceIn(280, 1100)

/**
 * One tick of the ruler, dial or birthday wheel: the short vibration it always had, plus dishé's own
 * soft tick sound (see [TickSound]). The sound plays whatever the phone's Touch sounds setting is,
 * and stays quiet when the phone is on silent or vibrate. A fast glide plays at most one tick every
 * 35 ms, so it purrs rather than rattles.
 */
@Composable
internal fun rememberScaleTick(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    return remember(haptic, context) {
        TickSound.warmUp(context)
        var lastSoundAt = 0L
        val tick: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val now = SystemClock.uptimeMillis()
            if (now - lastSoundAt >= MIN_TICK_SOUND_GAP_MS) {
                lastSoundAt = now
                TickSound.play()
            }
        }
        tick
    }
}

private const val MIN_TICK_SOUND_GAP_MS = 35L
