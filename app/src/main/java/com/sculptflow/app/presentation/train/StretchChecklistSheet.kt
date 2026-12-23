package com.sculptflow.app.presentation.train

import com.sculptflow.app.designsystem.theme.SculptText
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.ExerciseAssetImage
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.Exercise
import com.sculptflow.domain.model.StretchPhase
import com.sculptflow.domain.model.defaultHoldSeconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StretchChecklistSheet(
    stretches: List<Exercise>,
    completedStretchIds: Set<String>,
    onToggleStretch: (String) -> Unit,
    onOpenGuide: (Exercise) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = LocalSplitAccent.current
    var activePhase by remember { mutableStateOf(StretchPhase.PRE_WORKOUT) }
    var activeHoldStretch by remember { mutableStateOf<Exercise?>(null) }
    val preList = remember(stretches) { stretches.filter { it.stretchPhase == StretchPhase.PRE_WORKOUT } }
    val postList = remember(stretches) { stretches.filter { it.stretchPhase != StretchPhase.PRE_WORKOUT } }
    val visibleStretches = if (activePhase == StretchPhase.PRE_WORKOUT && preList.isNotEmpty()) {
        preList
    } else if (postList.isNotEmpty()) {
        postList
    } else {
        stretches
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pre and post stretching",
                style = SculptText.SheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = SculptShapes.PillRadius,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        StretchPhase.PRE_WORKOUT to "Pre-workout (${preList.count { it.id in completedStretchIds }}/${preList.size})",
                        StretchPhase.POST_WORKOUT to "Post-workout (${postList.count { it.id in completedStretchIds }}/${postList.size})"
                    ).forEach { (phase, label) ->
                        val selected = activePhase == phase
                        val tabInteraction = remember(phase) { MutableInteractionSource() }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .sculptPressScale(tabInteraction, 0.96f)
                                .clip(SculptShapes.PillRadius)
                                .clickable(interactionSource = tabInteraction, indication = null) {
                                    activePhase = phase
                                },
                            shape = SculptShapes.PillRadius,
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            border = if (selected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            } else {
                                null
                            }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) accent.text else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            activeHoldStretch?.let { holdStretch ->
                IsometricHoldStopwatchCard(
                    defaultSeconds = holdStretch.defaultHoldSeconds,
                    accentColor = accent.primary,
                    onCompleted = {
                        if (holdStretch.id !in completedStretchIds) {
                            onToggleStretch(holdStretch.id)
                        }
                        activeHoldStretch = null
                    }
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(items = visibleStretches, key = { it.id }) { stretch ->
                    val done = stretch.id in completedStretchIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.RowRadius)
                            .clickable { onOpenGuide(stretch) },
                        shape = SculptShapes.RowRadius,
                        color = if (done) accent.softContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (done) accent.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseAssetImage(
                                assetFolder = stretch.assetFolder,
                                frameIndex = 0,
                                contentDescription = stretch.name,
                                modifier = Modifier.size(56.dp),
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stretch.muscleGroup.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent.text
                                )
                                Text(
                                    text = stretch.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stretch.setsAndReps,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!done) {
                                Surface(
                                    shape = SculptShapes.PillRadius,
                                    color = accent.softContainer,
                                    modifier = Modifier
                                        .clip(SculptShapes.PillRadius)
                                        .clickable { activeHoldStretch = stretch }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = "Start stretch hold",
                                            tint = accent.text,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${stretch.defaultHoldSeconds}s",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent.onSoftContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(SculptShapes.PillRadius)
                                    .clickable { onToggleStretch(stretch.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (done) "Completed" else "Mark stretch done",
                                    tint = if (done) accent.text else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
