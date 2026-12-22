package com.sculptflow.app.presentation.library

import androidx.compose.foundation.layout.statusBarsPadding
import com.sculptflow.app.presentation.components.prettyDateLabel
import com.sculptflow.domain.model.compactReps
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.rounded.SearchOff
import com.sculptflow.app.designsystem.components.SculptEmptyState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.components.MethodologyBadge
import com.sculptflow.app.designsystem.components.MuscleFilterPill
import com.sculptflow.app.designsystem.components.MustPerformBadge
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.train.ExerciseGuideSheet
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.WeightUnit
import com.sculptflow.domain.model.WorkoutDayType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    weightUnit: WeightUnit = WeightUnit.KG,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val darkTheme = LocalDarkTheme.current
    val reducedMotion = LocalReducedMotion.current
    val bottomClearance = rememberBottomNavClearance(28.dp)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "library_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Form Library",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val subtitle = if (state.targetRoutineDay != null) {
                        "Adding to ${state.targetRoutineDay.label} · ${state.exercises.size} shown"
                    } else {
                        "${state.totalCatalogCount} exercises · Tap + to add to any routine"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.targetRoutineDay != null) accent.text else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Fast Search Field across 830+ Fittr + Curated Exercises
        item(key = "library_search") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { onEvent(LibraryEvent.SearchQueryChanged(it)) },
                placeholder = {
                    Text(
                        text = "Search ${state.totalCatalogCount} exercises or muscles...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = state.searchQuery.isNotEmpty(),
                        enter = scaleIn(
                            animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
                            initialScale = 0.6f
                        ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                        exit = scaleOut(SculptMotion.fastExitTween(reducedMotion), targetScale = 0.7f) +
                            fadeOut(SculptMotion.fastExitTween(reducedMotion))
                    ) {
                        IconButton(onClick = { onEvent(LibraryEvent.SearchQueryChanged("")) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = SculptShapes.CardRadius,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Personal Bests Strip (when weights have been logged)
        if (state.personalBests.isNotEmpty()) {
            item(key = "pb_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = SculptPalette.CardioPrimary.asText(),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Personal Bests",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item(key = "pb_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(items = state.personalBests, key = { it.exerciseId }) { pb ->
                        Surface(
                            shape = SculptShapes.RowRadius,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(156.dp)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = pb.exerciseName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val weightLabel = "${weightUnit.formatValue(pb.maxWeightKg)} ${weightUnit.suffix}"
                                Text(
                                    text = weightLabel,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = accent.text
                                )
                                Text(
                                    text = "${compactReps(pb.repsLabel)} reps · ${prettyDateLabel(pb.dateIso)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item(key = "library_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(items = LibraryFilter.entries, key = { it.name }) { filter ->
                    MuscleFilterPill(
                        label = filter.label,
                        selected = filter == state.selectedFilter,
                        onClick = { onEvent(LibraryEvent.SelectFilter(filter)) }
                    )
                }
            }
        }

        if (state.exercises.isEmpty()) {
            item(key = "library_empty") {
                SculptEmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = if (state.searchQuery.isNotBlank()) "No match for \"${state.searchQuery}\"" else "Nothing in this filter",
                    message = "Try a muscle like glutes, or a machine like cable or smith.",
                    actionLabel = if (state.searchQuery.isNotBlank()) "Clear search" else null,
                    onAction = if (state.searchQuery.isNotBlank()) {
                        { onEvent(LibraryEvent.SearchQueryChanged("")) }
                    } else {
                        null
                    }
                )
            }
        }

        // Exercise Cards
        items(items = state.exercises, key = { it.id }) { exercise ->
            val cardInteraction = remember(exercise.id) { MutableInteractionSource() }
            val targetDay = state.targetRoutineDay
            val isAddedToTarget = targetDay != null && (
                state.addedByDay[targetDay]?.contains(exercise.id) == true ||
                    exercise.id in state.defaultAddedIds
                )
            val isAddedAnywhere = state.addedByDay.values.any { exercise.id in it }
            val highlightAdded = isAddedToTarget || (targetDay == null && isAddedAnywhere)
            val cardBorder by animateColorAsState(
                targetValue = if (highlightAdded) accent.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                animationSpec = SculptMotion.fastTween(reducedMotion),
                label = "libCardBorder"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = SculptMotion.fastTween(reducedMotion),
                        fadeOutSpec = SculptMotion.fastExitTween(reducedMotion),
                        placementSpec = if (reducedMotion) null else SculptMotion.snappySpring()
                    )
                    .sculptPressScale(cardInteraction, SculptMotion.CARD_PRESS_SCALE)
                    .clip(SculptShapes.RowRadius)
                    .clickable(interactionSource = cardInteraction, indication = null) {
                        onEvent(LibraryEvent.OpenGuide(exercise))
                    },
                shape = SculptShapes.RowRadius,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(width = 1.dp, color = cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExerciseAssetImage(
                        assetFolder = exercise.assetFolder,
                        frameIndex = 0,
                        contentDescription = exercise.name,
                        modifier = Modifier.size(62.dp),
                        cornerRadius = 12.dp,
                        thumbnailUrl = exercise.thumbnailUrl
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (exercise.isMustPerform) {
                                MustPerformBadge(darkTheme = darkTheme)
                            }
                            MethodologyBadge(
                                label = exercise.categoryLabel ?: exercise.muscleGroup.label,
                                containerColor = accent.softContainer,
                                contentColor = accent.onSoftContainer
                            )
                        }
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3
                        )
                        Text(
                            text = "${exercise.setsAndReps} · Rest ${exercise.restPeriodLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val addInteraction = remember("add_${exercise.id}") { MutableInteractionSource() }
                        val addBg by animateColorAsState(
                            targetValue = if (highlightAdded) accent.primary else accent.softContainer,
                            animationSpec = SculptMotion.fastTween(reducedMotion),
                            label = "libAddBg"
                        )
                        val addBorder by animateColorAsState(
                            targetValue = if (highlightAdded) accent.primary else accent.primary.copy(alpha = 0.40f),
                            animationSpec = SculptMotion.fastTween(reducedMotion),
                            label = "libAddBorder"
                        )
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .sculptPressScale(addInteraction, 0.9f)
                                .clip(CircleShape)
                                .clickable(interactionSource = addInteraction, indication = null) {
                                    onEvent(LibraryEvent.RequestAddExercise(exercise))
                                },
                            shape = CircleShape,
                            color = addBg,
                            border = BorderStroke(1.dp, addBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = highlightAdded,
                                    transitionSpec = { SculptMotion.iconSwapTransform(reducedMotion) },
                                    label = "libAddIcon"
                                ) { added ->
                                    Icon(
                                        imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = if (added) "Added to routine" else "Add to routine",
                                        tint = if (added) accent.onPrimary else accent.text,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Open form guide",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Training Terms & Rest Periods Reference
        item(key = "terms_heading") {
            Text(
                text = "Training Terms & Rest Guide",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(items = state.trainingTerms, key = { it.title }) { term ->
            Surface(
                shape = SculptShapes.RowRadius,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = term.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MethodologyBadge(
                            label = term.badge,
                            containerColor = accent.softContainer,
                            contentColor = accent.onSoftContainer
                        )
                    }
                    Text(
                        text = term.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    state.activeGuideExercise?.let { guideExercise ->
        val addedInDays = state.addedByDay
            .filterValues { guideExercise.id in it }
            .keys
        ExerciseGuideSheet(
            exercise = guideExercise,
            existingLog = null,
            weightUnit = weightUnit,
            onDismiss = { onEvent(LibraryEvent.CloseGuide) },
            onStartTimer = { _, _ -> onEvent(LibraryEvent.CloseGuide) },
            onSaveMetrics = { _, _, _, _ -> onEvent(LibraryEvent.CloseGuide) },
            isLibraryBrowseMode = true,
            addedInDays = addedInDays,
            onAddToRoutine = {
                onEvent(LibraryEvent.CloseGuide)
                onEvent(LibraryEvent.RequestAddExercise(guideExercise))
            }
        )
    }

    state.pendingAddExercise?.let { pickExercise ->
        SelectTargetRoutineSheet(
            exercise = pickExercise,
            addedInDays = state.addedByDay
                .filterValues { pickExercise.id in it }
                .keys,
            onSelectDay = { day ->
                val alreadyIn = state.addedByDay[day]?.contains(pickExercise.id) == true
                if (alreadyIn) {
                    onEvent(LibraryEvent.RemoveExerciseFromDay(day, pickExercise))
                } else {
                    onEvent(LibraryEvent.AddExerciseToDay(day, pickExercise))
                }
            },
            onDismiss = { onEvent(LibraryEvent.DismissRoutinePicker) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectTargetRoutineSheet(
    exercise: Exercise,
    addedInDays: Set<WorkoutDayType>,
    onSelectDay: (WorkoutDayType) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val routines = listOf(
        WorkoutDayType.PULL,
        WorkoutDayType.PUSH,
        WorkoutDayType.LEGS,
        WorkoutDayType.REST_CARDIO,
        WorkoutDayType.STRETCH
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add to Routine",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                color = accent.text
            )
            val reducedMotion = LocalReducedMotion.current
            routines.forEach { day ->
                val isAdded = day in addedInDays
                val interaction = remember(day) { MutableInteractionSource() }
                val rowBg by animateColorAsState(
                    targetValue = if (isAdded) accent.softContainer else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "pickerRowBg"
                )
                val rowBorder by animateColorAsState(
                    targetValue = if (isAdded) accent.primary else MaterialTheme.colorScheme.outline,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "pickerRowBorder"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sculptPressScale(interaction, 0.97f)
                        .clip(SculptShapes.InnerThumbRadius)
                        .clickable(interactionSource = interaction, indication = null) {
                            onSelectDay(day)
                        },
                    shape = SculptShapes.InnerThumbRadius,
                    color = rowBg,
                    border = BorderStroke(1.dp, rowBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = day.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isAdded) accent.onSoftContainer else MaterialTheme.colorScheme.onSurface
                        )
                        AnimatedContent(
                            targetState = isAdded,
                            transitionSpec = { SculptMotion.iconSwapTransform(reducedMotion) },
                            label = "pickerRowIcon"
                        ) { added ->
                            Icon(
                                imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (added) accent.text else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
