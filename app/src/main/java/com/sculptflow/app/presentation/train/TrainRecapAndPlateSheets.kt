package com.sculptflow.app.presentation.train

import com.sculptflow.app.designsystem.components.SculptChip
import com.sculptflow.app.presentation.components.PerkText
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.PlateLoading
import com.sculptflow.app.presentation.components.FunFactCard
import com.sculptflow.app.presentation.components.formatVolume
import androidx.compose.foundation.layout.statusBarsPadding
import com.sculptflow.app.presentation.components.prettyDateLabel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.sculptflow.app.designsystem.components.repeatingClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.theme.readableOn
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.TabularDisplayStyle
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.platform.WorkoutShareHelper
import com.sculptflow.domain.model.BarbellPlateCalculator
import com.sculptflow.domain.model.BoyfriendPerk
import com.sculptflow.domain.model.WorkoutCompletionRecap
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * Post-workout celebration modal shown when the final exercise is logged or tapped from Done.
 * Flows seamlessly into Share Summary or unlocking a pending Boyfriend Perk scratch card.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutRecapShareSheet(
    recap: WorkoutCompletionRecap,
    weightUnit: WeightUnit = WeightUnit.KG,
    onShare: () -> Unit = {},
    onOpenUnlockedPerk: (BoyfriendPerk) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val badgeColor = if (recap.isDailyPlanComplete) SculptPalette.SuccessGreen else accent.primary
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = badgeColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = badgeColor.asText(),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (recap.isDailyPlanComplete) "Session complete" else "Session ended",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor.asText()
                        )
                    }
                }
                Text(
                    text = prettyDateLabel(recap.dateIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = recap.dayType.label,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (recap.isDailyPlanComplete) {
                    RecapStatCard(
                        label = "Exercises",
                        value = "${recap.completedCount}",
                        accentColor = accent.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatCard(
                        label = "Volume",
                        value = formatVolume(recap.totalVolumeKg, weightUnit),
                        accentColor = accent.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatCard(
                        label = "Streak",
                        value = "${recap.currentStreakDays}d",
                        accentColor = SculptPalette.CardioPrimary,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    RecapStatCard(
                        label = "Done",
                        value = if (recap.plannedExerciseCount > 0) "${recap.completedCount}/${recap.plannedExerciseCount}" else "${recap.completedCount}",
                        accentColor = accent.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatCard(
                        label = "Sets",
                        value = "${recap.loggedSetsCount}",
                        accentColor = accent.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatCard(
                        label = "Volume",
                        value = formatVolume(recap.totalVolumeKg, weightUnit),
                        accentColor = SculptPalette.CardioPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (recap.newPrNames.isNotEmpty()) {
                Surface(
                    shape = SculptShapes.RowRadius,
                    color = if (darkTheme) SculptPalette.MustBadgeBgDark else SculptPalette.MustBadgeBgLight,
                    border = BorderStroke(
                        1.dp,
                        SculptPalette.CardioPrimary.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (darkTheme) SculptPalette.MustBadgeFgDark else SculptPalette.MustBadgeFgLight
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "New all-time best!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (darkTheme) SculptPalette.MustBadgeFgDark else SculptPalette.MustBadgeFgLight
                            )
                            Text(
                                text = recap.newPrNames.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (recap.improvedNames.isNotEmpty()) {
                Surface(
                    shape = SculptShapes.RowRadius,
                    color = accent.softContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Up from last time!",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent.onSoftContainer
                        )
                        Text(
                            text = recap.improvedNames.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Hidden personal note unlocked upon finishing session
            Surface(
                shape = SculptShapes.RowRadius,
                color = accent.softContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Post-workout note",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent.text
                    )
                    Text(
                        text = recap.encouragementNote,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = accent.onSoftContainer
                    )
                }
            }

            recap.funFact?.let { FunFactCard(fact = it, unit = weightUnit, thisWorkoutOnly = true) }

            // Newly unlocked scratch card CTA or next perk countdown
            val firstUnlocked = recap.unlockedPerks.firstOrNull()
            if (firstUnlocked != null) {
                Button(
                    onClick = { onOpenUnlockedPerk(firstUnlocked) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC2185B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scratch your treat card",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else if (recap.nextPerkDaysRemaining != null && recap.nextPerkTitle != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = accent.text,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${PerkText.gymDays(recap.nextPerkDaysRemaining ?: 0)} until your next treat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onShare()
                        WorkoutShareHelper.shareWorkoutRecap(context, recap, weightUnit)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share recap", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = accent.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun RecapStatCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = SculptShapes.CardRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = TabularDisplayStyle.copy(fontSize = 20.sp, lineHeight = 24.sp),
                color = accentColor.asText(),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * Visual barbell plate loader + warm-up feeder ramp sheet so she never does mental math near the rack.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BarbellPlateCalculatorSheet(
    targetWeightKg: Double,
    /** What is loaded: sets the starting bar (20 kg bar, 10 kg EZ bar, no bar on a machine). */
    loading: PlateLoading = PlateLoading.BARBELL,
    onApplyWarmupWeight: ((Double) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var barWeightKg by remember(loading) {
        mutableDoubleStateOf(if (loading == PlateLoading.NONE) 20.0 else loading.defaultBarKg)
    }
    val breakdown = remember(targetWeightKg, barWeightKg) {
        BarbellPlateCalculator.compute(targetWeightKg, barWeightKg)
    }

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
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = if (loading == PlateLoading.PLATE_MACHINE) "Plates to load" else "Plate calculator",
                        style = SculptText.SheetTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target: ${formatCleanKg(breakdown.achievedTotalKg)} kg (${formatCleanKg(breakdown.perSideKg)} kg / side)",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent.text
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(20.0 to "20 kg bar", 15.0 to "15 kg bar", 10.0 to "10 kg EZ bar", 0.0 to "No bar").forEach { (w, lbl) ->
                        SculptChip(label = lbl, selected = barWeightKg == w, onClick = { barWeightKg = w })
                    }
                }
                loading.note?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Graphic Barbell + Plates Canvas
            Surface(
                shape = SculptShapes.CardRadius,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.45f else 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                    ) {
                        val centerY = size.height / 2f
                        val barColor = if (darkTheme) Color(0xFFC8C2C6) else Color(0xFF4A4448)
                        // Barbell shaft
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(12.dp.toPx(), centerY - 4.dp.toPx()),
                            size = Size(size.width - 24.dp.toPx(), 8.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        // Center sleeve collars
                        val collarOffset = 46.dp.toPx()
                        val leftCollarX = size.width * 0.5f - collarOffset
                        val rightCollarX = size.width * 0.5f + collarOffset
                        drawRect(barColor, Offset(leftCollarX - 5.dp.toPx(), centerY - 12.dp.toPx()), Size(6.dp.toPx(), 24.dp.toPx()))
                        drawRect(barColor, Offset(rightCollarX - 1.dp.toPx(), centerY - 12.dp.toPx()), Size(6.dp.toPx(), 24.dp.toPx()))

                        var xOffsetLeft = leftCollarX - 14.dp.toPx()
                        var xOffsetRight = rightCollarX + 6.dp.toPx()
                        breakdown.platesPerSide.take(7).forEach { plateKg ->
                            val (plateColor, plateH) = plateVisualStyle(plateKg)
                            val hPx = plateH.dp.toPx()
                            val wPx = (if (plateKg >= 10.0) 11.dp else 8.dp).toPx()
                            drawRoundRect(
                                color = plateColor,
                                topLeft = Offset(xOffsetLeft - wPx, centerY - hPx / 2f),
                                size = Size(wPx, hPx),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            drawRoundRect(
                                color = plateColor,
                                topLeft = Offset(xOffsetRight, centerY - hPx / 2f),
                                size = Size(wPx, hPx),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            xOffsetLeft -= (wPx + 3.dp.toPx())
                            xOffsetRight += (wPx + 3.dp.toPx())
                        }
                    }

                    if (breakdown.platesPerSide.isEmpty()) {
                        Text(
                            text = if (barWeightKg > 0.0) {
                                "Empty bar (${formatCleanKg(barWeightKg)} kg). No plates needed."
                            } else {
                                "No plates needed."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            breakdown.platesPerSide.forEach { plate ->
                                val (pColor, _) = plateVisualStyle(plate)
                                Surface(
                                    shape = SculptShapes.PillRadius,
                                    color = pColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, pColor.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "${formatCleanKg(plate)} kg",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = pColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (breakdown.warmupSteps.isNotEmpty()) {
                Text(
                    text = "Suggested warm-up",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    breakdown.warmupSteps.forEach { step ->
                        Surface(
                            shape = SculptShapes.InnerThumbRadius,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { m ->
                                    if (onApplyWarmupWeight != null) {
                                        m.clip(SculptShapes.InnerThumbRadius)
                                            .clickable {
                                                onApplyWarmupWeight(step.weightKg)
                                                onDismiss()
                                            }
                                    } else m
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = step.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formatCleanKg(step.weightKg)} kg × ${step.reps} reps",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = accent.text
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Got it")
            }
        }
    }
}

/**
 * HealthifyMe-inspired visual hydration tracker supporting visual glass fill counter,
 * 250 ml glass & 500 ml bottle quick logs, and undo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationTrackerSheet(
    hydrationMl: Int,
    targetMl: Int,
    onAdjustHydration: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val waterBlue = SculptPalette.InfoBlue
    val targetSafe = targetMl.coerceAtLeast(1500)
    val glassesDone = (hydrationMl / 250)
    val glassesTarget = (targetSafe / 250).coerceAtLeast(8)
    val fraction by animateFloatAsState(
        targetValue = (hydrationMl.toFloat() / targetSafe.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "hydrationProgress"
    )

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
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Daily hydration",
                    style = SculptText.SheetTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$glassesDone of $glassesTarget glasses · %.2f L / %.2f L".format(
                        hydrationMl / 1000.0,
                        targetSafe / 1000.0
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = waterBlue.asText()
                )
            }

            // HealthifyMe-style interactive central water glass flanked by (-) / (+) triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hydrationMl > 0) waterBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .repeatingClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            enabled = hydrationMl > 0,
                            onClickLabel = "Remove 250 ml"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustHydration(-250)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (hydrationMl > 0) waterBlue.asText() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(waterBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        val radius = size.minDimension / 2f
                        val fillHeight = size.height * fraction
                        drawCircle(color = waterBlue.copy(alpha = 0.16f))
                        if (fillHeight > 0f) {
                            drawArc(
                                color = waterBlue.copy(alpha = 0.85f),
                                startAngle = 90f - 180f * fraction,
                                sweepAngle = 360f * fraction,
                                useCenter = false
                            )
                        }
                        drawCircle(
                            color = waterBlue,
                            radius = radius,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (fraction > 0.55f) Color.White else waterBlue.asText(),
                        modifier = Modifier.size(34.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = waterBlue,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .repeatingClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            onClickLabel = "Add 250 ml"
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustHydration(250)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Text(
                text = "1 Glass (250 ml)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAdjustHydration(-250)
                    },
                    enabled = hydrationMl > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("-250 ml", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAdjustHydration(250)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = waterBlue, contentColor = readableOn(waterBlue)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+250 ml", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAdjustHydration(500)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = waterBlue, contentColor = readableOn(waterBlue)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("+500 ml", maxLines = 1, softWrap = false)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Done")
            }
        }
    }
}

/**
 * Hands-free countdown stopwatch for timed holds, planks, dead hangs, and stretches.
 * Vibrates / signals completion when reaching 00:00 and calls onCompleted().
 */
@Composable
fun IsometricHoldStopwatchCard(
    defaultSeconds: Int,
    accentColor: Color,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var targetSecs by remember(defaultSeconds) { mutableIntStateOf(defaultSeconds.coerceIn(10, 300)) }
    var remainingSecs by remember(defaultSeconds) { mutableIntStateOf(defaultSeconds.coerceIn(10, 300)) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, targetSecs) {
        if (!isRunning) return@LaunchedEffect
        while (isActive && remainingSecs > 0) {
            delay(1_000L)
            remainingSecs -= 1
            if (remainingSecs == 0) {
                isRunning = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCompleted()
            }
        }
    }

    val frac = if (targetSecs > 0) remainingSecs.toFloat() / targetSecs.toFloat() else 0f
    val animFrac by animateFloatAsState(
        targetValue = frac,
        animationSpec = tween(durationMillis = 250, easing = LinearEasing),
        label = "holdFrac"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SculptShapes.RowRadius,
        color = accentColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Hold stopwatch",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor.asText()
                    )
                    Text(
                        text = "${remainingSecs}s",
                        style = TabularDisplayStyle.copy(fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!isRunning) {
                        listOf(-15 to "-15s", 15 to "+15s").forEach { (delta, lbl) ->
                            Surface(
                                shape = SculptShapes.PillRadius,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clip(SculptShapes.PillRadius)
                                    .repeatingClickable(interactionSource = remember(delta) { MutableInteractionSource() }) {
                                        val next = (targetSecs + delta).coerceIn(15, 300)
                                        targetSecs = next
                                        remainingSecs = next
                                    }
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = accentColor,
                        modifier = Modifier
                            .clip(SculptShapes.PillRadius)
                            .clickable {
                                if (remainingSecs == 0) remainingSecs = targetSecs
                                isRunning = !isRunning
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isRunning) "Pause" else if (remainingSecs == 0) "Restart" else "Start hold",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    if (!isRunning && remainingSecs != targetSecs) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { remainingSecs = targetSecs }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset hold timer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            LinearProgressIndicator(
                drawStopIndicator = {},
                progress = { animFrac },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(SculptShapes.PillRadius)
            )
        }
    }
}

private fun plateVisualStyle(kg: Double): Pair<Color, Float> = when (kg) {
    20.0 -> Color(0xFF2563EB) to 64f
    15.0 -> Color(0xFFEAB308) to 56f
    10.0 -> Color(0xFF16A34A) to 48f
    5.0 -> Color(0xFFEF4444) to 38f
    2.5 -> Color(0xFF6B7280) to 30f
    else -> Color(0xFF9CA3AF) to 24f
}

private fun formatCleanKg(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else "%.2f".format(v).trimEnd('0').trimEnd('.')
