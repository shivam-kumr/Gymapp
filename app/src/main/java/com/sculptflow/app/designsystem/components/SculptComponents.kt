package com.sculptflow.app.designsystem.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.accentColors
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.UnifiedSplitTab
import com.sculptflow.domain.model.WorkoutDayType

/**
 * Vibrant Fittr / Sculpt colored capsule switcher for Workout Splits (`Stretch | Pull | Push | Legs & Peach`)
 * paired with a dedicated accented `Cardio` runner pill. Preserves 100% unclipped labels across 360dp+ phones.
 */
@Composable
fun SplitPillSwitcher(
    activeTab: UnifiedSplitTab,
    onSelectTab: (UnifiedSplitTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val tabs = listOf(
        UnifiedSplitTab.STRETCH,
        UnifiedSplitTab.PULL,
        UnifiedSplitTab.PUSH,
        UnifiedSplitTab.LEGS_PEACH
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        tabs.forEach { tab ->
            val selected = tab == activeTab
            val targetDay = when (tab) {
                UnifiedSplitTab.STRETCH -> WorkoutDayType.STRETCH
                UnifiedSplitTab.PULL -> WorkoutDayType.PULL
                UnifiedSplitTab.PUSH -> WorkoutDayType.PUSH
                UnifiedSplitTab.LEGS_PEACH -> WorkoutDayType.LEGS
                UnifiedSplitTab.REST_CARDIO -> WorkoutDayType.REST_CARDIO
            }
            val tabAccent = targetDay.accentColors(darkTheme)
            val pillBg by animateColorAsState(
                targetValue = if (selected) tabAccent.primary else Color.Transparent,
                animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                label = "splitPillBg"
            )
            val pillFg by animateColorAsState(
                targetValue = if (selected) tabAccent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                label = "splitPillFg"
            )
            val tabInteraction = remember(tab) { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .height(34.dp)
                    .sculptPressScale(tabInteraction, 0.96f)
                    .clip(SculptShapes.PillRadius)
                    .background(pillBg)
                    .semantics { contentDescription = tab.label }
                    .clickable(interactionSource = tabInteraction, indication = null) {
                        onSelectTab(tab)
                    }
                    .padding(horizontal = if (selected) 9.dp else 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = pillFg,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        val isCardioSelected = activeTab == UnifiedSplitTab.REST_CARDIO
        val cardioAccent = WorkoutDayType.REST_CARDIO.accentColors(darkTheme)
        val cardioBg by animateColorAsState(
            targetValue = if (isCardioSelected) {
                cardioAccent.primary
            } else {
                cardioAccent.softContainer.copy(alpha = if (darkTheme) 0.55f else 0.78f)
            },
            animationSpec = SculptMotion.dayColorSpec(reducedMotion),
            label = "cardioPillBg"
        )
        val cardioFg by animateColorAsState(
            targetValue = if (isCardioSelected) cardioAccent.onPrimary else cardioAccent.text,
            animationSpec = SculptMotion.dayColorSpec(reducedMotion),
            label = "cardioPillFg"
        )
        val cardioInteraction = remember { MutableInteractionSource() }

        Surface(
            modifier = Modifier
                .height(34.dp)
                .sculptPressScale(cardioInteraction, 0.94f)
                .clip(SculptShapes.PillRadius)
                .semantics { contentDescription = UnifiedSplitTab.REST_CARDIO.label }
                .clickable(interactionSource = cardioInteraction, indication = null) {
                    onSelectTab(UnifiedSplitTab.REST_CARDIO)
                },
            shape = SculptShapes.PillRadius,
            color = cardioBg,
            border = BorderStroke(
                width = if (isCardioSelected) 1.dp else 0.8.dp,
                color = if (isCardioSelected) cardioAccent.primary else cardioAccent.primary.copy(alpha = 0.36f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsRun,
                    contentDescription = null,
                    tint = cardioFg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = UnifiedSplitTab.REST_CARDIO.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = cardioFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Joined Fittr segmented wing date selector: `[ < ] | [ 📅 Today ] | [ > ]`.
 */
@Composable
fun FittrWingDatePill(
    label: String,
    isAccentHighlight: Boolean = false,
    onPreviousDay: () -> Unit,
    onPickDate: () -> Unit,
    onNextDay: () -> Unit,
    canGoNext: Boolean = true,
    showIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val containerColor = if (darkTheme) SculptPalette.SurfaceDark else SculptPalette.SurfaceLight
    val dividerColor = MaterialTheme.colorScheme.outline
    val borderColor by animateColorAsState(
        targetValue = if (isAccentHighlight) accent.primary.copy(alpha = 0.55f) else dividerColor,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "wingDateBorder"
    )
    val prevInteraction = remember { MutableInteractionSource() }
    val pickInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier.height(44.dp),
        shape = SculptShapes.PillRadius,
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(44.dp)
                    .sculptPressScale(prevInteraction, 0.88f)
                    .semantics { contentDescription = "Previous day" }
                    .clickable(interactionSource = prevInteraction, indication = null, onClick = onPreviousDay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous day",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .height(20.dp)
                    .background(dividerColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(44.dp)
                    .sculptPressScale(pickInteraction, 0.96f)
                    .semantics { contentDescription = "Pick any date" }
                    .clickable(interactionSource = pickInteraction, indication = null, onClick = onPickDate)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showIcon) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = if (isAccentHighlight) accent.text else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                AnimatedContent(
                    targetState = label,
                    transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                    label = "wingDateLabel"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isAccentHighlight) accent.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .height(20.dp)
                    .background(dividerColor)
            )
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(44.dp)
                    .sculptPressScale(nextInteraction, 0.88f)
                    .semantics { contentDescription = "Next day" }
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = null,
                        enabled = canGoNext,
                        onClick = onNextDay
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = if (canGoNext) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Clean Fittr / NTC edge-to-edge underline tab row (zero double-bordered capsule chrome).
 */
@Composable
fun <T> FittrUnderlineTabs(
    items: List<T>,
    selectedItem: T,
    labelOf: (T) -> String,
    accentColor: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    badgeCountOf: (T) -> Int = { 0 }
) {
    val reducedMotion = LocalReducedMotion.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                val badgeCount = badgeCountOf(item)
                val interaction = remember(item) { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "underlineTabFg"
                )
                val indicatorScale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
                    label = "underlineTabScale"
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (selected) accentColor else Color.Transparent,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "underlineTabColor"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .sculptPressScale(interaction, 0.96f)
                        .clickable(interactionSource = interaction, indication = null) {
                            onSelect(item)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.height(42.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = labelOf(item),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        AnimatedVisibility(
                            visible = badgeCount > 0,
                            enter = scaleIn(
                                animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                                initialScale = 0.5f
                            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                            exit = scaleOut(SculptMotion.fastExitTween(reducedMotion)) +
                                fadeOut(SculptMotion.fastExitTween(reducedMotion))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SculptPalette.GluteRose)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(2.5.dp)
                            .graphicsLayer { scaleX = indicatorScale }
                            .clip(SculptShapes.PillRadius)
                            .background(indicatorColor)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}

/**
 * The one selectable chip: filters, ranges, metrics and choices. Selected is always the soft accent
 * fill with an accent outline. 36dp tall; Compose widens the touch area to 48dp.
 */
@Composable
fun SculptChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    dotColor: Color? = null
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }

    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.softContainer else MaterialTheme.colorScheme.surface,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "chipBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) accent.text else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "chipFg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.primary else MaterialTheme.colorScheme.outline,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "chipBorder"
    )

    Surface(
        modifier = modifier
            .sculptPressScale(interaction, 0.95f)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 36.dp),
        shape = SculptShapes.PillRadius,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            if (dotColor != null) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fgColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** The small action next to a title: Log, Add, Compare, New goal, Profile, Wrapped. */
@Composable
fun SculptActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconDescription: String? = null
) {
    val accent = LocalSplitAccent.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .sculptPressScale(interaction, 0.94f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 32.dp),
        shape = SculptShapes.PillRadius,
        color = accent.softContainer,
        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconDescription,
                    tint = accent.onSoftContainer,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = accent.onSoftContainer,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseRowCard(
    exercise: Exercise,
    logEntry: ExerciseLogEntry?,
    previousHint: PreviousPerformanceHint? = null,
    onToggleComplete: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
    swappedFromName: String? = null
) {
    val isCompleted = logEntry?.isCompleted == true
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current

    val interactionSource = remember { MutableInteractionSource() }
    val checkInteraction = remember { MutableInteractionSource() }

    // One-shot diagonal specular glint when marking complete
    var prevCompleted by remember(exercise.id) { mutableStateOf(isCompleted) }
    val sheenProgress = remember(exercise.id) { Animatable(-1f) }
    val checkPopScale = remember(exercise.id) { Animatable(1f) }

    LaunchedEffect(isCompleted) {
        if (isCompleted && !prevCompleted && !reducedMotion) {
            sheenProgress.snapTo(-0.35f)
            sheenProgress.animateTo(
                targetValue = 1.35f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        } else if (isCompleted && !prevCompleted) {
            sheenProgress.snapTo(-1f)
        }
        if (isCompleted && !prevCompleted && !reducedMotion) {
            checkPopScale.snapTo(0.75f)
            checkPopScale.animateTo(1.18f, SculptMotion.bouncySpring())
            checkPopScale.animateTo(1f, SculptMotion.snappySpring())
        }
        prevCompleted = isCompleted
    }

    val completedTint = accent.softContainer
        .copy(alpha = if (darkTheme) 0.42f else 0.55f)
        .compositeOver(MaterialTheme.colorScheme.surface)
    val cardBg by animateColorAsState(
        targetValue = if (isCompleted) completedTint else MaterialTheme.colorScheme.surface,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "cardBg"
    )

    val borderColor = if (isCompleted) {
        accent.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline
    }

    val shape = SculptShapes.CardRadius

    Box(
        modifier = modifier
            .fillMaxWidth()
            .sculptPressScale(interactionSource, SculptMotion.CARD_PRESS_SCALE)
            .clip(shape)
            .background(cardBg)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenGuide()
            }
    ) {
        // Subtle one-shot sheen sweep on completion
        if (sheenProgress.value in -0.35f..1.35f && !reducedMotion) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val bandWidth = size.width * 0.28f
                val centerX = sheenProgress.value * size.width
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (darkTheme) 0.14f else 0.45f),
                            Color.Transparent
                        ),
                        startX = centerX - bandWidth,
                        endX = centerX + bandWidth
                    ),
                    topLeft = Offset(0f, 0f),
                    size = size
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseAssetImage(
                assetFolder = exercise.assetFolder,
                frameIndex = 0,
                contentDescription = exercise.name,
                modifier = Modifier.size(62.dp),
                cornerRadius = 14.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (exercise.isMustPerform) {
                        MustPerformBadge(darkTheme = darkTheme)
                    }
                    MethodologyBadge(
                        label = exercise.methodology.shortTag,
                        containerColor = accent.softContainer,
                        contentColor = accent.onSoftContainer
                    )
                    if (swappedFromName != null) {
                        MethodologyBadge(
                            label = "Swapped",
                            containerColor = if (darkTheme) Color(0xFF282036) else Color(0xFFEDE9FE),
                            contentColor = if (darkTheme) Color(0xFFD8B4FE) else Color(0xFF6B21A8)
                        )
                    }
                }

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = exercise.setsAndReps,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    logEntry?.weightKg?.takeIf { it > 0.0 }?.let { kg ->
                        val formatted = if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else "$kg kg"
                        Text(
                            text = "· $formatted",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.text
                        )
                    }
                    if (exercise.muscleGroup != MuscleGroup.CARDIO && !logEntry?.completedReps.isNullOrBlank()) {
                        val setsPart = logEntry?.completedSets?.let { "${it}×" }.orEmpty()
                        Text(
                            text = "($setsPart${logEntry?.completedReps})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (exercise.muscleGroup == MuscleGroup.CARDIO && !logEntry?.completedReps.isNullOrBlank()) {
                        Text(
                            text = "· ${logEntry?.completedReps}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent.text
                        )
                    }
                }

                if (exercise.muscleGroup != MuscleGroup.CARDIO && previousHint != null) {
                    Text(
                        text = previousHint.formatLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (swappedFromName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Today's swap for $swappedFromName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            val checkBg by animateColorAsState(
                targetValue = if (isCompleted) accent.primary else Color.Transparent,
                animationSpec = SculptMotion.dayColorSpec(reducedMotion),
                label = "checkBg"
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .sculptPressScale(checkInteraction, 0.88f)
                    .clip(CircleShape)
                    .clickable(interactionSource = checkInteraction, indication = null) {
                        SculptHaptics.completion(haptic, nowDone = !isCompleted)
                        onToggleComplete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = checkPopScale.value
                            scaleY = checkPopScale.value
                        }
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(
                            width = 2.dp,
                            color = if (isCompleted) accent.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isCompleted,
                        enter = scaleIn(
                            animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                            initialScale = 0.35f
                        ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                        exit = scaleOut(targetScale = 0.5f) + fadeOut(tween(90))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = accent.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MustPerformBadge(darkTheme: Boolean) {
    val bg = if (darkTheme) SculptPalette.MustBadgeBgDark else SculptPalette.MustBadgeBgLight
    val fg = if (darkTheme) SculptPalette.MustBadgeFgDark else SculptPalette.MustBadgeFgLight
    Surface(
        shape = SculptShapes.PillRadius,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Key lift",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun MethodologyBadge(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = SculptShapes.PillRadius,
        color = containerColor
    ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
    }
}

/**
 * Shared Switch with explicit, high-contrast Light & Dark unchecked states so toggles
 * never wash out when turned off.
 */
@Composable
fun SculptSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = accent.primary,
            checkedBorderColor = accent.primary,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (darkTheme) Color(0xFF343B4A) else Color(0xFFD4DCE8),
            uncheckedBorderColor = if (darkTheme) Color(0xFF475063) else Color(0xFFC0CAD8)
        )
    )
}

/**
 * Bottom list clearance accounting for Android system navigation bars + the floating [SculptBottomBar].
 */
@Composable
fun rememberBottomNavClearance(extraPadding: Dp = 24.dp): Dp {
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return systemBottom + SculptBottomBarDefaults.TotalHeight + extraPadding
}
