package com.sculptflow.app.presentation.train

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptHaptics
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.EffortRating

/**
 * "How did that feel?" with three one-tap answers. Tapping the selected answer again clears it.
 * Hard eases the exercise's remaining planned sets (with or without cycle-aware training), and the
 * line under the chips says exactly what changed. Live Workout, the Train set table and the Form
 * Guide all show this same row.
 */
@Composable
fun EffortRatingRow(
    selected: EffortRating?,
    easedTargetLabel: String?,
    onSelect: (EffortRating?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "How did that feel?",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            EffortRating.entries.forEach { rating ->
                EffortChip(
                    label = rating.label,
                    isSelected = rating == selected,
                    onClick = {
                        focusManager.clearFocus()
                        SculptHaptics.confirm(haptic)
                        onSelect(if (rating == selected) null else rating)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        AnimatedVisibility(visible = easedTargetLabel != null) {
            Text(
                text = easedTargetLabel.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EffortChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (isSelected) accent.softContainer else MaterialTheme.colorScheme.surface,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "effortChipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (isSelected) accent.text else MaterialTheme.colorScheme.onSurface,
        animationSpec = SculptMotion.fastTween(reducedMotion),
        label = "effortChipFg"
    )
    Surface(
        shape = SculptShapes.PillRadius,
        color = bg,
        border = BorderStroke(1.dp, if (isSelected) accent.primary else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .heightIn(min = 48.dp)
            .sculptPressScale(interaction, SculptMotion.PRESS_SCALE)
            .clickable(interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = "Felt $label"
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}
