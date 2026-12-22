package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyDateComparison
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun BodyDateComparisonCard(
    comparison: BodyDateComparison,
    availableDates: List<String>,
    baselineIso: String,
    targetIso: String,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    accentColor: Color,
    onChangeDates: (String, String) -> Unit
) {
    val baseIndex = availableDates.indexOf(baselineIso).takeIf { it >= 0 } ?: 0
    val targetIndex = availableDates.indexOf(targetIso).takeIf { it >= 0 } ?: availableDates.lastIndex

    fun formatValue(raw: Double?, isWeight: Boolean): String {
        if (raw == null) return "--"
        val converted = if (isWeight) weightUnit.fromKg(raw) else lengthUnit.fromCm(raw)
        val suffix = if (isWeight) weightUnit.suffix else lengthUnit.suffix
        val rounded = (converted * 10.0).roundToInt() / 10.0
        val numText = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else "%.1f".format(rounded)
        return "$numText $suffix"
    }

    fun formatDelta(rawDelta: Double?, isWeight: Boolean): String {
        if (rawDelta == null) return "--"
        val converted = if (isWeight) weightUnit.fromKg(rawDelta) else lengthUnit.fromCm(rawDelta)
        val suffix = if (isWeight) weightUnit.suffix else lengthUnit.suffix
        val rounded = (converted * 10.0).roundToInt() / 10.0
        val sign = if (rounded > 0) "+" else ""
        return "$sign%.1f %s".format(rounded, suffix)
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 5.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Compare Two Check-Ins",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateCycleStepperChip(
                    label = "From",
                    dateLabel = formatCompactAxisDate(availableDates[baseIndex]),
                    canPrev = baseIndex > 0,
                    canNext = baseIndex < availableDates.lastIndex,
                    onPrev = {
                        if (baseIndex > 0) {
                            onChangeDates(availableDates[baseIndex - 1], availableDates[targetIndex])
                        }
                    },
                    onNext = {
                        if (baseIndex < availableDates.lastIndex) {
                            onChangeDates(availableDates[baseIndex + 1], availableDates[targetIndex])
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                DateCycleStepperChip(
                    label = "To",
                    dateLabel = formatCompactAxisDate(availableDates[targetIndex]),
                    canPrev = targetIndex > 0,
                    canNext = targetIndex < availableDates.lastIndex,
                    onPrev = {
                        if (targetIndex > 0) {
                            onChangeDates(availableDates[baseIndex], availableDates[targetIndex - 1])
                        }
                    },
                    onNext = {
                        if (targetIndex < availableDates.lastIndex) {
                            onChangeDates(availableDates[baseIndex], availableDates[targetIndex + 1])
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            comparison.rows.forEach { row ->
                val deltaVal = row.deltaValue
                val deltaColor = when {
                    deltaVal == null || abs(deltaVal) < 0.05 ->
                        MaterialTheme.colorScheme.onSurfaceVariant
                    row.label.contains("Glute", ignoreCase = true) && deltaVal > 0 ->
                        SculptPalette.SuccessGreen
                    !row.label.contains("Glute", ignoreCase = true) && deltaVal < 0 ->
                        SculptPalette.SuccessGreen
                    else -> accentColor
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.1f),
                        maxLines = 2
                    )
                    Text(
                        text = "${formatValue(row.fromValue, row.isWeight)} -> ${formatValue(row.toValue, row.isWeight)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.4f),
                        maxLines = 2
                    )
                    Text(
                        text = formatDelta(row.deltaValue, row.isWeight),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = deltaColor,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DateCycleStepperChip(
    label: String,
    dateLabel: String,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrev, enabled = canPrev, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Earlier $label date",
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
            IconButton(onClick = onNext, enabled = canNext, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Later $label date",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun CustomDateRangeDialog(
    initialStart: LocalDate,
    initialEnd: LocalDate,
    accentColor: Color,
    onDismiss: () -> Unit,
    onApply: (LocalDate, LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    var startDate by remember { mutableStateOf(initialStart) }
    var endDate by remember { mutableStateOf(initialEnd.coerceAtMost(today)) }
    val fmt = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Date Range", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Adjust start and end dates for your progress chart:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick range presets
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "14 Days" to 14L,
                        "45 Days" to 45L,
                        "YTD" to (today.dayOfYear.toLong().coerceAtLeast(1L))
                    ).forEach { (lbl, days) ->
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(SculptShapes.PillRadius)
                                .clickable {
                                    endDate = today
                                    startDate = today.minusDays((days - 1).coerceAtLeast(0))
                                }
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                DateAdjustRow(
                    label = "Start",
                    date = startDate,
                    fmt = fmt,
                    canStepForward = startDate.isBefore(endDate),
                    onMinus = { startDate = startDate.minusDays(7) },
                    onPlus = { startDate = startDate.plusDays(7).coerceAtMost(endDate) }
                )
                DateAdjustRow(
                    label = "End",
                    date = endDate,
                    fmt = fmt,
                    canStepForward = endDate.isBefore(today),
                    onMinus = {
                        val candidate = endDate.minusDays(7)
                        endDate = if (candidate.isBefore(startDate)) startDate else candidate
                    },
                    onPlus = { endDate = endDate.plusDays(7).coerceAtMost(today) }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onApply(startDate, endDate) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White)
            ) {
                Text("Apply Range")
            }
        }
    )
}

@Composable
private fun DateAdjustRow(
    label: String,
    date: LocalDate,
    fmt: DateTimeFormatter,
    canStepForward: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back 7 days")
            }
            Text(
                text = date.format(fmt),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onPlus, enabled = canStepForward, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Forward 7 days")
            }
        }
    }
}
