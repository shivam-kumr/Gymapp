package com.sculptflow.app.platform.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sculptflow.app.data.local.PreferencesStore
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptTheme
import com.sculptflow.domain.model.AppThemeMode

/**
 * The privacy page Health Connect opens from its permission screen ("Read privacy policy") and,
 * on Android 14+, from Settings > Permission usage. It says exactly what is read and why.
 */
class HealthPermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themeMode = PreferencesStore(this).state.value.themeMode
        setContent {
            val dark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            SculptTheme(darkTheme = dark) {
                HealthPrivacyPage(onDone = { finish() })
            }
        }
    }
}

@Composable
private fun HealthPrivacyPage(onDone: () -> Unit) {
    val accent = LocalSplitAccent.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Your health data in dishé",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "dishé can read your daily steps and sleep from Health Connect so your " +
                "Progress tab can show them next to your training. If you allow it, it can also read your " +
                "scale's weight and your resting heart rate and HRV. If you use cycle-aware training, it " +
                "can also read your period dates. Each is off until you turn it on.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PrivacyPoint(
            icon = Icons.Rounded.DirectionsWalk,
            title = "Steps",
            body = "Your step total for each of the last 7 days."
        )
        PrivacyPoint(
            icon = Icons.Rounded.Bedtime,
            title = "Sleep",
            body = "How long you slept each night, to show your week and a gentle note after a short night."
        )
        PrivacyPoint(
            icon = Icons.Rounded.MonitorWeight,
            title = "Weight and heart",
            body = "Your scale's newest weight, offered when you log a body check-in, and your resting heart " +
                "rate and HRV for the last 7 days, to show next to your sleep. Optional: steps and sleep work without it."
        )
        PrivacyPoint(
            icon = Icons.Rounded.CalendarMonth,
            title = "Period dates",
            body = "The days your period started, up to about a year back, so you don't have to log them twice. " +
                "Asked separately, only from cycle-aware training."
        )
        PrivacyPoint(
            icon = Icons.Rounded.Smartphone,
            title = "Read only, on this phone",
            body = "The app never writes to Health Connect. What it reads stays on this phone: it isn't " +
                "uploaded, shared, or shown on the widget or notifications. It isn't put in backup files " +
                "either, except period dates if you switch that on yourself."
        )
        PrivacyPoint(
            icon = Icons.Rounded.Lock,
            title = "You stay in control",
            body = "Turn it off any time in More, or remove access in Health Connect's own settings. " +
                "Turning off More > Health Connect removes all of the app's access, period dates too."
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onDone,
            shape = SculptShapes.PillRadius,
            colors = ButtonDefaults.buttonColors(containerColor = accent.primary, contentColor = accent.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Got it", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PrivacyPoint(icon: ImageVector, title: String, body: String) {
    val accent = LocalSplitAccent.current
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.text,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
