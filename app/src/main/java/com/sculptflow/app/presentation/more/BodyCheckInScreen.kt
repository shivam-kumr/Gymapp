package com.sculptflow.app.presentation.more

import com.sculptflow.app.designsystem.theme.SculptText
import kotlin.math.abs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.sculptflow.app.designsystem.theme.asText
import kotlin.math.roundToInt
import com.sculptflow.app.SculptFlowApp
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.platform.ProgressPhotoStorage
import com.sculptflow.app.presentation.components.AnyDateCalendarCard
import com.sculptflow.app.presentation.components.MeasurementGuideDialog
import com.sculptflow.domain.model.ActivityLevel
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


internal sealed interface CheckInPickerTab {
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
            BodyMetricType.entries.forEach { type -> this[type] = false }
        }
    }
    // Values she set for a day without a check-in. Nothing is logged until she moves a dial or
    // switches a metric on, so a starting value can never be saved as if it were hers.
    val touchedMetrics = remember { mutableStateMapOf<BodyMetricType, Boolean>() }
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
    val appContext = LocalContext.current.applicationContext
    val scaleWeight by remember(appContext) {
        (appContext as SculptFlowApp).container.healthConnect.scaleWeight
    }.collectAsState()

    // Sync date draft whenever the user picks a different calendar date
    LaunchedEffect(selectedDateIso, state.bodyEntries) {
        val existingOnDate = entriesByDate[selectedDateIso]
        if (existingOnDate != null) {
            touchedMetrics.clear()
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
            BodyMetricType.entries.forEach { type ->
                val touched = touchedMetrics[type] == true
                enabledMetrics[type] = touched
                if (!touched) {
                    canonicalValues[type] = state.latestBodyEntry?.valueFor(type)
                        ?: canonicalValues[type]
                        ?: type.defaultSeedValue
                }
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
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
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
                    text = "Body check-in",
                    style = SculptText.ScreenTitle,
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
                        tint = accent.text,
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

        // In-app camera with her last photo as a faint guide.
        var showGhostCamera by remember { mutableStateOf(false) }
        if (showGhostCamera) {
            val ghost = remember(entriesByDate, selectedDateIso) {
                val withPhotos = entriesByDate.values.filter { !it.photoUri.isNullOrBlank() && it.dateIso != selectedDateIso }
                (withPhotos.filter { it.dateIso < selectedDateIso }.ifEmpty { withPhotos })
                    .maxByOrNull { it.dateIso }
                    ?.photoUri
            }
            GhostCameraCapture(
                dateIso = selectedDateIso,
                ghostPhotoUri = ghost,
                onCaptured = { saved ->
                    photoUriDraft = saved
                    showGhostCamera = false
                },
                onDismiss = { showGhostCamera = false }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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


        bodyCheckInMetricTabsItem(
            state = state,
            activeTab = activeTab,
            enabledMetrics = enabledMetrics,
            accent = accent,
            haptic = haptic,
            reducedMotion = reducedMotion,
            onSelectTab = { tab ->
                activeTab = tab
                showGoalEditor = false
            }
        )

        // Her scale's weight from Health Connect, when it was measured on the day she is logging and
        // differs from the dial. One tap puts it on the dial; nothing is saved until she taps Save.
        val scale = scaleWeight
        val dialWeight = canonicalValues[BodyMetricType.WEIGHT]
        if (scale != null &&
            activeTab == CheckInPickerTab.Metric(BodyMetricType.WEIGHT) &&
            scale.dateIso == selectedDateIso &&
            (dialWeight == null || abs(dialWeight - scale.weightKg) >= 0.05 || enabledMetrics[BodyMetricType.WEIGHT] != true)
        ) {
            item(key = "checkin_scale_weight") {
                ScaleWeightPill(
                    label = "From your scale: ${state.weightUnit.formatValue(scale.weightKg)} ${state.weightUnit.suffix}",
                    accent = accent.primary,
                    onUse = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        canonicalValues[BodyMetricType.WEIGHT] = (scale.weightKg * 10.0).roundToInt() / 10.0
                        enabledMetrics[BodyMetricType.WEIGHT] = true
                        if (entriesByDate[selectedDateIso] == null) touchedMetrics[BodyMetricType.WEIGHT] = true
                    }
                )
            }
        }

        bodyCheckInDialCardItem(
            state = state,
            activeTab = activeTab,
            enabledMetrics = enabledMetrics,
            canonicalValues = canonicalValues,
            goalValuesCanonical = goalValuesCanonical,
            showGoalEditor = showGoalEditor,
            goalFieldText = goalFieldText,
            heightDraftCm = heightDraftCm,
            heightInFeetInches = heightInFeetInches,
            ageDraftYears = ageDraftYears,
            activityDraft = activityDraft,
            goalFocusDraft = goalFocusDraft,
            hasModifiedHeightProfile = hasModifiedHeightProfile,
            showEnergyProfileDetails = showEnergyProfileDetails,
            accent = accent,
            haptic = haptic,
            reducedMotion = reducedMotion,
            onEvent = onEvent,
            onSetMetricEnabled = { type, checked ->
                enabledMetrics[type] = checked
                if (entriesByDate[selectedDateIso] == null) touchedMetrics[type] = checked
            },
            onSetMetricValue = { type, canonical ->
                val changed = abs(canonical - (canonicalValues[type] ?: Double.NaN)).let { it.isNaN() || it > 0.04 }
                canonicalValues[type] = canonical
                if (changed) {
                    enabledMetrics[type] = true
                    if (entriesByDate[selectedDateIso] == null) touchedMetrics[type] = true
                }
            },
            onOpenGuide = { type -> activeGuideType = type },
            onToggleGoalEditor = { initialText ->
                goalFieldText = initialText
                showGoalEditor = !showGoalEditor
            },
            onGoalFieldTextChanged = { text -> goalFieldText = text },
            onSetMetricGoal = { type, target -> goalValuesCanonical[type] = target },
            onCloseGoalEditor = { showGoalEditor = false },
            onSetHeightInFeetInches = { isFt -> heightInFeetInches = isFt },
            onSetHeightDraftCm = { cm ->
                heightDraftCm = cm
                hasModifiedHeightProfile = true
            },
            onToggleEnergyProfileDetails = { showEnergyProfileDetails = !showEnergyProfileDetails },
            onSetAgeDraftYears = { age ->
                ageDraftYears = age
                hasModifiedHeightProfile = true
            },
            onSetActivityDraft = { level ->
                activityDraft = level
                hasModifiedHeightProfile = true
            },
            onSetGoalFocusDraft = { goal ->
                goalFocusDraft = goal
                hasModifiedHeightProfile = true
            }
        )

        bodyCheckInSavePanelItem(
            state = state,
            selectedDateIso = selectedDateIso,
            entriesByDate = entriesByDate,
            enabledMetrics = enabledMetrics,
            canonicalValues = canonicalValues,
            photoUriDraft = photoUriDraft,
            hasModifiedHeightProfile = hasModifiedHeightProfile,
            notesInput = notesInput,
            accent = accent,
            onSelectTab = { tab -> activeTab = tab },
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onTakePhoto = { showGhostCamera = true },
            onRemovePhoto = {
                // Only clear the draft. The saved file is deleted after the
                // check-in is saved, so leaving without saving keeps the photo.
                photoUriDraft = null
            },
            onNotesChanged = { notesInput = it }
        )

        bodyCheckInHistoryItems(
            state = state,
            selectedDateIso = selectedDateIso,
            accent = accent,
            onEditHistoryEntry = { entry ->
                selectedDateIso = entry.dateIso
                val firstPresent = BodyMetricType.entries.firstOrNull { entry.valueFor(it) != null }
                if (firstPresent != null) {
                    activeTab = CheckInPickerTab.Metric(firstPresent)
                }
                scope.launch { listState.animateScrollToItem(0) }
            },
            onRequestDeleteEntry = { entry -> pendingDeleteEntry = entry }
        )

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
                            contentColor = accent.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        val ctaLabel = when {
                            stickyEditingExisting != null -> "Update check-in"
                            activeTab is CheckInPickerTab.Height && hasModifiedHeightProfile -> "Save height and check-in"
                            else -> "Save check-in"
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
            title = { Text("Remove check-in?", fontWeight = FontWeight.Bold) },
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

/** "From your scale: 58.4 kg" with a Use button; the dial moves to it. */
@Composable
private fun ScaleWeightPill(label: String, accent: Color, onUse: () -> Unit) {
    Surface(
        shape = SculptShapes.PillRadius,
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onUse) {
                Text("Use", fontWeight = FontWeight.Bold, color = accent.asText())
            }
        }
    }
}
