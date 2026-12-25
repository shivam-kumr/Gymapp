package com.sculptflow.app.presentation.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import com.sculptflow.app.presentation.components.OpenHeightRuler
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.TransformOrigin
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.Job
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.designsystem.brand.DisheMark
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SplitAccent
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.CurvedMetricDialSlider
import com.sculptflow.app.presentation.components.MeasurementGuideDialog
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMeasurementGuides
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.ProfileSetupAnswers
import com.sculptflow.domain.model.ProfileSetupStep
import com.sculptflow.domain.model.SetupMeasurementTypes
import com.sculptflow.domain.model.SetupReminder
import com.sculptflow.domain.model.WeightUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * "About you": the short setup between the dishé welcome page and the tour.
 *
 * Six questions, one per screen, each answerable with a thumb and each skippable ("Not now"),
 * then a Ready page that shows her starting point and the daily targets it gives her. The screens
 * stay in the welcome page's carbon look (sand words, coral for the one thing to press), so the
 * welcome, the setup and the tour feel like one opening, not three.
 *
 * Every answer goes where More already keeps it (see [ProfileSetupSaver]), so she can change any
 * of it later from More › Your profile, Body check-in, Reminders or Cycle-aware training.
 */
@Composable
fun ProfileSetupFlow(
    state: ProfileSetupUiState,
    preview: Boolean,
    targets: BodyMetabolicTargets?,
    onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit,
    onNext: () -> Unit,
    onNotNow: () -> Unit,
    onBack: () -> Unit,
    onSkipSetup: () -> Unit,
    onFinish: () -> Unit
) {
    DisheSetupTheme {
        val reducedMotion = LocalReducedMotion.current
        val step = state.step
        val answers = state.answers
        val scope = rememberCoroutineScope()
        val latestStep by rememberUpdatedState(step)
        val latestOnNext by rememberUpdatedState(onNext)
        var pickAndGoJob by remember { mutableStateOf<Job?>(null) }
        // A one-choice page moves on by itself a moment after she taps a card, like turning a page.
        val pickAndGo: () -> Unit = {
            val pickedOn = latestStep
            pickAndGoJob?.cancel()
            pickAndGoJob = scope.launch {
                delay(PICK_AND_GO_MS)
                if (latestStep == pickedOn) latestOnNext()
            }
        }
        // Before Ready: a short "putting your plan together" moment, then the page rises in.
        var planDone by remember { mutableStateOf(false) }
        val showPlanMoment = step == ProfileSetupStep.READY && state.forward && !reducedMotion && !planDone
        LaunchedEffect(step) { if (step != ProfileSetupStep.READY) planDone = false }
        LaunchedEffect(showPlanMoment) {
            if (showPlanMoment) {
                delay(PLAN_MOMENT_MS)
                planDone = true
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DisheBrand.Carbon)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            SetupTopBar(
                step = step,
                onBack = onBack,
                onSkipSetup = onSkipSetup
            )
            if (preview) PreviewBanner()

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (when {
                        // Back is instant, like going back a page in a book.
                        reducedMotion || !state.forward -> EnterTransition.None togetherWith ExitTransition.None
                        // Next moves the whole page left in one quick, soft push; the new page's
                        // words then rise into place (see riseIn).
                        else -> slideInHorizontally(tween(PAGE_SLIDE_MS, easing = PageEasing)) { it } togetherWith
                            slideOutHorizontally(tween(PAGE_SLIDE_MS, easing = PageEasing)) { -it }
                    }) using null
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "setupStep"
            ) { shown ->
                if (shown == ProfileSetupStep.READY && showPlanMoment) {
                    PlanMoment(onSkip = { planDone = true })
                    return@AnimatedContent
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = PAGE_SIDE_PADDING)
                ) {
                    val play = state.forward && !reducedMotion
                    StepHeading(shown, play)
                    Spacer(Modifier.height(24.dp))
                    Box(modifier = Modifier.riseIn(play, delayMs = 160, durationMs = 450, distance = 16.dp)) {
                        StepContent(shown, answers, preview, targets, onUpdate, pickAndGo)
                    }
                    // Room above the pinned buttons, so the last card never sits on the edge.
                    Spacer(Modifier.height(40.dp))
                }
            }

            SetupActions(
                step = step,
                onPrimary = if (step == ProfileSetupStep.READY) onFinish else onNext,
                onNotNow = onNotNow
            )
        }
    }
}

@Composable
private fun StepContent(
    step: ProfileSetupStep,
    answers: ProfileSetupAnswers,
    preview: Boolean,
    targets: BodyMetabolicTargets?,
    onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit,
    onPickAndGo: () -> Unit
) {
    when (step) {
        ProfileSetupStep.BODY -> BodyStep(answers, onUpdate)
        ProfileSetupStep.BIRTHDAY -> BirthdayStep(answers, onUpdate)
        ProfileSetupStep.WEIGHT -> WeightStep(answers, onUpdate)
        ProfileSetupStep.MEASUREMENTS -> MeasurementsStep(answers, onUpdate)
        ProfileSetupStep.GOAL -> GoalStep(answers, onUpdate, onPickAndGo)
        ProfileSetupStep.WEEK -> WeekStep(answers, preview, onUpdate)
        ProfileSetupStep.CYCLE -> CycleStep(answers, onUpdate, onPickAndGo)
        ProfileSetupStep.READY -> ReadyStep(answers, targets)
    }
}

