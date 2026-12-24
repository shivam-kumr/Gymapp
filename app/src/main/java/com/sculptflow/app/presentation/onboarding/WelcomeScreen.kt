package com.sculptflow.app.presentation.onboarding

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.theme.SplitAccent
import com.sculptflow.app.designsystem.theme.asTextOn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.MuscleAnatomyMap
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.theme.SculptText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * First open. It starts on the dishé welcome (brand page) with two ways in:
 * "Start your journey" goes to the short tour below, "Restore from backup" picks a backup
 * file and hands it to [onRestoreBackup] (null when the file couldn't be read).
 *
 * The tour is three short pages that show (not tell) the loop the whole app is built on —
 * plan today's split, log it one-handed, watch the progress — and one real choice (kg or lbs).
 * Each page previews the actual components she will meet later, so nothing feels new twice.
 */
@Composable
fun WelcomeScreen(
    weightUnit: WeightUnit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onRestoreBackup: (String?) -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    var showTour by rememberSaveable { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader().readText()
                        }
                    }.getOrNull()
                }
                onRestoreBackup(raw)
            }
        }
    }

    // Back from the tour returns to the welcome page; back on the welcome page closes it (MainActivity).
    BackHandler(enabled = showTour) { showTour = false }

    // Solid container behind AnimatedContent so nothing underneath can ever flash during crossfades.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (showTour) MaterialTheme.colorScheme.background else DisheBrand.Carbon)
    ) {
        AnimatedContent(
            targetState = showTour,
            transitionSpec = {
                fadeIn(SculptMotion.normalTween(reducedMotion)) togetherWith
                    fadeOut(SculptMotion.fastExitTween(reducedMotion))
            },
            label = "welcomeStage"
        ) { tour ->
            if (tour) {
                CompositionLocalProvider(LocalSplitAccent provides tourAccent()) {
                    WelcomeTour(
                        weightUnit = weightUnit,
                        onSelectWeightUnit = onSelectWeightUnit,
                        onDone = onDone
                    )
                }
            } else {
                DisheWelcomePage(
                    onStartJourney = { showTour = true },
                    onRestoreFromBackup = {
                        restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                )
            }
        }
    }
}

/** The tour belongs to the welcome page, so it is coral instead of today's split colour. */
@Composable
private fun tourAccent(): SplitAccent {
    val dark = isDarkBackground()
    return SplitAccent(
        primary = DisheBrand.Coral,
        softContainer = DisheBrand.Coral.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.background),
        onSoftContainer = if (dark) DisheBrand.Coral else DisheBrand.Ember.asTextOn(darkTheme = false)
    )
}

