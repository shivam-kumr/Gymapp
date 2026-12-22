package com.sculptflow.app.presentation.progress

import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.HealthConnectStatus

import com.sculptflow.app.presentation.components.formatVolume
import com.sculptflow.app.presentation.components.prettyDateLabel
import com.sculptflow.domain.model.compactReps
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.components.TrendPoint
import com.sculptflow.app.designsystem.components.SmoothTrendChart
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.TabularDisplayStyle
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.platform.PerkShareHelper
import com.sculptflow.app.presentation.calendar.MonthlyWrappedModal
import com.sculptflow.app.presentation.components.ScratchCardModal
import com.sculptflow.domain.model.Achievement
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.ExerciseStrengthSeries
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    state: ProgressUiState,
    onEvent: (ProgressEvent) -> Unit,
    onOpenBodyCheckIn: (metric: BodyMetricType?, openHeight: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current
    var showWrappedSheet by remember { mutableStateOf(false) }
    // New steps and last night's sleep when she comes back to the app.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        onEvent(ProgressEvent.RefreshRecovery)
    }
    // null = closed. Open with a goal to edit it, or with no goal for a new one.
    var goalEditor by remember { mutableStateOf<GoalEditorTarget?>(null) }

    // Smooth numeric count-ups on stat tiles
    val animatedVolume by animateFloatAsState(
        targetValue = state.summary.totalVolumeKg.toFloat(),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 600,
            easing = FastOutSlowInEasing
        ),
        label = "statVolCount"
    )
    val animatedSets by animateFloatAsState(
        targetValue = state.summary.totalSetsLogged.toFloat(),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 520,
            easing = FastOutSlowInEasing
        ),
        label = "statSetsCount"
    )
    val animatedCardio by animateFloatAsState(
        targetValue = state.summary.totalCardioMinutes.toFloat(),
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 520,
            easing = FastOutSlowInEasing
        ),
        label = "statCardioCount"
    )

    val bottomClearance = rememberBottomNavClearance(28.dp)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "progress_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Progress",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.monthlyWrapped != null) {
                    val wrappedInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = accent.softContainer,
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .sculptPressScale(wrappedInteraction, 0.94f)
                            .clip(SculptShapes.PillRadius)
                            .clickable(interactionSource = wrappedInteraction, indication = null) {
                                showWrappedSheet = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Month Wrapped",
                                tint = accent.text,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Wrapped",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent.onSoftContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Top 3-up Stat Summary Tiles with count-up animation
        item(key = "summary_tiles") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressStatTile(
                    title = "Volume",
                    value = formatVolume(animatedVolume.toDouble(), state.weightUnit),
                    accentColor = accent.primary,
                    modifier = Modifier.weight(1f)
                )
                ProgressStatTile(
                    title = "Sets Logged",
                    value = animatedSets.roundToInt().toString(),
                    accentColor = Color(0xFF0EA5E9),
                    modifier = Modifier.weight(1f)
                )
                ProgressStatTile(
                    title = "Cardio",
                    value = "${animatedCardio.roundToInt()}m",
                    accentColor = SculptPalette.CardioPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "progress_tab_bar") {
            ProgressTabSwitcher(
                selectedTab = state.selectedTab,
                readyToScratchCount = state.readyToScratchCount,
                accentColor = accent.primary,
                reducedMotion = reducedMotion,
                onSelectTab = { tab -> onEvent(ProgressEvent.SelectTab(tab)) }
            )
        }

        item(key = "progress_tab_content") {
            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    SculptMotion.directionalTabTransform(forward = forward, reducedMotion = reducedMotion)
                },
                label = "progressTabContent"
            ) { tab ->
                when (tab) {
                    ProgressTab.STATS -> StatsTabContent(
                        state = state,
                        accentColor = accent.primary,
                        softAccentColor = accent.softContainer,
                        onSoftAccentColor = accent.onSoftContainer,
                        reducedMotion = reducedMotion,
                        onInspectStrength = { exId ->
                            onEvent(ProgressEvent.InspectExerciseStrength(exId))
                        },
                        onAddGoal = { goalEditor = GoalEditorTarget(null) },
                        onOpenGoal = { goal -> goalEditor = GoalEditorTarget(goal) }
                    )
                    ProgressTab.BODY -> BodyTabContent(
                        state = state,
                        accentColor = accent.primary,
                        darkTheme = darkTheme,
                        onEvent = onEvent,
                        onOpenBodyCheckIn = onOpenBodyCheckIn
                    )
                    ProgressTab.PERKS -> PerksTabContent(
                        state = state,
                        accentColor = accent.primary,
                        softAccentColor = accent.softContainer,
                        onSoftAccentColor = accent.onSoftContainer,
                        context = context,
                        onEvent = onEvent
                    )
                }
            }
        }
    }

    state.activeScratchPerk?.let { activePerk ->
        ScratchCardModal(
            perk = activePerk,
            onMarkScratched = { perkId -> onEvent(ProgressEvent.MarkPerkScratched(perkId)) },
            onToggleClaimed = { perkId -> onEvent(ProgressEvent.TogglePerkClaimed(perkId)) },
            onDismiss = { onEvent(ProgressEvent.DismissScratchCard) }
        )
    }

    if (showWrappedSheet && state.monthlyWrapped != null) {
        MonthlyWrappedModal(
            wrapped = state.monthlyWrapped,
            accentColor = accent.primary,
            softAccentColor = accent.softContainer,
            onSoftAccentColor = accent.onSoftContainer,
            weightUnit = state.weightUnit,
            onDismiss = { showWrappedSheet = false }
        )
    }

    goalEditor?.let { target ->
        GoalEditorSheet(
            editing = target.editing,
            lifts = state.goalLifts,
            searchable = state.goalSearchable,
            weightUnit = state.weightUnit,
            onSave = { exercise, targetKg, dateIso, existing ->
                onEvent(ProgressEvent.SaveGoal(exercise, targetKg, dateIso, existing))
                goalEditor = null
            },
            onDelete = { goal ->
                onEvent(ProgressEvent.DeleteGoal(goal))
                goalEditor = null
            },
            onDismiss = { goalEditor = null }
        )
    }

    state.selectedStrengthSeries?.let { series ->
        ExerciseStrengthHistorySheet(
            series = series,
            accentColor = accent.primary,
            softAccentColor = accent.softContainer,
            onSoftAccentColor = accent.onSoftContainer,
            weightUnit = state.weightUnit,
            onDismiss = { onEvent(ProgressEvent.DismissExerciseStrength) }
        )
    }
}