// ---- Motion -----------------------------------------------------------------------------

/** Next: the whole page moves over in about a fifth of a second, fast at first, soft at the end. */
private const val PAGE_SLIDE_MS = 220
private val PageEasing = CubicBezierEasing(0.2f, 0.85f, 0.25f, 1f)

/** How long a picked card shows its tick before the page moves on. */
private const val PICK_AND_GO_MS = 420L

/** The "putting your plan together" moment before Ready. */
private const val PLAN_MOMENT_MS = 1_700L

/** Words rise into place with a long, soft finish and no overshoot. */
private val RiseEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Fades and lifts the element into place once, when its page arrives with Next. It runs in the
 * draw phase only (graphicsLayer), so the rise never recomposes or re-measures the page.
 */
@Composable
private fun Modifier.riseIn(play: Boolean, delayMs: Int, durationMs: Int, distance: Dp = 24.dp): Modifier {
    val progress = remember { Animatable(if (play) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (play) {
            delay(delayMs.toLong())
            progress.animateTo(1f, tween(durationMs, easing = RiseEasing))
        }
    }
    val distancePx = with(LocalDensity.current) { distance.toPx() }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * distancePx
    }
}

/**
 * A short pause before the Ready page while a coral bar fills: her calories, protein and water are
 * worked out from her answers. A tap skips it.
 */
@Composable
private fun PlanMoment(onSkip: () -> Unit) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fill.animateTo(1f, tween((PLAN_MOMENT_MS - 250).toInt(), easing = RiseEasing)) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClickLabel = "Skip", indication = null, interactionSource = remember { MutableInteractionSource() }) { onSkip() }
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            DisheMark(contentDescription = null, modifier = Modifier.size(48.dp))
            Text(
                text = "Putting your plan together",
                style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp),
                color = DisheBrand.Sand,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(6.dp)
                    .clip(SculptShapes.PillRadius)
                    .background(DisheBrand.Sand.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = fill.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(DisheBrand.Coral)
                )
            }
            Text(
                text = "Calories, protein and water from your answers",
                style = MaterialTheme.typography.bodyMedium,
                color = DisheBrand.Stone,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---- Look -------------------------------------------------------------------------------

private val SetupSurface = Color(0xFF1E2126)
private val SetupSurfaceHigh = Color(0xFF272B31)
private val SetupOutline = Color(0xFF3A3F47)
private val CoralSoft = DisheBrand.Coral.copy(alpha = 0.16f).compositeOver(DisheBrand.Carbon)

/**
 * The welcome page's carbon look for everything inside setup, whatever the app theme: the
 * rulers, dials, switches and date picker all read these colours, so they match without changes.
 */
@Composable
private fun DisheSetupTheme(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme.copy(
        primary = DisheBrand.Coral,
        onPrimary = DisheBrand.Carbon,
        primaryContainer = CoralSoft,
        onPrimaryContainer = DisheBrand.Coral,
        secondary = DisheBrand.Coral,
        onSecondary = DisheBrand.Carbon,
        secondaryContainer = CoralSoft,
        onSecondaryContainer = DisheBrand.Coral,
        background = DisheBrand.Carbon,
        onBackground = DisheBrand.Sand,
        surface = SetupSurface,
        onSurface = DisheBrand.Sand,
        surfaceVariant = SetupSurfaceHigh,
        onSurfaceVariant = DisheBrand.Stone,
        surfaceContainerLowest = DisheBrand.Carbon,
        surfaceContainerLow = SetupSurface,
        surfaceContainer = SetupSurface,
        surfaceContainerHigh = SetupSurfaceHigh,
        surfaceContainerHighest = SetupSurfaceHigh,
        surfaceBright = SetupSurfaceHigh,
        surfaceDim = DisheBrand.Carbon,
        surfaceTint = Color.Transparent,
        outline = SetupOutline,
        outlineVariant = SetupSurfaceHigh,
        inverseSurface = DisheBrand.Sand,
        inverseOnSurface = DisheBrand.Carbon
    )
    CompositionLocalProvider(
        LocalDarkTheme provides true,
        LocalSplitAccent provides SplitAccent(
            primary = DisheBrand.Coral,
            softContainer = CoralSoft,
            onSoftContainer = DisheBrand.Coral
        )
    ) {
        MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography) {
            CompositionLocalProvider(LocalContentColor provides DisheBrand.Sand, content = content)
        }
    }
}

private val TitleStyle = TextStyle(
    fontFamily = DisheBrand.Sora,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.6).sp,
    color = DisheBrand.Sand
)

private val BigNumberStyle = TextStyle(
    fontFamily = DisheBrand.Sora,
    fontWeight = FontWeight.Bold,
    fontSize = 40.sp,
    lineHeight = 44.sp,
    fontFeatureSettings = "tnum",
    color = DisheBrand.Sand
)

