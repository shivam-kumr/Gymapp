package com.sculptflow.app.presentation.train

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.components.MethodologyBadge
import com.sculptflow.app.designsystem.components.MustPerformBadge
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.RollingNumericContent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.TabularDisplayStyle
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.ExerciseLogEntry
import com.sculptflow.domain.model.MuscleGroup
import com.sculptflow.domain.model.PreviousPerformanceHint
import com.sculptflow.domain.model.SetMethodology
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.domain.model.defaultHoldSeconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseGuideSheet(
    exercise: Exercise,
    existingLog: ExerciseLogEntry?,
    previousHint: PreviousPerformanceHint? = null,
    selectedDateLabel: String? = null,
    onDismiss: () -> Unit,
    onStartTimer: (seconds: Int, label: String) -> Unit,
    onSaveMetrics: (weightKg: Double?, sets: Int?, reps: String?, notes: String) -> Unit,
    swappedFrom: Exercise? = null,
    swapAlternatives: List<Exercise> = emptyList(),
    onSwapExercise: ((originalExerciseId: String, replacement: Exercise?) -> Unit)? = null,
    onMarkHoldComplete: (() -> Unit)? = null,
    isLibraryBrowseMode: Boolean = false,
    addedInDays: Set<WorkoutDayType> = emptySet(),
    onAddToRoutine: (() -> Unit)? = null,
    isCustomAdded: Boolean = false,
    onRemoveFromRoutine: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isCardio = exercise.muscleGroup == MuscleGroup.CARDIO

    var weightKg by remember(exercise.id, existingLog) {
        mutableDoubleStateOf(existingLog?.weightKg ?: previousHint?.weightKg ?: 0.0)
    }
    var setsCount by remember(exercise.id, existingLog) {
        mutableIntStateOf(existingLog?.completedSets ?: exercise.defaultSets.coerceAtLeast(1))
    }
    var repsCount by remember(exercise.id, existingLog) {
        val parsedExisting = existingLog?.completedReps
            ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
        mutableIntStateOf(parsedExisting ?: exercise.defaultReps.coerceAtLeast(1))
    }
    var durationMinutes by remember(exercise.id, existingLog) {
        val parsedExisting = existingLog?.completedReps
            ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
        mutableIntStateOf(parsedExisting ?: exercise.defaultDurationMinutes.takeIf { it > 0 } ?: 20)
    }
    var notes by remember(exercise.id, existingLog) {
        mutableStateOf(existingLog?.notes.orEmpty())
    }
    var showSwapPicker by remember(exercise.id) { mutableStateOf(false) }
    var showPlateCalc by remember(exercise.id) { mutableStateOf(false) }

    // 2-Frame Offline Form Loop Preview (alternates 0.jpg Start <-> 1.jpg End cleanly via Crossfade)
    var isPlayingLoop by remember(exercise.id) { mutableStateOf(false) }
    var loopFrame by remember(exercise.id) { mutableIntStateOf(0) }

    LaunchedEffect(isPlayingLoop, exercise.id) {
        if (!isPlayingLoop) {
            loopFrame = 0
            return@LaunchedEffect
        }
        while (isActive) {
            delay(1_100L)
            loopFrame = if (loopFrame == 0) 1 else 0
        }
    }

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
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (exercise.isMustPerform) {
                        MustPerformBadge(darkTheme = darkTheme)
                    }
                    MethodologyBadge(
                        label = exercise.methodology.label,
                        containerColor = accent.softContainer,
                        contentColor = accent.onSoftContainer
                    )
                    MethodologyBadge(
                        label = exercise.categoryLabel ?: exercise.muscleGroup.label,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!selectedDateLabel.isNullOrBlank()) {
                        MethodologyBadge(
                            label = "Date: $selectedDateLabel",
                            containerColor = accent.softContainer,
                            contentColor = accent.onSoftContainer
                        )
                    }
                }

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "${exercise.setsAndReps}  •  Rest ${exercise.restPeriodLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Form Photos Header + Live 2-Frame Loop Toggle OR Video Banner for FITTR library exercises
            if (exercise.assetFolder.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isPlayingLoop) "FORM PREVIEW LOOP" else "FORM POSES",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val loopInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .sculptPressScale(loopInteraction, 0.94f)
                            .clip(SculptShapes.PillRadius)
                            .clickable(interactionSource = loopInteraction, indication = null) {
                                isPlayingLoop = !isPlayingLoop
                            },
                        shape = SculptShapes.PillRadius,
                        color = if (isPlayingLoop) accent.primary else accent.softContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlayingLoop) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isPlayingLoop) Color.White else accent.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isPlayingLoop) "Pause Loop" else "Play Form",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isPlayingLoop) Color.White else accent.onSoftContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = isPlayingLoop,
                    transitionSpec = {
                        (fadeIn(SculptMotion.fastTween(reducedMotion)))
                            .togetherWith(fadeOut(SculptMotion.fastTween(reducedMotion)))
                    },
                    label = "poseModeSwitch"
                ) { looping ->
                    if (looping) {
                        PosePreviewCard(
                            assetFolder = exercise.assetFolder,
                            thumbnailUrl = exercise.thumbnailUrl,
                            frameIndex = loopFrame,
                            caption = if (loopFrame == 0) "Start Position  •  Control down" else "End Position  •  Squeeze at peak",
                            imageHeight = 168,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PosePreviewCard(
                                assetFolder = exercise.assetFolder,
                                thumbnailUrl = exercise.thumbnailUrl,
                                frameIndex = 0,
                                caption = "Start Position",
                                imageHeight = 112,
                                modifier = Modifier.weight(1f)
                            )
                            PosePreviewCard(
                                assetFolder = exercise.assetFolder,
                                thumbnailUrl = exercise.thumbnailUrl,
                                frameIndex = 1,
                                caption = "End Position",
                                imageHeight = 112,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else if (exercise.thumbnailUrl.isNotBlank() || exercise.youtubeUrl.isNotBlank()) {
                val videoCardInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sculptPressScale(videoCardInteraction, 0.97f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = videoCardInteraction, indication = null) {
                            if (exercise.youtubeUrl.isNotBlank()) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(exercise.youtubeUrl))
                                    )
                                }
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ExerciseAssetImage(
                            assetFolder = "",
                            frameIndex = 0,
                            contentDescription = exercise.name,
                            thumbnailUrl = exercise.thumbnailUrl,
                            modifier = Modifier.matchParentSize(),
                            cornerRadius = 16.dp
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.28f))
                        )
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = accent.primary.copy(alpha = 0.92f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Watch video demo",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Watch Form Video",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 1-Tap Busy-Gym Swap Strip (Today Only) with clean single-line alignment & compact pill button
            if (onSwapExercise != null && !exercise.isPrePostStretch &&
                (swappedFrom != null || swapAlternatives.isNotEmpty())
            ) {
                Surface(
                    shape = SculptShapes.RowRadius,
                    color = accent.softContainer.copy(alpha = if (darkTheme) 0.42f else 0.58f),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = if (swappedFrom != null) {
                                        "Swapped for this session"
                                    } else {
                                        "Machine busy?"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (swappedFrom != null) {
                                        "Replaced ${swappedFrom.name}"
                                    } else {
                                        "Swap for today only"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            if (swappedFrom != null) {
                                val restoreInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    modifier = Modifier
                                        .sculptPressScale(restoreInteraction, 0.94f)
                                        .clip(SculptShapes.PillRadius)
                                        .clickable(
                                            interactionSource = restoreInteraction,
                                            indication = null
                                        ) { onSwapExercise(swappedFrom.id, null) },
                                    shape = SculptShapes.PillRadius,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                                            contentDescription = null,
                                            tint = accent.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Restore",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = accent.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                val toggleInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    modifier = Modifier
                                        .sculptPressScale(toggleInteraction, 0.94f)
                                        .clip(SculptShapes.PillRadius)
                                        .clickable(
                                            interactionSource = toggleInteraction,
                                            indication = null
                                        ) { showSwapPicker = !showSwapPicker },
                                    shape = SculptShapes.PillRadius,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.40f))
                                ) {
                                    Text(
                                        text = if (showSwapPicker) "Hide" else "Options",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = accent.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showSwapPicker || swappedFrom != null,
                            enter = expandVertically(
                                animationSpec = if (reducedMotion) tween(0) else SculptMotion.gentleSpring()
                            ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                            exit = shrinkVertically() + fadeOut(SculptMotion.fastTween(reducedMotion))
                        ) {
                            val originalId = swappedFrom?.id ?: exercise.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                swapAlternatives.forEach { alt ->
                                    val altInteraction = remember(alt.id) { MutableInteractionSource() }
                                    Surface(
                                        modifier = Modifier
                                            .sculptPressScale(altInteraction, 0.95f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(
                                                interactionSource = altInteraction,
                                                indication = null
                                            ) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSwapExercise(originalId, alt)
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ExerciseAssetImage(
                                                assetFolder = alt.assetFolder,
                                                frameIndex = 0,
                                                contentDescription = alt.name,
                                                modifier = Modifier.size(40.dp),
                                                cornerRadius = 10.dp,
                                                thumbnailUrl = alt.thumbnailUrl
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = alt.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Use Today • ${alt.muscleGroup.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent.primary,
                                                    maxLines = 1,
                                                    softWrap = false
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

            // YouTube + Rest/Cardio Timer Actions (directly below Swap)
            if (exercise.youtubeUrl.isNotBlank() || !exercise.isPrePostStretch) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (exercise.youtubeUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(exercise.youtubeUrl))
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("YouTube", maxLines = 1, softWrap = false)
                        }
                    }

                    if (isLibraryBrowseMode && onAddToRoutine != null) {
                if (exercise.guidance.isNotBlank() || exercise.formCues.isNotEmpty()) {
                    Surface(
                        shape = SculptShapes.RowRadius,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HOW TO PERFORM",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.primary
                            )
                            if (exercise.guidance.isNotBlank()) {
                                Text(
                                    text = exercise.guidance,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            exercise.formCues.forEach { cue ->
                                Text(
                                    text = "• $cue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onAddToRoutine,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = if (addedInDays.isNotEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (addedInDays.isNotEmpty()) "Manage in Routines (${addedInDays.size})" else "Add to Routine",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (addedInDays.isNotEmpty()) {
                    Text(
                        text = "Already added in: ${addedInDays.joinToString(", ") { it.label }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.primary
                    )
                }
            } else if (!exercise.isPrePostStretch) {
                        OutlinedButton(
                            onClick = {
                                if (isCardio) {
                                    onStartTimer(durationMinutes * 60, exercise.name)
                                } else {
                                    onStartTimer(exercise.defaultRestSeconds, "Rest Timer")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCardio) "Start ${durationMinutes}m" else "Rest ${exercise.defaultRestSeconds}s",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (exercise.isPrePostStretch || exercise.methodology == SetMethodology.TIMED_HOLD) {
                IsometricHoldStopwatchCard(
                    defaultSeconds = exercise.defaultHoldSeconds,
                    accentColor = accent.primary,
                    onCompleted = {
                        if (onMarkHoldComplete != null) {
                            onMarkHoldComplete()
                        } else if (!exercise.isPrePostStretch) {
                            onSaveMetrics(
                                weightKg.takeIf { it > 0.0 },
                                setsCount,
                                "${exercise.defaultHoldSeconds}s",
                                notes.trim()
                            )
                        }
                    }
                )
            }

            if (isLibraryBrowseMode && onAddToRoutine != null) {
                if (exercise.guidance.isNotBlank() || exercise.formCues.isNotEmpty()) {
                    Surface(
                        shape = SculptShapes.RowRadius,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HOW TO PERFORM",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.primary
                            )
                            if (exercise.guidance.isNotBlank()) {
                                Text(
                                    text = exercise.guidance,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            exercise.formCues.forEach { cue ->
                                Text(
                                    text = "• $cue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onAddToRoutine,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        imageVector = if (addedInDays.isNotEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (addedInDays.isNotEmpty()) "Manage in Routines (${addedInDays.size})" else "Add to Routine",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (addedInDays.isNotEmpty()) {
                    Text(
                        text = "Already added in: ${addedInDays.joinToString(", ") { it.label }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent.primary
                    )
                }
            } else if (!exercise.isPrePostStretch) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                if (isCardio) {
                    StepperCardContainer {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DURATION",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            RollingNumericContent(
                                targetState = durationMinutes,
                                label = "cardioMinutes",
                                ascendingByComparison = { o, n -> n >= o }
                            ) { mins ->
                                Text(
                                    text = "$mins min",
                                    style = TabularDisplayStyle.copy(color = accent.primary),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-5 to "-5m", -1 to "-1m", 1 to "+1m", 5 to "+5m").forEach { (delta, lbl) ->
                                SheetStepButton(
                                    label = lbl,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        durationMinutes = (durationMinutes + delta).coerceIn(1, 120)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    StepperCardContainer {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WEIGHT (KG)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                previousHint?.let { hint ->
                                    Text(
                                        text = hint.formatLabel(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                previousHint?.let { hint ->
                                    if (hint.weightKg != null || !hint.repsLabel.isNullOrBlank()) {
                                        Surface(
                                            shape = SculptShapes.PillRadius,
                                            color = accent.softContainer,
                                            modifier = Modifier
                                                .clip(SculptShapes.PillRadius)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    hint.weightKg?.let { weightKg = it }
                                                    hint.repsLabel
                                                        ?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
                                                        ?.let { repsCount = it.coerceIn(1, 100) }
                                                }
                                        ) {
                                            Text(
                                                text = "Use Last",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = accent.onSoftContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                if (weightKg >= 20.0) {
                                    Surface(
                                        shape = SculptShapes.PillRadius,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clip(SculptShapes.PillRadius)
                                            .clickable { showPlateCalc = true }
                                    ) {
                                        Text(
                                            text = "Plates",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = accent.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (weightKg > 0.0) {
                                    TextButton(
                                        onClick = { weightKg = 0.0 },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("BW", maxLines = 1, softWrap = false)
                                    }
                                }
                                RollingNumericContent(
                                    targetState = weightKg,
                                    label = "liftWeightKg",
                                    ascendingByComparison = { o, n -> n >= o }
                                ) { kg ->
                                    val formattedKg = if (kg <= 0.0) {
                                        "0 kg"
                                    } else if (kg % 1.0 == 0.0) {
                                        "${kg.toInt()} kg"
                                    } else {
                                        "%.1f kg".format(kg)
                                    }
                                    Text(
                                        text = formattedKg,
                                        style = TabularDisplayStyle.copy(color = accent.primary),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                -2.5 to "-2.5",
                                -1.0 to "-1",
                                1.0 to "+1",
                                2.5 to "+2.5"
                            ).forEach { (delta, lbl) ->
                                SheetStepButton(
                                    label = lbl,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = ((weightKg + delta) * 10.0).roundToInt() / 10.0
                                        weightKg = next.coerceIn(0.0, 400.0)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StepperCardContainer(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SETS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                RollingNumericContent(
                                    targetState = setsCount,
                                    label = "liftSetsCount",
                                    ascendingByComparison = { o, n -> n >= o }
                                ) { s ->
                                    Text(
                                        text = s.toString(),
                                        style = TabularDisplayStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SheetStepButton(
                                    label = "-1",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        setsCount = (setsCount - 1).coerceIn(1, 12)
                                    }
                                )
                                SheetStepButton(
                                    label = "+1",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        setsCount = (setsCount + 1).coerceIn(1, 12)
                                    }
                                )
                            }
                        }

                        StepperCardContainer(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "REPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                RollingNumericContent(
                                    targetState = repsCount,
                                    label = "liftRepsCount",
                                    ascendingByComparison = { o, n -> n >= o }
                                ) { r ->
                                    Text(
                                        text = r.toString(),
                                        style = TabularDisplayStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SheetStepButton(
                                    label = "-1",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        repsCount = (repsCount - 1).coerceIn(1, 100)
                                    }
                                )
                                SheetStepButton(
                                    label = "+1",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        repsCount = (repsCount + 1).coerceIn(1, 100)
                                    }
                                )
                            }
                        }
                    }
                }

                // Exercise explanation & form cues placed cleanly below steppers
                if (exercise.guidance.isNotBlank() || exercise.formCues.isNotEmpty()) {
                    Surface(
                        shape = SculptShapes.RowRadius,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HOW TO PERFORM",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent.primary
                            )
                            if (exercise.guidance.isNotBlank()) {
                                Text(
                                    text = exercise.guidance,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            exercise.formCues.forEach { cue ->
                                Text(
                                    text = "• $cue",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Seat height, grip, energy...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                Button(
                    onClick = {
                        if (isCardio) {
                            onSaveMetrics(null, 1, "$durationMinutes min", notes.trim())
                        } else {
                            onSaveMetrics(
                                weightKg.takeIf { it > 0.0 },
                                setsCount,
                                repsCount.toString(),
                                notes.trim()
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isCardio) "Log Cardio (${durationMinutes} min)" else "Save & Mark Complete",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else if (exercise.guidance.isNotBlank() || exercise.formCues.isNotEmpty()) {
                // Stretch sheets also show concise guidance cleanly at bottom
                Surface(
                    shape = SculptShapes.RowRadius,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "STRETCH CUES",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent.primary
                        )
                        if (exercise.guidance.isNotBlank()) {
                            Text(
                                text = exercise.guidance,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        exercise.formCues.forEach { cue ->
                            Text(
                                text = "• $cue",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isCustomAdded && onRemoveFromRoutine != null) {
                OutlinedButton(
                    onClick = onRemoveFromRoutine,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove from Routine", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showPlateCalc) {
        BarbellPlateCalculatorSheet(
            targetWeightKg = weightKg,
            onApplyWarmupWeight = { w -> weightKg = w },
            onDismiss = { showPlateCalc = false }
        )
    }
}

@Composable
private fun PosePreviewCard(
    assetFolder: String,
    frameIndex: Int,
    caption: String,
    imageHeight: Int,
    modifier: Modifier = Modifier,
    thumbnailUrl: String = ""
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExerciseAssetImage(
                assetFolder = assetFolder,
                frameIndex = frameIndex,
                contentDescription = caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight.dp),
                cornerRadius = 12.dp,
                thumbnailUrl = thumbnailUrl
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun StepperCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SculptShapes.RowRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SheetStepButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .sculptPressScale(interaction, 0.92f)
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
