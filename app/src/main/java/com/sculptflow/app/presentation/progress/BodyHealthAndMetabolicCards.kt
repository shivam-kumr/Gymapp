package com.sculptflow.app.presentation.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyEvaluationTone
import com.sculptflow.domain.model.BodyHealthMetricEvaluation
import com.sculptflow.domain.model.BodyMetabolicTargets

/**
 * Fittr BodyParam-inspired evaluation card with segmented multi-zone range track,
 * animated marker indicator, status badge, summary, and actionable guidance.
 */
@Composable
internal fun HealthEvaluationInsightCard(
    evaluation: BodyHealthMetricEvaluation,
    darkTheme: Boolean
) {
    val toneColor = evaluation.tone.toToneColor()
    var showDetailsDialog by remember(evaluation.title) { mutableStateOf(false) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = evaluation.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { showDetailsDialog = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "${evaluation.title} details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = evaluation.valueFormatted,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = toneColor
                        )
                        Text(
                            text = evaluation.unitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = SculptShapes.PillRadius,
                    color = toneColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, toneColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = evaluation.statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = toneColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Segmented Multi-Band Range Track + Marker Pin
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                val trackWidth = maxWidth
                val scaleSpan = (evaluation.maxScale - evaluation.minScale).coerceAtLeast(0.1)
                val markerFrac = ((evaluation.markerValue - evaluation.minScale) / scaleSpan)
                    .toFloat()
                    .coerceIn(0.02f, 0.98f)
                val pointerX = trackWidth * markerFrac

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(SculptShapes.PillRadius),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            evaluation.bands.forEach { band ->
                                val weight = ((band.maxExclusive - band.minInclusive) / scaleSpan)
                                    .toFloat()
                                    .coerceAtLeast(0.08f)
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .height(8.dp)
                                        .background(band.tone.toToneColor().copy(alpha = if (darkTheme) 0.72f else 0.82f))
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .offset(x = (pointerX - 7.dp).coerceIn(0.dp, (trackWidth - 14.dp).coerceAtLeast(0.dp)))
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(2.5.dp)
                                .clip(CircleShape)
                                .background(toneColor)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        evaluation.bands.forEach { band ->
                            Text(
                                text = band.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = {
                Text(
                    text = evaluation.title,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = evaluation.evaluationSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = evaluation.suggestionCopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetailsDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

private fun BodyEvaluationTone.toToneColor(): Color = when (this) {
    BodyEvaluationTone.WATCHFUL -> Color(0xFFF5A623)
    BodyEvaluationTone.OPTIMAL -> Color(0xFF14CCAD)
    BodyEvaluationTone.ELEVATED -> Color(0xFFF43F31)
    BodyEvaluationTone.HIGH -> Color(0xFFC23227)
}

@Composable
internal fun MetabolicTargetsCard(
    targets: BodyMetabolicTargets,
    accentColor: Color,
    onAdjustProfile: () -> Unit
) {
    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 5.dp) {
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = accentColor.asText(),
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Daily Energy & Protein",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = targets.goalLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(SculptShapes.PillRadius)
                        .clickable(onClick = onAdjustProfile)
                ) {
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor.asText(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetabolicMiniCell(
                    label = "BMR",
                    value = "${targets.bmrKcal}",
                    unit = "kcal",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                MetabolicMiniCell(
                    label = "TDEE",
                    value = "${targets.tdeeKcal}",
                    unit = "kcal",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                MetabolicMiniCell(
                    label = "Target",
                    value = "${targets.targetKcal}",
                    unit = "kcal",
                    highlighted = true,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = SculptShapes.InnerThumbRadius,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Daily Protein Target",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${targets.proteinMinG}-${targets.proteinMaxG} g/day",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = SculptShapes.InnerThumbRadius,
                    color = Color(0xFF0EA5E9).copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = Color(0xFF0EA5E9),
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Hydration Goal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${targets.hydrationTargetMl} ml",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = Color(0xFF0EA5E9)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetabolicMiniCell(
    label: String,
    value: String,
    unit: String,
    highlighted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = SculptShapes.InnerThumbRadius,
        color = if (highlighted) {
            accentColor.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = if (highlighted) BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