private data class StepCopy(val eyebrow: String, val title: String, val body: String)

private fun copyFor(step: ProfileSetupStep): StepCopy = when (step) {
    ProfileSetupStep.BODY -> StepCopy(
        eyebrow = "About you",
        title = "How tall\nare you?",
        body = "Your height sets your daily targets. Slide the ruler to your number."
    )
    ProfileSetupStep.BIRTHDAY -> StepCopy(
        eyebrow = "About you",
        title = "When's your\nbirthday?",
        body = "Your age sets your daily targets, and it goes up by itself each year."
    )
    ProfileSetupStep.WEIGHT -> StepCopy(
        eyebrow = "Starting point",
        title = "What do you\nweigh today?",
        body = "This is your first check-in. Your weight trend in Progress starts here."
    )
    ProfileSetupStep.MEASUREMENTS -> StepCopy(
        eyebrow = "Starting point",
        title = "Your measurements",
        body = "The tape often shows progress before the scale does. Add the ones you can measure now."
    )
    ProfileSetupStep.GOAL -> StepCopy(
        eyebrow = "Your goal",
        title = "What are you\nworking towards?",
        body = "This sets your daily calorie target. Tap one to go on."
    )
    ProfileSetupStep.WEEK -> StepCopy(
        eyebrow = "Your week",
        title = "How often do\nyou train?",
        body = "Count every workout, cardio too."
    )
    ProfileSetupStep.CYCLE -> StepCopy(
        eyebrow = "Optional",
        title = "Train with\nyour cycle?",
        body = "dishé learns your pattern from your period dates and adds a gentle note on lower-energy days. " +
            "Targets only ease when you mark a set Hard."
    )
    ProfileSetupStep.READY -> StepCopy(
        eyebrow = "All set",
        title = "Here's your\nstarting point",
        body = "Change any of it later in More."
    )
}

// ---- Frame ------------------------------------------------------------------------------

@Composable
private fun SetupTopBar(step: ProfileSetupStep, onBack: () -> Unit, onSkipSetup: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = DisheBrand.Sand
            )
        }
        SegmentedProgress(
            step = step,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )
        // Same width either way, so the bar never jumps on the last page.
        Box(modifier = Modifier.width(108.dp), contentAlignment = Alignment.CenterEnd) {
            if (step != ProfileSetupStep.READY) {
                TextButton(
                    onClick = onSkipSetup,
                    colors = ButtonDefaults.textButtonColors(contentColor = DisheBrand.Stone)
                ) {
                    Text(
                        text = "Skip setup",
                        style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/** One short bar per page: coral up to here, faint ahead, like plates filling up. */
@Composable
private fun SegmentedProgress(step: ProfileSetupStep, modifier: Modifier = Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val count = ProfileSetupStep.ordered.size
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Step ${step.ordinal + 1} of $count"
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileSetupStep.ordered.forEach { each ->
            val color by animateColorAsState(
                targetValue = if (each.ordinal <= step.ordinal) DisheBrand.Coral else DisheBrand.Sand.copy(alpha = 0.16f),
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "setupSegment"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun PreviewBanner() {
    Text(
        text = "Preview · nothing you pick here is saved",
        style = MaterialTheme.typography.labelMedium,
        color = DisheBrand.Carbon,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(SculptShapes.PillRadius)
            .background(DisheBrand.Sand)
            .padding(vertical = 6.dp)
    )
}

@Composable
private fun StepHeading(step: ProfileSetupStep, play: Boolean) {
    val copy = copyFor(step)
    val questions = ProfileSetupStep.ordered.size - 1
    // The last page's words take a little longer, so "Here's your starting point" lands gently.
    val rise = if (step == ProfileSetupStep.READY) 700 else 500
    Spacer(Modifier.height(20.dp))
    Text(
        text = if (step == ProfileSetupStep.READY) copy.eyebrow else "${copy.eyebrow} · ${step.ordinal + 1} of $questions",
        style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 0.4.sp),
        color = DisheBrand.Coral,
        modifier = Modifier.riseIn(play, delayMs = 40, durationMs = rise)
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = copy.title,
        style = TitleStyle,
        modifier = Modifier
            .riseIn(play, delayMs = 70, durationMs = rise)
            .semantics { heading() }
    )
    Spacer(Modifier.height(10.dp))
    Text(
        text = copy.body,
        style = MaterialTheme.typography.bodyLarge,
        color = DisheBrand.Stone,
        modifier = Modifier.riseIn(play, delayMs = 110, durationMs = rise, distance = 18.dp)
    )
}

@Composable
private fun SetupActions(step: ProfileSetupStep, onPrimary: () -> Unit, onNotNow: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val interaction = remember { MutableInteractionSource() }
        Button(
            onClick = onPrimary,
            interactionSource = interaction,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DisheBrand.Coral, contentColor = DisheBrand.Carbon),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .sculptPressScale(interaction, 0.96f)
        ) {
            Text(
                text = if (step == ProfileSetupStep.READY) "Show me around" else "Next",
                style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            )
        }
        // Always the same height, so the main button never moves between pages.
        Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            if (step != ProfileSetupStep.READY) {
                TextButton(
                    onClick = onNotNow,
                    colors = ButtonDefaults.textButtonColors(contentColor = DisheBrand.Sand)
                ) {
                    Text(
                        text = "Not now",
                        style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    )
                }
            }
        }
    }
}

// ---- Shared pieces ------------------------------------------------------------------------

@Composable
private fun SetupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = SculptShapes.CardRadius,
        color = SetupSurface,
        border = BorderStroke(1.dp, SetupSurfaceHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

/** A two-way unit switch, the same choice as More › App, shown where the number is. */
@Composable
private fun <T> UnitToggle(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = Modifier
            .clip(SculptShapes.PillRadius)
            .background(SetupSurfaceHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val bg by animateColorAsState(
                targetValue = if (on) DisheBrand.Sand else Color.Transparent,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "unitBg"
            )
            val fg by animateColorAsState(
                targetValue = if (on) DisheBrand.Carbon else DisheBrand.Stone,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "unitFg"
            )
            Box(
                modifier = Modifier
                    .clip(SculptShapes.PillRadius)
                    .background(bg)
                    .semantics { this.selected = on }
                    .clickable { onSelect(value) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(text = label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = fg)
            }
        }
    }
}

@Composable
private fun RoundStepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onStep: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val latestOnClick by rememberUpdatedState(onStep)
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .sculptPressScale(interaction, 0.9f)
            .clip(CircleShape)
            .background(SetupSurfaceHigh)
            // One step per tap. Held down, it keeps stepping and speeds up the longer it is held.
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val press = PressInteraction.Press(down.position)
                        interaction.tryEmit(press)
                        latestOnClick()
                        val repeating = launch {
                            delay(HOLD_START_MS)
                            var gap = HOLD_FIRST_GAP_MS
                            while (true) {
                                latestOnClick()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                delay(gap)
                                gap = (gap * HOLD_SPEED_UP).toLong().coerceAtLeast(HOLD_FASTEST_GAP_MS)
                            }
                        }
                        val up = waitForUpOrCancellation()
                        repeating.cancel()
                        interaction.tryEmit(if (up != null) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                    }
                }
            }
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick { latestOnClick(); true }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = DisheBrand.Sand)
    }
}

