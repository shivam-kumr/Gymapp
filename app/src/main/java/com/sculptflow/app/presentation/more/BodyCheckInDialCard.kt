package com.sculptflow.app.presentation.more

import androidx.compose.ui.draw.alpha
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.CurvedMetricDialSlider
import com.sculptflow.app.presentation.components.FittrVerticalHeightPicker
import com.sculptflow.app.presentation.components.sanitizeRulerDecimal
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlin.math.roundToInt

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.hapticfeedback.HapticFeedback
import com.sculptflow.app.designsystem.theme.SplitAccent

internal fun LazyListScope.bodyCheckInMetricTabsItem(
    state: MoreUiState,
    activeTab: CheckInPickerTab,
    enabledMetrics: Map<BodyMetricType, Boolean>,
    accent: SplitAccent,
    haptic: HapticFeedback,
    reducedMotion: Boolean,
    onSelectTab: (CheckInPickerTab) -> Unit
) {
        // Metric Selector Strip (5 body metrics + Height BMI setup)
        item(key = "checkin_metric_tabs") {
            LazyRow(
                modifier = Modifier.testTag("checkin_metric_tabs"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(BodyMetricType.entries, key = { it.name }) { type ->
                    val isSelected = (activeTab as? CheckInPickerTab.Metric)?.type == type
                    val isIncluded = enabledMetrics[type] == true
                    val chipInteraction = remember(type) { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) accent.primary else MaterialTheme.colorScheme.surface,
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "tabBg"
                    )
                    Surface(
                        modifier = Modifier
                            .sculptPressScale(chipInteraction, 0.94f)
                            .clip(SculptShapes.PillRadius)
                            .clickable(interactionSource = chipInteraction, indication = null) {
                                onSelectTab(CheckInPickerTab.Metric(type))
                            },
                        shape = SculptShapes.PillRadius,
                        color = bgColor,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accent.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isIncluded) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) accent.onPrimary else SculptPalette.SuccessGreen
                                        )
                                )
                            }
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) accent.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                item(key = "tab_height") {
                    val isSelected = activeTab is CheckInPickerTab.Height
                    val interaction = remember { MutableInteractionSource() }
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) accent.primary else MaterialTheme.colorScheme.surface,
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "heightTabBg"
                    )
                    Surface(
                        modifier = Modifier
                            .sculptPressScale(interaction, 0.94f)
                            .clip(SculptShapes.PillRadius)
                            .clickable(interactionSource = interaction, indication = null) {
                                onSelectTab(CheckInPickerTab.Height)
                            },
                        shape = SculptShapes.PillRadius,
                        color = bgColor,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accent.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (state.userHeightCm != null) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) accent.onPrimary else SculptPalette.SuccessGreen
                                        )
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Height,
                                    contentDescription = null,
                                    tint = if (isSelected) accent.onPrimary else accent.text,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "Height",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) accent.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.bodyCheckInDialCardItem(
    state: MoreUiState,
    activeTab: CheckInPickerTab,
    enabledMetrics: Map<BodyMetricType, Boolean>,
    canonicalValues: Map<BodyMetricType, Double>,
    goalValuesCanonical: Map<BodyMetricType, Double?>,
    showGoalEditor: Boolean,
    goalFieldText: String,
    heightDraftCm: Double,
    heightInFeetInches: Boolean,
    ageDraftYears: Int,
    activityDraft: ActivityLevel,
    goalFocusDraft: BodyGoalFocus,
    hasModifiedHeightProfile: Boolean,
    showEnergyProfileDetails: Boolean,
    accent: SplitAccent,
    haptic: HapticFeedback,
    reducedMotion: Boolean,
    onEvent: (MoreEvent) -> Unit,
    onSetMetricEnabled: (BodyMetricType, Boolean) -> Unit,
    onSetMetricValue: (BodyMetricType, Double) -> Unit,
    onOpenGuide: (BodyMetricType) -> Unit,
    onToggleGoalEditor: (String) -> Unit,
    onGoalFieldTextChanged: (String) -> Unit,
    onSetMetricGoal: (BodyMetricType, Double?) -> Unit,
    onCloseGoalEditor: () -> Unit,
    onSetHeightInFeetInches: (Boolean) -> Unit,
    onSetHeightDraftCm: (Double) -> Unit,
    onToggleEnergyProfileDetails: () -> Unit,
    onSetAgeDraftYears: (Int) -> Unit,
    onSetActivityDraft: (ActivityLevel) -> Unit,
    onSetGoalFocusDraft: (BodyGoalFocus) -> Unit
) {
        // Hero Interactive Fittr Dial Card
        item(key = "checkin_dial_card") {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 8.dp) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        SculptMotion.labelCrossfadeTransform(reducedMotion)
                    },
                    label = "activeDialSwitch"
                ) { currentTab ->
                    when (currentTab) {
                        is CheckInPickerTab.Metric -> {
                            val type = currentTab.type
                            val isEnabled = enabledMetrics[type] == true
                            val canonicalVal = canonicalValues[type] ?: type.defaultSeedValue
                            val canonicalGoal = goalValuesCanonical[type]
                            val (minDisplay, maxDisplay, displayVal, unitStr, _) =
                                rememberMetricDialRange(
                                    type = type,
                                    canonicalVal = canonicalVal,
                                    weightUnit = state.weightUnit,
                                    lengthUnit = state.lengthUnit
                                )
                            val displayGoal = canonicalGoal?.let { g ->
                                if (type == BodyMetricType.WEIGHT) state.weightUnit.fromKg(g)
                                else state.lengthUnit.fromCm(g)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        IconButton(
                                            onClick = { onOpenGuide(type) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = "How to measure ${type.label}",
                                                tint = accent.text,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    SculptSwitch(
                                        checked = isEnabled,
                                        onCheckedChange = { checked ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetMetricEnabled(type, checked)
                                        }
                                    )
                                }

                                if (!isEnabled) {
                                    val last = state.latestBodyEntry?.valueFor(type)
                                    Text(
                                        text = if (last != null) {
                                            "Not logged yet. Move the dial, or switch on to log the same as last time."
                                        } else {
                                            "Not logged yet. Move the dial to your ${type.label.lowercase()}."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(modifier = Modifier.alpha(if (isEnabled) 1f else 0.6f)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        CurvedMetricDialSlider(
                                            value = displayVal,
                                            onValueChange = { updatedDisplay ->
                                                val backToCanonical = if (type == BodyMetricType.WEIGHT) {
                                                    state.weightUnit.toKg(updatedDisplay)
                                                } else {
                                                    state.lengthUnit.toCm(updatedDisplay)
                                                }
                                                onSetMetricValue(type, (backToCanonical * 10.0).roundToInt() / 10.0)
                                            },
                                            minValue = minDisplay,
                                            maxValue = maxDisplay,
                                            step = 0.1,
                                            majorTickEverySteps = 10,
                                            mediumTickEverySteps = 5,
                                            unitLabel = unitStr,
                                            accentColor = accent.primary,
                                            goalValue = displayGoal,
                                            secondaryReadout = null
                                        )

                                        // Target Goal Pill & Inline Editor
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            val goalLabel = if (displayGoal != null) {
                                                "Target: ${formatGoalDisplay(displayGoal)} $unitStr"
                                            } else {
                                                "+ Target"
                                            }
                                            Surface(
                                                shape = SculptShapes.PillRadius,
                                                color = SculptPalette.CardioSoftLight.copy(alpha = 0.22f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    SculptPalette.CardioPrimary.copy(alpha = 0.4f)
                                                ),
                                                modifier = Modifier
                                                    .clip(SculptShapes.PillRadius)
                                                    .clickable {
                                                        onToggleGoalEditor(displayGoal?.let(::formatGoalDisplay).orEmpty())
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Flag,
                                                        contentDescription = null,
                                                        tint = SculptPalette.CardioPrimary.asText(),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = goalLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "Edit goal",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = showGoalEditor,
                                            enter = SculptMotion.expandRevealEnter(reducedMotion),
                                            exit = SculptMotion.expandRevealExit(reducedMotion)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = goalFieldText,
                                                    onValueChange = { raw ->
                                                        onGoalFieldTextChanged(sanitizeRulerDecimal(raw))
                                                    },
                                                    label = { Text("Goal ($unitStr)") },
                                                    placeholder = { Text("Clear to remove") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(
                                                        keyboardType = KeyboardType.Decimal
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    onClick = {
                                                        val parsedDisplay = goalFieldText.toDoubleOrNull()
                                                            ?.takeIf { it > 0.0 }
                                                        val canonicalTarget = parsedDisplay?.let { v ->
                                                            if (type == BodyMetricType.WEIGHT) {
                                                                state.weightUnit.toKg(v)
                                                            } else {
                                                                state.lengthUnit.toCm(v)
                                                            }
                                                        }
                                                        onSetMetricGoal(type, canonicalTarget)
                                                        onEvent(
                                                            MoreEvent.SaveBodyMetricAndGoals(
                                                                entry = null,
                                                                goals = goalValuesCanonical.toMap()
                                                            )
                                                        )
                                                        onCloseGoalEditor()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = accent.primary,
                                                        contentColor = accent.onPrimary
                                                    ),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Text("Save Goal", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is CheckInPickerTab.Height -> {
                            val (feet, inches) = LengthUnit.cmToFeetInches(heightDraftCm)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Text(
                                            text = "Height",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (state.userHeightCm != null && !hasModifiedHeightProfile) {
                                            Surface(
                                                shape = SculptShapes.PillRadius,
                                                color = SculptPalette.SuccessGreen.copy(alpha = 0.14f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = SculptPalette.SuccessGreen.asText(),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Saved",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = SculptPalette.SuccessGreen.asText()
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // cm / ft-in Fittr Height toggle synced with global LengthUnit
                                    Surface(
                                        shape = SculptShapes.PillRadius,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            listOf(false to "cm", true to "ft·in").forEach { (isFt, lbl) ->
                                                val sel = heightInFeetInches == isFt
                                                Surface(
                                                    shape = SculptShapes.PillRadius,
                                                    color = if (sel) accent.primary else Color.Transparent,
                                                    modifier = Modifier
                                                        .clip(SculptShapes.PillRadius)
                                                        .clickable {
                                                            onSetHeightInFeetInches(isFt)
                                                            onEvent(
                                                                MoreEvent.SetLengthUnit(
                                                                    if (isFt) LengthUnit.IN else LengthUnit.CM
                                                                )
                                                            )
                                                        }
                                                ) {
                                                    Text(
                                                        text = lbl,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (sel) accent.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                FittrVerticalHeightPicker(
                                    heightCm = heightDraftCm,
                                    inFeetInches = heightInFeetInches,
                                    onHeightCmChange = { updatedCm ->
                                        onSetHeightDraftCm(updatedCm)
                                    },
                                    accentColor = accent.primary
                                )

                                // Optional collapsed profile strip (Age · Activity · Goal)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SculptShapes.InnerThumbRadius)
                                        .clickable { onToggleEnergyProfileDetails() }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Profile · $ageDraftYears yrs · ${goalFocusDraft.label}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (showEnergyProfileDetails) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = "Toggle profile details",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showEnergyProfileDetails,
                                    enter = expandVertically(SculptMotion.gentleSpring()) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Age",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = SculptShapes.PillRadius,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .clip(SculptShapes.PillRadius)
                                                        .clickable {
                                                            onSetAgeDraftYears((ageDraftYears - 1).coerceIn(15, 80))
                                                        }
                                                ) {
                                                    Text(
                                                        text = "-1",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "$ageDraftYears yrs",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = accent.text
                                                )
                                                Surface(
                                                    shape = SculptShapes.PillRadius,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .clip(SculptShapes.PillRadius)
                                                        .clickable {
                                                            onSetAgeDraftYears((ageDraftYears + 1).coerceIn(15, 80))
                                                        }
                                                ) {
                                                    Text(
                                                        text = "+1",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Activity",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ActivityLevel.entries.forEach { level ->
                                                    val sel = level == activityDraft
                                                    Surface(
                                                        shape = SculptShapes.PillRadius,
                                                        color = if (sel) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier
                                                            .clip(SculptShapes.PillRadius)
                                                            .clickable {
                                                                onSetActivityDraft(level)
                                                            }
                                                    ) {
                                                        Text(
                                                            text = level.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (sel) accent.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Goal",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                BodyGoalFocus.entries.forEach { goal ->
                                                    val sel = goal == goalFocusDraft
                                                    Surface(
                                                        shape = SculptShapes.PillRadius,
                                                        color = if (sel) accent.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier
                                                            .clip(SculptShapes.PillRadius)
                                                            .clickable {
                                                                onSetGoalFocusDraft(goal)
                                                            }
                                                    ) {
                                                        Text(
                                                            text = goal.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (sel) accent.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
}

private data class DialDisplayConfig(
    val minDisplay: Double,
    val maxDisplay: Double,
    val currentDisplay: Double,
    val unitStr: String,
    val secondaryConversion: String
)

private fun rememberMetricDialRange(
    type: BodyMetricType,
    canonicalVal: Double,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit
): DialDisplayConfig {
    return if (type == BodyMetricType.WEIGHT) {
        if (weightUnit == WeightUnit.KG) {
            val min = 30.0
            val max = 160.0
            val cur = ((canonicalVal * 10.0).roundToInt() / 10.0).coerceIn(min, max)
            val lbs = ((WeightUnit.LBS.fromKg(cur) * 10.0).roundToInt() / 10.0)
            DialDisplayConfig(min, max, cur, "kg", "= %.1f lbs".format(lbs))
        } else {
            val min = 66.0
            val max = 350.0
            val cur = ((WeightUnit.LBS.fromKg(canonicalVal) * 10.0).roundToInt() / 10.0).coerceIn(min, max)
            DialDisplayConfig(min, max, cur, "lbs", "= %.1f kg".format(canonicalVal))
        }
    } else {
        val (minCm, maxCm) = when (type) {
            BodyMetricType.WAIST -> 45.0 to 150.0
            BodyMetricType.HIP_GLUTES -> 65.0 to 165.0
            BodyMetricType.THIGH -> 32.0 to 95.0
            BodyMetricType.ARM -> 18.0 to 60.0
            BodyMetricType.NECK -> 22.0 to 50.0
            BodyMetricType.WEIGHT -> 30.0 to 160.0
        }
        if (lengthUnit == LengthUnit.CM) {
            val cur = ((canonicalVal * 10.0).roundToInt() / 10.0).coerceIn(minCm, maxCm)
            val inches = ((LengthUnit.IN.fromCm(cur) * 10.0).roundToInt() / 10.0)
            DialDisplayConfig(minCm, maxCm, cur, "cm", "= %.1f in".format(inches))
        } else {
            val minIn = ((LengthUnit.IN.fromCm(minCm) * 10.0).roundToInt() / 10.0)
            val maxIn = ((LengthUnit.IN.fromCm(maxCm) * 10.0).roundToInt() / 10.0)
            val curIn = ((LengthUnit.IN.fromCm(canonicalVal) * 10.0).roundToInt() / 10.0).coerceIn(minIn, maxIn)
            DialDisplayConfig(minIn, maxIn, curIn, "in", "= %.1f cm".format(canonicalVal))
        }
    }
}

private fun formatGoalDisplay(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
