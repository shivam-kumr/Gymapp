package com.sculptflow.app.presentation.progress

import com.sculptflow.app.designsystem.components.SculptActionPill
import com.sculptflow.app.designsystem.components.SculptChip
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.domain.model.inUnit
import com.sculptflow.app.designsystem.theme.readableOn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sculptflow.domain.model.BodyMetricEntry
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.presentation.components.MeasurementGuideDialog
import com.sculptflow.domain.model.BodyDateComparison
import com.sculptflow.domain.model.BodyHealthMetricEvaluation
import com.sculptflow.domain.model.BodyMeasurementGuides
import com.sculptflow.domain.model.BodyMetabolicTargets
import com.sculptflow.domain.model.BodyMetricRangeStats
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BodyTimeframe
import com.sculptflow.domain.model.CycleEnergyTag
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Header row ("Body Check-Ins" + "+ Log" shortcut jumping to More -> Body Check-In)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Body check-ins",
                style = SculptText.SectionTitle,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            SculptActionPill(label = "Log", icon = Icons.Rounded.Add, onClick = { onOpenBodyCheckIn(selectedMetric) })
        }

        // Metric Selector Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(BodyMetricType.entries, key = { it.name }) { metric ->
                SculptChip(label = metric.label, selected = metric == selectedMetric, onClick = { onSelectMetric(metric) })
            }
        }

        // View Mode Segmented Switch (Fittr See Graph <-> List View)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SculptChip(
                label = "Graph",
                selected = !showListView,
                onClick = { showListView = false },
                leadingIcon = Icons.AutoMirrored.Rounded.ShowChart,
                modifier = Modifier.weight(1f)
            )

            SculptChip(
                label = "List",
                selected = showListView,
                onClick = { showListView = true },
                leadingIcon = Icons.AutoMirrored.Rounded.ViewList,
                modifier = Modifier.weight(1f)
            )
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
                text = "Body composition",
                style = SculptText.SectionTitle,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
            healthEvaluations.forEach { eval ->
                HealthEvaluationInsightCard(
                    evaluation = eval.inUnit(lengthUnit),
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
                        shape = SculptShapes.InnerThumbRadius,
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Height,
                                contentDescription = null,
                                tint = accentColor.asText()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "BMI and ratios",
                            style = SculptText.CardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add height to unlock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SculptActionPill(label = "Set height", onClick = onOpenHeightCheckIn)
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

internal fun formatShortDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
}.getOrDefault(iso)

internal fun formatCompactAxisDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
}.getOrDefault(iso)