/** Held down: the first repeat after 0.4 s, then faster and faster, down to about 28 steps a second. */
private const val HOLD_START_MS = 400L
private const val HOLD_FIRST_GAP_MS = 180L
private const val HOLD_FASTEST_GAP_MS = 35L
private const val HOLD_SPEED_UP = 0.85

/** A big number between − and +, for age, target weight and the reminder time. */
@Composable
private fun NumberStepper(
    value: String,
    unit: String?,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusLabel: String,
    plusLabel: String,
    /** When set, tapping the number lets her type it; given what she typed. */
    onTyped: ((String) -> Unit)? = null,
    typeTitle: String = ""
) {
    var typing by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        RoundStepButton(Icons.Rounded.Remove, minusLabel, onMinus)
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = if (onTyped == null) Modifier else Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Type the number") { typing = true }
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = value,
                style = BigNumberStyle,
                // A dotted underline says the number can be typed.
                modifier = if (onTyped == null) Modifier else Modifier.drawBehind {
                    val y = size.height - 2.dp.toPx()
                    drawLine(
                        color = DisheBrand.Coral.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
                    )
                }
            )
            if (unit != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = DisheBrand.Coral,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }
        RoundStepButton(Icons.Rounded.Add, plusLabel, onPlus)
    }
    if (typing && onTyped != null) {
        TypeNumberDialog(
            title = typeTitle,
            start = value,
            unit = unit,
            onDone = { text ->
                typing = false
                onTyped(text)
            },
            onDismiss = { typing = false }
        )
    }
}

/** Type a number instead of stepping to it; the caller keeps it inside the allowed range. */
@Composable
private fun TypeNumberDialog(title: String, start: String, unit: String?, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(TextFieldValue(start, selection = TextRange(0, start.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SetupSurfaceHigh,
        titleContentColor = DisheBrand.Sand,
        textContentColor = DisheBrand.Sand,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { new -> if (new.text.length <= 6 && new.text.all { it.isDigit() || it == '.' || it == ',' }) text = new },
                singleLine = true,
                suffix = unit?.let { { Text(it, color = DisheBrand.Coral) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone(text.text) }),
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = DisheBrand.Sand, fontWeight = FontWeight.Bold),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DisheBrand.Coral,
                    unfocusedBorderColor = DisheBrand.Stone,
                    cursorColor = DisheBrand.Coral
                ),
                modifier = Modifier.focusRequester(focus)
            )
        },
        confirmButton = {
            TextButton(onClick = { onDone(text.text) }) { Text("Set", color = DisheBrand.Coral, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = DisheBrand.Sand) }
        }
    )
}

