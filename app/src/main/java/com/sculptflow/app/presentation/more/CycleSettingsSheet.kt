package com.sculptflow.app.presentation.more

import com.sculptflow.app.designsystem.theme.SculptText
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.domain.model.CycleEstimate
import com.sculptflow.domain.model.CycleInsights
import com.sculptflow.domain.model.PeriodStartSource
import com.sculptflow.app.platform.health.CycleSyncState
import com.sculptflow.app.platform.health.CycleSyncStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Settings for cycle-aware training. Off by default; the copy explains in plain words what it does,
 * what it never does, and where the data stays.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CycleSettingsSheet(
    insights: CycleInsights,
    sync: CycleSyncState,
    onConnectSync: () -> Unit,
    onEvent: (MoreEvent) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = LocalSplitAccent.current
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var showAllStarts by remember { mutableStateOf(false) }
    var pendingDeleteIso by remember { mutableStateOf<String?>(null) }
    val enabled = insights.settings.enabled

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // Keeps the drag handle below the clock when the sheet is fully open.
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Cycle-aware training",
                style = SculptText.SheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!enabled) CycleExplanation()

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (enabled) "On" else "Off",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                SculptSwitch(
                    checked = enabled,
                    onCheckedChange = { onEvent(MoreEvent.SetCycleAwareEnabled(it)) }
                )
            }

            if (!enabled) PrivacyNote()

            AnimatedVisibility(visible = enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    EstimateSummary(insights.estimate)

                    CycleSyncBlock(sync, onConnect = onConnectSync, onStop = { onEvent(MoreEvent.StopCycleSync) })

                    Text(
                        text = if (sync.status == CycleSyncStatus.ON) "Or log a period start yourself" else "Log a period start",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val today = LocalDate.now()
                        val chipPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        Button(
                            onClick = { onEvent(MoreEvent.LogPeriodStart(today.toString())) },
                            shape = SculptShapes.PillRadius,
                            contentPadding = chipPadding,
                            colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Today", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = { onEvent(MoreEvent.LogPeriodStart(today.minusDays(1).toString())) },
                            shape = SculptShapes.PillRadius,
                            contentPadding = chipPadding,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Yesterday", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = SculptShapes.PillRadius,
                            contentPadding = chipPadding,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Pick date", maxLines = 1, softWrap = false) }
                    }

                    if (insights.periodStarts.isNotEmpty()) {
                        Text(
                            text = "Logged starts",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column {
                            val shown = if (showAllStarts) {
                                insights.periodStarts
                            } else {
                                insights.periodStarts.take(RECENT_STARTS)
                            }
                            shown.forEach { start ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatLongDate(start.dateIso),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (start.source == PeriodStartSource.HEALTH_CONNECT) {
                                            Text(
                                                text = "From Health Connect",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { pendingDeleteIso = start.dateIso }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove ${formatLongDate(start.dateIso)}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (insights.periodStarts.size > RECENT_STARTS) {
                                TextButton(onClick = { showAllStarts = !showAllStarts }) {
                                    Text(
                                        text = if (showAllStarts) "Show fewer" else "Show all ${insights.periodStarts.size}",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    CycleExplanation()
                    PrivacyNote()

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Include in backup files",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Off means your backups, the daily one too, leave out your period starts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SculptSwitch(
                            checked = insights.settings.includeInBackup,
                            onCheckedChange = { onEvent(MoreEvent.SetCycleIncludeInBackup(it)) }
                        )
                    }

                    TextButton(onClick = { confirmDeleteAll = true }) {
                        Text(
                            text = "Delete all cycle data",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val todayUtcMs = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = todayUtcMs,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtcMs
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            val date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                            onEvent(MoreEvent.LogPeriodStart(date.toString()))
                        }
                        showDatePicker = false
                    }
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    pendingDeleteIso?.let { iso ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIso = null },
            title = { Text("Remove this start?", fontWeight = FontWeight.Bold) },
            text = { Text("${formatLongDate(iso)} will no longer count towards your pattern.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteIso = null
                        onEvent(MoreEvent.DeletePeriodStart(iso))
                    }
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteIso = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Delete all cycle data?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This removes every logged period start from this phone and turns cycle-aware training off. Your workouts stay as they are.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteAll = false
                        onEvent(MoreEvent.DeleteAllCycleData)
                    }
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) { Text("Cancel") }
            }
        )
    }
}

/** Period dates from Flo (or any other app) by way of Health Connect, so she logs them only once. */
@Composable
private fun CycleSyncBlock(sync: CycleSyncState, onConnect: () -> Unit, onStop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Already use Flo?",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = when (sync.status) {
                CycleSyncStatus.OFF ->
                    "Period dates that Flo shares with Health Connect can show up here by themselves. " +
                        "First turn on Health Connect in Flo: Menu, App settings, Health Connect."
                CycleSyncStatus.NOT_INSTALLED -> "This needs the Health Connect app. Install or update it, then come back here."
                CycleSyncStatus.NEEDS_PERMISSION -> "Allow period dates in Health Connect to keep this going."
                CycleSyncStatus.ON -> when {
                    sync.lastSyncedAtEpochMs == 0L -> "On. Health Connect hasn't answered yet."
                    sync.foundDates == 0 ->
                        "On, but no period dates found. Check that Flo is allowed to share them in " +
                            "Health Connect, or log them below. Last checked ${friendlyTime(sync.lastSyncedAtEpochMs)}."
                    else -> "Synced from Health Connect ${friendlyTime(sync.lastSyncedAtEpochMs)}."
                }
            },
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when (sync.status) {
            CycleSyncStatus.OFF, CycleSyncStatus.NEEDS_PERMISSION -> OutlinedButton(
                onClick = onConnect,
                shape = SculptShapes.PillRadius,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("Read period dates", fontWeight = FontWeight.Bold) }
            CycleSyncStatus.ON -> TextButton(onClick = onStop) { Text("Stop syncing", fontWeight = FontWeight.Bold) }
            CycleSyncStatus.NOT_INSTALLED -> Unit
        }
    }
}

@Composable
private fun CycleExplanation() {
    Text(
        text = "Log when your period starts and the app slowly learns your own pattern. " +
            "On days that are often lower-energy, Train shows a gentle note. " +
            "Your targets never drop because of the calendar: they only ease when you mark an exercise Hard.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PrivacyNote() {
    Surface(
        shape = SculptShapes.RowRadius,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = SculptPalette.GluteRose.asText(),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Stays on this phone. It's left out of Android's cloud backup, never shows on the " +
                    "widget, notifications or perks, and only goes into a backup file if you switch that on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EstimateSummary(estimate: CycleEstimate?) {
    val (headline, detail) = when {
        estimate == null ->
            "No period start logged yet" to "Log your most recent start below and the app takes it from there."
        estimate.isStale ->
            "It's been a while since your last logged start" to
                "Log your latest start to keep the notes accurate. Nothing is shown until you do."
        else -> {
            val next = when {
                estimate.daysUntilNextPeriod > 1 -> "Next period in about ${estimate.daysUntilNextPeriod} days."
                estimate.daysUntilNextPeriod == 1 -> "Next period expected tomorrow."
                else -> "Next period expected around now."
            }
            val basis = if (estimate.lengthIsPersonal) {
                "Based on your own logged cycles."
            } else {
                "Using a 28-day cycle until you've logged two starts."
            }
            "Day ${estimate.cycleDay} of about ${estimate.cycleLengthDays}" to "${estimate.phase.label}. $next $basis"
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private const val RECENT_STARTS = 3

private fun formatLongDate(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.getDefault()))
}.getOrDefault(iso)
