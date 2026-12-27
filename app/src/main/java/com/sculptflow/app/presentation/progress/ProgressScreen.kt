package com.sculptflow.app.presentation.progress

import com.sculptflow.app.designsystem.components.SculptActionPill
import androidx.compose.foundation.layout.heightIn
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.domain.model.GoalProgress
import com.sculptflow.domain.model.HealthConnectStatus

import com.sculptflow.app.presentation.components.formatVolume
import com.sculptflow.app.presentation.components.prettyDateLabel
import com.sculptflow.domain.model.compactReps
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.app.designsystem.components.SculptEmptyState
import com.sculptflow.app.designsystem.components.TrendPoint
import com.sculptflow.app.designsystem.components.SmoothTrendChart
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.sculptflow.app.presentation.calendar.MonthlyWrappedModal
import com.sculptflow.app.presentation.components.ScratchCardModal
import com.sculptflow.domain.model.Achievement
import com.sculptflow.domain.model.BodyMetricType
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "progress_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Progress",
                    style = SculptText.ScreenTitle,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.monthlyWrapped != null) {
                    SculptActionPill(
                        label = "Wrapped",
                        icon = Icons.Rounded.AutoAwesome,
                        iconDescription = "Month Wrapped",
                        onClick = { showWrappedSheet = true }
                    )
                }
            }
        }

        // Top 3-up Stat Summary Tiles with count-up animation and matched heights
        item(key = "summary_tiles") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressStatTile(
                    title = "Volume",
                    value = formatVolume(animatedVolume.toDouble(), state.weightUnit),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ProgressStatTile(
                    title = "Sets logged",
                    value = animatedSets.roundToInt().toString(),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                ProgressStatTile(
                    title = "Cardio",
                    value = "${animatedCardio.roundToInt()}m",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
                    text = "Weekly volume",
                    style = SculptText.CardTitle,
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
                    val bars = state.summary.weeklyVolumeBars
                    val maxVol = bars.maxOf { it.volumeKg }.coerceAtLeast(1.0)
                    val labelStyle = MaterialTheme.typography.labelSmall
                    val labelColor = if (LocalDarkTheme.current) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        Color(0xFF4F5A6E)
                    }
                    val textMeasurer = rememberTextMeasurer()
                    val fontScale = LocalDensity.current.fontScale
                    val density = LocalDensity.current
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val totalWidthPx = constraints.maxWidth
                        val gapPx = with(density) { 8.dp.roundToPx() }
                        val minLabelGapPx = with(density) { 6.dp.roundToPx() }
                        val visibleIndices = remember(bars, totalWidthPx, fontScale, labelStyle) {
                            computeVisibleChartLabelIndices(
                                labels = bars.map { it.weekLabel },
                                availableWidthPx = totalWidthPx,
                                gapBetweenBarsPx = gapPx,
                                minLabelGapPx = minLabelGapPx,
                                measureWidthPx = { txt ->
                                    textMeasurer.measure(txt, labelStyle, maxLines = 1, softWrap = false).size.width
                                }
                            )
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                bars.forEachIndexed { idx, bar ->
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
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.BottomCenter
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
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            // Adaptive axis labels: measure unconstrained and clamp to chart bounds so
                            // thinned labels never clip inside a single bar's column width at 130–150%.
                            Layout(
                                content = {
                                    bars.forEachIndexed { idx, bar ->
                                        if (idx in visibleIndices) {
                                            Text(
                                                text = bar.weekLabel,
                                                style = labelStyle,
                                                color = labelColor,
                                                maxLines = 1,
                                                softWrap = false,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { measurables, constraints ->
                                val widthPx = constraints.maxWidth
                                val n = bars.size.coerceAtLeast(1)
                                val slotWidth = ((widthPx - gapPx * (n - 1)).coerceAtLeast(n)) / n.toFloat()
                                val sortedVisible = visibleIndices.sorted()
                                val unconstrained = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                                val placeables = measurables.map { it.measure(unconstrained) }
                                val heightPx = placeables.maxOfOrNull { it.height } ?: 0
                                layout(widthPx, heightPx) {
                                    placeables.forEachIndexed { k, placeable ->
                                        val barIdx = sortedVisible.getOrNull(k) ?: return@forEachIndexed
                                        val center = barIdx * (slotWidth + gapPx) + slotWidth / 2f
                                        val maxX = (widthPx - placeable.width).coerceAtLeast(0)
                                        val x = (center - placeable.width / 2f).roundToInt().coerceIn(0, maxX)
                                        val y = (heightPx - placeable.height) / 2
                                        placeable.placeRelative(x, y)
                                    }
                                }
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
                        text = "Muscle focus",
                        style = SculptText.CardTitle,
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
            var strengthExpanded by rememberSaveable { mutableStateOf(false) }
            val strengthSummary = remember(state.summary.progressions, state.weightUnit) {
                strengthIncreasesSummary(
                    deltasKg = state.summary.progressions.map { it.weightDeltaKg },
                    unit = state.weightUnit
                )
            }
            CollapsibleProgressCard(
                title = "Strength increases",
                summary = strengthSummary,
                expanded = strengthExpanded,
                onToggle = { strengthExpanded = !strengthExpanded },
                expandLabel = "Expand strength increases",
                collapseLabel = "Collapse strength increases"
            ) {
                state.summary.progressions.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.InnerThumbRadius)
                            .clickable { onInspectStrength(item.prGroupId) }
                            .padding(vertical = 4.dp),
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
                                style = SculptText.RowTitle,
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

        if (state.personalBests.isNotEmpty()) {
            var pbsExpanded by rememberSaveable { mutableStateOf(false) }
            val shownPbs = remember(state.personalBests) { state.personalBests.take(8) }
            CollapsibleProgressCard(
                title = "Personal bests",
                summary = personalBestsSummary(shownPbs.size, state.personalBests.size),
                expanded = pbsExpanded,
                onToggle = { pbsExpanded = !pbsExpanded },
                expandLabel = "Expand personal bests",
                collapseLabel = "Collapse personal bests"
            ) {
                shownPbs.forEachIndexed { index, pb ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.InnerThumbRadius)
                            .clickable { onInspectStrength(pb.exerciseId) }
                            .padding(vertical = 4.dp),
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
                                style = SculptText.RowTitle,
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
        } else if (state.summary.progressions.isEmpty()) {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Personal bests",
                        style = SculptText.CardTitle,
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

        if (state.summary.achievements.isNotEmpty()) {
            var milestonesExpanded by rememberSaveable { mutableStateOf(false) }
            CollapsibleProgressCard(
                title = "Workout milestones",
                summary = milestonesSummary(state.summary.achievements),
                expanded = milestonesExpanded,
                onToggle = { milestonesExpanded = !milestonesExpanded },
                expandLabel = "Expand workout milestones",
                collapseLabel = "Collapse workout milestones"
            ) {
                state.summary.achievements.forEachIndexed { index, badge ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                    AchievementRow(badge = badge, accentColor = accentColor)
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
private fun ProgressStatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val fontScale = LocalDensity.current.fontScale
    val baseStyle = TabularDisplayStyle.copy(fontSize = 20.sp, lineHeight = 24.sp)
    var roomWidthPx by remember { mutableIntStateOf(0) }
    val fitSize = remember(value, roomWidthPx, fontScale) {
        if (roomWidthPx <= 0) {
            20
        } else {
            (20 downTo 14).firstOrNull { spVal ->
                measurer.measure(
                    value,
                    baseStyle.copy(fontSize = spVal.sp),
                    softWrap = false,
                    maxLines = 1
                ).size.width <= roomWidthPx
            } ?: 14
        }
    }
    LiquidGlassSurface(modifier = modifier, shape = SculptShapes.CardRadius) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { roomWidthPx = it.width },
                style = baseStyle.copy(
                    fontSize = fitSize.sp,
                    lineHeight = (fitSize * 1.2f).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Selects which bar-chart x-axis labels can be displayed without overlap for the current width
 * and measured text sizes, keeping first and last labels whenever space allows.
 */
internal fun computeVisibleChartLabelIndices(
    labels: List<String>,
    availableWidthPx: Int,
    gapBetweenBarsPx: Int,
    minLabelGapPx: Int,
    measureWidthPx: (String) -> Int
): Set<Int> {
    if (labels.isEmpty() || availableWidthPx <= 0) return emptySet()
    if (labels.size == 1) return setOf(0)
    val n = labels.size
    val slotWidth = ((availableWidthPx - gapBetweenBarsPx * (n - 1)).coerceAtLeast(n)) / n.toFloat()
    val widths = labels.map { measureWidthPx(it).coerceAtLeast(1) }

    fun centerOf(i: Int): Float = i * (slotWidth + gapBetweenBarsPx) + slotWidth / 2f
    fun leftOf(i: Int): Float {
        val maxLeft = (availableWidthPx - widths[i]).coerceAtLeast(0).toFloat()
        return (centerOf(i) - widths[i] / 2f).coerceIn(0f, maxLeft)
    }
    fun fits(indices: List<Int>): Boolean {
        for (k in 0 until indices.lastIndex) {
            val a = indices[k]
            val b = indices[k + 1]
            val aRight = leftOf(a) + widths[a]
            val bLeft = leftOf(b)
            if (bLeft - aRight < minLabelGapPx) return false
        }
        return true
    }

    // Try progressively sparser even strides (1, 2, 3, ...), always including last label if it fits.
    for (stride in 1 until n) {
        val candidates = (0 until n step stride).toMutableList()
        if (candidates.last() != n - 1) candidates += (n - 1)
        if (fits(candidates)) return candidates.toSet()
    }
    // Fallback: first and last if they don't overlap, otherwise first only.
    val edges = listOf(0, n - 1)
    return if (fits(edges)) edges.toSet() else setOf(0)
}

@Composable
internal fun AchievementRow(
    badge: Achievement,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badge.title,
                        style = SculptText.RowTitle,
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
                        style = SculptText.SheetTitle,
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