/** A tappable option card: title, one line under it, a coral ring when chosen. */
@Composable
private fun ChoiceCard(
    title: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val border by animateColorAsState(
        targetValue = if (selected) DisheBrand.Coral else SetupSurfaceHigh,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "choiceBorder"
    )
    val fill by animateColorAsState(
        targetValue = if (selected) CoralSoft else SetupSurface,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "choiceFill"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sculptPressScale(interaction, SculptMotion.CARD_PRESS_SCALE)
            .clip(SculptShapes.CardRadius)
            .background(fill)
            .border(1.5.dp, border, SculptShapes.CardRadius)
            .semantics { this.selected = selected }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DisheBrand.Sand)
            if (detail != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = detail, style = MaterialTheme.typography.bodyMedium, color = DisheBrand.Stone)
            }
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) DisheBrand.Coral else Color.Transparent)
                .border(1.5.dp, if (selected) DisheBrand.Coral else SetupOutline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = DisheBrand.Carbon, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun NoteRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.CardRadius)
            .background(SetupSurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = DisheBrand.Coral, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = DisheBrand.Sand)
    }
}

private fun roundTenth(value: Double): Double = (value * 10.0).roundToInt() / 10.0

// ---- 1. Height --------------------------------------------------------------------------

@Composable
private fun BodyStep(answers: ProfileSetupAnswers, onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit) {
    val height = (answers.heightCm ?: ProfileSetupAnswers.DEFAULT_HEIGHT_CM)
        .coerceIn(ProfileSetupAnswers.MIN_HEIGHT_CM, ProfileSetupAnswers.MAX_HEIGHT_CM)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        UnitToggle(
            options = listOf(LengthUnit.CM to "cm", LengthUnit.IN to "ft · in"),
            selected = answers.lengthUnit,
            onSelect = { unit -> onUpdate { it.copy(lengthUnit = unit) } }
        )
        // Open on the page, edge to edge: the number on top, the ruler sliding under the pointer.
        OpenHeightRuler(
            heightCm = height,
            inFeetInches = answers.lengthUnit == LengthUnit.IN,
            onHeightCmChange = { cm -> onUpdate { it.copy(heightCm = cm) } },
            minCm = ProfileSetupAnswers.MIN_HEIGHT_CM,
            maxCm = ProfileSetupAnswers.MAX_HEIGHT_CM,
            modifier = Modifier.bleed(PAGE_SIDE_PADDING)
        )
    }
}

// ---- 2. Birthday ------------------------------------------------------------------------

@Composable
private fun BirthdayStep(answers: ProfileSetupAnswers, onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit) {
    val today = remember { LocalDate.now() }
    val birthDate = answers.birthDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: ProfileSetupAnswers.defaultBirthDate(today)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Her age, big, updating as the wheels turn.
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${ProfileSetupAnswers.ageOn(birthDate, today)}",
                style = TextStyle(
                    fontFamily = DisheBrand.Sora,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 56.sp,
                    lineHeight = 60.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = DisheBrand.Sand
            )
            Text(
                text = "years",
                style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                color = DisheBrand.Stone,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }
        BirthdayWheel(
            birthDate = birthDate,
            today = today,
            onChange = { picked ->
                onUpdate {
                    it.copy(birthDateIso = picked.toString(), ageYears = ProfileSetupAnswers.ageOn(picked, today))
                }
            }
        )
    }
}

// ---- 3. Weight -----------------------------------------------------------------------------

@Composable
private fun WeightStep(answers: ProfileSetupAnswers, onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit) {
    val unit = answers.weightUnit
    val kg = answers.weightKg ?: ProfileSetupAnswers.DEFAULT_WEIGHT_KG
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        UnitToggle(
            options = WeightUnit.entries.map { it to it.label },
            selected = unit,
            onSelect = { picked -> onUpdate { it.copy(weightUnit = picked) } }
        )
        // Open on the page like the height ruler: no card around the dial.
        CurvedMetricDialSlider(
            value = roundTenth(unit.fromKg(kg)),
            onValueChange = { shown -> onUpdate { it.copy(weightKg = roundTenth(unit.toKg(shown))) } },
            minValue = roundTenth(unit.fromKg(BodyMetricType.WEIGHT.minValue)),
            maxValue = roundTenth(unit.fromKg(BodyMetricType.WEIGHT.maxValue)),
            step = 0.1,
            unitLabel = unit.suffix,
            accentColor = DisheBrand.Coral,
            modifier = Modifier.bleed(PAGE_SIDE_PADDING)
        )
        TargetWeightCard(answers, onUpdate)
        NoteRow(Icons.Rounded.Info, BodyMeasurementGuides.forType(BodyMetricType.WEIGHT).howToMeasure)
    }
}

/** The page's side padding, which an open ruler or dial reaches past to touch the screen edges. */
private val PAGE_SIDE_PADDING = 24.dp

/** Lets a child run [horizontal] past each side of its parent, so it can go edge to edge. */
private fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) return@layout measurable.measure(constraints).let { p -> layout(p.width, p.height) { p.place(0, 0) } }
    val extra = horizontal.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** Optional target weight, under today's weight; shows as a pin on the dial and chart. */
