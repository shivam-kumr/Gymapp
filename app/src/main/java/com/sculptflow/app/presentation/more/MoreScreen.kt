package com.sculptflow.app.presentation.more

import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sculptflow.app.platform.health.HealthConnectManager
import com.sculptflow.domain.model.HealthConnectStatus

import com.sculptflow.app.designsystem.theme.readableOn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.FitnessCenter
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.RollingNumericContent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.domain.model.ActivityLevel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.BodyGoalFocus
import com.sculptflow.domain.model.LengthUnit
import com.sculptflow.domain.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    state: MoreUiState,
    onEvent: (MoreEvent) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenBodyCheckIn: () -> Unit,
    onOpenFormLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showRestEditor by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showCycleSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted -> onEvent(MoreEvent.HealthPermissionResult(granted)) }
    // Coming back from installing Health Connect (or changing access there) updates the row.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onEvent(MoreEvent.RefreshHealthConnect) }
    val bottomClearance = rememberBottomNavClearance(28.dp)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onEvent(
                MoreEvent.SetReminderConfig(
                    gymReminderEnabled = true,
                    hour = state.gymReminderHour,
                    minute = state.gymReminderMinute,
                    streakSaverEnabled = state.streakSaverEnabled
                )
            )
            onNotify("Daily gym reminder enabled")
        } else {
            onNotify("Allow notifications in Android settings to receive reminders")
        }
    }

    fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    onNotify("Backup exported successfully!")
                }.onFailure {
                    onNotify("Could not export backup.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader().readText()
                        }
                    }.getOrNull()
                }
                if (raw != null) {
                    // Restoring replaces everything in the app, so confirm first.
                    pendingRestoreJson = raw
                } else {
                    onNotify("Could not read selected file.")
                }
            }
        }
    }

    val appVersionLabel = remember(context) {
        runCatching {
            "v" + (context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "")
        }.getOrDefault("")
    }
    val latestWeightText = state.latestBodyEntry?.weightKg?.let { kg ->
        "${state.weightUnit.formatValue(kg)} ${state.weightUnit.suffix}"
    }
    val heightDisplay = state.userHeightCm?.let { cm ->
        if (state.lengthUnit == LengthUnit.CM) {
            "${cm.toInt()} cm"
        } else {
            val (ft, inch) = LengthUnit.cmToFeetInches(cm)
            "${ft}'${inch}\""
        }
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "more_header") {
            Text(
                text = "More",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Fittr-inspired Profile Summary Banner (`Edit Profile` / `Body Check-In` + `Goals`)
        item(key = "profile_banner") {
            LiquidGlassSurface(shape = SculptShapes.CardRadius) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(accent.softContainer)
                            .border(1.dp, accent.primary.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = accent.text,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Your profile",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val statsSnapshot = buildList {
                            latestWeightText?.let { add(it) }
                            heightDisplay?.let { add(it) }
                            state.userAgeYears?.let { add("$it yrs") }
                            add(state.goalFocus.label)
                        }.joinToString(" · ")
                        Text(
                            text = statsSnapshot,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBodyCheckIn,
                            shape = SculptShapes.InnerThumbRadius,
                            border = BorderStroke(1.dp, SculptPalette.GluteRose.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SculptPalette.GluteRose.copy(alpha = 0.08f),
                                contentColor = SculptPalette.GluteRose.asText()
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Text(
                                text = "Body Check-In",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = { showProfileSheet = true },
                            shape = SculptShapes.InnerThumbRadius,
                            border = BorderStroke(1.dp, SculptPalette.PeachPrimary.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = SculptPalette.PeachPrimary.copy(alpha = 0.08f),
                                contentColor = SculptPalette.PeachPrimary.asText()
                            ),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Text(
                                text = "Goals & Profile",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        item(key = "group_workout") {
            SettingsSectionBlock(title = "Workout") {
                // Hevy-clean 1-line Default Rest Timer row (tappable to reveal stepper cleanly below — NEVER wraps label)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRestEditor = !showRestEditor }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Timer,
                            color = accent.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Default Rest Timer",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        RollingNumericContent(
                            targetState = state.defaultRestSeconds,
                            label = "moreDefaultRestSec",
                            ascendingByComparison = { o, n -> n >= o }
                        ) { secs ->
                            Text(
                                text = "${secs}s",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.text,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        val restChevronRotation by animateFloatAsState(
                            targetValue = if (showRestEditor) 180f else 0f,
                            animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
                            label = "restChevronRotation"
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Adjust rest timer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = restChevronRotation }
                        )
                    }

                    AnimatedVisibility(
                        visible = showRestEditor,
                        enter = SculptMotion.expandRevealEnter(reducedMotion),
                        exit = SculptMotion.expandRevealExit(reducedMotion)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 46.dp, end = 14.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepMiniPill("-15s", modifier = Modifier.weight(1f)) {
                                onEvent(MoreEvent.AdjustDefaultRest(-15))
                            }
                            listOf(60, 90, 120).forEach { preset ->
                                val isPreset = state.defaultRestSeconds == preset
                                val presetInteraction = remember(preset) { MutableInteractionSource() }
                                val presetBg by animateColorAsState(
                                    targetValue = if (isPreset) accent.softContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "restPresetBg"
                                )
                                val presetBorder by animateColorAsState(
                                    targetValue = if (isPreset) accent.primary else Color.Transparent,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "restPresetBorder"
                                )
                                val presetFg by animateColorAsState(
                                    targetValue = if (isPreset) accent.text else MaterialTheme.colorScheme.onSurface,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "restPresetFg"
                                )
                                Surface(
                                    shape = SculptShapes.PillRadius,
                                    color = presetBg,
                                    border = BorderStroke(1.dp, presetBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .sculptPressScale(presetInteraction, 0.94f)
                                        .height(44.dp)
                                        .clip(SculptShapes.PillRadius)
                                        .clickable(interactionSource = presetInteraction, indication = null) {
                                            val delta = preset - state.defaultRestSeconds
                                            if (delta != 0) onEvent(MoreEvent.AdjustDefaultRest(delta))
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${preset}s",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = presetFg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            StepMiniPill("+15s", modifier = Modifier.weight(1f)) {
                                onEvent(MoreEvent.AdjustDefaultRest(15))
                            }
                        }
                    }
                }

                SettingsRowHairline()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.NotificationsActive,
                        color = Color(0xFF22C55E)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Start Rest Timer",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Starts resting each time you tick a set",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    SculptSwitch(
                        checked = state.autoStartRestTimer,
                        onCheckedChange = { onEvent(MoreEvent.SetAutoStartRest(it)) }
                    )
                }

                SettingsRowHairline()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.PhoneAndroid,
                        color = Color(0xFFF59E0B)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Keep Screen Awake",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    SculptSwitch(
                        checked = state.keepScreenAwake,
                        onCheckedChange = { onEvent(MoreEvent.SetKeepScreenAwake(it)) }
                    )
                }

                SettingsRowHairline()

                SettingsRowItem(
                    icon = Icons.Rounded.Spa,
                    title = "Cycle-aware training",
                    subtitle = if (state.cycle.settings.enabled) {
                        "On · learns your own pattern, stays on this phone"
                    } else {
                        "Off · optional, private to this phone"
                    },
                    accentColor = SculptPalette.GluteRose,
                    onClick = { showCycleSheet = true }
                )
            }
        }

        item(key = "group_reminders") {
            SettingsSectionBlock(title = "Reminders") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.Alarm,
                        color = Color(0xFF0EA5E9)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Gym Reminder",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.gymReminderEnabled) {
                            Text(
                                text = formatReminderTime(state.gymReminderHour, state.gymReminderMinute),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.text
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    SculptSwitch(
                        checked = state.gymReminderEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !hasNotificationPermission()) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEvent(
                                    MoreEvent.SetReminderConfig(
                                        gymReminderEnabled = wantEnable,
                                        hour = state.gymReminderHour,
                                        minute = state.gymReminderMinute,
                                        streakSaverEnabled = state.streakSaverEnabled
                                    )
                                )
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = state.gymReminderEnabled,
                    enter = SculptMotion.expandRevealEnter(reducedMotion),
                    exit = SculptMotion.expandRevealExit(reducedMotion)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowHairline()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StepMiniPill("-30m", modifier = Modifier.weight(1f)) {
                                val totalMins = (state.gymReminderHour * 60 + state.gymReminderMinute - 30)
                                    .coerceIn(5 * 60, 22 * 60)
                                onEvent(
                                    MoreEvent.SetReminderConfig(
                                        gymReminderEnabled = state.gymReminderEnabled,
                                        hour = totalMins / 60,
                                        minute = totalMins % 60,
                                        streakSaverEnabled = state.streakSaverEnabled
                                    )
                                )
                            }
                            Text(
                                text = formatReminderTime(state.gymReminderHour, state.gymReminderMinute),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.text,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.weight(1.2f)
                            )
                            StepMiniPill("+30m", modifier = Modifier.weight(1f)) {
                                val totalMins = (state.gymReminderHour * 60 + state.gymReminderMinute + 30)
                                    .coerceIn(5 * 60, 22 * 60)
                                onEvent(
                                    MoreEvent.SetReminderConfig(
                                        gymReminderEnabled = state.gymReminderEnabled,
                                        hour = totalMins / 60,
                                        minute = totalMins % 60,
                                        streakSaverEnabled = state.streakSaverEnabled
                                    )
                                )
                            }
                        }
                    }
                }

                SettingsRowHairline()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.LocalFireDepartment,
                        color = Color(0xFFF97316)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Streak-Saver Nudge",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "9:30 PM if unlogged",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    SculptSwitch(
                        checked = state.streakSaverEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !hasNotificationPermission()) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEvent(
                                    MoreEvent.SetReminderConfig(
                                        gymReminderEnabled = state.gymReminderEnabled,
                                        hour = state.gymReminderHour,
                                        minute = state.gymReminderMinute,
                                        streakSaverEnabled = wantEnable
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        item(key = "group_library") {
            SettingsSectionBlock(title = "Library") {
                SettingsRowItem(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "Exercise Library & Form Guide",
                    subtitle = "Form cues, technique & tips",
                    accentColor = accent.primary,
                    onClick = onOpenFormLibrary
                )
            }
        }

        item(key = "group_app") {
            SettingsSectionBlock(title = "App") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Brightness6,
                            color = SculptPalette.CardioPrimary
                        )
                        Text(
                            text = "App Theme",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = SculptShapes.PillRadius,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = state.themeMode == mode
                                val pillInteraction = remember(mode) { MutableInteractionSource() }
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "themePillBg"
                                )
                                val pillFg by animateColorAsState(
                                    targetValue = if (selected) accent.text else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "themePillFg"
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                    animationSpec = SculptMotion.fastTween(reducedMotion),
                                    label = "themePillBorder"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .sculptPressScale(pillInteraction, 0.96f)
                                        .height(44.dp)
                                        .clip(SculptShapes.PillRadius)
                                        .clickable(interactionSource = pillInteraction, indication = null) {
                                            onEvent(MoreEvent.SetThemeMode(mode))
                                        },
                                    shape = SculptShapes.PillRadius,
                                    color = pillBg,
                                    border = BorderStroke(0.9.dp, pillBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = pillFg,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsRowHairline()

                SettingsUnitRow(
                    icon = Icons.Rounded.FitnessCenter,
                    title = "Weight",
                    options = WeightUnit.entries.map { it to it.label },
                    selected = state.weightUnit,
                    onSelect = { onEvent(MoreEvent.SetWeightUnit(it)) }
                )

                SettingsRowHairline()

                SettingsUnitRow(
                    icon = Icons.Rounded.Straighten,
                    title = "Height and measurements",
                    options = LengthUnit.entries.map { it to it.label },
                    selected = state.lengthUnit,
                    onSelect = { onEvent(MoreEvent.SetLengthUnit(it)) }
                )
            }
        }

        item(key = "group_data") {
            SettingsSectionBlock(title = "Data and privacy") {
                SettingsRowItem(
                    icon = Icons.Rounded.Favorite,
                    title = "Health Connect",
                    subtitle = healthConnectSubtitle(state.healthStatus),
                    accentColor = accent.primary,
                    trailingBadge = if (state.healthStatus == HealthConnectStatus.CONNECTED) "On" else null,
                    onClick = { showHealthSheet = true }
                )

                SettingsRowHairline()

                SettingsRowItem(
                    icon = Icons.Rounded.Backup,
                    title = "Export Full Backup (JSON)",
                    subtitle = if (state.cycle.settings.includeInBackup) {
                        "Save workouts, body metrics, perks & cycle data"
                    } else {
                        "Save workouts, body metrics & perks"
                    },
                    accentColor = accent.primary,
                    onClick = {
                        exportLauncher.launch("sculpt_peach_backup_${LocalDate.now()}.json")
                    }
                )

                SettingsRowHairline()

                SettingsRowItem(
                    icon = Icons.Rounded.Restore,
                    title = "Restore from Backup",
                    subtitle = "Import saved JSON backup",
                    accentColor = accent.primary,
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                )
            }
        }

        item(key = "group_about") {
            SettingsSectionBlock(title = "About") {
                SettingsRowItem(
                    icon = Icons.Rounded.Info,
                    title = "About Sculpt & Peach",
                    subtitle = appVersionLabel,
                    accentColor = accent.primary,
                    onClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showHealthSheet) {
        HealthConnectSheet(
            status = state.healthStatus,
            onConnect = {
                showHealthSheet = false
                runCatching { healthPermissionLauncher.launch(HealthConnectManager.READ_PERMISSIONS) }
                    .onFailure { onNotify("Health Connect couldn't open. Check it's installed and up to date.") }
            },
            onDisconnect = {
                showHealthSheet = false
                onEvent(MoreEvent.DisconnectHealthConnect)
            },
            onDismiss = { showHealthSheet = false }
        )
    }

    if (showCycleSheet) {
        CycleSettingsSheet(
            insights = state.cycle,
            onEvent = onEvent,
            onDismiss = { showCycleSheet = false }
        )
    }

    if (showProfileSheet) {
        ProfileGoalsBottomSheet(
            state = state,
            accentColor = accent.primary,
            onDismiss = { showProfileSheet = false },
            onSaveProfile = { age, actLevel, focus, heightCm ->
                onEvent(MoreEvent.SetUserHeightCm(heightCm))
                onEvent(MoreEvent.SetUserProfile(age, actLevel, focus))
                showProfileSheet = false
            }
        )
    }

    pendingRestoreJson?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Replace your data with this backup?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Workouts, check-ins and perks in the app will be replaced by what's in the file. " +
                        "If you want a copy of what's here now, export a backup first."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreJson = null
                        onImportBackup(raw)
                    }
                ) {
                    Text("Replace", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Sculpt & Peach", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Personal gym tracker featuring Pull / Push / Legs & Peach / Cardio / Stretch routines, " +
                        "inline per-set logging, muscle balance & body overview charts, " +
                        "optional progress photos, lock-screen rest timers, 3 monthly Streak Freezes, and milestone rewards."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileGoalsBottomSheet(
    state: MoreUiState,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSaveProfile: (ageYears: Int?, activityLevel: ActivityLevel, goalFocus: BodyGoalFocus, heightCm: Double?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var age by remember(state.userAgeYears) { mutableIntStateOf(state.userAgeYears ?: 24) }
    var heightCm by remember(state.userHeightCm) { mutableIntStateOf((state.userHeightCm ?: 163.0).toInt()) }
    var selectedActivity by remember(state.activityLevel) { mutableStateOf(state.activityLevel) }
    var selectedFocus by remember(state.goalFocus) { mutableStateOf(state.goalFocus) }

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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Goals & Body Profile",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Height quick stepper synced with current unit system
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Height", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepMiniPill("-") { heightCm = (heightCm - 1).coerceIn(120, 220) }
                    val hText = if (state.lengthUnit == LengthUnit.CM) {
                        "$heightCm cm"
                    } else {
                        val (ft, inch) = LengthUnit.cmToFeetInches(heightCm.toDouble())
                        "${ft}'${inch}\""
                    }
                    Text(
                        text = hText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor.asText()
                    )
                    StepMiniPill("+") { heightCm = (heightCm + 1).coerceIn(120, 220) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Age", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepMiniPill("-") { age = (age - 1).coerceIn(15, 85) }
                    Text(
                        text = "$age yrs",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accentColor.asText()
                    )
                    StepMiniPill("+") { age = (age + 1).coerceIn(15, 85) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Goal Focus", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BodyGoalFocus.entries.forEach { focus ->
                    val selected = focus == selectedFocus
                    Surface(
                        shape = SculptShapes.InnerThumbRadius,
                        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.InnerThumbRadius)
                            .clickable { selectedFocus = focus }
                    ) {
                        Text(
                            text = focus.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) accentColor.asText() else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity Level", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ActivityLevel.entries.forEach { level ->
                    val selected = level == selectedActivity
                    Surface(
                        shape = SculptShapes.InnerThumbRadius,
                        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SculptShapes.InnerThumbRadius)
                            .clickable { selectedActivity = level }
                    ) {
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) accentColor.asText() else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Button(
                onClick = { onSaveProfile(age, selectedActivity, selectedFocus, heightCm.toDouble()) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = SculptShapes.InnerThumbRadius,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Profile & Goals", fontWeight = FontWeight.Bold, color = readableOn(accentColor))
            }
        }
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        LiquidGlassSurface(shape = SculptShapes.CardRadius) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    color: Color
) {
    val darkTheme = LocalDarkTheme.current
    Surface(
        shape = SculptShapes.InnerThumbRadius,
        color = color.copy(alpha = if (darkTheme) 0.22f else 0.14f),
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.asText(),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    trailingBadge: String? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val badgeColor = when {
        title.contains("Body Check-In", ignoreCase = true) -> SculptPalette.GluteRose
        title.contains("Goals", ignoreCase = true) -> SculptPalette.PeachPrimary
        title.contains("Library", ignoreCase = true) -> accentColor
        title.contains("Export", ignoreCase = true) -> Color(0xFF0EA5E9)
        title.contains("Restore", ignoreCase = true) -> Color(0xFFF59E0B)
        title.contains("About", ignoreCase = true) -> Color(0xFF10B981)
        title.contains("Cycle", ignoreCase = true) -> SculptPalette.GluteRose
        title.contains("Health", ignoreCase = true) -> Color(0xFFE11D48)
        else -> accentColor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sculptPressScale(interaction, SculptMotion.CARD_PRESS_SCALE)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(
            icon = icon,
            color = badgeColor
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (trailingBadge != null) {
            Text(
                text = trailingBadge,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = badgeColor.asText(),
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsRowHairline() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp, end = 14.dp),
        thickness = 0.7.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
    )
}

@Composable
private fun StepMiniPill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .sculptPressScale(interaction, 0.92f)
            .height(44.dp)
            .clip(SculptShapes.PillRadius)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = SculptShapes.PillRadius,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }
    }
}

private fun formatReminderTime(hour24: Int, minute: Int): String {
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val h12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return "%d:%02d %s".format(h12, minute, amPm)
}

/** One unit choice as a small segmented control, so each unit always shows its real setting. */
@Composable
private fun <U> SettingsUnitRow(
    icon: ImageVector,
    title: String,
    options: List<Pair<U, String>>,
    selected: U,
    onSelect: (U) -> Unit
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, color = Color(0xFF10B981))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(SculptShapes.PillRadius)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(3.dp)
                .selectableGroup()
        ) {
            options.forEach { (unit, label) ->
                val isSelected = unit == selected
                val background by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    animationSpec = SculptMotion.fastTween(reducedMotion),
                    label = "unitPillBg"
                )
                Box(
                    modifier = Modifier
                        .clip(SculptShapes.PillRadius)
                        .background(background)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(unit) }
                        .size(width = 52.dp, height = 42.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) accent.text else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