private data class GoalEditorTarget(val editing: GoalProgress?)

@Composable
private fun ProgressTabSwitcher(
    selectedTab: ProgressTab,
    readyToScratchCount: Int,
    accentColor: Color,
    reducedMotion: Boolean,
    onSelectTab: (ProgressTab) -> Unit
) {
    com.sculptflow.app.designsystem.components.FittrUnderlineTabs(
        items = ProgressTab.entries,
        selectedItem = selectedTab,
        labelOf = { it.label },
        accentColor = accentColor,
        badgeCountOf = { if (it == ProgressTab.PERKS) readyToScratchCount else 0 },
        onSelect = onSelectTab
    )
}

@Composable
private fun StatsTabContent(
    state: ProgressUiState,
    accentColor: Color,
    softAccentColor: Color,
    onSoftAccentColor: Color,
    reducedMotion: Boolean,
    onInspectStrength: (String) -> Unit,
    onAddGoal: () -> Unit,
    onOpenGoal: (GoalProgress) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GoalsCard(
            goals = state.goals,
            weightUnit = state.weightUnit,
            onAddGoal = onAddGoal,
            onOpenGoal = onOpenGoal
        )

        // WEEKLY TRAINING VOLUME WITH STAGGERED BAR RISE
        LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Weekly Volume",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.summary.weeklyVolumeBars.all { it.volumeKg <= 0.0 }) {
                    SculptEmptyState(
                        icon = Icons.Rounded.FitnessCenter,
                        title = "Your volume chart starts here",
                        message = "Tick off a weighted set in Train and each week's total lifted shows up as a bar.",
                        compact = true
                    )
                } else {
                    val maxVol = state.summary.weeklyVolumeBars.maxOf { it.volumeKg }.coerceAtLeast(1.0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        state.summary.weeklyVolumeBars.forEachIndexed { idx, bar ->
                            val targetFrac = (bar.volumeKg / maxVol).toFloat().coerceIn(0f, 1f)
                            val barProgress = remember(bar.weekLabel, bar.volumeKg) {
                                Animatable(if (reducedMotion) 1f else 0f)
                            }
                            LaunchedEffect(bar.weekLabel, bar.volumeKg, reducedMotion) {
                                if (!reducedMotion) {
                                    barProgress.snapTo(0f)
                                    delay(idx * 45L)
                                    barProgress.animateTo(1f, SculptMotion.gentleSpring())
                                } else {
                                    barProgress.snapTo(1f)
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        // A week with nothing lifted stays empty; a light week is still visible.
                                        .height(
                                            if (targetFrac <= 0f) {
                                                0.dp
                                            } else {
                                                (74f * targetFrac * barProgress.value).coerceAtLeast(4f).dp
                                            }
                                        )
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(accentColor)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = bar.weekLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // Her own cycle pattern (only while cycle-aware training is on).
        if (state.cycle.enabled) {
            CyclePatternCard(pattern = state.cycle.pattern, reducedMotion = reducedMotion)
        }

        // HEVY MUSCLE ANATOMY DIAGRAM + 6-AXIS BALANCE RADAR + 7-DAY WEEK SQUARES
        WeeklyMuscleAnatomyAndRadarCard(
            summary = state.summary.weeklyMuscleSummary,
            accentColor = accentColor,
            darkTheme = LocalDarkTheme.current,
            weightUnit = state.weightUnit
        )

        // MUSCLE FOCUS BREAKDOWN
        val activeMuscles = remember(state.summary.muscleCounts) {
            state.summary.muscleCounts.sortedByDescending { it.second }.take(6)
        }
        if (activeMuscles.isNotEmpty()) {
            val topCount = activeMuscles.maxOf { it.second }.coerceAtLeast(1)
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Muscle Focus",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    activeMuscles.forEach { (group, count) ->
                        val frac = (count.toFloat() / topCount.toFloat()).coerceIn(0.08f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$count logged",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                drawStopIndicator = {},
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(SculptShapes.PillRadius),
                                color = accentColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // STRENGTH PROGRESSIONS OR HELPFUL EMPTY STATE
        if (state.summary.progressions.isNotEmpty()) {
            Text(
                text = "Strength Increases",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.summary.progressions.forEach { item ->
                    Surface(
                        shape = SculptShapes.RowRadius,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(SculptShapes.RowRadius)
                            .clickable { onInspectStrength(item.prGroupId) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = accentColor.asText(),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.exerciseName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.weightUnit.formatValue(item.previousWeightKg)} ${state.weightUnit.suffix} → ${state.weightUnit.formatValue(item.latestWeightKg)} ${state.weightUnit.suffix}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            val deltaSign = if (item.weightDeltaKg >= 0) "+" else ""
                            Surface(
                                shape = SculptShapes.PillRadius,
                                color = SculptPalette.SuccessGreen.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "$deltaSign${formatMetricNum(state.weightUnit.fromKg(item.weightDeltaKg))} ${state.weightUnit.suffix}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SculptPalette.SuccessGreen.asText(),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.personalBests.isNotEmpty()) {
            Text(
                text = "Personal Bests",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.personalBests.take(8).forEach { pb ->
                    Surface(
                        shape = SculptShapes.RowRadius,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .clip(SculptShapes.RowRadius)
                            .clickable { onInspectStrength(pb.exerciseId) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = accentColor.asText(),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pb.exerciseName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${compactReps(pb.repsLabel)} reps · ${prettyDateLabel(pb.dateIso)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = SculptShapes.PillRadius,
                                color = softAccentColor
                            ) {
                                Text(
                                    text = "${state.weightUnit.formatValue(pb.maxWeightKg)} ${state.weightUnit.suffix}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = onSoftAccentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                contentDescription = "View progression curve",
                                tint = accentColor.asText(),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else if (state.summary.progressions.isEmpty()) {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Personal Bests & PRs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SculptEmptyState(
                        icon = Icons.Rounded.EmojiEvents,
                        title = "No records yet",
                        message = "Lift the same exercise on two different days and your progress curve and PRs appear here.",
                        compact = true
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyTabContent(
    state: ProgressUiState,
    accentColor: Color,
    darkTheme: Boolean,
    onEvent: (ProgressEvent) -> Unit,
    onOpenBodyCheckIn: (metric: BodyMetricType?, openHeight: Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    state.recovery?.takeIf { state.healthStatus == HealthConnectStatus.CONNECTED }?.let { summary ->
        RecoveryCard(summary = summary)
    }
    BodyInsightsSection(
        selectedMetric = state.selectedMetricType,
        rangeStats = state.selectedRangeStats,
        selectedTimeframe = state.selectedTimeframe,
        customStartIso = state.customStartIso,
        customEndIso = state.customEndIso,
        weightUnit = state.weightUnit,
        lengthUnit = state.lengthUnit,
        userHeightCm = state.userHeightCm,
        healthEvaluations = state.healthEvaluations,
        accentColor = accentColor,
        darkTheme = darkTheme,
        metabolicTargets = state.metabolicTargets,
        dateComparison = state.dateComparison,
        availableBodyDates = state.availableBodyDates,
        compareBaselineDateIso = state.compareBaselineDateIso,
        compareTargetDateIso = state.compareTargetDateIso,
        cycleTagsByDate = state.cycleTagsByDate,
        rawBodyEntries = state.rawBodyEntries,
        onSetCompareDates = { baseIso, targetIso ->
            onEvent(ProgressEvent.SetCompareDates(baseIso, targetIso))
        },
        onSelectMetric = { onEvent(ProgressEvent.SelectMetricType(it)) },
        onSelectTimeframe = { onEvent(ProgressEvent.SelectTimeframe(it)) },
        onSetCustomDateRange = { start, end ->
            onEvent(ProgressEvent.SetCustomDateRange(start, end))
        },
        onOpenBodyCheckIn = { metric -> onOpenBodyCheckIn(metric, false) },
        onOpenHeightCheckIn = { onOpenBodyCheckIn(null, true) }
    )
    }
}

@Composable
private fun PerksTabContent(
    state: ProgressUiState,
    accentColor: Color,
    softAccentColor: Color,
    onSoftAccentColor: Color,
    context: android.content.Context,
    onEvent: (ProgressEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Boyfriend Perks",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = softAccentColor
                        ) {
                            Text(
                                text = "${state.stats.currentStreakDays}d streak",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = onSoftAccentColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (state.stats.totalGymDays > state.stats.currentStreakDays) {
                            Surface(
                                shape = SculptShapes.PillRadius,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${state.stats.totalGymDays} total",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Keep your streak alive to scratch rewards.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(PerkWalletFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == state.perkWalletFilter
                    val reducedMotion = LocalReducedMotion.current
                    val pillInteraction = remember(filter) { MutableInteractionSource() }
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.surface,
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "perkFilterBg"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (selected) accentColor else MaterialTheme.colorScheme.outline,
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "perkFilterBorder"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (selected) readableOn(accentColor) else MaterialTheme.colorScheme.onSurface,
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "perkFilterFg"
                    )
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = pillBg,
                        border = BorderStroke(1.dp, pillBorder),
                        modifier = Modifier
                            .sculptPressScale(pillInteraction, 0.94f)
                            .clip(SculptShapes.PillRadius)
                            .clickable(interactionSource = pillInteraction, indication = null) {
                                onEvent(ProgressEvent.SelectPerkWalletFilter(filter))
                            }
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = pillFg,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (state.filteredPerks.isEmpty()) {
                LiquidGlassSurface(shape = SculptShapes.RowRadius, elevation = 3.dp) {
                    SculptEmptyState(
                        icon = Icons.Rounded.CardGiftcard,
                        title = when (state.perkWalletFilter) {
                            PerkWalletFilter.READY -> "Nothing waiting right now"
                            PerkWalletFilter.REDEEMED -> "No treats claimed yet"
                            PerkWalletFilter.ALL -> "No rewards set up yet"
                        },
                        message = when (state.perkWalletFilter) {
                            PerkWalletFilter.READY -> "Keep showing up. The next reward unlocks as your gym days add up."
                            PerkWalletFilter.REDEEMED -> "Scratch an unlocked reward card to claim it."
                            PerkWalletFilter.ALL -> "Rewards appear here once they're added."
                        },
                        compact = true,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(items = state.filteredPerks, key = { it.id }) { perk ->
                        BoyfriendPerkCard(
                            perk = perk,
                            totalGymDays = state.stats.totalGymDays,
                            onClick = {
                                if (perk.isUnlocked) {
                                    onEvent(ProgressEvent.OpenScratchCard(perk))
                                }
                            },
                            onShare = {
                                PerkShareHelper.sharePerkTicket(context, perk)
                            }
                        )
                    }
                }
            }
        }

        if (state.summary.achievements.isNotEmpty()) {
            Text(
                text = "Workout Milestones",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.summary.achievements.forEach { badge ->
                    AchievementRow(badge = badge, accentColor = accentColor)
                }
            }
        }
    }
}

@Composable
private fun BoyfriendPerkCard(
    perk: BoyfriendPerk,
    totalGymDays: Int,
    onClick: () -> Unit,
    onShare: () -> Unit
) {
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val readyToScratch = perk.isUnlocked && !perk.isScratched
    val cardBg = when {
        readyToScratch -> Color(0xFF2B1726)
        perk.isUnlocked && darkTheme -> Color(0xFF1F1B26)
        perk.isUnlocked -> Color(0xFFFFF4F7)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderBrush = if (readyToScratch) {
        Brush.linearGradient(listOf(Color(0xFFF472B6), Color(0xFFFBBF24)))
    } else if (perk.isUnlocked) {
        Brush.linearGradient(listOf(Color(0xFFF472B6), Color(0xFFF472B6).copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)
        )
    }

    val sheenX = if (readyToScratch && !reducedMotion) {
        val t = rememberInfiniteTransition(label = "perkSheen_${perk.id}")
        t.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "perkSweep"
        ).value
    } else {
        -1f
    }

    val sparklePulse = if (readyToScratch && !reducedMotion) {
        val t = rememberInfiniteTransition(label = "sparkle_${perk.id}")
        t.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sparkleScale"
        ).value
    } else {
        1f
    }

    val cardInteraction = remember(perk.id) { MutableInteractionSource() }

    Surface(
        modifier = Modifier
            .width(236.dp)
            .sculptPressScale(cardInteraction, if (perk.isUnlocked) 0.95f else 1f)
            .clip(SculptShapes.CardRadius)
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                enabled = perk.isUnlocked,
                onClick = onClick
            ),
        shape = SculptShapes.CardRadius,
        color = cardBg,
        border = BorderStroke(if (readyToScratch) 1.5.dp else 1.dp, borderBrush)
    ) {
        Box {
            if (readyToScratch && !reducedMotion && sheenX in -0.5f..1.6f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val xCenter = sheenX * size.width
                    val band = size.width * 0.35f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFDE68A).copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            start = Offset(xCenter - band, 0f),
                            end = Offset(xCenter + band, size.height)
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = if (readyToScratch) {
                            Color(0xFFF472B6)
                        } else if (perk.isUnlocked) {
                            Color(0xFFF472B6).copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = "${perk.streakTargetDays}-Day Streak",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                readyToScratch -> Color.White
                                perk.isUnlocked -> Color(0xFFDB2777)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    when {
                        readyToScratch -> Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = sparklePulse
                                    scaleY = sparklePulse
                                }
                        )
                        perk.isUnlocked && perk.isScratched -> IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share Ticket",
                                tint = Color(0xFFF472B6),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        else -> Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (readyToScratch) {
                    Text(
                        text = "Surprise Unlocked!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap to scratch off the foil & reveal your reward.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFF9A8D4),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (perk.isUnlocked) {
                    Text(
                        text = perk.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (perk.isClaimed) SculptPalette.SuccessGreen.asText() else Color(0xFFF472B6),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (perk.isClaimed) "Claimed • Tap to view" else "Ready • Tap to share",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (perk.isClaimed) SculptPalette.SuccessGreen.asText() else Color(0xFFDB2777),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "Secret Treat Locked",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        drawStopIndicator = {},
                        progress = { perk.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(SculptShapes.PillRadius),
                        color = Color(0xFFF472B6),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    val progressNote = if (totalGymDays > perk.currentStreakDays) {
                        "${perk.currentStreakDays}/${perk.streakTargetDays}d streak • ${totalGymDays} total"
                    } else {
                        "${perk.currentStreakDays} / ${perk.streakTargetDays}d streak"
                    }
                    Text(
                        text = progressNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressStatTile(
    title: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val darkTheme = LocalDarkTheme.current
    Surface(
        modifier = modifier,
        shape = SculptShapes.RowRadius,
        color = accentColor.copy(alpha = if (darkTheme) 0.13f else 0.08f)
            .let { tint ->
                Color(
                    red = tint.red * tint.alpha + MaterialTheme.colorScheme.surface.red * (1f - tint.alpha),
                    green = tint.green * tint.alpha + MaterialTheme.colorScheme.surface.green * (1f - tint.alpha),
                    blue = tint.blue * tint.alpha + MaterialTheme.colorScheme.surface.blue * (1f - tint.alpha),
                    alpha = 0.94f
                )
            },
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (darkTheme) 0.34f else 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = TabularDisplayStyle.copy(fontSize = 20.sp, lineHeight = 24.sp),
                color = accentColor.asText(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AchievementRow(
    badge: Achievement,
    accentColor: Color
) {
    Surface(
        shape = SculptShapes.RowRadius,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (badge.isUnlocked) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = badge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = badge.progressLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (badge.isUnlocked) SculptPalette.SuccessGreen.asText() else accentColor.asText(),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End
                )
            }

            LinearProgressIndicator(
                drawStopIndicator = {},
                progress = { badge.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(SculptShapes.PillRadius),
                color = if (badge.isUnlocked) SculptPalette.SuccessGreen else accentColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

private fun formatMetricNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(java.util.Locale.US, value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseStrengthHistorySheet(
    series: ExerciseStrengthSeries,
    accentColor: Color,
    softAccentColor: Color,
    onSoftAccentColor: Color,
    weightUnit: WeightUnit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun fmt(kg: Double) = "${weightUnit.formatValue(kg)} ${weightUnit.suffix}"
    val prCount = series.points.count { it.isPersonalRecord }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = series.exerciseName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (prCount > 0) {
                            "Estimated one-rep max · $prCount personal record" + if (prCount == 1) "" else "s"
                        } else {
                            "Estimated one-rep max over time"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = SculptShapes.CardRadius,
                    color = softAccentColor
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Heaviest set",
                            style = MaterialTheme.typography.labelSmall,
                            color = onSoftAccentColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = fmt(series.bestWeightKg),
                            style = TabularDisplayStyle.copy(fontSize = 20.sp),
                            color = accentColor.asText()
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = SculptShapes.CardRadius,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Best est. 1RM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = fmt(series.bestEstimated1RmKg),
                            style = TabularDisplayStyle.copy(fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (series.points.size >= 2) {
                val trend = remember(series, weightUnit) {
                    series.points.map { pt ->
                        TrendPoint(
                            label = formatShortChartDate(pt.dateIso),
                            value = weightUnit.fromKg(pt.estimated1RmKg),
                            secondary = weightUnit.fromKg(pt.weightKg),
                            isHighlight = pt.isPersonalRecord,
                            detail = "${fmt(pt.weightKg)} × ${compactReps(pt.repsLabel)}"
                        )
                    }
                }
                SmoothTrendChart(
                    points = trend,
                    formatValue = { v -> "${formatMetricNum(v)} ${weightUnit.suffix}" },
                    lineColor = accentColor
                )
                Text(
                    text = "Solid line: estimated 1RM. Dashed: working weight. Gold dots: personal records. Drag across the chart to read any session.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SculptEmptyState(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = "One session so far",
                    message = "Log this exercise again and your strength trend will appear here.",
                    compact = true
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            series.points.reversed().take(8).forEach { pt ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatShortChartDate(pt.dateIso),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${fmt(pt.weightKg)} × ${compactReps(pt.repsLabel)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.4f)
                    )
                    Text(
                        text = (if (pt.isPersonalRecord) "PR · " else "") + "~${fmt(pt.estimated1RmKg)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (pt.isPersonalRecord) SculptPalette.CardioPrimary.asText() else accentColor.asText()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun formatShortChartDate(iso: String): String = runCatching {
    java.time.LocalDate.parse(iso).format(java.time.format.DateTimeFormatter.ofPattern("d MMM"))
}.getOrDefault(iso)
