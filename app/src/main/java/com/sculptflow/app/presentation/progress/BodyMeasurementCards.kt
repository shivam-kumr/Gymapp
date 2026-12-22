package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlin.math.roundToInt

@Composable
internal fun BodyMetricsOverviewGrid(
    selectedMetric: BodyMetricType,
    rawEntries: List<BodyMetricEntry>,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    accentColor: Color,
    darkTheme: Boolean,
    onSelectMetric: (BodyMetricType) -> Unit
) {
    val latestByMetric = remember(rawEntries) {
        val sortedDesc = rawEntries.sortedByDescending { it.dateIso }
        BodyMetricType.entries.associateWith { type ->
            val matching = sortedDesc.mapNotNull { entry ->
                entry.valueFor(type)?.let { entry.dateIso to it }
            }
            matching.firstOrNull() to matching.getOrNull(1)
        }
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "All Measurements",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            BodyMetricType.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { metric ->
                        val (latest, prev) = latestByMetric[metric] ?: (null to null)
                        val isSel = metric == selectedMetric
                        val unitStr = if (metric == BodyMetricType.WEIGHT) weightUnit.suffix else lengthUnit.suffix
                        fun fmt(canon: Double): String {
                            val d = if (metric == BodyMetricType.WEIGHT) weightUnit.fromKg(canon) else lengthUnit.fromCm(canon)
                            val r = (d * 10.0).roundToInt() / 10.0
                            return if (r % 1.0 == 0.0) r.toInt().toString() else "%.1f".format(r)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) {
                                accentColor.copy(alpha = if (darkTheme) 0.14f else 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (darkTheme) 0.42f else 0.55f)
                            },
                            border = BorderStroke(
                                0.9.dp,
                                if (isSel) accentColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMetric(metric) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnatomicalMetricMiniGlyph(
                                    metric = metric,
                                    accentColor = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    idleColor = MaterialTheme.colorScheme.outline
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = metric.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = latest?.second?.let { "${fmt(it)} $unitStr" } ?: "--",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    if (latest != null && prev != null) {
                                        val diff = latest.second - prev.second
                                        val diffDisp = if (metric == BodyMetricType.WEIGHT) {
                                            weightUnit.fromKg(diff)
                                        } else {
                                            lengthUnit.fromCm(diff)
                                        }
                                        val roundedDiff = (diffDisp * 10.0).roundToInt() / 10.0
                                        val sign = if (roundedDiff > 0) "+" else ""
                                        Text(
                                            text = "$sign$roundedDiff $unitStr",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (roundedDiff <= 0 && metric != BodyMetricType.HIP_GLUTES) {
                                                SculptPalette.SuccessGreen
                                            } else if (roundedDiff >= 0 && metric == BodyMetricType.HIP_GLUTES) {
                                                SculptPalette.SuccessGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AnatomicalMetricMiniGlyph(
    metric: BodyMetricType,
    accentColor: Color,
    idleColor: Color
) {
    Canvas(modifier = Modifier.size(28.dp)) {
        val cx = size.width / 2f
        val stroke = idleColor.copy(alpha = 0.65f)
        val w = size.width * 0.42f
        drawRoundRect(
            color = stroke.copy(alpha = 0.25f),
            topLeft = Offset(cx - w / 2f, 2.dp.toPx()),
            size = Size(w, size.height - 4.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        val yMark = when (metric) {
            BodyMetricType.NECK -> size.height * 0.16f
            BodyMetricType.ARM -> size.height * 0.34f
            BodyMetricType.WAIST -> size.height * 0.48f
            BodyMetricType.HIP_GLUTES -> size.height * 0.64f
            BodyMetricType.THIGH -> size.height * 0.82f
            BodyMetricType.WEIGHT -> size.height * 0.50f
        }
        if (metric == BodyMetricType.WEIGHT) {
            drawCircle(
                color = accentColor,
                radius = 5.dp.toPx(),
                center = Offset(cx, yMark),
                style = Stroke(width = 2.dp.toPx())
            )
        } else {
            drawLine(
                color = accentColor,
                start = Offset(cx - w * 0.85f, yMark),
                end = Offset(cx + w * 0.85f, yMark),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
internal fun BodyMetricListViewCard(
    selectedMetric: BodyMetricType,
    rawEntries: List<BodyMetricEntry>,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    accentColor: Color,
    onOpenLog: () -> Unit
) {
    val rows = remember(rawEntries, selectedMetric) {
        val ascending = rawEntries.sortedBy { it.dateIso }
        val extracted = ascending.mapNotNull { entry ->
            entry.valueFor(selectedMetric)?.let { v -> Triple(entry, v, entry.photoUri != null) }
        }
        extracted.mapIndexed { idx, (entry, valCanon, hasPhoto) ->
            val prevCanon = extracted.getOrNull(idx - 1)?.second
            val deltaCanon = prevCanon?.let { valCanon - it }
            Triple(entry, valCanon, deltaCanon to hasPhoto)
        }.reversed()
    }
    val unitStr = if (selectedMetric == BodyMetricType.WEIGHT) weightUnit.suffix else lengthUnit.suffix
    fun fmt(canon: Double): String {
        val d = if (selectedMetric == BodyMetricType.WEIGHT) weightUnit.fromKg(canon) else lengthUnit.fromCm(canon)
        val r = (d * 10.0).roundToInt() / 10.0
        return if (r % 1.0 == 0.0) r.toInt().toString() else "%.1f".format(r)
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 5.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedMetric.label} History",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${rows.size} entries",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (rows.isEmpty()) {
                Text(
                    text = "No ${selectedMetric.label.lowercase()} entries logged yet. Tap + Log above to record your first entry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onOpenLog)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "DATE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = "VALUE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "CHANGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))

                rows.take(15).forEach { (entry, valCanon, meta) ->
                    val (deltaCanon, _) = meta
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatShortDate(entry.dateIso),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1.3f)
                        )
                        Text(
                            text = "${fmt(valCanon)} $unitStr",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accentColor,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                        val deltaTxt = if (deltaCanon != null) {
                            val d = if (selectedMetric == BodyMetricType.WEIGHT) {
                                weightUnit.fromKg(deltaCanon)
                            } else {
                                lengthUnit.fromCm(deltaCanon)
                            }
                            val r = (d * 10.0).roundToInt() / 10.0
                            val sign = if (r > 0) "+" else ""
                            "$sign$r $unitStr"
                        } else {
                            "—"
                        }
                        Text(
                            text = deltaTxt,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BodyProgressPhotosCard(
    rawEntries: List<BodyMetricEntry>,
    weightUnit: WeightUnit,
    accentColor: Color,
    onAddPhoto: () -> Unit
) {
    val photoEntries = remember(rawEntries) {
        rawEntries.filter { !it.photoUri.isNullOrBlank() }.sortedByDescending { it.dateIso }
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Progress Photos",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.clickable(onClick = onAddPhoto)
                )
            }

            if (photoEntries.isEmpty()) {
                Text(
                    text = "Attach progress photos during Body Check-In to compare side by side over time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(photoEntries, key = { it.id }) { entry ->
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 86.dp, height = 112.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = entry.photoUri,
                                    contentDescription = "Progress photo ${entry.dateIso}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = formatCompactAxisDate(entry.dateIso),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            entry.weightKg?.let { kg ->
                                Text(
                                    text = "${weightUnit.formatValue(kg)} ${weightUnit.suffix}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