@Composable
private fun isDarkBackground(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
private fun WelcomeTour(
    weightUnit: WeightUnit,
    onSelectWeightUnit: (WeightUnit) -> Unit,
    onDone: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { 3 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDone) { Text("Skip", color = accent.text) }
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> WelcomePage(
                    eyebrow = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = DisheBrand.Sora,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                letterSpacing = (-0.04).em
                            )
                        ) {
                            append(DisheBrand.wordmark(base = MaterialTheme.colorScheme.onBackground))
                        }
                    },
                    title = "Your split,\nready every day",
                    body = "Pull, Push, Legs & Peach, with stretching and rest-day cardio. Open the app and today's workout is already waiting."
                ) {
                    SplitSwatches()
                }
                1 -> WelcomePage(
                    eyebrow = AnnotatedString("Between sets"),
                    title = "Log it with one hand",
                    body = "Start a workout to go one exercise at a time. Tick a set with a tap or a swipe, last session's numbers are already there, and the rest timer starts on its own."
                ) {
                    SetRowPreview()
                }
                else -> WelcomePage(
                    eyebrow = AnnotatedString("After the workout"),
                    title = "Watch yourself\nget stronger",
                    body = "Your muscle map, strength trends and personal records live in Progress, and every streak brings the next perk closer."
                ) {
                    MuscleAnatomyMap(
                        intensityByGroup = mapOf(
                            MuscleGroup.GLUTES to 1f,
                            MuscleGroup.HAMSTRINGS to 0.8f,
                            MuscleGroup.QUADS to 0.6f,
                            MuscleGroup.BACK to 0.7f,
                            MuscleGroup.SHOULDERS to 0.45f
                        ),
                        gapColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp)
                    )
                }
            }
        }

        val reducedMotion = LocalReducedMotion.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = pager.currentPage == 2,
                enter = SculptMotion.expandRevealEnter(reducedMotion),
                exit = SculptMotion.expandRevealExit(reducedMotion)
            ) {
                UnitPicker(selected = weightUnit, onSelect = onSelectWeightUnit)
            }
            PagerDots(count = 3, current = pager.currentPage)
            val ctaInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    if (pager.currentPage < 2) {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    } else {
                        onDone()
                    }
                },
                interactionSource = ctaInteraction,
                shape = SculptShapes.PillRadius,
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .sculptPressScale(ctaInteraction, 0.96f)
            ) {
                AnimatedContent(
                    targetState = if (pager.currentPage < 2) "Next" else "Let's train",
                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                    label = "welcomeCtaLabel"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePage(
    eyebrow: AnnotatedString,
    title: String,
    body: String,
    illustration: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            contentAlignment = Alignment.Center
        ) {
            illustration()
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = LocalSplitAccent.current.text
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = SculptText.ScreenTitle,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SplitSwatches() {
    val dark = isDarkBackground()
    val splits = listOf(
        "Pull" to SculptPalette.PullPrimary,
        "Push" to SculptPalette.PushPrimary,
        "Legs & Peach" to SculptPalette.LegsPrimary,
        "Cardio" to SculptPalette.CardioPrimary
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.width(240.dp)) {
        splits.forEachIndexed { index, (name, color) ->
            Surface(
                shape = SculptShapes.CardRadius,
                color = color.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = (index * 10).dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(text = name, style = MaterialTheme.typography.titleMedium, color = color.asTextOn(dark))
                }
            }
        }
    }
}

@Composable
private fun SetRowPreview() {
    val accent = LocalSplitAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.width(280.dp)) {
        listOf(Triple("1", "40 × 10", true), Triple("2", "40 × 9", true), Triple("3", "40 × 8", false))
            .forEach { (number, value, done) ->
                Surface(
                    shape = SculptShapes.CardRadius,
                    color = if (done) SculptPalette.SuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, SculptShapes.CardRadius)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = number, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(28.dp))
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(SculptShapes.InnerThumbRadius)
                                .background(if (done) SculptPalette.SuccessGreen else accent.softContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (done) Color.White else accent.onSoftContainer
                            )
                        }
                    }
                }
            }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(SculptShapes.PillRadius)
                .background(Color(0xFF191518))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = accent.primary.asTextOn(darkTheme = true), modifier = Modifier.size(18.dp))
            Text("01:30  ·  Rest", color = Color.White, style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
private fun UnitPicker(selected: WeightUnit, onSelect: (WeightUnit) -> Unit) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = Modifier
            .clip(SculptShapes.PillRadius)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WeightUnit.entries.forEach { unit ->
            val isOn = unit == selected
            val interaction = remember(unit) { MutableInteractionSource() }
            val bg by animateColorAsState(
                targetValue = if (isOn) accent.primary else Color.Transparent,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "welcomeUnitBg"
            )
            val fg by animateColorAsState(
                targetValue = if (isOn) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "welcomeUnitFg"
            )
            Box(
                modifier = Modifier
                    .sculptPressScale(interaction, 0.94f)
                    .clip(SculptShapes.PillRadius)
                    .background(bg)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(unit) }
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "I lift in ${unit.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = fg
                )
            }
        }
    }
}

@Composable
private fun PagerDots(count: Int, current: Int) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) 22.dp else 8.dp,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "dot$index"
            )
            val color by animateColorAsState(
                targetValue = if (index == current) accent.primary else MaterialTheme.colorScheme.outline,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "dotColor$index"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
