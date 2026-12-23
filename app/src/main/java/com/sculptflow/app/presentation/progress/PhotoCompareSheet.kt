package com.sculptflow.app.presentation.progress

import com.sculptflow.app.designsystem.theme.SculptText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.domain.model.WeightUnit
import kotlin.math.roundToInt

/**
 * Before and after, on top of each other: drag the handle (or tap anywhere) to wipe between two
 * progress photos. Dates and the weight change sit under it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoCompareSheet(
    photoEntries: List<BodyMetricEntry>,
    weightUnit: WeightUnit,
    onDismiss: () -> Unit
) {
    // Oldest first, so "Before" reads left to right in time.
    val ordered = remember(photoEntries) { photoEntries.sortedBy { it.dateIso } }
    if (ordered.size < 2) return
    val accent = LocalSplitAccent.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var beforeId by remember { mutableStateOf(ordered.first().id) }
    var afterId by remember { mutableStateOf(ordered.last().id) }
    val before = ordered.firstOrNull { it.id == beforeId } ?: ordered.first()
    val after = ordered.firstOrNull { it.id == afterId } ?: ordered.last()
    var split by remember { mutableFloatStateOf(0.5f) }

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
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Compare photos",
                style = SculptText.SheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(SculptShapes.CardRadius)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val handleX = with(LocalDensity.current) { (split * widthPx).toDp() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(widthPx) {
                            detectHorizontalDragGestures { change, drag ->
                                change.consume()
                                split = (split + drag / widthPx).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(widthPx) {
                            detectTapGestures { offset: Offset ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                split = (offset.x / widthPx).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    // "After" fills the frame; "Before" shows to the left of the handle.
                    AsyncImage(
                        model = after.photoUri,
                        contentDescription = "Photo from ${goalDate(after.dateIso)}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    AsyncImage(
                        model = before.photoUri,
                        contentDescription = "Photo from ${goalDate(before.dateIso)}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(right = size.width * split) { this@drawWithContent.drawContent() }
                            }
                    )
                    // Handle
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(2.dp)
                            .offset { IntOffset((handleX.roundToPx() - 1.dp.roundToPx()), 0) }
                            .background(Color.White)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.CenterStart)
                            .offset { IntOffset(handleX.roundToPx() - 20.dp.roundToPx(), 0) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = "Drag to compare",
                                tint = Color(0xFF14171F),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    PhotoTag("Before", Modifier.align(Alignment.TopStart))
                    PhotoTag("After", Modifier.align(Alignment.TopEnd))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${goalDate(before.dateIso)} → ${goalDate(after.dateIso)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val days = runCatching {
                        java.time.temporal.ChronoUnit.DAYS.between(
                            java.time.LocalDate.parse(before.dateIso),
                            java.time.LocalDate.parse(after.dateIso)
                        )
                    }.getOrNull()
                    if (days != null && days > 0) {
                        Text(
                            text = if (days >= 14) "${days / 7} weeks apart" else "$days days apart",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val bw = before.weightKg
                val aw = after.weightKg
                if (bw != null && aw != null) {
                    val diff = aw - bw
                    Text(
                        text = (if (diff >= 0) "+" else "−") + "${weightUnit.formatValue(kotlin.math.abs(diff))} ${weightUnit.suffix}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DatePickerRow(
                label = "Before",
                entries = ordered,
                selectedId = before.id,
                disabledId = after.id,
                onSelect = { beforeId = it }
            )
            DatePickerRow(
                label = "After",
                entries = ordered,
                selectedId = after.id,
                disabledId = before.id,
                onSelect = { afterId = it }
            )
            Text(
                text = "Tip: the camera in Body check-in shows your last photo as a faint guide, so poses line up.",
                style = MaterialTheme.typography.bodySmall,
                color = accent.text
            )
        }
    }
}

@Composable
private fun PhotoTag(text: String, modifier: Modifier) {
    Surface(
        shape = SculptShapes.PillRadius,
        color = Color.Black.copy(alpha = 0.45f),
        modifier = modifier.padding(10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DatePickerRow(
    label: String,
    entries: List<BodyMetricEntry>,
    selectedId: String,
    disabledId: String,
    onSelect: (String) -> Unit
) {
    val accent = LocalSplitAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                val selected = entry.id == selectedId
                val disabled = entry.id == disabledId
                Box(
                    modifier = Modifier
                        .size(width = 54.dp, height = 72.dp)
                        .clip(SculptShapes.InnerThumbRadius)
                        .border(
                            width = if (selected) 2.5.dp else 0.dp,
                            color = if (selected) accent.primary else Color.Transparent,
                            shape = SculptShapes.InnerThumbRadius
                        )
                        .clickable(enabled = !disabled) { onSelect(entry.id) }
                ) {
                    AsyncImage(
                        model = entry.photoUri,
                        contentDescription = "Photo from ${goalDate(entry.dateIso)}",
                        contentScale = ContentScale.Crop,
                        alpha = if (disabled) 0.35f else 1f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = goalDate(entry.dateIso),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(vertical = 2.dp),
                        maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}
