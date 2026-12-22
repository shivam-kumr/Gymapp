package com.sculptflow.app.presentation.progress

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.BodyMetricRangeStats
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun FittrTrendChartCard(
    selectedMetric: BodyMetricType,
    rangeStats: BodyMetricRangeStats,
    selectedTimeframe: BodyTimeframe,
    customStartIso: String?,
    customEndIso: String?,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    cycleTagsByDate: Map<String, CycleEnergyTag>,
    accentColor: Color,
    darkTheme: Boolean,
    onSelectTimeframe: (BodyTimeframe) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenLog: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val unitStr = if (selectedMetric == BodyMetricType.WEIGHT) weightUnit.suffix else lengthUnit.suffix
    var showMovingAvgOverlay by remember(selectedMetric) {
        mutableStateOf(selectedMetric == BodyMetricType.WEIGHT)
    }

    fun convertToDisplay(canonical: Double): Double =
        if (selectedMetric == BodyMetricType.WEIGHT) weightUnit.fromKg(canonical)
        else lengthUnit.fromCm(canonical)

    fun formatDisplay(canonical: Double): String {
        val converted = (convertToDisplay(canonical) * 10.0).roundToInt() / 10.0
        return if (converted % 1.0 == 0.0) converted.toInt().toString() else "%.1f".format(converted)
    }

    var scrubbedIndex by remember(rangeStats.filteredPoints, selectedTimeframe) {
        mutableStateOf<Int?>(null)
    }
    val scrubbedPoint = scrubbedIndex?.let { idx ->
        rangeStats.filteredPoints.getOrNull(idx)
    }

    LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 6.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Summary <-> Live Marker Readout Banner (Fittr @id/value_layout vs @id/marker_layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (scrubbedPoint != null) {
                                formatShortDate(scrubbedPoint.dateIso).uppercase(Locale.getDefault())
                            } else {
                                "${selectedMetric.label.uppercase(Locale.getDefault())} (${selectedTimeframe.label})"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (scrubbedPoint != null) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = onOpenGuide, modifier = Modifier.size(20.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Measurement guide",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    val heroCanonical = scrubbedPoint?.value ?: rangeStats.latestValue
                    if (heroCanonical != null) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = formatDisplay(heroCanonical),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = unitStr,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor.asText(),
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "No entries in range",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor.asText()
                        )
                    }

                    val dateSpanText = remember(
                        scrubbedPoint,
                        rangeStats.startDateIso,
                        rangeStats.endDateIso,
                        selectedTimeframe,
                        customStartIso,
                        customEndIso
                    ) {
                        when {
                            scrubbedPoint != null -> {
                                val firstVal = rangeStats.filteredPoints.firstOrNull()?.value
                                if (firstVal != null && scrubbedIndex != 0) {
                                    val diffCanon = scrubbedPoint.value - firstVal
                                    val diffDisp = (convertToDisplay(abs(diffCanon)) * 10.0).roundToInt() / 10.0
                                    val sign = if (diffCanon > 0.05) "+" else if (diffCanon < -0.05) "-" else ""
                                    "$sign%.1f $unitStr since the start of this range".format(diffDisp)
                                } else {
                                    "First check-in in selected range"
                                }
                            }
                            selectedTimeframe == BodyTimeframe.CUSTOM &&
                                customStartIso != null &&
                                customEndIso != null ->
                                "${formatShortDate(customStartIso)} - ${formatShortDate(customEndIso)}"
                            else -> {
                                val startIso = rangeStats.startDateIso
                                val endIso = rangeStats.endDateIso
                                when {
                                    startIso != null && endIso != null && startIso == endIso ->
                                        formatShortDate(endIso)
                                    startIso != null && endIso != null ->
                                        "${formatShortDate(startIso)} - ${formatShortDate(endIso)}"
                                    else -> ""
                                }
                            }
                        }
                    }
                    if (dateSpanText.isNotEmpty()) {
                        Text(
                            text = dateSpanText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Badge: Delta + % Change OR Goal Tag
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val deltaCanon = rangeStats.periodDelta
                    if (deltaCanon != null && scrubbedPoint == null) {
                        val firstShown = rangeStats.filteredPoints.firstOrNull()?.value
                        val lastShown = rangeStats.filteredPoints.lastOrNull()?.value
                        val deltaDisp = if (firstShown != null && lastShown != null) {
                            displayedDelta(firstShown, lastShown, ::convertToDisplay)
                        } else {
                            (convertToDisplay(deltaCanon) * 10.0).roundToInt() / 10.0
                        }
                        val deltaSign = if (deltaDisp > 0) "+" else ""
                        val pctStr = rangeStats.periodDeltaPercent?.let { pct ->
                            val pSign = if (pct > 0) "+" else ""
                            " ($pSign%.1f%%)".format(pct)
                        }.orEmpty()
                        val badgeColor = when {
                            deltaDisp == 0.0 -> MaterialTheme.colorScheme.onSurfaceVariant
                            selectedMetric == BodyMetricType.HIP_GLUTES && deltaDisp >= 0 -> SculptPalette.SuccessGreen
                            selectedMetric != BodyMetricType.HIP_GLUTES && deltaDisp <= 0 -> SculptPalette.SuccessGreen
                            else -> accentColor
                        }
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        deltaDisp > 0.05 -> Icons.AutoMirrored.Rounded.TrendingUp
                                        deltaDisp < -0.05 -> Icons.AutoMirrored.Rounded.TrendingDown
                                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                                    },
                                    contentDescription = null,
                                    tint = badgeColor.asText(),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    // pctStr already contains a literal %, so it must stay outside the format string.
                                    text = "$deltaSign%.1f $unitStr".format(deltaDisp) + pctStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = badgeColor.asText()
                                )
                            }
                        }
                    }

                    rangeStats.goalValue?.let { gCanon ->
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = SculptPalette.CardioSoftLight.copy(alpha = if (darkTheme) 0.18f else 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = SculptPalette.CardioPrimary.asText(),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Goal ${formatDisplay(gCanon)} $unitStr",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Timeframe Strip (7D | 1M | 3M | 6M | All | Custom)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(BodyTimeframe.entries, key = { it.name }) { tf ->
                    val sel = tf == selectedTimeframe
                    val bg by animateColorAsState(
                        targetValue = if (sel) accentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        animationSpec = SculptMotion.fastTween(reducedMotion),
                        label = "tfBg"
                    )
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (sel) accentColor.copy(alpha = 0.65f) else Color.Transparent
                        ),
                        modifier = Modifier
                            .clip(SculptShapes.PillRadius)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTimeframe(tf)
                            }
                    ) {
                        Text(
                            text = tf.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (sel) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (rangeStats.movingAverage7DPoints.size >= 2 ||
                (selectedMetric == BodyMetricType.WEIGHT && cycleTagsByDate.isNotEmpty())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (rangeStats.movingAverage7DPoints.size >= 2) {
                        val avgColor = Color(0xFF0EA5E9)
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = if (showMovingAvgOverlay) {
                                avgColor.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (showMovingAvgOverlay) avgColor.copy(alpha = 0.65f) else Color.Transparent
                            ),
                            modifier = Modifier
                                .clip(SculptShapes.PillRadius)
                                .clickable { showMovingAvgOverlay = !showMovingAvgOverlay }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = if (showMovingAvgOverlay) avgColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (showMovingAvgOverlay) "7-day average on" else "Show 7-day average",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (showMovingAvgOverlay) avgColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (selectedMetric == BodyMetricType.WEIGHT && cycleTagsByDate.isNotEmpty()) {
                        Surface(
                            shape = SculptShapes.PillRadius,
                            color = SculptPalette.GluteRose.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Cycle rings shown",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = SculptPalette.GluteRose.asText(),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Scrubbable Cubic-Bezier Line Chart Canvas (Fittr CustomLineChartWithMarker style)
            if (rangeStats.filteredPoints.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(SculptShapes.CardRadius)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .clickable(onClick = onOpenLog),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "No entries yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap + Log to record",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                ScrubbableBezierMetricChart(
                    points = rangeStats.filteredPoints,
                    movingAvgPoints = if (showMovingAvgOverlay) {
                        rangeStats.movingAverage7DPoints
                    } else {
                        emptyList()
                    },
                    cycleTagsByDate = if (selectedMetric == BodyMetricType.WEIGHT) {
                        cycleTagsByDate
                    } else {
                        emptyMap()
                    },
                    goalCanonical = rangeStats.goalValue,
                    convertToDisplay = ::convertToDisplay,
                    formatDisplay = ::formatDisplay,
                    unitStr = unitStr,
                    accentColor = accentColor,
                    darkTheme = darkTheme,
                    scrubbedIndex = scrubbedIndex,
                    onScrubIndexChange = { newIdx ->
                        if (newIdx != null && newIdx != scrubbedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        scrubbedIndex = newIdx
                    }
                )
            }

            // Fittr MIN | LATEST | MAX 3-Up Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricStatMiniCard(
                    title = "MIN",
                    valueText = rangeStats.minValue?.let(::formatDisplay) ?: "--",
                    unitStr = unitStr,
                    isHighlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                MetricStatMiniCard(
                    title = "LATEST",
                    valueText = rangeStats.latestValue?.let(::formatDisplay) ?: "--",
                    unitStr = unitStr,
                    isHighlighted = true,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                MetricStatMiniCard(
                    title = "MAX",
                    valueText = rangeStats.maxValue?.let(::formatDisplay) ?: "--",
                    unitStr = unitStr,
                    isHighlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun MetricStatMiniCard(
    title: String,
    valueText: String,
    unitStr: String,
    isHighlighted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = SculptShapes.CardRadius,
        color = if (isHighlighted) {
            accentColor.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            1.dp,
            if (isHighlighted) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = if (isHighlighted) accentColor.asText() else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (valueText != "--") {
                    Text(
                        text = unitStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