@Composable
private fun TargetWeightCard(answers: ProfileSetupAnswers, onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit) {
    val unit = answers.weightUnit
    SetupCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Target weight", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Optional. Shows as a pin on your weight dial and chart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DisheBrand.Stone
                    )
                }
                Spacer(Modifier.width(12.dp))
                SculptSwitch(
                    checked = answers.targetWeightKg != null,
                    onCheckedChange = { on ->
                        onUpdate {
                            it.copy(targetWeightKg = if (on) (it.weightKg ?: ProfileSetupAnswers.DEFAULT_WEIGHT_KG) else null)
                        }
                    }
                )
            }
            val target = answers.targetWeightKg
            AnimatedVisibility(
                visible = target != null,
                enter = SculptMotion.expandRevealEnter(LocalReducedMotion.current),
                exit = SculptMotion.expandRevealExit(LocalReducedMotion.current)
            ) {
                // Half a kilo, or one pound, per tap.
                val stepShown = if (unit == WeightUnit.KG) 0.5 else 1.0
                fun moveBy(delta: Double) = onUpdate { a ->
                    val next = ((unit.fromKg(a.targetWeightKg ?: ProfileSetupAnswers.DEFAULT_WEIGHT_KG) + delta) / stepShown)
                        .roundToInt() * stepShown
                    val kg = roundTenth(unit.toKg(next))
                        .coerceIn(BodyMetricType.WEIGHT.minValue, BodyMetricType.WEIGHT.maxValue)
                    a.copy(targetWeightKg = kg)
                }
                NumberStepper(
                    value = unit.formatValue(target ?: ProfileSetupAnswers.DEFAULT_WEIGHT_KG),
                    unit = unit.suffix,
                    onMinus = { moveBy(-stepShown) },
                    onPlus = { moveBy(stepShown) },
                    minusLabel = "Lower target",
                    plusLabel = "Higher target",
                    typeTitle = "Target weight",
                    onTyped = { typed ->
                        val shown = typed.replace(',', '.').toDoubleOrNull()
                        if (shown != null) {
                            onUpdate { a ->
                                val kg = roundTenth(unit.toKg(shown))
                                    .coerceIn(BodyMetricType.WEIGHT.minValue, BodyMetricType.WEIGHT.maxValue)
                                a.copy(targetWeightKg = kg)
                            }
                        }
                    }
                )
            }
        }
    }
}

// ---- 3. Measurements -----------------------------------------------------------------------

@Composable
private fun MeasurementsStep(answers: ProfileSetupAnswers, onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit) {
    val unit = answers.lengthUnit
    var openName by rememberSaveable { mutableStateOf<String?>(null) }
    var guideFor by remember { mutableStateOf<BodyMetricType?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${answers.measurementsCm.size} of ${SetupMeasurementTypes.size} added",
                style = MaterialTheme.typography.labelLarge,
                color = DisheBrand.Stone,
                modifier = Modifier.weight(1f)
            )
            UnitToggle(
                options = listOf(LengthUnit.CM to "cm", LengthUnit.IN to "in"),
                selected = unit,
                onSelect = { picked -> onUpdate { it.copy(lengthUnit = picked) } }
            )
        }
        SetupMeasurementTypes.forEach { type ->
            val cm = answers.measurementsCm[type]
            val open = openName == type.name
            MeasurementRow(
                type = type,
                valueCm = cm,
                unit = unit,
                open = open,
                onToggle = {
                    if (open) {
                        openName = null
                    } else {
                        openName = type.name
                        // Opening one adds it at the usual starting value, ready to dial.
                        if (cm == null) onUpdate { it.copy(measurementsCm = it.measurementsCm + (type to type.defaultSeedValue)) }
                    }
                },
                onValueCm = { value -> onUpdate { it.copy(measurementsCm = it.measurementsCm + (type to value)) } },
                onRemove = {
                    openName = null
                    onUpdate { it.copy(measurementsCm = it.measurementsCm - type) }
                },
                onHowTo = { guideFor = type }
            )
        }
        Spacer(Modifier.height(4.dp))
        NoteRow(Icons.Rounded.Info, "With neck, waist and hips, Progress can also estimate your body fat.")
    }
    guideFor?.let { type ->
        MeasurementGuideDialog(
            guide = BodyMeasurementGuides.forType(type),
            accentColor = DisheBrand.Coral,
            onDismiss = { guideFor = null }
        )
    }
}

