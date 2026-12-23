package com.sculptflow.app.presentation.onboarding

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.brand.DisheMark
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.sculptPressScale

/**
 * The first thing she sees: the dishé welcome from the final brand design (row 9).
 * Carbon screen, the rising path line with the coral goal plate, the growing plates mark,
 * "dishé" in Sora 800, ದಿಶೆ in Baloo Tamma 2 and "Your direction. Your journey."
 *
 * The screen is always dark, whatever the app theme, so it sets light status/navigation bar
 * icons while it is showing and hands them back to the theme when it goes.
 */
@Composable
fun DisheWelcomePage(
    onStartJourney: () -> Unit,
    onRestoreFromBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    LightSystemBarIconsWhileShowing()
    val reducedMotion = LocalReducedMotion.current
    val pathProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            pathProgress.animateTo(1f, tween(durationMillis = 1100, delayMillis = 150, easing = FastOutSlowInEasing))
        } else {
            pathProgress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DisheBrand.Carbon)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // The path line takes the space above the words, never more than the design's 390 × 440.
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val designHeight = maxWidth * (440f / 390f)
                val pathHeight = if (designHeight < maxHeight) designHeight else maxHeight
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pathHeight)
                ) {
                    drawRisingPath(pathProgress.value)
                }
                DisheMark(
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 32.dp, top = 20.dp)
                        .size(52.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, bottom = 32.dp)
            ) {
                Text(
                    text = DisheBrand.NAME,
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 72.sp,
                        lineHeight = 72.sp,
                        letterSpacing = (-0.04).em,
                        color = DisheBrand.Sand
                    ),
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = DisheBrand.NAME_KANNADA,
                    style = TextStyle(
                        fontFamily = DisheBrand.BalooTamma2,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.sp,
                        lineHeight = 50.sp,
                        color = DisheBrand.Coral,
                        localeList = LocaleList("kn")
                    )
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = buildAnnotatedString {
                        append(DisheBrand.TAGLINE_FIRST)
                        append("\n")
                        withStyle(SpanStyle(color = DisheBrand.Stone)) { append(DisheBrand.TAGLINE_SECOND) }
                    },
                    style = TextStyle(
                        fontFamily = DisheBrand.Sora,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                        lineHeight = 28.sp,
                        color = DisheBrand.Sand
                    )
                )
                Spacer(Modifier.height(40.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val startInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onStartJourney,
                        interactionSource = startInteraction,
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DisheBrand.Coral,
                            contentColor = DisheBrand.Carbon
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .sculptPressScale(startInteraction, 0.96f)
                    ) {
                        Text(
                            text = "Start your journey",
                            style = TextStyle(
                                fontFamily = DisheBrand.Sora,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )
                    }
                    TextButton(
                        onClick = onRestoreFromBackup,
                        colors = ButtonDefaults.textButtonColors(contentColor = DisheBrand.Sand)
                    ) {
                        Text(
                            text = "Restore from backup",
                            style = TextStyle(
                                fontFamily = DisheBrand.Sora,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * The rising path from the design, drawn in its 390 × 440 box and stretched to fit:
 * a dotted sand line to the far summit, a coral line up to the goal plate, and
 * three milestones (passed, goal, next).
 */
private fun DrawScope.drawRisingPath(progress: Float) {
    val sx = size.width / 390f
    val sy = size.height / 440f
    val s = minOf(sx, sy)
    fun p(x: Float, y: Float) = Offset(x * sx, y * sy)

    // M-10 410 C 80 410, 90 300, 170 280 S 250 180, 300 150 S 360 70, 352 46
    val full = Path().apply {
        moveTo(-10f * sx, 410f * sy)
        cubicTo(80f * sx, 410f * sy, 90f * sx, 300f * sy, 170f * sx, 280f * sy)
        cubicTo(250f * sx, 260f * sy, 250f * sx, 180f * sy, 300f * sx, 150f * sy)
        cubicTo(350f * sx, 120f * sy, 360f * sx, 70f * sy, 352f * sx, 46f * sy)
    }
    // M-10 410 C 80 410, 90 300, 170 280 S 250 180, 286 158
    val travelled = Path().apply {
        moveTo(-10f * sx, 410f * sy)
        cubicTo(80f * sx, 410f * sy, 90f * sx, 300f * sy, 170f * sx, 280f * sy)
        cubicTo(250f * sx, 260f * sy, 250f * sx, 180f * sy, 286f * sx, 158f * sy)
    }

    drawPath(
        path = full,
        color = DisheBrand.Sand.copy(alpha = 0.55f),
        style = Stroke(
            width = 2.5f * s,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f * s, 9f * s))
        )
    )

    val shown = if (progress >= 1f) {
        travelled
    } else {
        val measure = PathMeasure().apply { setPath(travelled, false) }
        Path().also { measure.getSegment(0f, measure.length * progress, it, true) }
    }
    drawPath(path = shown, color = DisheBrand.Coral, style = Stroke(width = 3.5f * s, cap = StrokeCap.Round))

    fun milestone(center: Offset, radius: Float) {
        drawCircle(color = DisheBrand.Carbon, radius = radius * s, center = center)
        drawCircle(color = DisheBrand.Sand, radius = radius * s, center = center, style = Stroke(width = 2.5f * s))
    }
    milestone(p(170f, 280f), 6f)
    milestone(p(352f, 46f), 7f)
    // The goal plate arrives with the line.
    val goalAlpha = ((progress - 0.85f) / 0.15f).coerceIn(0f, 1f)
    drawCircle(color = DisheBrand.Coral.copy(alpha = goalAlpha), radius = 11f * s, center = p(286f, 158f))
}

@Composable
private fun LightSystemBarIconsWhileShowing() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = (view.context as? Activity)?.window ?: return
    val themeIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
    DisposableEffect(window, themeIsDark) {
        onDispose {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !themeIsDark
                isAppearanceLightNavigationBars = !themeIsDark
            }
        }
    }
}
