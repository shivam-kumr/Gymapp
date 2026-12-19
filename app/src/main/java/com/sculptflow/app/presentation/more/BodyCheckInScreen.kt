package com.sculptflow.app.presentation.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.platform.ProgressPhotoStorage
import com.sculptflow.app.presentation.components.AnyDateCalendarCard
import com.sculptflow.app.presentation.components.CurvedMetricDialSlider
import com.sculptflow.app.presentation.components.FittrVerticalHeightPicker
import com.sculptflow.app.presentation.components.MeasurementGuideDialog
import com.sculptflow.app.presentation.components.sanitizeRulerDecimal
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.BodyMeasurementGuides
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private sealed interface CheckInPickerTab {
    data class Metric(val type: BodyMetricType) : CheckInPickerTab
    data object Height : CheckInPickerTab
}

/**
 * Full Fittr-inspired Body Check-In Manager inside More:
 * - Calendar date picker supporting any past or current date
 * - Animated curved ruler dial with inertial fling, haptics, Nudge steppers, and tap-to-type
 * - Height slider (cm <-> ft/in) for live BMI & Waist-to-Height insights
 * - Target goal editor & anatomical How-to-Measure guide
 * - Full check-in log history with 1-tap Edit on date and Delete confirmation
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyCheckInScreen(
    state: MoreUiState,
    initialMetric: BodyMetricType? = null,
    openHeightTab: Boolean = false,
    onEvent: (MoreEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val bottomClearance = rememberBottomNavClearance(28.dp)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val todayIso = remember { LocalDate.now().toString() }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var activeTab by remember(initialMetric, openHeightTab) {
        mutableStateOf<CheckInPickerTab>(
            if (openHeightTab) {
                CheckInPickerTab.Height
            } else {
                CheckInPickerTab.Metric(initialMetric ?: BodyMetricType.WEIGHT)
            }
        )
    }

    val entriesByDate = remember(state.bodyEntries) {
        state.bodyEntries.associateBy { it.dateIso }
    }
    val loggedDateIsos = remember(entriesByDate) { entriesByDate.keys }

    // Canonical metric values in kg / cm held for the currently selected date
    val enabledMetrics = remember {
        mutableStateMapOf<BodyMetricType, Boolean>().apply {
            BodyMetricType.entries.forEach { type ->
                this[type] = (type == (initialMetric ?: BodyMetricType.WEIGHT))
            }
        }
    }
    val canonicalValues = remember {
        mutableStateMapOf<BodyMetricType, Double>().apply {
            BodyMetricType.entries.forEach { type ->
                this[type] = state.latestBodyEntry?.valueFor(type) ?: type.defaultSeedValue
            }
        }
    }
    val goalValuesCanonical = remember {
        mutableStateMapOf<BodyMetricType, Double?>().apply {
            BodyMetricType.entries.forEach { type ->
                this[type] = state.metricGoals[type]
            }
        }
    }
    var notesInput by remember { mutableStateOf("") }
    var heightDraftCm by remember { mutableDoubleStateOf(state.userHeightCm ?: 163.0) }
    var heightInFeetInches by remember { mutableStateOf(false) }
    var ageDraftYears by remember { mutableStateOf(state.userAgeYears ?: 24) }
    var activityDraft by remember { mutableStateOf(state.activityLevel) }
    var goalFocusDraft by remember { mutableStateOf(state.goalFocus) }
    var hasModifiedHeightProfile by remember { mutableStateOf(false) }
    var showEnergyProfileDetails by remember { mutableStateOf(false) }

    LaunchedEffect(state.userHeightCm, state.userAgeYears, state.activityLevel, state.goalFocus) {
        if (!hasModifiedHeightProfile) {
            heightDraftCm = state.userHeightCm ?: 163.0
            ageDraftYears = state.userAgeYears ?: 24
            activityDraft = state.activityLevel
            goalFocusDraft = state.goalFocus
        }
    }

    fun persistHeightAndProfileNow() {
        onEvent(MoreEvent.SetUserHeightCm(heightDraftCm))
        if (ageDraftYears != (state.userAgeYears ?: 24) ||
            activityDraft != state.activityLevel ||
            goalFocusDraft != state.goalFocus
        ) {
            onEvent(
                MoreEvent.SetUserProfile(
                    ageYears = ageDraftYears,
                    activityLevel = activityDraft,
                    goalFocus = goalFocusDraft
                )
            )
        }
        hasModifiedHeightProfile = false
    }

    LaunchedEffect(
        hasModifiedHeightProfile,
        heightDraftCm,
        ageDraftYears,
        activityDraft,
        goalFocusDraft
    ) {
        if (hasModifiedHeightProfile) {
            delay(350L)
            persistHeightAndProfileNow()
        }
    }

    var showGoalEditor by remember { mutableStateOf(false) }
    var goalFieldText by remember { mutableStateOf("") }
    var activeGuideType by remember { mutableStateOf<BodyMetricType?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<BodyMetricEntry?>(null) }

    // Sync date draft whenever the user picks a different calendar date
    LaunchedEffect(selectedDateIso, state.bodyEntries) {
        val existingOnDate = entriesByDate[selectedDateIso]
        if (existingOnDate != null) {
            BodyMetricType.entries.forEach { type ->
                val v = existingOnDate.valueFor(type)
                enabledMetrics[type] = v != null
                if (v != null) {
                    canonicalValues[type] = v
                } else {
                    canonicalValues[type] = state.latestBodyEntry?.valueFor(type)
                        ?: canonicalValues[type]
                        ?: type.defaultSeedValue
                }
            }
            notesInput = existingOnDate.notes
        } else {
            val activeMetricType = (activeTab as? CheckInPickerTab.Metric)?.type ?: BodyMetricType.WEIGHT
            BodyMetricType.entries.forEach { type ->
                enabledMetrics[type] = (type == activeMetricType)
                canonicalValues[type] = state.latestBodyEntry?.valueFor(type)
                    ?: canonicalValues[type]
                    ?: type.defaultSeedValue
            }
            notesInput = ""
        }
        BodyMetricType.entries.forEach { type ->
            goalValuesCanonical[type] = state.metricGoals[type]
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Top Bar: Back + Single Title + Unit Switcher Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val context = LocalContext.current
            LaunchedEffect(state.lengthUnit) {
                heightInFeetInches = (state.lengthUnit == LengthUnit.IN)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = {
                        if (hasModifiedHeightProfile) persistHeightAndProfileNow()
                        onBack()
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Body Check-In",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Unit switcher pill (Fittr unit_conversion_icon style)
            val unitPillInteraction = remember { MutableInteractionSource() }
            val unitLabel = "${state.weightUnit.suffix} · ${state.lengthUnit.suffix}"
            Surface(
                modifier = Modifier
                    .sculptPressScale(unitPillInteraction, 0.94f)
                    .clip(SculptShapes.PillRadius)
                    .clickable(interactionSource = unitPillInteraction, indication = null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextWeight = if (state.weightUnit == WeightUnit.KG) WeightUnit.LBS else WeightUnit.KG
                        val nextLength = if (nextWeight == WeightUnit.KG) LengthUnit.CM else LengthUnit.IN
                        heightInFeetInches = (nextLength == LengthUnit.IN)
                        onEvent(MoreEvent.SetWeightUnit(nextWeight))
                        onEvent(MoreEvent.SetLengthUnit(nextLength))
                    },
                shape = SculptShapes.PillRadius,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Straighten,
                        contentDescription = "Toggle units",
                        tint = accent.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        val currentDatePhotoUri = entriesByDate[selectedDateIso]?.photoUri
        var photoUriDraft by remember(selectedDateIso, currentDatePhotoUri) {
            mutableStateOf(currentDatePhotoUri)
        }
        val contextForPicker = LocalContext.current
        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val savedPath = ProgressPhotoStorage.savePickedPhoto(
                        context = contextForPicker,
                        sourceUri = uri,
                        dateIso = selectedDateIso
                    )
                    if (savedPath != null) {
                        photoUriDraft = savedPath
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // Any-Date Calendar Picker Card
        item(key = "checkin_calendar") {
            AnyDateCalendarCard(
                selectedDateIso = selectedDateIso,
                loggedDateIsos = loggedDateIsos,
                accentColor = accent.primary,
                onSelectDate = { newIso ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedDateIso = newIso
                }
            )
        }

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
                                activeTab = CheckInPickerTab.Metric(type)
                                showGoalEditor = false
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
                                            if (isSelected) Color.White else SculptPalette.SuccessGreen
                                        )
                                )
                            }
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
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
                                activeTab = CheckInPickerTab.Height
                                showGoalEditor = false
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
                                            if (isSelected) Color.White else SculptPalette.SuccessGreen
                                        )
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Height,
                                    contentDescription = null,
                                    tint = if (isSelected) Color.White else accent.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = "Height",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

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
                                            onClick = { activeGuideType = type },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = "How to measure ${type.label}",
                                                tint = accent.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    SculptSwitch(
                                        checked = isEnabled,
                                        onCheckedChange = { checked ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            enabledMetrics[type] = checked
                                        }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isEnabled,
                                    enter = expandVertically(SculptMotion.gentleSpring()) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        CurvedMetricDialSlider(
                                            value = displayVal,
                                            onValueChange = { updatedDisplay ->
                                                val backToCanonical = if (type == BodyMetricType.WEIGHT) {
                                                    state.weightUnit.toKg(updatedDisplay)
                                                } else {
                                                    state.lengthUnit.toCm(updatedDisplay)
                                                }
                                                canonicalValues[type] =
                                                    ((backToCanonical * 10.0).roundToInt() / 10.0)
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
                                                        goalFieldText = displayGoal?.let(::formatGoalDisplay).orEmpty()
                                                        showGoalEditor = !showGoalEditor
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
                                                        tint = SculptPalette.CardioPrimary,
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
                                                        goalFieldText = sanitizeRulerDecimal(raw)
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
                                                        goalValuesCanonical[type] = canonicalTarget
                                                        onEvent(
                                                            MoreEvent.SaveBodyMetricAndGoals(
                                                                entry = null,
                                                                goals = goalValuesCanonical.toMap()
                                                            )
                                                        )
                                                        showGoalEditor = false
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = accent.primary,
                                                        contentColor = Color.White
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
                                                        tint = SculptPalette.SuccessGreen,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Saved",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = SculptPalette.SuccessGreen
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
                                                            heightInFeetInches = isFt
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
                                                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        heightDraftCm = updatedCm
                                        hasModifiedHeightProfile = true
                                    },
                                    accentColor = accent.primary
                                )

                                // Optional collapsed profile strip (Age · Activity · Goal)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showEnergyProfileDetails = !showEnergyProfileDetails }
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
                                                            ageDraftYears = (ageDraftYears - 1).coerceIn(15, 80)
                                                            hasModifiedHeightProfile = true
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
                                                    color = accent.primary
                                                )
                                                Surface(
                                                    shape = SculptShapes.PillRadius,
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .clip(SculptShapes.PillRadius)
                                                        .clickable {
                                                            ageDraftYears = (ageDraftYears + 1).coerceIn(15, 80)
                                                            hasModifiedHeightProfile = true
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
                                                                activityDraft = level
                                                                hasModifiedHeightProfile = true
                                                            }
                                                    ) {
                                                        Text(
                                                            text = level.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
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
                                                                goalFocusDraft = goal
                                                                hasModifiedHeightProfile = true
                                                            }
                                                    ) {
                                                        Text(
                                                            text = goal.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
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

        // Queued Check-In Summary & Primary Save CTA
        item(key = "checkin_save_panel") {
            val activeTypes = BodyMetricType.entries.filter { enabledMetrics[it] == true }
            val editingExisting = entriesByDate[selectedDateIso]

            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (editingExisting != null) {
                            "Update Check-In Summary"
                        } else {
                            "Check-In Summary"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (activeTypes.isEmpty()) {
                        Text(
                            text = "Select a metric above to log",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeTypes.forEach { type ->
                                val v = canonicalValues[type] ?: type.defaultSeedValue
                                val formatted = if (type == BodyMetricType.WEIGHT) {
                                    "${state.weightUnit.formatValue(v)} ${state.weightUnit.suffix}"
                                } else {
                                    "${state.lengthUnit.formatValue(v)} ${state.lengthUnit.suffix}"
                                }
                                Surface(
                                    shape = SculptShapes.PillRadius,
                                    color = accent.softContainer,
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .clip(SculptShapes.PillRadius)
                                        .clickable { activeTab = CheckInPickerTab.Metric(type) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = accent.onSoftContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${type.label}: $formatted",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = accent.onSoftContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hevy + HealthifyMe Progress Photo attachment
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (photoUriDraft != null) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = photoUriDraft,
                                    contentDescription = "Check-in progress photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Progress photo attached",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Replace",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent.primary,
                                        modifier = Modifier.clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.clickable {
                                            // Only clear the draft. The saved file is deleted after the
                                            // check-in is saved, so leaving without saving keeps the photo.
                                            photoUriDraft = null
                                        }
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = "Add progress photo",
                                        tint = accent.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Add Progress Photo",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Check-in note (optional)") },
                        placeholder = { Text("e.g., Morning check-in") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }
        }

        // Logged Check-Ins History (Strictly inside More -> Body Check-In!)
        item(key = "checkin_history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Check-In History",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.bodyEntries.size} logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.bodyEntries.isEmpty()) {
            item(key = "checkin_history_empty") {
                LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
                    Text(
                        text = "No entries yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            items(state.bodyEntries, key = { it.id }) { entry ->
                CheckInHistoryEntryCard(
                    entry = entry,
                    weightUnit = state.weightUnit,
                    lengthUnit = state.lengthUnit,
                    accentColor = accent.primary,
                    isCurrentlyEditing = entry.dateIso == selectedDateIso,
                    onEditDate = {
                        selectedDateIso = entry.dateIso
                        val firstPresent = BodyMetricType.entries.firstOrNull { entry.valueFor(it) != null }
                        if (firstPresent != null) {
                            activeTab = CheckInPickerTab.Metric(firstPresent)
                        }
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onDeleteRequest = { pendingDeleteEntry = entry }
                )
            }
        }
        }

        // Single Pinned Sticky CTA clearing 3-button Android nav + IME cleanly
        val stickyActiveTypes = BodyMetricType.entries.filter { enabledMetrics[it] == true }
        val stickyEditingExisting = entriesByDate[selectedDateIso]
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (hasModifiedHeightProfile) {
                                persistHeightAndProfileNow()
                            }
                            if (stickyActiveTypes.isNotEmpty() || photoUriDraft != null) {
                                val entry = BodyMetricEntry(
                                    id = stickyEditingExisting?.id ?: UUID.randomUUID().toString(),
                                    dateIso = selectedDateIso,
                                    weightKg = if (enabledMetrics[BodyMetricType.WEIGHT] == true) {
                                        canonicalValues[BodyMetricType.WEIGHT]
                                    } else null,
                                    waistCm = if (enabledMetrics[BodyMetricType.WAIST] == true) {
                                        canonicalValues[BodyMetricType.WAIST]
                                    } else null,
                                    hipGlutesCm = if (enabledMetrics[BodyMetricType.HIP_GLUTES] == true) {
                                        canonicalValues[BodyMetricType.HIP_GLUTES]
                                    } else null,
                                    thighCm = if (enabledMetrics[BodyMetricType.THIGH] == true) {
                                        canonicalValues[BodyMetricType.THIGH]
                                    } else null,
                                    armCm = if (enabledMetrics[BodyMetricType.ARM] == true) {
                                        canonicalValues[BodyMetricType.ARM]
                                    } else null,
                                    neckCm = if (enabledMetrics[BodyMetricType.NECK] == true) {
                                        canonicalValues[BodyMetricType.NECK]
                                    } else null,
                                    photoUri = photoUriDraft,
                                    notes = notesInput.trim(),
                                    loggedAtEpochMs = System.currentTimeMillis()
                                )
                                onEvent(
                                    MoreEvent.SaveBodyMetricAndGoals(
                                        entry = entry,
                                        goals = goalValuesCanonical.toMap()
                                    )
                                )
                                // The photo was removed or replaced and the new entry is saved:
                                // now it is safe to delete the old file.
                                val previousPhoto = stickyEditingExisting?.photoUri ?: currentDatePhotoUri
                                if (previousPhoto != null && previousPhoto != photoUriDraft) {
                                    ProgressPhotoStorage.deletePhotoIfManaged(previousPhoto)
                                }
                            } else if (hasModifiedHeightProfile) {
                                onEvent(
                                    MoreEvent.SaveBodyMetricAndGoals(
                                        entry = null,
                                        goals = goalValuesCanonical.toMap()
                                    )
                                )
                            }
                        },
                        enabled = stickyActiveTypes.isNotEmpty() || photoUriDraft != null || hasModifiedHeightProfile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        val ctaLabel = when {
                            stickyEditingExisting != null -> "Update Check-In"
                            activeTab is CheckInPickerTab.Height && hasModifiedHeightProfile -> "Save Height & Check-In"
                            else -> "Save Check-In"
                        }
                        AnimatedContent(
                            targetState = ctaLabel,
                            transitionSpec = { SculptMotion.labelCrossfadeTransform(reducedMotion) },
                            label = "checkInSaveCtaLabel"
                        ) { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    activeGuideType?.let { type ->
        MeasurementGuideDialog(
            guide = BodyMeasurementGuides.forType(type),
            accentColor = accent.primary,
            onDismiss = { activeGuideType = null }
        )
    }

    pendingDeleteEntry?.let { entry ->
        val niceDate = runCatching {
            LocalDate.parse(entry.dateIso)
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
        }.getOrDefault(entry.dateIso)
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            title = { Text("Remove Check-In?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Delete body check-in from $niceDate? Progress graphs will update automatically.")
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ProgressPhotoStorage.deletePhotoIfManaged(entry.photoUri)
                        onEvent(MoreEvent.DeleteBodyMetric(entry.id))
                        pendingDeleteEntry = null
                    }
                ) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckInHistoryEntryCard(
    entry: BodyMetricEntry,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    accentColor: Color,
    isCurrentlyEditing: Boolean,
    onEditDate: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val niceDate = remember(entry.dateIso) {
        runCatching {
            val d = LocalDate.parse(entry.dateIso)
            val today = LocalDate.now()
            when (d) {
                today -> "Today • ${d.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))}"
                today.minusDays(1) -> "Yesterday • ${d.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))}"
                else -> d.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()))
            }
        }.getOrDefault(entry.dateIso)
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = niceDate,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrentlyEditing) accentColor else MaterialTheme.colorScheme.onSurface
                    )
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onEditDate, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit check-in",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete check-in",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (entry.photoUri != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = entry.photoUri,
                                contentDescription = "Logged progress photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BodyMetricType.entries.forEach { type ->
                            val v = entry.valueFor(type) ?: return@forEach
                            val display = if (type == BodyMetricType.WEIGHT) {
                                "${weightUnit.formatValue(v)} ${weightUnit.suffix}"
                            } else {
                                "${lengthUnit.formatValue(v)} ${lengthUnit.suffix}"
                            }
                            Surface(
                                shape = SculptShapes.BadgeRadius,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = "${type.label} $display",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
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
