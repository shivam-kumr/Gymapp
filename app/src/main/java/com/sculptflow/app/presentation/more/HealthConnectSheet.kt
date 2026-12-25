package com.sculptflow.app.presentation.more

import com.sculptflow.app.designsystem.theme.SculptText
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.platform.health.HealthConnectManager
import com.sculptflow.domain.model.HealthConnectStatus

/** Short status line for the More row. */
internal fun healthConnectSubtitle(status: HealthConnectStatus): String = when (status) {
    HealthConnectStatus.NOT_INSTALLED -> "Steps and sleep on Progress · needs the Health Connect app"
    HealthConnectStatus.OFF -> "Show steps and sleep on Progress · off"
    HealthConnectStatus.NEEDS_PERMISSION -> "Allow steps and sleep to finish connecting"
    HealthConnectStatus.CONNECTED -> "Steps and sleep on Progress · read only"
}

/**
 * Explains exactly what the link reads before asking, then hands over to Health Connect's own
 * permission screen. Disconnecting turns it off here and removes the access in Health Connect.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HealthConnectSheet(
    status: HealthConnectStatus,
    bodyAccess: Boolean,
    onConnect: () -> Unit,
    onAddBody: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalSplitAccent.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                text = "Steps and sleep",
                style = SculptText.SheetTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (status) {
                    HealthConnectStatus.CONNECTED ->
                        "Connected. Your last 7 days of steps and sleep show on Progress > Body."
                    HealthConnectStatus.NOT_INSTALLED ->
                        "Health Connect keeps steps and sleep from apps like Fit or your watch in one place. Install it, then come back here."
                    else ->
                        "See your steps and sleep next to your training, from Health Connect."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HealthPoint(Icons.Rounded.DirectionsWalk, "Daily steps for the last 7 days")
            HealthPoint(Icons.Rounded.Bedtime, "How long you slept each night")
            HealthPoint(
                Icons.Rounded.MonitorWeight,
                if (bodyAccess) "Your scale's weight, resting heart rate and HRV (on)"
                else "Optional: your scale's weight, resting heart rate and HRV"
            )
            HealthPoint(Icons.Rounded.Lock, "Read only and kept on this phone: never written back, uploaded or put in backups")

            Spacer(modifier = Modifier.height(4.dp))
            when (status) {
                HealthConnectStatus.NOT_INSTALLED -> PrimaryButton("Get Health Connect") { openInstall(context) }
                HealthConnectStatus.OFF, HealthConnectStatus.NEEDS_PERMISSION -> PrimaryButton("Connect") { onConnect() }
                HealthConnectStatus.CONNECTED -> {
                    if (!bodyAccess) {
                        PrimaryButton("Add scale and heart") { onAddBody() }
                    }
                    PrimaryButton("Open Health Connect") { openSettings(context) }
                    TextButton(
                        onClick = onDisconnect,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Turn off and remove access", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (status != HealthConnectStatus.CONNECTED) {
                Text(
                    text = "Health Connect will ask you to allow steps and sleep, and offer weight and heart too. You can change this any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent.text
                )
            }
        }
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit) {
    val accent = LocalSplitAccent.current
    Button(
        onClick = onClick,
        shape = SculptShapes.PillRadius,
        colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

@Composable
private fun HealthPoint(icon: ImageVector, text: String) {
    val accent = LocalSplitAccent.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = accent.text, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun openInstall(context: Context) {
    val pkg = HealthConnectManager.PROVIDER_PACKAGE
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(market)
    } catch (_: ActivityNotFoundException) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

private fun openSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(androidx.health.connect.client.HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