@Composable
private fun MeasurementRow(
    type: BodyMetricType,
    valueCm: Double?,
    unit: LengthUnit,
    open: Boolean,
    onToggle: () -> Unit,
    onValueCm: (Double) -> Unit,
    onRemove: () -> Unit,
    onHowTo: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val border by animateColorAsState(
        targetValue = if (open) DisheBrand.Coral else SetupSurfaceHigh,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "measureBorder"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SculptShapes.CardRadius)
            .background(SetupSurface)
            .border(1.dp, border, SculptShapes.CardRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = type.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            if (valueCm != null) {
                Text(
                    text = "${unit.formatValue(valueCm)} ${unit.suffix}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = DisheBrand.Coral
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = DisheBrand.Stone, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(text = "Add", style = MaterialTheme.typography.labelLarge, color = DisheBrand.Stone)
                }
            }
        }
        AnimatedVisibility(
            visible = open && valueCm != null,
            enter = SculptMotion.expandRevealEnter(reducedMotion),
            exit = SculptMotion.expandRevealExit(reducedMotion)
        ) {
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val cm = valueCm ?: type.defaultSeedValue
                CurvedMetricDialSlider(
                    value = roundTenth(unit.fromCm(cm)),
                    onValueChange = { shown -> onValueCm(roundTenth(unit.toCm(shown))) },
                    minValue = roundTenth(unit.fromCm(type.minValue)),
                    maxValue = roundTenth(unit.fromCm(type.maxValue)),
                    step = 0.1,
                    unitLabel = unit.suffix,
                    accentColor = DisheBrand.Coral
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onHowTo, colors = ButtonDefaults.textButtonColors(contentColor = DisheBrand.Coral)) {
                        Text("How to measure", fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onRemove, colors = ButtonDefaults.textButtonColors(contentColor = DisheBrand.Stone)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove")
                    }
                }
            }
        }
    }
}

// ---- 4. Goal -------------------------------------------------------------------------------

private fun goalDetail(focus: BodyGoalFocus): String = when (focus) {
    BodyGoalFocus.LEAN_TONE -> "A gentle calorie deficit while you keep your strength."
    BodyGoalFocus.GLUTE_STRENGTH -> "A small surplus to build muscle, glutes first."
    BodyGoalFocus.MAINTAIN -> "Stay around this weight and swap fat for muscle."
}

private val GoalOrder = listOf(BodyGoalFocus.GLUTE_STRENGTH, BodyGoalFocus.LEAN_TONE, BodyGoalFocus.MAINTAIN)

@Composable
private fun GoalStep(
    answers: ProfileSetupAnswers,
    onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit,
    onPickAndGo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GoalOrder.forEach { focus ->
            ChoiceCard(
                title = focus.label,
                detail = goalDetail(focus),
                selected = answers.goalFocus == focus,
                onClick = {
                    onUpdate { it.copy(goalFocus = focus) }
                    onPickAndGo()
                }
            )
        }
    }
}

// ---- 5. Training week and reminder ---------------------------------------------------------

private fun activityTitle(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> "Just getting started"
    ActivityLevel.LIGHT -> "1 to 2 workouts a week"
    ActivityLevel.MODERATE -> "3 to 5 workouts a week"
    ActivityLevel.ACTIVE -> "6 or more a week"
}

private fun activityDetail(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> "Mostly desk days for now."
    ActivityLevel.LIGHT -> "Plus everyday walking."
    ActivityLevel.MODERATE -> "Most days, like your split."
    ActivityLevel.ACTIVE -> "Nearly every day."
}

@Composable
private fun WeekStep(
    answers: ProfileSetupAnswers,
    preview: Boolean,
    onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit
) {
    val context = LocalContext.current
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }
    val reminder = answers.reminder
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsBlocked = !granted
        if (granted) onUpdate { it.copy(reminder = (it.reminder ?: SetupReminder(enabled = true)).copy(enabled = true)) }
    }
    fun canNotify(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ActivityLevel.entries.forEach { level ->
            ChoiceCard(
                title = activityTitle(level),
                detail = activityDetail(level),
                selected = answers.activityLevel == level,
                onClick = { onUpdate { it.copy(activityLevel = level) } }
            )
        }
        Spacer(Modifier.height(6.dp))
        SetupCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = DisheBrand.Coral)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Gym reminder", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "A daily nudge at your usual gym time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DisheBrand.Stone
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    SculptSwitch(
                        checked = reminder?.enabled == true,
                        onCheckedChange = { on ->
                            if (on && !preview && !canNotify()) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notificationsBlocked = false
                                onUpdate { it.copy(reminder = (it.reminder ?: SetupReminder(enabled = on)).copy(enabled = on)) }
                            }
                        }
                    )
                }
                AnimatedVisibility(
                    visible = reminder?.enabled == true,
                    enter = SculptMotion.expandRevealEnter(LocalReducedMotion.current),
                    exit = SculptMotion.expandRevealExit(LocalReducedMotion.current)
                ) {
                    val hour = reminder?.hour ?: 19
                    val minute = reminder?.minute ?: 0
                    // Quarter hours, inside what Reminders allows (5:00 to 22:45).
                    fun shift(deltaMinutes: Int) = onUpdate { a ->
                        val current = a.reminder ?: SetupReminder(enabled = true)
                        val total = (current.hour * 60 + current.minute + deltaMinutes).coerceIn(5 * 60, 22 * 60 + 45)
                        a.copy(reminder = current.copy(hour = total / 60, minute = total % 60))
                    }
                    NumberStepper(
                        value = ProfileSetupAnswers.formatClock(hour, minute).substringBeforeLast(' '),
                        unit = ProfileSetupAnswers.formatClock(hour, minute).substringAfterLast(' '),
                        onMinus = { shift(-15) },
                        onPlus = { shift(15) },
                        minusLabel = "15 minutes earlier",
                        plusLabel = "15 minutes later"
                    )
                }
                if (notificationsBlocked) {
                    Text(
                        text = "Notifications are off for dishé, so a reminder can't show. You can allow them later and switch it on in More › Reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DisheBrand.Coral
                    )
                }
            }
        }
    }
}

