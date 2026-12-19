package com.sculptflow.app.presentation.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.MuscleFilterPill
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.TabularDisplayStyle
import com.sculptflow.app.designsystem.theme.accentColors
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.DailyWorkoutLog
import com.sculptflow.domain.model.MonthlyWrappedSummary
import com.sculptflow.domain.model.SessionStatus
import com.sculptflow.domain.model.UnifiedSplitTab
import com.sculptflow.domain.model.WorkoutDayType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FreezeBlue = Color(0xFF0EA5E9)
private val RestLavender = Color(0xFF8B5CF6)
private val CycleRose = Color(0xFFD65A86)

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onEvent: (CalendarEvent) -> Unit,
    onQuickStartDateInTrain: (dateIso: String, dayType: WorkoutDayType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val today = LocalDate.now()
    val todayIso = today.toString()
    val freezeSummary = state.stats.freezeSummary

    val todayRingPulseAlpha = if (!reducedMotion) {
        val t = rememberInfiniteTransition(label = "todayRingPulse")
        t.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "todayBorderAlpha"
        ).value
    } else {
        1f
    }

    val bottomClearance = rememberBottomNavClearance(28.dp)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "calendar_header") {
            Text(
                text = "Calendar",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Animated Missed-Yesterday Rescue Prompt
        item(key = "missed_yesterday_rescue_host") {
            val yesterdayIso = freezeSummary.missedYesterdayDateIso
            AnimatedVisibility(
                visible = yesterdayIso != null,
                enter = expandVertically(
                    animationSpec = if (reducedMotion) tween(0) else SculptMotion.gentleSpring()
                ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                exit = shrinkVertically() + fadeOut(SculptMotion.fastTween(reducedMotion))
            ) {
                if (yesterdayIso != null) {
                    Surface(
                        shape = SculptShapes.CardRadius,
                        color = FreezeBlue.copy(alpha = if (darkTheme) 0.18f else 0.10f),
                        border = BorderStroke(1.dp, FreezeBlue.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = FreezeBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Protect your streak from yesterday?",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Use 1 of your ${freezeSummary.freezesRemaining} monthly Streak Freezes for $yesterdayIso, or mark it as a Rest Day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onEvent(CalendarEvent.ApplyStreakFreeze(yesterdayIso)) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FreezeBlue,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Text("Use Freeze", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { onEvent(CalendarEvent.MarkRestDay(yesterdayIso)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Text("Mark Rest Day", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified Hevy + Fittr Hairline Streak / Rest Days & Monthly Streak Freezes Card
        item(key = "stat_row") {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val flameColor = Color(0xFFF97316)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = flameColor.copy(alpha = if (darkTheme) 0.22f else 0.14f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = flameColor,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${state.stats.currentStreakDays}d Streak",
                                    style = TabularDisplayStyle.copy(
                                        fontSize = 15.5.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = SculptPalette.CardioPrimary,
                                    maxLines = 2
                                )
                                Text(
                                    text = "${state.stats.totalGymDays} gym days · ${state.stats.pullCount}/${state.stats.pushCount}/${state.stats.legsAndPeachCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }

                        VerticalDivider(
                            modifier = Modifier.height(34.dp),
                            thickness = 0.8.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RestLavender.copy(alpha = if (darkTheme) 0.22f else 0.14f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = RestLavender,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${state.stats.restDayCount} Rest Days",
                                    style = TabularDisplayStyle.copy(
                                        fontSize = 15.5.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = RestLavender,
                                    maxLines = 2
                                )
                                Text(
                                    text = "${state.stats.freezeCount} freezes used",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monthly Streak Freezes",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${freezeSummary.freezesRemaining} of ${freezeSummary.monthlyAllowance} left • Resets 1st of month",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(freezeSummary.monthlyAllowance) { index ->
                                val isAvailable = index < freezeSummary.freezesRemaining
                                val iconScale by animateFloatAsState(
                                    targetValue = if (isAvailable) 1f else 0.72f,
                                    animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                                    label = "freezeChipScale_$index"
                                )
                                val chipBg by animateColorAsState(
                                    targetValue = if (isAvailable) {
                                        FreezeBlue.copy(alpha = 0.20f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "freezeChipBg_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                        .clip(CircleShape)
                                        .background(chipBg)
                                        .border(
                                            0.9.dp,
                                            if (isAvailable) FreezeBlue else MaterialTheme.colorScheme.outline,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = null,
                                        tint = if (isAvailable) {
                                            FreezeBlue
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Check-in Strip
        item(key = "weekly_strip") {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This Week",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${state.thisWeekActiveCount}/7 days covered",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.currentWeekDates.forEach { day ->
                            val iso = day.toString()
                            val log = state.logsByDate[iso]
                            val isToday = iso == todayIso
                            val targetDotColor = when {
                                log?.hasWorkoutActivity == true -> log.dayType.accentColors(darkTheme).primary
                                log?.isStreakFrozen == true -> FreezeBlue
                                log?.isRestDay == true -> RestLavender
                                else -> Color.Transparent
                            }
                            val animatedDotColor by animateColorAsState(
                                targetValue = targetDotColor,
                                animationSpec = SculptMotion.fastTween(reducedMotion),
                                label = "weekDot_$iso"
                            )
                            val dotInteraction = remember(iso) { MutableInteractionSource() }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .sculptPressScale(dotInteraction, 0.90f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        interactionSource = dotInteraction,
                                        indication = null
                                    ) { onEvent(CalendarEvent.OpenDateSheet(iso)) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) accent.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(animatedDotColor)
                                        .border(
                                            width = if (isToday) 2.dp else 1.dp,
                                            color = if (isToday) {
                                                accent.primary.copy(alpha = todayRingPulseAlpha)
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (targetDotColor != Color.Transparent) Color.White
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Split Filter Chips (Wrapping FlowRow so Cardio never clips horizontally)
        item(key = "split_filters") {
            CalendarSplitFilterChips(
                selectedFilter = state.splitFilter,
                onSelectFilter = { onEvent(CalendarEvent.SelectSplitFilter(it)) }
            )
        }

        // Monthly Calendar Card with Directional Slide Month Transitions
        item(key = "month_grid") {
            Surface(
                shape = SculptShapes.CardRadius,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onEvent(CalendarEvent.PreviousMonth) }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous Month"
                            )
                        }
                        AnimatedContent(
                            targetState = state.displayedMonth,
                            transitionSpec = {
                                if (reducedMotion) {
                                    ContentTransform(fadeIn(tween(90)), fadeOut(tween(90)))
                                } else {
                                    val forward = targetState.isAfter(initialState)
                                    val enter = slideInHorizontally(tween(220)) { w ->
                                        if (forward) w / 4 else -w / 4
                                    } + fadeIn(tween(200))
                                    val exit = slideOutHorizontally(tween(180)) { w ->
                                        if (forward) -w / 4 else w / 4
                                    } + fadeOut(tween(150))
                                    ContentTransform(enter, exit)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "monthTitleSlide"
                        ) { ym ->
                            Text(
                                text = "${
                                    ym.month.getDisplayName(
                                        TextStyle.FULL,
                                        Locale.getDefault()
                                    )
                                } ${ym.year}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        IconButton(onClick = { onEvent(CalendarEvent.NextMonth) }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next Month"
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayLbl ->
                            Text(
                                text = dayLbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = state.displayedMonth,
                        transitionSpec = {
                            if (reducedMotion) {
                                ContentTransform(fadeIn(tween(100)), fadeOut(tween(90)))
                            } else {
                                val forward = targetState.isAfter(initialState)
                                val enter = slideInHorizontally(tween(240)) { w ->
                                    if (forward) w / 3 else -w / 3
                                } + fadeIn(tween(220))
                                val exit = slideOutHorizontally(tween(190)) { w ->
                                    if (forward) -w / 3 else w / 3
                                } + fadeOut(tween(160))
                                ContentTransform(enter, exit)
                            }
                        },
                        label = "monthGridSlide"
                    ) { month ->
                        val firstOfMonth = month.atDay(1)
                        val offset = (firstOfMonth.dayOfWeek.value - 1).coerceAtLeast(0)
                        val totalDays = month.lengthOfMonth()
                        val totalCells = ((offset + totalDays + 6) / 7) * 7

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowStart in 0 until totalCells step 7) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIndex = rowStart + col
                                        val dayNum = cellIndex - offset + 1
                                        if (dayNum in 1..totalDays) {
                                            val cellDate = month.atDay(dayNum)
                                            val cellIso = cellDate.toString()
                                            val log = state.logsByDate[cellIso]
                                            val matchesFilter = state.matchesSplitFilter(log)
                                            val isToday = cellIso == todayIso

                                            val targetCellColor = when {
                                                log?.hasWorkoutActivity == true && matchesFilter ->
                                                    log.dayType.accentColors(darkTheme).primary
                                                log?.isStreakFrozen == true && state.splitFilter == null ->
                                                    FreezeBlue.copy(alpha = 0.85f)
                                                log?.isRestDay == true && state.splitFilter == null ->
                                                    RestLavender.copy(alpha = 0.25f)
                                                else -> Color.Transparent
                                            }
                                            val animatedCellColor by animateColorAsState(
                                                targetValue = targetCellColor,
                                                animationSpec = SculptMotion.fastTween(reducedMotion),
                                                label = "cellColor_$cellIso"
                                            )

                                            val borderStrokeColor = when {
                                                isToday -> accent.primary.copy(alpha = todayRingPulseAlpha)
                                                log?.isRestDay == true && state.splitFilter == null ->
                                                    RestLavender.copy(alpha = 0.65f)
                                                log?.isStreakFrozen == true && state.splitFilter == null ->
                                                    FreezeBlue
                                                else -> Color.Transparent
                                            }
                                            val cellInteraction = remember(cellIso) { MutableInteractionSource() }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .sculptPressScale(cellInteraction, 0.90f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(animatedCellColor)
                                                    .then(
                                                        if (borderStrokeColor != Color.Transparent) {
                                                            Modifier.border(
                                                                width = if (isToday) 2.dp else 1.2.dp,
                                                                color = borderStrokeColor,
                                                                shape = RoundedCornerShape(12.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .clickable(
                                                        interactionSource = cellInteraction,
                                                        indication = null
                                                    ) { onEvent(CalendarEvent.OpenDateSheet(cellIso)) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val isDarkFill =
                                                    (log?.hasWorkoutActivity == true && matchesFilter) ||
                                                        (log?.isStreakFrozen == true && state.splitFilter == null)
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (isToday || isDarkFill) {
                                                            FontWeight.Bold
                                                        } else {
                                                            FontWeight.Medium
                                                        }
                                                    ),
                                                    color = if (isDarkFill) {
                                                        Color.White
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    }
                                                )
                                                if (log?.cyclePhaseTag != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .padding(bottom = 4.dp)
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isDarkFill) Color.White else CycleRose
                                                            )
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalendarLegendItem(color = accent.primary, label = "Workout")
                        CalendarLegendItem(color = FreezeBlue, label = "Freeze")
                        CalendarLegendItem(color = RestLavender, label = "Rest")
                        CalendarLegendItem(color = CycleRose, label = "Cycle")
                    }
                }
            }
        }
    }

    if (state.showDaySheet) {
        CalendarDayActionSheet(
            dateIso = state.selectedDateIso,
            log = state.selectedDayLog,
            freezesRemaining = freezeSummary.freezesRemaining,
            frozenDates = freezeSummary.frozenDates,
            onDismiss = { onEvent(CalendarEvent.CloseDateSheet) },
            onOpenInTrain = { dayType ->
                onEvent(CalendarEvent.CloseDateSheet)
                onQuickStartDateInTrain(state.selectedDateIso, dayType)
            },
            onMarkRestDay = { onEvent(CalendarEvent.MarkRestDay(state.selectedDateIso)) },
            onApplyFreeze = { onEvent(CalendarEvent.ApplyStreakFreeze(state.selectedDateIso)) },
            onSetCyclePhase = { tag ->
                onEvent(CalendarEvent.SetCyclePhase(state.selectedDateIso, tag))
            },
            onClear = { onEvent(CalendarEvent.ClearDateLog(state.selectedDateIso)) }
        )
    }
}

@Composable
private fun CalendarLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarSplitFilterChips(
    selectedFilter: UnifiedSplitTab?,
    onSelectFilter: (UnifiedSplitTab?) -> Unit
) {
    val filters = listOf(
        UnifiedSplitTab.PULL,
        UnifiedSplitTab.PUSH,
        UnifiedSplitTab.LEGS_PEACH,
        UnifiedSplitTab.REST_CARDIO
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MuscleFilterPill(
            label = "All",
            selected = selectedFilter == null,
            onClick = { onSelectFilter(null) }
        )
        filters.forEach { filter ->
            MuscleFilterPill(
                label = filter.label,
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDayActionSheet(
    dateIso: String,
    log: DailyWorkoutLog?,
    freezesRemaining: Int,
    frozenDates: Set<String>,
    onDismiss: () -> Unit,
    onOpenInTrain: (WorkoutDayType?) -> Unit,
    onMarkRestDay: () -> Unit,
    onApplyFreeze: () -> Unit,
    onSetCyclePhase: (CycleEnergyTag?) -> Unit,
    onClear: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
    val today = LocalDate.now()
    val canApplyFreeze = parsedDate != null &&
        YearMonth.from(parsedDate) == YearMonth.from(today) &&
        !parsedDate.isAfter(today) &&
        (freezesRemaining > 0 || dateIso in frozenDates)

    val prettyDate = parsedDate?.format(DateTimeFormatter.ofPattern("EEEE, MMM d")) ?: dateIso

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = prettyDate,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            when {
                log?.isStreakFrozen == true -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = FreezeBlue.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, FreezeBlue.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = FreezeBlue)
                            Text(
                                text = "Streak Freeze active — your continuous streak was protected on this day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                log?.isRestDay == true -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RestLavender.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RestLavender.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Hotel, contentDescription = null, tint = RestLavender)
                            Text(
                                text = "Marked as Rest Day — intentional recovery logged.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                log != null && log.completedCount > 0 -> {
                    Text(
                        text = "${log.dayType.label} • ${log.completedCount} completed",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent.primary
                    )
                    log.completedExercises.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.exerciseName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            val metric = buildString {
                                entry.weightKg?.takeIf { it > 0 }?.let {
                                    append(if (it % 1.0 == 0.0) "${it.toInt()}kg " else "${it}kg ")
                                }
                                entry.completedSets?.let { append("${it}×") }
                                append(entry.completedReps ?: "")
                            }.ifBlank { "Done" }
                            Text(
                                text = metric,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = "No workout or rest logged for this date yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Button(
                onClick = {
                    val jumpDay = if (log?.status == SessionStatus.WORKOUT) log.dayType else null
                    onOpenInTrain(jumpDay)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (log != null && log.hasWorkoutActivity) {
                        "Edit Weights & Exercises in Train"
                    } else {
                        "Log Workout & Weights for This Day"
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkRestDay,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.Hotel, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Rest Day", maxLines = 1, softWrap = false)
                }

                OutlinedButton(
                    onClick = onApplyFreeze,
                    enabled = canApplyFreeze,
                    border = BorderStroke(
                        1.dp,
                        if (canApplyFreeze) FreezeBlue else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = if (canApplyFreeze) FreezeBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Freeze ($freezesRemaining/3)",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = CycleRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Cycle & Energy Tag",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (log?.cyclePhaseTag != null) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CycleRose,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSetCyclePhase(null) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CycleEnergyTag.entries) { tag ->
                        val selected = log?.cyclePhaseTag == tag
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) CycleRose else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) CycleRose else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    onSetCyclePhase(if (selected) null else tag)
                                }
                        ) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                log?.cyclePhaseTag?.let { activeTag ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CycleRose.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, CycleRose.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = activeTag.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (log != null) {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Clear Day Entry",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonthlyWrappedModal(
    wrapped: MonthlyWrappedSummary,
    accentColor: Color,
    softAccentColor: Color,
    onSoftAccentColor: Color,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = softAccentColor
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${wrapped.monthTitle} Wrapped",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Monthly consistency & strength highlights",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Wrapped",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WrappedMetricTile(
                    icon = Icons.Rounded.FitnessCenter,
                    label = "Gym Days",
                    value = "${wrapped.workoutDays}d",
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                WrappedMetricTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Best Streak",
                    value = "${wrapped.longestStreakDays}d",
                    accentColor = SculptPalette.GoldAccent,
                    modifier = Modifier.weight(1f)
                )
                WrappedMetricTile(
                    icon = Icons.Rounded.CardGiftcard,
                    label = "Perks",
                    value = "${wrapped.unlockedPerksCount}",
                    accentColor = SculptPalette.GluteRose,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = softAccentColor,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timeline,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Total Volume Lifted",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = onSoftAccentColor
                        )
                    }
                    Text(
                        text = "${wrapped.totalVolumeKg.toInt()} kg",
                        style = TabularDisplayStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
                        color = accentColor
                    )
                    Text(
                        text = wrapped.tonnageAnalogy,
                        style = MaterialTheme.typography.bodySmall,
                        color = onSoftAccentColor.copy(alpha = 0.9f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WrappedDetailRow(
                        label = "Favorite Split",
                        value = wrapped.favoriteSplitLabel ?: "Log more sessions"
                    )
                    val bestKg = wrapped.bestLiftWeightKg
                    val bestName = wrapped.bestLiftName
                    WrappedDetailRow(
                        label = "Heaviest Lift",
                        value = if (bestName != null && bestKg != null) {
                            val wt = if (bestKg % 1.0 == 0.0) {
                                "${bestKg.toInt()} kg"
                            } else {
                                "$bestKg kg"
                            }
                            "$bestName • $wt"
                        } else {
                            "Log weights to unlock"
                        }
                    )
                    WrappedDetailRow(
                        label = "Recovery Days / Freezes",
                        value = "${wrapped.restDays} rest • ${wrapped.frozenDays} freeze"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun WrappedMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = TabularDisplayStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WrappedDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
