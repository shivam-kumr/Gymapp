package com.sculptflow.app.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.icons.NavIconPair
import com.sculptflow.app.designsystem.icons.SculptNavIcons
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Size of the floating bar. Anything that sits above it must use [TotalHeight], not its own number. */
object SculptBottomBarDefaults {
    val BarHeight = 58.dp
    val BottomGap = 8.dp

    /** Space the bar takes above the system navigation area. */
    val TotalHeight = BarHeight + BottomGap
}

enum class SculptTab(val label: String, val icons: NavIconPair) {
    TRAIN("Train", SculptNavIcons.Train),
    CALENDAR("Calendar", SculptNavIcons.Calendar),
    PROGRESS("Progress", SculptNavIcons.Progress),
    MORE("More", SculptNavIcons.More)
}

/**
 * Floating tab bar. One highlight glides between tabs, stretching as it moves, and picks up the
 * colour of the day's split. The bar is solid so lists never show through behind the labels.
 */
@Composable
fun SculptBottomBar(
    selectedTab: SculptTab,
    onSelectTab: (SculptTab) -> Unit,
    timerRemainingSec: () -> Int,
    rewardReady: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val canvas = MaterialTheme.colorScheme.background
    val barColor = if (darkTheme) SculptPalette.SurfaceMutedDark else SculptPalette.SurfaceLight
    val barBorder = if (darkTheme) Color.White.copy(alpha = 0.10f) else SculptPalette.BorderLight

    val target = selectedTab.ordinal.toFloat()
    val leftEdge = remember { Animatable(target) }
    val rightEdge = remember { Animatable(target) }
    LaunchedEffect(target, reducedMotion) {
        if (reducedMotion) {
            leftEdge.snapTo(target)
            rightEdge.snapTo(target)
        } else {
            // The edge facing the new tab leads and the other trails, so the highlight stretches.
            val lead = spring<Float>(dampingRatio = 0.86f, stiffness = 900f)
            val trail = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            val movingRight = target > leftEdge.value
            coroutineScope {
                launch { leftEdge.animateTo(target, if (movingRight) trail else lead) }
                launch { rightEdge.animateTo(target, if (movingRight) lead else trail) }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    // Fully solid by the middle of the bar, so no list text shows in the gap below it.
                    0f to canvas.copy(alpha = 0f),
                    0.2f to canvas.copy(alpha = 0.7f),
                    0.4f to canvas
                )
            )
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = SculptBottomBarDefaults.BottomGap),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(SculptBottomBarDefaults.BarHeight)
                .shadow(
                    elevation = if (darkTheme) 10.dp else 14.dp,
                    shape = SculptShapes.PillRadius,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.35f)
                )
                .clip(SculptShapes.PillRadius)
                .background(barColor)
                .border(1.dp, barBorder, SculptShapes.PillRadius)
                .padding(5.dp)
                .drawBehind {
                    val tabWidth = size.width / SculptTab.entries.size
                    val last = SculptTab.entries.lastIndex.toFloat()
                    val left = leftEdge.value.coerceIn(0f, last) * tabWidth
                    val right = (rightEdge.value.coerceIn(0f, last) + 1f) * tabWidth
                    drawRoundRect(
                        color = accent.softContainer,
                        topLeft = Offset(left, 0f),
                        size = Size((right - left).coerceAtLeast(0f), size.height),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
                .selectableGroup()
        ) {
            SculptTab.entries.forEach { tab ->
                SculptTabItem(
                    tab = tab,
                    selected = tab == selectedTab,
                    timerRemainingSec = if (tab == SculptTab.TRAIN) timerRemainingSec else null,
                    showRewardDot = tab == SculptTab.PROGRESS && rewardReady,
                    badgeRing = barColor,
                    onClick = {
                        if (tab != selectedTab) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectTab(tab)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SculptTabItem(
    tab: SculptTab,
    selected: Boolean,
    timerRemainingSec: (() -> Int)?,
    showRewardDot: Boolean,
    badgeRing: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val contentColor by animateColorAsState(
        targetValue = if (selected) accent.onSoftContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "tabContent"
    )
    val fill = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
        label = "tabFill"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { if (showRewardDot) stateDescription = "Reward ready to open" }
            .sculptPressScale(interaction, 0.92f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = tab.icons.outline,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer { alpha = (1f - fill.value).coerceIn(0f, 1f) }
            )
            Icon(
                imageVector = tab.icons.filled,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        alpha = fill.value.coerceIn(0f, 1f)
                        val scale = 0.7f + 0.3f * fill.value
                        scaleX = scale
                        scaleY = scale
                    }
            )
            if (timerRemainingSec != null) {
                TimerBadge(
                    remainingSec = timerRemainingSec,
                    ring = badgeRing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = 23.dp, y = (-7).dp)
                )
            }
            if (showRewardDot) {
                RewardDot(
                    ring = badgeRing,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-3).dp)
                )
            }
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

/** Reads the countdown itself, so each tick redraws this badge and not the whole bar. */
@Composable
private fun TimerBadge(remainingSec: () -> Int, ring: Color, modifier: Modifier = Modifier) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val seconds = remainingSec()
    AnimatedVisibility(
        visible = seconds > 0,
        enter = scaleIn(
            animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
            initialScale = 0.5f
        ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
        exit = scaleOut(SculptMotion.fastExitTween(reducedMotion), targetScale = 0.6f) +
            fadeOut(SculptMotion.fastExitTween(reducedMotion)),
        modifier = modifier
    ) {
        Text(
            text = if (seconds >= 60) "%d:%02d".format(seconds / 60, seconds % 60) else "${seconds}s",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            color = accent.softContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .border(1.5.dp, ring, SculptShapes.PillRadius)
                .padding(1.5.dp)
                .background(accent.onSoftContainer, SculptShapes.PillRadius)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun RewardDot(ring: Color, modifier: Modifier = Modifier) {
    val pulse: State<Float>? = if (LocalReducedMotion.current) {
        null
    } else {
        rememberInfiniteTransition(label = "rewardDot").animateFloat(
            initialValue = 0.9f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "rewardDotScale"
        )
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                val scale = pulse?.value ?: 1f
                scaleX = scale
                scaleY = scale
            }
            .size(11.dp)
            .background(ring, CircleShape)
            .padding(2.dp)
            .background(SculptPalette.GluteRose, CircleShape)
    )
}
