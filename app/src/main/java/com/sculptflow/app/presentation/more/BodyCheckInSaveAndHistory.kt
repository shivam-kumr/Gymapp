package com.sculptflow.app.presentation.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

import androidx.compose.foundation.lazy.LazyListScope
import com.sculptflow.app.designsystem.theme.SplitAccent

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.bodyCheckInSavePanelItem(
    state: MoreUiState,
    selectedDateIso: String,
    entriesByDate: Map<String, BodyMetricEntry>,
    enabledMetrics: Map<BodyMetricType, Boolean>,
    canonicalValues: Map<BodyMetricType, Double>,
    photoUriDraft: String?,
    hasModifiedHeightProfile: Boolean,
    notesInput: String,
    accent: SplitAccent,
    onSelectTab: (CheckInPickerTab) -> Unit,
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onNotesChanged: (String) -> Unit
) {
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
                            // Must agree with what enables the Save button.
                            text = when {
                                photoUriDraft != null -> "Your photo is ready to save. Measurements are optional."
                                hasModifiedHeightProfile -> "Your profile changes are ready to save."
                                else -> "Nothing to save yet. Set a value above or add a photo."
                            },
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
                                        .clickable { onSelectTab(CheckInPickerTab.Metric(type)) }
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
                                    .clip(SculptShapes.InnerThumbRadius)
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
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Retake",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent.text,
                                        modifier = Modifier.clickable { onTakePhoto() }
                                    )
                                    Text(
                                        text = "Replace",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent.text,
                                        modifier = Modifier.clickable {
                                            onPickPhoto()
                                        }
                                    )
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.clickable {
                                            // Only clear the draft. The saved file is deleted after the
                                            // check-in is saved, so leaving without saving keeps the photo.
                                            onRemovePhoto()
                                        }
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PhotoSourceButton(
                                    icon = Icons.Rounded.CameraAlt,
                                    title = "Take photo",
                                    subtitle = "Last photo as a guide",
                                    accent = accent,
                                    onClick = onTakePhoto,
                                    modifier = Modifier.weight(1f)
                                )
                                PhotoSourceButton(
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = "From gallery",
                                    subtitle = "Pick a saved photo",
                                    accent = accent,
                                    onClick = onPickPhoto,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { onNotesChanged(it) },
                        label = { Text("Check-in note (optional)") },
                        placeholder = { Text("e.g., Morning check-in") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }
        }
}

internal fun LazyListScope.bodyCheckInHistoryItems(
    state: MoreUiState,
    selectedDateIso: String,
    accent: SplitAccent,
    onEditHistoryEntry: (BodyMetricEntry) -> Unit,
    onRequestDeleteEntry: (BodyMetricEntry) -> Unit
) {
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
                        onEditHistoryEntry(entry)
                    },
                    onDeleteRequest = { onRequestDeleteEntry(entry) }
                )
            }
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
                        color = if (isCurrentlyEditing) accentColor.asText() else MaterialTheme.colorScheme.onSurface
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
                            tint = accentColor.asText(),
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
                                .clip(SculptShapes.InnerThumbRadius)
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
                                shape = SculptShapes.PillRadius,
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

@Composable
private fun PhotoSourceButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: SplitAccent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = SculptShapes.InnerThumbRadius,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(SculptShapes.InnerThumbRadius)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.text,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
