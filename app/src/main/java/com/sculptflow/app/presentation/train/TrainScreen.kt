package com.sculptflow.app.presentation.train

import com.sculptflow.domain.model.formatRestSeconds
import com.sculptflow.app.designsystem.theme.SculptText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.sculptflow.app.presentation.components.formatLitres
import com.sculptflow.app.presentation.components.CycleDayNoteCard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.AnimatedWorkoutProgressRing
import com.sculptflow.app.designsystem.components.FittrUnderlineTabs
import com.sculptflow.app.designsystem.components.FittrWingDatePill
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptChip
import com.sculptflow.app.designsystem.components.SplitPillSwitcher
import com.sculptflow.app.designsystem.components.SculptBottomBarDefaults
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.RollingNumericContent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.StretchPhase
import com.sculptflow.domain.model.WorkoutDayType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrainScreen(
    state: TrainUiState,
    onEvent: (TrainEvent) -> Unit,
    onOpenUnlockedPerk: (BoyfriendPerk) -> Unit = {},
    onOpenAddExercises: (WorkoutDayType) -> Unit = {},
    onStartLiveWorkout: () -> Unit = {},
    /** Set while a live workout for this day is running. */
    liveStartedAtMs: Long? = null,
    /** Optional (exerciseId to message) from temporary Hard easing, passed into Form Guide modal. */
    difficultyFeedback: Pair<String, String>? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    // A swap or added exercise here while a live workout runs updates the lock-screen plan too.
    androidx.compose.runtime.LaunchedEffect(
        state.selectedDateIso,
        state.planExercises,
        state.previousHintsByGroup,
        state.defaultRestSeconds,
        state.cycleFlexEnabled,
        state.weightUnit
    ) {
        onEvent(TrainEvent.SyncLivePlan)
    }
    val today = LocalDate.now()
    val todayIso = today.toString()
    val yesterdayIso = today.minusDays(1).toString()
    val displayDate = runCatching {
        val date = LocalDate.parse(state.selectedDateIso)
        when (state.selectedDateIso) {
            todayIso -> "Today"
            yesterdayIso -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
    }.getOrDefault(state.selectedDateIso)
    var showDateMenu by remember { mutableStateOf(false) }
    var expandedExerciseIds by remember { mutableStateOf(emptySet<String>()) }

    // Subtle ember pulse for streak flame when active
    // Keep the animation as State and read it only inside graphicsLayer, so the pulse
    // redraws the flame icon alone instead of recomposing the whole Train screen every frame.
    val flameScaleState: State<Float>? = if (!reducedMotion && state.currentStreakDays > 0) {
        val transition = rememberInfiniteTransition(label = "streakFlame")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.13f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flamePulse"
        )
    } else {
        null
    }

    val bottomClearance = rememberBottomNavClearance(
        extraPadding = if (state.isTimerRunning) 92.dp else 12.dp
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Single Crisp Title + Streak Flame + Date Pill
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = state.activeUnifiedTab to state.selectedDayType.label,
                        transitionSpec = {
                            val forward = targetState.first.ordinal >= initialState.first.ordinal
                            SculptMotion.directionalTabTransform(forward = forward, reducedMotion = reducedMotion)
                        },
                        label = "trainHeaderTitle",
                        modifier = Modifier.weight(1f)
                    ) { (_, label) ->
                        FittedTitle(label)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(
                            visible = state.currentStreakDays > 0,
                            enter = scaleIn(
                                animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                                initialScale = 0.7f
                            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                            exit = scaleOut() + fadeOut()
                        ) {
                            val streakBg = if (darkTheme) {
                                SculptPalette.CardioSoftDark
                            } else {
                                SculptPalette.CardioSoftLight
                            }
                            val streakFg = if (darkTheme) {
                                Color(0xFFFFD580)
                            } else {
                                Color(0xFF8C5300)
                            }
                            Surface(
                                shape = SculptShapes.PillRadius,
                                color = streakBg,
                                border = BorderStroke(
                                    1.dp,
                                    SculptPalette.CardioPrimary.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = streakFg,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .graphicsLayer {
                                                val flameScale = flameScaleState?.value ?: 1f
                                                scaleX = flameScale
                                                scaleY = flameScale
                                            }
                                    )
                                    RollingNumericContent(
                                        targetState = state.currentStreakDays,
                                        label = "headerStreakDays",
                                        ascendingByComparison = { o, n -> n >= o }
                                    ) { days ->
                                        Text(
                                            text = "${days}d",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = streakFg,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Box {
                            val canGoNext = state.selectedDateIso < todayIso
                            val currentParsed = runCatching { LocalDate.parse(state.selectedDateIso) }
                                .getOrDefault(today)
                            FittrWingDatePill(
                                label = displayDate,
                                isAccentHighlight = state.selectedDateIso != todayIso,
                                onPreviousDay = {
                                    val prevIso = currentParsed.minusDays(1).toString()
                                    if (prevIso >= today.minusDays(6).toString()) {
                                        onEvent(TrainEvent.SelectDate(prevIso))
                                    }
                                },
                                onPickDate = { showDateMenu = true },
                                onNextDay = {
                                    val nextIso = currentParsed.plusDays(1).toString()
                                    if (nextIso <= todayIso) {
                                        onEvent(TrainEvent.SelectDate(nextIso))
                                    }
                                },
                                canGoNext = canGoNext,
                                showIcon = false
                            )

                            DropdownMenu(
                                expanded = showDateMenu,
                                onDismissRequest = { showDateMenu = false }
                            ) {
                                (0L..6L).forEach { daysAgo ->
                                    val candidate = today.minusDays(daysAgo)
                                    val candidateIso = candidate.toString()
                                    val optionLabel = when (daysAgo) {
                                        0L -> "Today (${candidate.format(DateTimeFormatter.ofPattern("MMM d"))})"
                                        1L -> "Yesterday (${candidate.format(DateTimeFormatter.ofPattern("MMM d"))})"
                                        else -> candidate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = optionLabel,
                                                fontWeight = if (candidateIso == state.selectedDateIso) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                                color = if (candidateIso == state.selectedDateIso) {
                                                    accent.text
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        onClick = {
                                            showDateMenu = false
                                            onEvent(TrainEvent.SelectDate(candidateIso))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Horizontal Scrollable Pill Switcher + External Cardio Pill (10dp below title)
            item(key = "split_switcher") {
                SplitPillSwitcher(
                    activeTab = state.activeUnifiedTab,
                    onSelectTab = { tab -> onEvent(TrainEvent.SelectUnifiedTab(tab)) },
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (state.selectedDateIso != todayIso) {
                item(key = "past_date_banner") {
                    Surface(
                        modifier = Modifier.animateItem(
                            fadeInSpec = SculptMotion.fastTween(reducedMotion),
                            fadeOutSpec = SculptMotion.fastExitTween(reducedMotion),
                            placementSpec = if (reducedMotion) null else SculptMotion.snappySpring()
                        ),
                        shape = SculptShapes.RowRadius,
                        color = accent.softContainer.copy(alpha = if (darkTheme) 0.5f else 0.72f),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Editing $displayDate",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent.onSoftContainer
                                )
                                Text(
                                    text = "Past session",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onEvent(TrainEvent.SelectDate(todayIso)) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Back to Today", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Hero Summary Liquid Glass Card with Progress Ring & FlowRow Pills
            // The banners live in the same item so they leave no empty gap while hidden.
            item(key = "hero_card") {
                // Animated Rest Day / Streak Freeze Recovery Banner
                AnimatedVisibility(
                    visible = state.sessionStatus != SessionStatus.WORKOUT,
                    enter = SculptMotion.expandRevealEnter(reducedMotion),
                    exit = SculptMotion.expandRevealExit(reducedMotion)
                ) {
                    val isFrozen = state.sessionStatus == SessionStatus.STREAK_FREEZE
                    Surface(
                        modifier = Modifier.padding(bottom = 14.dp),
                        shape = SculptShapes.RowRadius,
                        color = if (isFrozen) {
                            SculptPalette.InfoBlue.copy(alpha = if (darkTheme) 0.20f else 0.12f)
                        } else {
                            accent.softContainer.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isFrozen) SculptPalette.InfoBlue.copy(alpha = 0.45f)
                            else accent.primary.copy(alpha = 0.28f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isFrozen) Icons.Rounded.AcUnit else Icons.Rounded.Hotel,
                                contentDescription = null,
                                tint = if (isFrozen) SculptPalette.InfoBlue else accent.text,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isFrozen) {
                                    "Streak freeze active today — logging any exercise turns it back into a gym day."
                                } else {
                                    "Marked as rest day — tap any exercise if you trained instead."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Health Connect (opt-in): a soft line after a short night, when no cycle note shows.
                AnimatedVisibility(
                    visible = state.recoveryNote != null && state.cycleDayNote == null &&
                        state.sessionStatus == SessionStatus.WORKOUT,
                    enter = SculptMotion.expandRevealEnter(reducedMotion),
                    exit = SculptMotion.expandRevealExit(reducedMotion)
                ) {
                    state.recoveryNote?.let { note ->
                        Box(modifier = Modifier.padding(bottom = 14.dp)) { RecoveryNoteCard(note = note) }
                    }
                }

                // Cycle-aware training (opt-in): a soft note on likely harder days, never a rule.
                AnimatedVisibility(
                    visible = state.cycleDayNote != null && state.sessionStatus == SessionStatus.WORKOUT,
                    enter = SculptMotion.expandRevealEnter(reducedMotion),
                    exit = SculptMotion.expandRevealExit(reducedMotion)
                ) {
                    state.cycleDayNote?.let { note ->
                        Box(modifier = Modifier.padding(bottom = 14.dp)) { CycleDayNoteCard(note = note, onDismiss = { onEvent(TrainEvent.DismissCycleNote) }) }
                    }
                }

                LiquidGlassSurface(
                    shape = SculptShapes.CardRadius,
                    elevation = 10.dp,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val progressTitle = when {
                                    !state.isLoaded -> "Loading your day"
                                    state.isWorkoutComplete -> "Session complete!"
                                    state.selectedDayType == WorkoutDayType.STRETCH ->
                                        "${state.completedStretchCount} of ${state.mandatoryStretches.size} stretches"
                                    state.selectedDayType == WorkoutDayType.REST_CARDIO ->
                                        "Timed cardio session"
                                    state.hasLoggedWork -> "About ${state.estimatedMinutesLeft} min left"
                                    else -> "About ${state.estimatedMinutesLeft} min"
                                }
                                AnimatedContent(
                                    targetState = progressTitle,
                                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                                    label = "heroProgressTitle"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 18.sp,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                val subtitle = when {
                                    !state.isLoaded -> " "
                                    state.selectedDayType == WorkoutDayType.STRETCH -> {
                                        val remaining = (state.mandatoryStretches.size - state.completedStretchCount)
                                            .coerceAtLeast(0)
                                        when {
                                            remaining == 0 -> "All stretches done for today!"
                                            remaining == 1 -> "1 stretch left"
                                            else -> "$remaining stretches left"
                                        }
                                    }
                                    state.isWorkoutComplete -> "Everything on today's list is logged."
                                    state.selectedDayType == WorkoutDayType.REST_CARDIO ->
                                        "Tap any cardio item to set your timer and duration."
                                    state.mustExercisesRemaining == 1 -> "1 key lift left"
                                    state.mustExercisesRemaining > 1 ->
                                        "${state.mustExercisesRemaining} key lifts left"
                                    state.hasLoggedWork -> "All key lifts done for today!"
                                    else -> "Ready to lift"
                                }
                                AnimatedContent(
                                    targetState = subtitle,
                                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                                    label = "heroSubtitle"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                state.todayCycleTag?.let { cycle ->
                                    Text(
                                        text = "${cycle.label}: ${cycle.guidance}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.text
                                    )
                                }
                            }

                            val ringDone = if (state.selectedDayType == WorkoutDayType.STRETCH) {
                                state.completedStretchCount
                            } else {
                                state.completedExerciseCount
                            }
                            val ringTotal = if (state.selectedDayType == WorkoutDayType.STRETCH) {
                                state.mandatoryStretches.size
                            } else {
                                state.planExerciseCount
                            }
                            if (state.isLoaded) {
                                AnimatedWorkoutProgressRing(
                                    completed = ringDone,
                                    total = ringTotal,
                                    size = 44.dp,
                                    strokeWidth = 4.dp,
                                    showDoneLabel = false
                                )
                            } else {
                                Spacer(modifier = Modifier.size(44.dp))
                            }
                        }

                        // The one primary action on Train: go into the focused live workout.
                        val canGoLive = state.selectedDayType != WorkoutDayType.STRETCH &&
                            state.planExerciseCount > 0
                        AnimatedVisibility(
                            visible = canGoLive,
                            enter = SculptMotion.expandRevealEnter(reducedMotion),
                            exit = SculptMotion.expandRevealExit(reducedMotion)
                        ) {
                            val liveLabel = when {
                                state.isWorkoutComplete -> "Review workout"
                                liveStartedAtMs != null -> "Resume workout"
                                state.hasLoggedWork -> "Continue workout"
                                else -> "Start workout"
                            }
                            val ctaInteraction = remember { MutableInteractionSource() }
                            val ctaColor by animateColorAsState(
                                targetValue = accent.primary,
                                animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                                label = "trainStartCtaBg"
                            )
                            Button(
                                onClick = onStartLiveWorkout,
                                interactionSource = ctaInteraction,
                                shape = SculptShapes.PillRadius,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ctaColor,
                                    contentColor = accent.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .sculptPressScale(ctaInteraction, 0.96f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AnimatedContent(
                                    targetState = liveLabel,
                                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                                    label = "trainStartCtaLabel"
                                ) { text ->
                                    Text(text = text, style = MaterialTheme.typography.titleMedium)
                                }
                                if (liveStartedAtMs != null && !state.isWorkoutComplete) {
                                    LiveClock(startedAtMs = liveStartedAtMs)
                                }
                            }
                        }

                        // Compact single-line stats row (Arrangement.SpaceBetween keeps Large font comfortable).
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start)
                        ) {
                            val stretchGreen = if (darkTheme) Color(0xFF34D399) else Color(0xFF047857)
                            val waterBlue = SculptPalette.InfoBlue.asText()
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                if (state.selectedDayType != WorkoutDayType.STRETCH &&
                                    state.mandatoryStretches.isNotEmpty()
                                ) {
                                    TrainQuickAction(
                                        icon = Icons.Rounded.AccessibilityNew,
                                        tint = stretchGreen,
                                        label = "${state.completedStretchCount}/${state.mandatoryStretches.size} stretch",
                                        onClick = { onEvent(TrainEvent.OpenStretchSheet(true)) }
                                    )
                                }

                                if (!state.isTimerRunning &&
                                    state.selectedDayType != WorkoutDayType.REST_CARDIO &&
                                    state.selectedDayType != WorkoutDayType.STRETCH
                                ) {
                                    TrainQuickAction(
                                        icon = Icons.Rounded.Timer,
                                        tint = accent.text,
                                        label = "${formatRestSeconds(state.defaultRestSeconds)} rest",
                                        onClick = {
                                            onEvent(
                                                TrainEvent.StartTimer(
                                                    seconds = state.defaultRestSeconds,
                                                    label = "Rest"
                                                )
                                            )
                                        }
                                    )
                                }

                                TrainQuickAction(
                                    icon = Icons.Rounded.WaterDrop,
                                    tint = waterBlue,
                                    label = formatLitres(state.hydrationMl),
                                    onClick = { onEvent(TrainEvent.OpenHydrationSheet(true)) },
                                    modifier = Modifier.semantics { contentDescription = "Hydration" }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(CircleShape)
                                    .clickable { onEvent(TrainEvent.AddHydration(250)) }
                                    .padding(horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SculptPalette.InfoBlue.copy(alpha = if (darkTheme) 0.20f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add 250 ml of water",
                                        tint = waterBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = state.isWorkoutComplete,
                            enter = scaleIn(
                                animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                                initialScale = 0.72f
                            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SculptShapes.InnerThumbRadius)
                                    .clickable { onEvent(TrainEvent.OpenRecap) },
                                shape = SculptShapes.InnerThumbRadius,
                                color = SculptPalette.SuccessGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SculptPalette.SuccessGreen.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SculptPalette.SuccessGreen.asText(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "View recap and share",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = SculptPalette.SuccessGreen.asText(),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Muscle Filter Pills (10dp above via top = 2.dp + 8dp spacedBy, 8dp below)
            if (state.availableMuscles.size > 1) {
                item(key = "muscle_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        item(key = "all_muscles") {
                            SculptChip(
                                label = "All",
                                selected = state.selectedMuscleFilter == null,
                                onClick = { onEvent(TrainEvent.SelectMuscleFilter(null)) }
                            )
                        }
                        items(items = state.availableMuscles, key = { it.name }) { muscle ->
                            SculptChip(
                                label = muscle.label,
                                selected = state.selectedMuscleFilter == muscle,
                                onClick = { onEvent(TrainEvent.SelectMuscleFilter(muscle)) }
                            )
                        }
                    }
                }
            }

            // Workout Items vs Tab-Separated Pre & Post Stretch Sections
            if (state.selectedDayType == WorkoutDayType.STRETCH) {
                val preList = state.exercises.filter { it.stretchPhase == StretchPhase.PRE_WORKOUT }
                val postList = state.exercises.filter { it.stretchPhase != StretchPhase.PRE_WORKOUT }
                val activeList = if (state.selectedStretchPhase == StretchPhase.PRE_WORKOUT) {
                    preList
                } else {
                    postList
                }

                item(key = "stretch_phase_tabs") {
                    val preDone = preList.count { it.id in state.completedStretchIds }
                    val postDone = postList.count { it.id in state.completedStretchIds }
                    FittrUnderlineTabs(
                        items = listOf(StretchPhase.PRE_WORKOUT, StretchPhase.POST_WORKOUT),
                        selectedItem = state.selectedStretchPhase,
                        labelOf = { phase ->
                            if (phase == StretchPhase.PRE_WORKOUT) {
                                "Pre-workout ($preDone/${preList.size})"
                            } else {
                                "Post-workout ($postDone/${postList.size})"
                            }
                        },
                        accentColor = accent.primary,
                        onSelect = { phase -> onEvent(TrainEvent.SelectStretchPhase(phase)) }
                    )
                }

                // One content type for every exercise card: when the day changes, the new day's
                // cards reuse the old cards' composition instead of being built from scratch.
                items(items = activeList, key = { it.id }, contentType = { "exercise" }) { exercise ->
                    ExerciseWorkoutCard(
                        exercise = exercise,
                        logEntry = if (exercise.id in state.completedStretchIds) {
                            ExerciseLogEntry(
                                id = exercise.id,
                                dateIso = state.selectedDateIso,
                                exerciseId = exercise.id,
                                exerciseName = exercise.name,
                                dayType = exercise.dayType,
                                muscleGroup = exercise.muscleGroup,
                                isCompleted = true
                            )
                        } else {
                            null
                        },
                        previousHint = null,
                        weightUnit = state.weightUnit,
                        isExpanded = false,
                        onToggleExpand = {},
                        onToggleComplete = { onEvent(TrainEvent.ToggleStretch(exercise.id)) },
                        onSaveSets = { _, _ -> },
                        onStartTimer = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) },
                        onOpenGuide = { onEvent(TrainEvent.OpenGuide(exercise)) },
                        // No fade-out: when the day changes, the old day's cards leave at once, so
                        // their slots are reused for the new day's cards (see contentType) and the
                        // new list is not built on top of a list that is still fading away.
                        modifier = Modifier.animateItem(
                            fadeInSpec = SculptMotion.fastTween(reducedMotion),
                            fadeOutSpec = null,
                            placementSpec = if (reducedMotion) null else SculptMotion.snappySpring()
                        )
                    )
                }
            } else {
                items(items = state.exercises, key = { it.id }, contentType = { "exercise" }) { exercise ->
                    ExerciseWorkoutCard(
                        exercise = exercise,
                        logEntry = state.logEntriesByExerciseId[exercise.id],
                        previousHint = state.previousHintsByGroup[exercise.prGroupId],
                        weightUnit = state.weightUnit,
                        isExpanded = exercise.id in expandedExerciseIds,
                        onToggleExpand = {
                            expandedExerciseIds = if (exercise.id in expandedExerciseIds) {
                                expandedExerciseIds - exercise.id
                            } else {
                                expandedExerciseIds + exercise.id
                            }
                        },
                        onToggleComplete = { onEvent(TrainEvent.ToggleExercise(exercise)) },
                        onSaveSets = { sets, startRest ->
                            onEvent(TrainEvent.SaveExerciseSets(exercise, sets, startRest))
                        },
                        onStartTimer = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) },
                        onOpenGuide = { onEvent(TrainEvent.OpenGuide(exercise)) },
                        swappedFromName = state.swappedOriginalByDisplayedId[exercise.id]?.name,
                        flexEnabled = state.cycleFlexEnabled,
                        onOpenSwap = if (exercise.isPrePostStretch) null else {
                            { onEvent(TrainEvent.OpenSwapSheet(exercise)) }
                        },
                        routineDayLabel = state.selectedDayType.label,
                        onRemoveFromRoutine = if (exercise.isPrePostStretch) null else {
                            { onEvent(TrainEvent.RemoveFromRoutine(exercise.id)) }
                        },
                        plateLoading = state.plateLoadingFor(exercise),
                        onSetEffort = { effort -> onEvent(TrainEvent.SetExerciseEffort(exercise, effort)) },
                        // No fade-out: when the day changes, the old day's cards leave at once, so
                        // their slots are reused for the new day's cards (see contentType) and the
                        // new list is not built on top of a list that is still fading away.
                        modifier = Modifier.animateItem(
                            fadeInSpec = SculptMotion.fastTween(reducedMotion),
                            fadeOutSpec = null,
                            placementSpec = if (reducedMotion) null else SculptMotion.snappySpring()
                        )
                    )
                }
            }

            item(key = "add_exercise_cta") {
                val addInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sculptPressScale(addInteraction, 0.97f)
                        .clip(SculptShapes.CardRadius)
                        .clickable(interactionSource = addInteraction, indication = null) {
                            onOpenAddExercises(state.selectedDayType)
                        },
                    shape = SculptShapes.CardRadius,
                    color = accent.softContainer.copy(alpha = if (darkTheme) 0.36f else 0.52f),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.38f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = accent.text,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add exercise from library",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent.onSoftContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (state.removedFromDayCount > 0) {
                item(key = "restore_removed") {
                    val count = state.removedFromDayCount
                    Text(
                        text = if (count == 1) "Bring back 1 removed exercise" else "Bring back $count removed exercises",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.PillRadius)
                            .clickable(role = Role.Button) { onEvent(TrainEvent.RestoreRemovedForDay) }
                            .heightIn(min = 48.dp)
                            .wrapContentHeight(Alignment.CenterVertically)
                    )
                }
            }
        }

        // Opaque High-Contrast Rest/Cardio Timer Dock with Live Draining Progress Bar & Final-5s Pulse
        AnimatedVisibility(
            visible = state.isTimerRunning,
            enter = SculptMotion.dockEnter(reducedMotion),
            exit = SculptMotion.dockExit(reducedMotion),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = SculptBottomBarDefaults.TotalHeight + 8.dp)
        ) {
            RestTimerDock(
                remainingSec = state.timerRemainingSec,
                totalSec = state.timerTotalSec,
                label = state.timerLabel,
                nextExerciseName = state.timerNextExerciseName,
                onAdjust = { delta -> onEvent(TrainEvent.AdjustTimer(delta)) },
                onStop = { onEvent(TrainEvent.StopTimer) }
            )
        }
    }

    if (state.showStretchSheet) {
        StretchChecklistSheet(
            stretches = state.mandatoryStretches,
            completedStretchIds = state.completedStretchIds,
            onToggleStretch = { id -> onEvent(TrainEvent.ToggleStretch(id)) },
            onOpenGuide = { ex ->
                onEvent(TrainEvent.OpenStretchSheet(false))
                onEvent(TrainEvent.OpenGuide(ex))
            },
            onDismiss = { onEvent(TrainEvent.OpenStretchSheet(false)) }
        )
    }

    MachineSwapSheetHost(state = state, onEvent = onEvent)

    state.activeGuideExercise?.let { guideExercise ->
        ExerciseGuideSheet(
            exercise = guideExercise,
            existingLog = state.logEntriesByExerciseId[guideExercise.id],
            weightUnit = state.weightUnit,
            previousHint = state.previousHintsByGroup[guideExercise.prGroupId],
            selectedDateLabel = if (state.selectedDateIso != todayIso) displayDate else null,
            swappedFrom = state.swappedOriginalByDisplayedId[guideExercise.id],
            swapAlternatives = state.activeSwapAlternatives,
            onSwapExercise = { originalId, replacement ->
                onEvent(TrainEvent.SwapExercise(originalId, replacement))
            },
            onChooseFromAll = if (state.exercises.any { it.id == guideExercise.id }) {
                { onEvent(TrainEvent.OpenSwapSheet(guideExercise, showAll = true)) }
            } else {
                null
            },
            onDismiss = { onEvent(TrainEvent.CloseGuide) },
            onStartTimer = { secs, label ->
                onEvent(TrainEvent.StartTimer(secs, label))
                onEvent(TrainEvent.CloseGuide)
            },
            onSaveMetrics = { weight, sets, reps, notes ->
                onEvent(TrainEvent.SaveExerciseMetrics(guideExercise, weight, sets, reps, notes))
            },
            onMarkHoldComplete = {
                onEvent(TrainEvent.ToggleExercise(guideExercise))
                onEvent(TrainEvent.CloseGuide)
            },
            canRemoveFromRoutine = !guideExercise.isPrePostStretch && state.exercises.any { it.id == guideExercise.id },
            routineDayLabel = state.selectedDayType.label,
            onRemoveFromRoutine = {
                onEvent(TrainEvent.RemoveFromRoutine(guideExercise.id))
            },
            onSaveSets = { sets, startRest ->
                onEvent(TrainEvent.SaveExerciseSets(guideExercise, sets, startRest))
            },
            onSetEffort = { effort -> onEvent(TrainEvent.SetExerciseEffort(guideExercise, effort)) },
            flexEnabled = state.cycleFlexEnabled,
            plateLoading = state.plateLoadingFor(guideExercise),
            onSetPlatesShown = { shown -> onEvent(TrainEvent.SetPlatesShown(guideExercise.id, shown)) },
            onSaveNote = { notes -> onEvent(TrainEvent.SaveExerciseNote(guideExercise, notes)) },
            difficultyFeedbackMessage = difficultyFeedback?.takeIf { it.first == guideExercise.id }?.second,
            onStartRest = { secs, label -> onEvent(TrainEvent.StartTimer(secs, label)) }
        )
    }

    if (state.showHydrationSheet) {
        HydrationTrackerSheet(
            hydrationMl = state.hydrationMl,
            targetMl = state.hydrationTargetMl,
            onAdjustHydration = { delta -> onEvent(TrainEvent.AddHydration(delta)) },
            onDismiss = { onEvent(TrainEvent.OpenHydrationSheet(false)) }
        )
    }

    state.activeRecap?.let { recap ->
        WorkoutRecapShareSheet(
            recap = recap,
            weightUnit = state.weightUnit,
            onOpenUnlockedPerk = { perk ->
                onEvent(TrainEvent.DismissRecap)
                onOpenUnlockedPerk(perk)
            },
            onDismiss = { onEvent(TrainEvent.DismissRecap) }
        )
    }
}

/** The running workout's clock, on its own so only this text redraws each second. */
@Composable
private fun LiveClock(startedAtMs: Long) {
    Text(
        text = "  ·  ${formatElapsed(rememberElapsedSeconds(startedAtMs))}",
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun TrainQuickAction(
    icon: ImageVector,
    tint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(SculptShapes.PillRadius)
            .clickable(onClick = onClick)
            .heightIn(min = 32.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** One-line screen title (24-26sp bold), stepped down only when it can't fit beside the streak and date. */
@Composable
private fun FittedTitle(text: String) {
    val style = SculptText.ScreenTitle
    val measurer = rememberTextMeasurer()
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints {
        val room = constraints.maxWidth
        val fitSize = remember(text, room, style, measurer, fontScale) {
            (style.fontSize.value.toInt() downTo 18).firstOrNull { size ->
                measurer.measure(text, style.copy(fontSize = size.sp), softWrap = false, maxLines = 1).size.width <= room
            }
        }
        val finalSize = fitSize ?: 20
        Text(
            text = text,
            style = style.copy(
                fontSize = finalSize.sp,
                lineHeight = (finalSize * 1.18f).sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = if (fitSize != null) 1 else 2,
            softWrap = fitSize == null,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RecoveryNoteCard(note: String) {
    val accent = LocalSplitAccent.current
    Surface(
        shape = SculptShapes.RowRadius,
        color = accent.softContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = accent.onSoftContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = accent.onSoftContainer
            )
        }
    }
}
