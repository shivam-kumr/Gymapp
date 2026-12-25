package com.sculptflow.app.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.using
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.brand.DisheLightSystemBarIcons
import com.sculptflow.app.designsystem.brand.DisheMark
import com.sculptflow.app.designsystem.brand.drawDisheRisingPath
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
    modifier: Modifier = Modifier,
    /** False when the screen around it (the first-open flow) already keeps the bar icons light. */
    manageSystemBars: Boolean = true
) {
    if (manageSystemBars) DisheLightSystemBarIcons()
    val reducedMotion = LocalReducedMotion.current
    val pathProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            // Wait for the welcome frame to actually paint before animating, so a heavy cold start
            // doesn't consume the entire animation before she ever sees the line move.
            withFrameNanos { }
            withFrameNanos { }
            pathProgress.snapTo(0f)
            pathProgress.animateTo(1f, tween(durationMillis = 1200, delayMillis = 120, easing = FastOutSlowInEasing))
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
                    drawDisheRisingPath(pathProgress.value)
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
                    text = DisheBrand.wordmark(),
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
                val taglineStyle = TextStyle(
                    fontFamily = DisheBrand.Sora,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    lineHeight = 28.sp,
                    color = DisheBrand.Sand
                )
                Column(
                    // TalkBack reads the tagline once, not every line as it changes.
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = "${DisheBrand.TAGLINE_FIRST} ${DisheBrand.TAGLINE_SECOND}"
                    }
                ) {
                    Text(text = DisheBrand.TAGLINE_FIRST, style = taglineStyle)
                    WelcomeRotatingLine(style = taglineStyle.copy(color = DisheBrand.Stone), reducedMotion = reducedMotion)
                }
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

/** The second tagline line takes turns with a few short dishé lines, a couple of seconds each. */
private val WelcomeLines = listOf(
    DisheBrand.TAGLINE_SECOND,
    "One set at a time.",
    "Stronger than last week.",
    "Made just for you."
)
private const val WELCOME_LINE_HOLD_MS = 2_400L

@Composable
private fun WelcomeRotatingLine(style: TextStyle, reducedMotion: Boolean) {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        while (true) {
            delay(WELCOME_LINE_HOLD_MS)
            index = (index + 1) % WelcomeLines.size
        }
    }
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            (slideInVertically(tween(450, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(tween(450, delayMillis = 120))) togetherWith
                fadeOut(tween(300)) using null
        },
        label = "welcomeLine"
    ) { i ->
        Text(text = WelcomeLines[i], style = style, maxLines = 1)
    }
}