// ---- 6. Cycle-aware training ---------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CycleStep(
    answers: ProfileSetupAnswers,
    onUpdate: ((ProfileSetupAnswers) -> ProfileSetupAnswers) -> Unit,
    onPickAndGo: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val on = answers.cycleAware == true
    val today = remember { LocalDate.now() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ChoiceCard(
            title = "Yes, turn it on",
            detail = "Switch it off any time in More.",
            selected = on,
            onClick = { onUpdate { it.copy(cycleAware = true) } }
        )
        ChoiceCard(
            title = "No, thanks",
            detail = "Training stays the same every day.",
            selected = answers.cycleAware == false,
            onClick = {
                onUpdate { it.copy(cycleAware = false, lastPeriodStartIso = null) }
                // Nothing else to answer after "No", so the page moves on by itself.
                onPickAndGo()
            }
        )
        AnimatedVisibility(
            visible = on,
            enter = SculptMotion.expandRevealEnter(LocalReducedMotion.current),
            exit = SculptMotion.expandRevealExit(LocalReducedMotion.current)
        ) {
            SetupCard(modifier = Modifier.padding(top = 6.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "When did your last period start?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    val picked = answers.lastPeriodStartIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DayChip("Today", picked == today, Modifier.weight(1f)) {
                            onUpdate { it.copy(lastPeriodStartIso = today.toString()) }
                        }
                        DayChip("Yesterday", picked == today.minusDays(1), Modifier.weight(1f)) {
                            onUpdate { it.copy(lastPeriodStartIso = today.minusDays(1).toString()) }
                        }
                        DayChip(
                            label = if (picked != null && picked.isBefore(today.minusDays(1))) {
                                picked.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                            } else {
                                "Pick date"
                            },
                            selected = picked != null && picked.isBefore(today.minusDays(1)),
                            modifier = Modifier.weight(1f)
                        ) { showDatePicker = true }
                    }
                    Text(
                        text = "Not sure? Skip it. Dates from Flo can sync later in More › Cycle-aware training.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DisheBrand.Stone
                    )
                }
            }
        }
        NoteRow(
            Icons.Rounded.Lock,
            "Stays on this phone, and only goes into a backup file if you switch that on in More."
        )
    }

    if (showDatePicker) {
        val todayUtcMs = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val earliestUtcMs = today.minusDays(ProfileSetupAnswers.MAX_PERIOD_LOOKBACK_DAYS).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcMs,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis in earliestUtcMs..todayUtcMs
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            onUpdate { it.copy(lastPeriodStartIso = date.toString()) }
                        }
                        showDatePicker = false
                    }
                ) { Text("Done", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DayChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(SculptShapes.PillRadius)
            .background(if (selected) DisheBrand.Coral else SetupSurfaceHigh)
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (selected) DisheBrand.Carbon else DisheBrand.Sand,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---- 7. Ready ------------------------------------------------------------------------------

@Composable
private fun ReadyStep(answers: ProfileSetupAnswers, targets: BodyMetabolicTargets?) {
    val reducedMotion = LocalReducedMotion.current
    val grow = remember { Animatable(if (reducedMotion) 1f else 0.6f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) grow.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }
    val lines = answers.summaryLines()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (targets != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TargetTile("Calories", "${targets.targetKcal}", "kcal a day", Modifier.weight(1f))
                TargetTile("Protein", "${targets.proteinMinG}–${targets.proteinMaxG}", "g a day", Modifier.weight(1f))
                TargetTile(
                    "Water",
                    String.format(Locale.US, "%.1f", targets.hydrationTargetMl / 1000.0),
                    "litres",
                    Modifier.weight(1f)
                )
            }
        }
        SetupCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DisheMark(
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = grow.value
                                scaleY = grow.value
                            }
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (lines.isEmpty()) "Nothing added yet" else "Your answers",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                if (lines.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "That's fine. Add your height, weight and goal any time in More › Your profile, " +
                            "and your daily targets will appear in Progress.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DisheBrand.Stone
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                    lines.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(SetupSurfaceHigh)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = DisheBrand.Stone, modifier = Modifier.weight(1f))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = DisheBrand.Sand,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
        NoteRow(
            Icons.Rounded.CloudUpload,
            "New phone? Turn on Daily backup in More, so a lost phone never means lost workouts."
        )
    }
}

@Composable
private fun TargetTile(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(SculptShapes.CardRadius)
            .background(CoralSoft)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DisheBrand.Coral)
        Spacer(Modifier.height(4.dp))
        // Three tiles share a 360 dp phone's width: 17 sp keeps "120–150" on one line in each.
        Text(
            text = value,
            style = TextStyle(fontFamily = DisheBrand.Sora, fontWeight = FontWeight.Bold, fontSize = 17.sp, fontFeatureSettings = "tnum"),
            color = DisheBrand.Sand,
            maxLines = 1,
            softWrap = false
        )
        Text(text = unit, style = MaterialTheme.typography.labelSmall, color = DisheBrand.Stone)
    }
}
