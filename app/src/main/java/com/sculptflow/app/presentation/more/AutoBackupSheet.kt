package com.sculptflow.app.presentation.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptText
import com.sculptflow.app.platform.backup.AutoBackupState
import com.sculptflow.app.platform.backup.BackupProblem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "today, 14:05", "yesterday, 09:30" or "12 Dec, 21:10". */
internal fun friendlyTime(
    epochMs: Long,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): String {
    val at = Instant.ofEpochMilli(epochMs).atZone(zone)
    val day = when (at.toLocalDate()) {
        today -> "today"
        today.minusDays(1) -> "yesterday"
        else -> at.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
    return "$day, ${at.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))}"
}

/** Short status line for the More row. */
internal fun autoBackupSubtitle(state: AutoBackupState, nowMs: Long = System.currentTimeMillis()): String = when {
    !state.isOn -> "Save to Google Drive every day · off"
    state.problem == BackupProblem.ACCESS_LOST -> "Stopped · choose where to save again"
    state.lastBackupAtEpochMs == 0L && state.problem != null -> "Not backed up yet · will try again"
    state.lastBackupAtEpochMs == 0L -> "On · starts with your first workout"
    state.isStale(nowMs) -> "Last backed up ${friendlyTime(state.lastBackupAtEpochMs)} · Back up now"
    else -> "Last backed up ${friendlyTime(state.lastBackupAtEpochMs)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutoBackupSheet(
    state: AutoBackupState,
    includesCycle: Boolean,
    onChoosePlace: () -> Unit,
    onBackUpNow: () -> Unit,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val needsNewPlace = !state.isOn || state.problem == BackupProblem.ACCESS_LOST
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.statusBarsPadding(),
        shape = SculptShapes.SheetRadius,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Daily backup", style = SculptText.SheetTitle, color = MaterialTheme.colorScheme.onSurface)
            if (state.isOn) {
                Text(
                    text = if (state.lastBackupAtEpochMs > 0L) {
                        "Last backed up ${friendlyTime(state.lastBackupAtEpochMs)} · ${state.place}"
                    } else {
                        "On, but nothing saved yet · ${state.place}"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            val warning = when {
                state.problem == BackupProblem.ACCESS_LOST ->
                    "The app can no longer write to that file, so backups have stopped. Choose where to save it again."
                state.problem == BackupProblem.LAST_TRY_FAILED ->
                    "The last try didn't work. It tries again by itself. If this stays, check the internet or choose the file again."
                state.isOnThisPhone ->
                    "This file is on the phone itself, so it would be lost with the phone. Choose Google Drive to be safe."
                else -> null
            }
            warning?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            if (needsNewPlace) {
                Text(
                    text = "On the next screen, open the menu at the top left, choose Drive, open My Drive and tap Save. You only do this once.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BackupPoint(Icons.Rounded.Autorenew, "Updates the same file about once a day")
            BackupPoint(Icons.Rounded.PhoneAndroid, "New phone? Tap Restore from backup and pick this file in Drive")
            BackupPoint(
                Icons.Rounded.Lock,
                if (includesCycle) {
                    "Includes your cycle data, because that's switched on. The app can only open this one file."
                } else {
                    "Your cycle data stays out. The app can only open this one file."
                }
            )
            if (needsNewPlace) {
                Button(
                    onClick = onChoosePlace,
                    shape = SculptShapes.PillRadius,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text("Choose where to save", fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = onBackUpNow,
                    shape = SculptShapes.PillRadius,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text("Back up now", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = onChoosePlace,
                    shape = SculptShapes.PillRadius,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text("Save somewhere else", fontWeight = FontWeight.Bold) }
            }
            if (state.isOn) {
                TextButton(onClick = onTurnOff, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Turn off", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BackupPoint(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = LocalSplitAccent.current.text, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
