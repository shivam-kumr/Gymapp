package com.sculptflow.app.presentation.progress

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.MeasurementGuideDialog
import com.sculptflow.domain.model.BodyDateComparison
import com.sculptflow.domain.model.BodyEvaluationTone
import com.sculptflow.domain.model.BodyHealthMetricEvaluation
import com.sculptflow.domain.model.BodyMeasurementGuides
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.BodyMetricPoint
import com.sculptflow.domain.model.BodyMetricRangeStats
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure analytics & insights Body section inside Progress -> Body tab:
 * - No inline check-in form or entry deletion controls (kept strictly under More -> Body Check-In)
 * - Fittr-inspired Timeframe Filter Bar (7D / 1M / 3M / 6M / All / Custom)
 * - Smooth cubic-bezier trend curve with drag-to-scrub crosshair & live marker readout banner
 * - MIN | LATEST | MAX 3-up cards + % change pill
 * - Color-coded BodyParam evaluation gauges (BMI, Waist-to-Height, Waist-to-Hip) + insights
 */
@Composable
fun BodyInsightsSection(
    selectedMetric: BodyMetricType,
    rangeStats: BodyMetricRangeStats,
    selectedTimeframe: BodyTimeframe,
    customStartIso: String?,
    customEndIso: String?,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    userHeightCm: Double?,
    healthEvaluations: List<BodyHealthMetricEvaluation>,
    accentColor: Color,
    darkTheme: Boolean,
    metabolicTargets: BodyMetabolicTargets? = null,
    dateComparison: BodyDateComparison? = null,
    availableBodyDates: List<String> = emptyList(),
    compareBaselineDateIso: String? = null,
    compareTargetDateIso: String? = null,
    cycleTagsByDate: Map<String, CycleEnergyTag> = emptyMap(),
    rawBodyEntries: List<BodyMetricEntry> = emptyList(),
    onSetCompareDates: (String, String) -> Unit = { _, _ -> },
    onSelectMetric: (BodyMetricType) -> Unit,
    onSelectTimeframe: (BodyTimeframe) -> Unit,
    onSetCustomDateRange: (String, String) -> Unit,
    onOpenBodyCheckIn: (BodyMetricType?) -> Unit,
    onOpenHeightCheckIn: () -> Unit
) {
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showGuideModal by remember { mutableStateOf(false) }
    var showListView by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header row ("Body Check-Ins" + "+ Log" shortcut jumping to More -> Body Check-In)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Body Check-Ins",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            val logInteraction = remember { MutableInteractionSource() }
            Surface(
                modifier = Modifier
                    .sculptPressScale(logInteraction, 0.94f)
                    .clip(SculptShapes.PillRadius)
                    .clickable(interactionSource = logInteraction, indication = null) {
                        onOpenBodyCheckIn(selectedMetric)
                    },
                shape = SculptShapes.PillRadius,
                color = accentColor,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Log",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Metric Selector Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(BodyMetricType.entries, key = { it.name }) { metric ->
                val isSelected = metric == selectedMetric
                val interaction = remember(metric) { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .sculptPressScale(interaction, 0.94f)
                        .clip(SculptShapes.PillRadius)
                        .clickable(interactionSource = interaction, indication = null) {
                            onSelectMetric(metric)
                        },
                    shape = SculptShapes.PillRadius,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) accentColor else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Text(
                        text = metric.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // View Mode Segmented Switch (Fittr See Graph <-> List View)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = SculptShapes.PillRadius,
                color = if (!showListView) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    0.9.dp,
                    if (!showListView) accentColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(SculptShapes.PillRadius)
                    .clickable { showListView = false }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = if (!showListView) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Graph",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (!showListView) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (!showListView) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                shape = SculptShapes.PillRadius,
                color = if (showListView) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    0.9.dp,
                    if (showListView) accentColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .clip(SculptShapes.PillRadius)
                    .clickable { showListView = true }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = null,
                        tint = if (showListView) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "List View",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (showListView) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (showListView) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (showListView) {
            BodyMetricListViewCard(
                selectedMetric = selectedMetric,
                rawEntries = rawBodyEntries,
                weightUnit = weightUnit,
                lengthUnit = lengthUnit,
                accentColor = accentColor,
                onOpenLog = { onOpenBodyCheckIn(selectedMetric) }
            )
        } else {
            // Fittr-inspired Interactive Chart + Scrubber + Timeframe Tabs + MIN/LATEST/MAX
            FittrTrendChartCard(
                selectedMetric = selectedMetric,
                rangeStats = rangeStats,
                selectedTimeframe = selectedTimeframe,
                customStartIso = customStartIso,
                customEndIso = customEndIso,
                weightUnit = weightUnit,
                lengthUnit = lengthUnit,
                cycleTagsByDate = cycleTagsByDate,
                accentColor = accentColor,
                darkTheme = darkTheme,
                onSelectTimeframe = { tf ->
                    if (tf == BodyTimeframe.CUSTOM) {
                        showCustomRangeDialog = true
                    } else {
                        onSelectTimeframe(tf)
                    }
                },
                onOpenGuide = { showGuideModal = true },
                onOpenLog = { onOpenBodyCheckIn(selectedMetric) }
            )
        }

        // Fittr 2-Column All Body Metrics Overview Grid with Anatomical Tape Vectors
        BodyMetricsOverviewGrid(
            selectedMetric = selectedMetric,
            rawEntries = rawBodyEntries,
            weightUnit = weightUnit,
            lengthUnit = lengthUnit,
            accentColor = accentColor,
            darkTheme = darkTheme,
            onSelectMetric = onSelectMetric
        )

        // Hevy + HealthifyMe Dated Progress Photos Strip
        BodyProgressPhotosCard(
            rawEntries = rawBodyEntries,
            weightUnit = weightUnit,
            accentColor = accentColor,
            onAddPhoto = { onOpenBodyCheckIn(selectedMetric) }
        )

        // Side-by-Side Compare Two Dates Diff Matrix
        if (dateComparison != null && availableBodyDates.size >= 2) {
            BodyDateComparisonCard(
                comparison = dateComparison,
                availableDates = availableBodyDates,
                baselineIso = compareBaselineDateIso ?: dateComparison.baselineDateIso,
                targetIso = compareTargetDateIso ?: dateComparison.targetDateIso,
                weightUnit = weightUnit,
                lengthUnit = lengthUnit,
                accentColor = accentColor,
                onChangeDates = onSetCompareDates
            )
        }

        // Daily BMR / TDEE / Calorie / Protein / Hydration Targets
        if (metabolicTargets != null) {
            MetabolicTargetsCard(
                targets = metabolicTargets,
                accentColor = accentColor,
                onAdjustProfile = onOpenHeightCheckIn
            )
        }

        // Health & Body Composition Evaluation Cards (BMI, Waist-to-Height, Waist-to-Hip, Navy BF%, Sculpt Spread)
        if (healthEvaluations.isNotEmpty()) {
            Text(
                text = "Body Composition Insights",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            healthEvaluations.forEach { eval ->
                HealthEvaluationInsightCard(
                    evaluation = eval,
                    darkTheme = darkTheme
                )
            }
        } else if (userHeightCm == null) {
            LiquidGlassSurface(shape = SculptShapes.CardRadius, elevation = 5.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Height,
                                contentDescription = null,
                                tint = accentColor
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "BMI & Ratio Insights",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add height to unlock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .clip(SculptShapes.PillRadius)
                            .clickable(onClick = onOpenHeightCheckIn)
                    ) {
                        Text(
                            text = "Set Height",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        val today = LocalDate.now()
        CustomDateRangeDialog(
            initialStart = runCatching { LocalDate.parse(customStartIso) }.getOrDefault(today.minusDays(30)),
            initialEnd = runCatching { LocalDate.parse(customEndIso) }.getOrDefault(today),
            accentColor = accentColor,
            onDismiss = { showCustomRangeDialog = false },
            onApply = { start, end ->
                onSetCustomDateRange(start.toString(), end.toString())
                showCustomRangeDialog = false
            }
        )
    }

    if (showGuideModal) {
        MeasurementGuideDialog(
            guide = BodyMeasurementGuides.forType(selectedMetric),
            accentColor = accentColor,
            onDismiss = { showGuideModal = false }
        )
    }
}

@Composable
private fun FittrTrendChartCard(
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
                            color = if (scrubbedPoint != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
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
                                color = accentColor,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "No entries in range",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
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
                                    "Scrubbing point ($sign%.1f $unitStr vs range start)".format(diffDisp)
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
                        val deltaDisp = ((convertToDisplay(deltaCanon) * 10.0).roundToInt() / 10.0)
                        val deltaSign = if (deltaDisp > 0) "+" else ""
                        val pctStr = rangeStats.periodDeltaPercent?.let { pct ->
                            val pSign = if (pct > 0) "+" else ""
                            " ($pSign%.1f%%)".format(pct)
                        }.orEmpty()
                        val badgeColor = when {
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
                                    tint = badgeColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$deltaSign%.1f $unitStr$pctStr".format(deltaDisp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = badgeColor
                                )
                            }
                        }
                    }

                    rangeStats.goalValue?.let { gCanon ->
                        Surface(
                            shape = SculptShapes.BadgeRadius,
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
                                    tint = SculptPalette.CardioPrimary,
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
                        shape = RoundedCornerShape(10.dp),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (sel) accentColor.copy(alpha = 0.65f) else Color.Transparent
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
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
                            color = if (sel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = if (showMovingAvgOverlay) avgColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (showMovingAvgOverlay) "7D Trend Avg On" else "Show 7D Avg",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (showMovingAvgOverlay) avgColor else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                color = SculptPalette.GluteRose,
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
                        .clip(RoundedCornerShape(14.dp))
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
private fun ScrubbableBezierMetricChart(
    points: List<BodyMetricPoint>,
    movingAvgPoints: List<BodyMetricPoint>,
    cycleTagsByDate: Map<String, CycleEnergyTag>,
    goalCanonical: Double?,
    convertToDisplay: (Double) -> Double,
    formatDisplay: (Double) -> String,
    unitStr: String,
    accentColor: Color,
    darkTheme: Boolean,
    scrubbedIndex: Int?,
    onScrubIndexChange: (Int?) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val drawProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(points, goalCanonical, reducedMotion) {
        if (reducedMotion) {
            drawProgress.snapTo(1f)
        } else {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }

    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val labelArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val tooltipBgColor = if (darkTheme) SculptPalette.SurfaceMutedDark else SculptPalette.InkPrimaryLight
    val tooltipFgColor = Color.White
    val dotFillColor = if (darkTheme) SculptPalette.SurfaceDark else Color.White

    val axisLabelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.RIGHT
        }
    }
    val dateLabelPaint = remember(labelArgb, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelArgb
            textSize = with(density) { 10.sp.toPx() }
            textAlign = Paint.Align.CENTER
        }
    }
    val tooltipPaint = remember(tooltipFgColor, density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tooltipFgColor.toArgb()
            textSize = with(density) { 11.sp.toPx() }
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val displayValues = remember(points) { points.map { convertToDisplay(it.value) } }
    val goalDisplay = goalCanonical?.let(convertToDisplay)
    val allY = remember(displayValues, goalDisplay) {
        if (goalDisplay != null) displayValues + goalDisplay else displayValues
    }
    val rawMin = allY.minOrNull() ?: 0.0
    val rawMax = allY.maxOrNull() ?: 1.0
    val pad = ((rawMax - rawMin).coerceAtLeast(1.5)) * 0.18
    val minY = (rawMin - pad).coerceAtLeast(0.0)
    val maxY = rawMax + pad
    val spanY = (maxY - minY).coerceAtLeast(0.5)

    fun nearestIndexForX(touchX: Float, leftPad: Float, chartWidth: Float): Int {
        if (points.size <= 1) return 0
        val fraction = ((touchX - leftPad) / chartWidth.coerceAtLeast(1f)).coerceIn(0f, 1f)
        return (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .pointerInput(points) {
                val leftPad = 38.dp.toPx()
                val rightPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                detectTapGestures(
                    onTap = { pos ->
                        val idx = nearestIndexForX(pos.x, leftPad, chartW)
                        onScrubIndexChange(if (scrubbedIndex == idx) null else idx)
                    }
                )
            }
            .pointerInput(points) {
                val leftPad = 38.dp.toPx()
                val rightPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                detectDragGestures(
                    onDragStart = { offset ->
                        onScrubIndexChange(nearestIndexForX(offset.x, leftPad, chartW))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onScrubIndexChange(nearestIndexForX(change.position.x, leftPad, chartW))
                    },
                    onDragEnd = { onScrubIndexChange(null) },
                    onDragCancel = { onScrubIndexChange(null) }
                )
            }
    ) {
        val leftPad = 38.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 30.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        fun yForVal(v: Double): Float {
            val frac = ((v - minY) / spanY).toFloat().coerceIn(0f, 1f)
            return topPad + chartH - (frac * chartH)
        }

        // 3 clean horizontal gridlines with Y labels
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = topPad + chartH - frac * chartH
            val valAtLine = minY + frac * spanY
            drawLine(
                color = axisColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx()
            )
            val txt = if (abs(valAtLine - valAtLine.roundToInt()) < 0.05) {
                valAtLine.roundToInt().toString()
            } else {
                "%.1f".format(valAtLine)
            }
            drawContext.canvas.nativeCanvas.drawText(
                txt,
                leftPad - 6.dp.toPx(),
                y + 3.5.dp.toPx(),
                axisLabelPaint
            )
        }

        // HealthifyMe-style shaded target zone band (±3.5% around target goal)
        goalDisplay?.let { g ->
            val bandTop = yForVal(g * 1.035).coerceIn(topPad, topPad + chartH)
            val bandBottom = yForVal(g * 0.965).coerceIn(topPad, topPad + chartH)
            if (bandBottom > bandTop + 2f) {
                drawRect(
                    color = SculptPalette.SuccessGreen.copy(alpha = if (darkTheme) 0.12f else 0.09f),
                    topLeft = Offset(leftPad, bandTop),
                    size = Size(chartW, bandBottom - bandTop)
                )
            }
        }

        // Dashed Target Goal Line
        goalDisplay?.let { g ->
            val gy = yForVal(g)
            drawLine(
                color = SculptPalette.CardioPrimary,
                start = Offset(leftPad, gy),
                end = Offset(size.width - rightPad, gy),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }

        // Compute XY coordinates
        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (idx.toFloat() / (points.size - 1)) * chartW
            }
            Offset(x, yForVal(convertToDisplay(pt.value)))
        }

        if (coords.size >= 2) {
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, topPad + chartH)
                lineTo(coords.first().x, topPad + chartH)
                close()
            }

            clipRect(right = leftPad + chartW * drawProgress.value + 16.dp.toPx()) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            accentColor.copy(alpha = 0.02f)
                        ),
                        startY = topPad,
                        endY = topPad + chartH
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Dashed 7-day rolling moving-average trend line
                if (movingAvgPoints.size == coords.size && movingAvgPoints.size >= 2) {
                    val avgCoords = movingAvgPoints.mapIndexed { idx, pt ->
                        Offset(coords[idx].x, yForVal(convertToDisplay(pt.value)))
                    }
                    val avgPath = Path().apply {
                        moveTo(avgCoords.first().x, avgCoords.first().y)
                        for (i in 0 until avgCoords.lastIndex) {
                            val p0 = avgCoords[i]
                            val p1 = avgCoords[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    drawPath(
                        path = avgPath,
                        color = Color(0xFF0EA5E9),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    )
                }
            }
        }

        // X-axis boundary dates (first & last)
        if (coords.isNotEmpty()) {
            val firstTxt = formatCompactAxisDate(points.first().dateIso)
            drawContext.canvas.nativeCanvas.drawText(
                firstTxt,
                coords.first().x.coerceIn(leftPad + 16.dp.toPx(), size.width - rightPad - 16.dp.toPx()),
                size.height - 4.dp.toPx(),
                dateLabelPaint
            )
            if (points.size > 1) {
                val lastTxt = formatCompactAxisDate(points.last().dateIso)
                drawContext.canvas.nativeCanvas.drawText(
                    lastTxt,
                    coords.last().x.coerceIn(leftPad + 16.dp.toPx(), size.width - rightPad - 16.dp.toPx()),
                    size.height - 4.dp.toPx(),
                    dateLabelPaint
                )
            }
        }

        // Point nodes & active scrub crosshair + marker tooltip
        val activeIdx = scrubbedIndex?.coerceIn(0, coords.lastIndex)
        coords.forEachIndexed { idx, pt ->
            val pointReveal = (idx.toFloat() / coords.lastIndex.coerceAtLeast(1))
            if (drawProgress.value >= pointReveal - 0.06f) {
                val isActive = idx == activeIdx
                if (isActive) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.55f),
                        start = Offset(pt.x, topPad),
                        end = Offset(pt.x, topPad + chartH),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.24f),
                        radius = 11.dp.toPx(),
                        center = pt
                    )
                }
                if (cycleTagsByDate.containsKey(points[idx].dateIso)) {
                    drawCircle(
                        color = SculptPalette.GluteRose.copy(alpha = 0.35f),
                        radius = 8.5.dp.toPx(),
                        center = pt
                    )
                }
                drawCircle(
                    color = accentColor,
                    radius = if (isActive) 5.5.dp.toPx() else if (coords.size <= 14) 4.dp.toPx() else 2.8.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotFillColor,
                    radius = if (isActive) 2.6.dp.toPx() else if (coords.size <= 14) 1.8.dp.toPx() else 1.2.dp.toPx(),
                    center = pt
                )
            }
        }

        // Floating InsightsMarkerView Pill Tooltip above scrubbed point
        if (activeIdx != null) {
            val activeCoord = coords[activeIdx]
            val activeData = points[activeIdx]
            val cycleSuffix = cycleTagsByDate[activeData.dateIso]?.let { " • ${it.label}" }.orEmpty()
            val label = "${formatDisplay(activeData.value)} $unitStr • ${formatCompactAxisDate(activeData.dateIso)}$cycleSuffix"
            val pillW = (tooltipPaint.measureText(label) + 20.dp.toPx()).coerceAtLeast(72.dp.toPx())
            val pillH = 22.dp.toPx()
            val clampedLeft = (activeCoord.x - pillW / 2f)
                .coerceIn(leftPad, (size.width - rightPad - pillW).coerceAtLeast(leftPad))
            val pillTop = (activeCoord.y - pillH - 12.dp.toPx()).coerceAtLeast(2.dp.toPx())

            drawRoundRect(
                color = tooltipBgColor,
                topLeft = Offset(clampedLeft, pillTop),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
            drawContext.canvas.nativeCanvas.drawText(
                label,
                clampedLeft + pillW / 2f,
                pillTop + pillH / 2f + 4.dp.toPx(),
                tooltipPaint
            )
        }
    }
}

@Composable
private fun BodyMetricsOverviewGrid(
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
private fun BodyMetricListViewCard(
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
private fun BodyProgressPhotosCard(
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

@Composable
private fun MetricStatMiniCard(
    title: String,
    valueText: String,
    unitStr: String,
    isHighlighted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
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
                color = if (isHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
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

/**
 * Fittr BodyParam-inspired evaluation card with segmented multi-zone range track,
 * animated marker indicator, status badge, summary, and actionable guidance.
 */
@Composable
private fun HealthEvaluationInsightCard(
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

@Composable
private fun CustomDateRangeDialog(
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

private fun BodyEvaluationTone.toToneColor(): Color = when (this) {
    BodyEvaluationTone.WATCHFUL -> Color(0xFFF5A623)
    BodyEvaluationTone.OPTIMAL -> Color(0xFF14CCAD)
    BodyEvaluationTone.ELEVATED -> Color(0xFFF43F31)
    BodyEvaluationTone.HIGH -> Color(0xFFC23227)
}

private fun formatShortDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}.getOrDefault(iso)

private fun formatCompactAxisDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
}.getOrDefault(iso)

@Composable
private fun BodyDateComparisonCard(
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
private fun MetabolicTargetsCard(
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
                        tint = accentColor,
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
                        color = accentColor,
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
                    shape = RoundedCornerShape(12.dp),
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
                    shape = RoundedCornerShape(12.dp),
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
        shape = RoundedCornerShape(12.dp),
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
                color = if (highlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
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
