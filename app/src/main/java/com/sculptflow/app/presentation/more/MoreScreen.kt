package com.sculptflow.app.presentation.more

import androidx.compose.foundation.layout.widthIn
import com.sculptflow.app.designsystem.components.SculptChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import com.sculptflow.app.designsystem.theme.SculptText
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.sculptflow.app.platform.health.HealthConnectManager
import com.sculptflow.domain.model.HealthConnectStatus

import com.sculptflow.app.designsystem.theme.readableOn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.FitnessCenter
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import com.sculptflow.domain.model.formatRestSeconds
import kotlinx.coroutines.delay
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import com.sculptflow.domain.model.clampReminderMinutes
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material.icons.rounded.Edit
import com.sculptflow.app.presentation.components.ProfilePictureImage
import com.sculptflow.app.presentation.components.ProfilePictureSheet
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
import com.sculptflow.app.designsystem.components.repeatingClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.CloudUpload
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
import com.sculptflow.app.SculptFlowApp
import com.sculptflow.app.designsystem.brand.DisheBrand
import com.sculptflow.app.platform.BatteryHelp
import com.sculptflow.app.platform.backup.AutoBackup
import com.sculptflow.app.designsystem.components.LiquidGlassSurface
import com.sculptflow.app.designsystem.components.SculptSwitch
import com.sculptflow.app.designsystem.components.rememberBottomNavClearance
import com.sculptflow.app.designsystem.theme.asText
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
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
    modifier: Modifier = Modifier,
    onOpenAbout: () -> Unit = {}
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var showRestEditor by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showPictureSheet by remember { mutableStateOf(false) }
    // The system photo picker: she chooses one picture and dishé never sees the rest of her gallery.
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onEvent(MoreEvent.UseProfilePhoto(uri)) }
    var showCycleSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted -> onEvent(MoreEvent.HealthPermissionResult(granted)) }
    val cyclePermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted -> onEvent(MoreEvent.CyclePermissionResult(granted)) }
    var showAutoBackupSheet by remember { mutableStateOf(false) }
    var showBatteryHelpDialog by remember { mutableStateOf(false) }
    var batteryAllowed by remember { mutableStateOf(BatteryHelp.isIgnoringOptimizations(context)) }
    val autoBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onEvent(MoreEvent.TurnOnAutoBackup(uri)) }
    // Coming back from installing Health Connect (or changing battery/access settings) updates the rows.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onEvent(MoreEvent.RefreshHealthConnect)
        batteryAllowed = BatteryHelp.isIgnoringOptimizations(context)
    }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "more_header") {
            Text(
                text = "More",
                style = SculptText.ScreenTitle,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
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
                    // Tap to upload her photo or pick an avatar; the pencil shows it can change.
                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "Change profile picture",
                                onClick = { showPictureSheet = true }
                            )
                    ) {
                        ProfilePictureImage(
                            picture = state.profilePicture,
                            photoStamp = state.profilePhotoStamp,
                            size = 72.dp,
                            modifier = Modifier.border(1.dp, accent.primary.copy(alpha = 0.35f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accent.primary)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = accent.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Your profile",
                            style = SculptText.CardTitle,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBodyCheckIn,
                            shape = SculptShapes.PillRadius,
                            border = null,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = accent.softContainer,
                                contentColor = accent.onSoftContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Body check-in",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                        OutlinedButton(
                            onClick = { showProfileSheet = true },
                            shape = SculptShapes.PillRadius,
                            border = null,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = accent.softContainer,
                                contentColor = accent.onSoftContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Goals and profile",
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        if (batteryAllowed) {
            item(key = "battery_allowed_line") {
                Text(
                    text = "Background activity allowed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else if (!state.batteryPromptDismissed) {
            item(key = "keep_dishe_running") {
                LiquidGlassSurface(shape = SculptShapes.CardRadius) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Keep dishé running",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DisheBrand.Sora,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Your phone may pause dishé in the background. Allow background activity so the rest timer, lock-screen workout and daily backup keep working.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // Wrap cleanly on constrained widths and large font scales so all 3 actions stay visible.
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { BatteryHelp.openSettings(context) },
                                shape = SculptShapes.PillRadius,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = accent.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Open settings",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            TextButton(onClick = { onEvent(MoreEvent.DismissBatteryPrompt) }) {
                                Text("Not now", maxLines = 1, softWrap = false)
                            }
                            TextButton(onClick = { showBatteryHelpDialog = true }) {
                                Text("How", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        item(key = "group_workout") {
            SettingsSectionBlock(title = "Workout") {
                // Hevy-clean 1-line Default Rest Timer row (tappable to reveal stepper cleanly below — NEVER wraps label)
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Changes show at once while she taps or holds; they save a moment after she stops.
                    var restSecs by remember(state.defaultRestSeconds) { mutableIntStateOf(state.defaultRestSeconds) }
                    LaunchedEffect(restSecs) {
                        val saved = state.defaultRestSeconds
                        if (restSecs == saved) return@LaunchedEffect
                        delay(SAVE_AFTER_MS)
                        onEvent(MoreEvent.AdjustDefaultRest(restSecs - saved))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRestEditor = !showRestEditor }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Timer,
                            color = accent.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Default rest timer",
                            style = SculptText.SettingLabel,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Seconds up to 90, minutes after ("2 min"). Never clipped: the row keeps its full width.
                        Text(
                            text = formatRestSeconds(restSecs),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = accent.text,
                            maxLines = 1,
                            softWrap = false
                        )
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
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // − and + step 15 s and speed up while held; the value saves once she lets go.
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StepMiniPill("−15s", modifier = Modifier.width(76.dp)) {
                                    restSecs = (restSecs - 15).coerceIn(30, 240)
                                }
                                Text(
                                    text = formatRestSeconds(restSecs),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = accent.text,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f)
                                )
                                StepMiniPill("+15s", modifier = Modifier.width(76.dp)) {
                                    restSecs = (restSecs + 15).coerceIn(30, 240)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(60, 90, 120, 180).forEach { preset ->
                                    val isPreset = restSecs == preset
                                    val presetInteraction = remember(preset) { MutableInteractionSource() }
                                    Surface(
                                        shape = SculptShapes.PillRadius,
                                        color = if (isPreset) accent.softContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isPreset) accent.primary else Color.Transparent),
                                        modifier = Modifier
                                            .weight(1f)
                                            .sculptPressScale(presetInteraction, 0.94f)
                                            .height(44.dp)
                                            .clip(SculptShapes.PillRadius)
                                            .clickable(interactionSource = presetInteraction, indication = null) {
                                                restSecs = preset
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = formatRestSeconds(preset),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPreset) accent.text else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsRowHairline()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.NotificationsActive,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-start rest timer",
                        style = SculptText.SettingLabel,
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.PhoneAndroid,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Keep screen awake",
                        style = SculptText.SettingLabel,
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
                    accentColor = accent.primary,
                    onClick = { showCycleSheet = true }
                )
            }
        }

        item(key = "group_reminders") {
            SettingsSectionBlock(title = "Reminders") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.Alarm,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily gym reminder",
                            style = SculptText.SettingLabel,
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
                    // Any time she likes: tap the time for a clock, or step 5 minutes (faster while held).
                    var reminderMins by remember(state.gymReminderHour, state.gymReminderMinute) {
                        mutableIntStateOf(state.gymReminderHour * 60 + state.gymReminderMinute)
                    }
                    var showTimePicker by remember { mutableStateOf(false) }
                    fun saveReminder(totalMins: Int) {
                        val clamped = clampReminderMinutes(totalMins)
                        onEvent(
                            MoreEvent.SetReminderConfig(
                                gymReminderEnabled = state.gymReminderEnabled,
                                hour = clamped / 60,
                                minute = clamped % 60,
                                streakSaverEnabled = state.streakSaverEnabled
                            )
                        )
                    }
                    LaunchedEffect(reminderMins) {
                        if (reminderMins == state.gymReminderHour * 60 + state.gymReminderMinute) return@LaunchedEffect
                        delay(SAVE_AFTER_MS)
                        saveReminder(reminderMins)
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRowHairline()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StepMiniPill("−5m", modifier = Modifier.width(72.dp)) {
                                reminderMins = clampReminderMinutes(reminderMins - 5)
                            }
                            Text(
                                text = formatReminderTime(reminderMins / 60, reminderMins % 60),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent.text,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SculptShapes.PillRadius)
                                    .clickable(role = Role.Button, onClickLabel = "Pick a time") { showTimePicker = true }
                                    .heightIn(min = 44.dp)
                                    .wrapContentHeight(Alignment.CenterVertically)
                            )
                            StepMiniPill("+5m", modifier = Modifier.width(72.dp)) {
                                reminderMins = clampReminderMinutes(reminderMins + 5)
                            }
                        }
                        Text(
                            text = "Tap the time to pick any minute, from 5:00 AM to 10:59 PM.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        )
                    }
                    if (showTimePicker) {
                        ReminderTimePickerDialog(
                            hour = reminderMins / 60,
                            minute = reminderMins % 60,
                            onPick = { h, m ->
                                showTimePicker = false
                                reminderMins = clampReminderMinutes(h * 60 + m)
                            },
                            onDismiss = { showTimePicker = false }
                        )
                    }
                }

                SettingsRowHairline()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Rounded.LocalFireDepartment,
                        color = accent.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Streak-saver nudge",
                            style = SculptText.SettingLabel,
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
                    title = "Exercise library and form guide",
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Rounded.Brightness6,
                            color = accent.primary
                        )
                        Text(
                            text = "App theme",
                            style = SculptText.SettingLabel,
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
                    icon = Icons.Rounded.CloudUpload,
                    title = "Daily backup",
                    subtitle = autoBackupSubtitle(state.autoBackup),
                    accentColor = accent.primary,
                    subtitleColor = if (state.autoBackup.isStale()) DisheBrand.Coral else null,
                    trailingBadge = if (state.autoBackup.isOn && state.autoBackup.problem == null && !state.autoBackup.isStale()) "On" else null,
                    onClick = { showAutoBackupSheet = true }
                )

                SettingsRowHairline()

                SettingsRowItem(
                    icon = Icons.Rounded.Backup,
                    title = "Export full backup (JSON)",
                    subtitle = if (state.cycle.settings.includeInBackup) {
                        "Save workouts, body metrics, perks & cycle data"
                    } else {
                        "Save workouts, body metrics & perks"
                    },
                    accentColor = accent.primary,
                    onClick = {
                        exportLauncher.launch("dishe_backup_${LocalDate.now()}.json")
                    }
                )

                SettingsRowHairline()

                SettingsRowItem(
                    icon = Icons.Rounded.Restore,
                    title = "Restore from backup",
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
                    title = "About dishé",
                    subtitle = appVersionLabel,
                    accentColor = accent.primary,
                    onClick = onOpenAbout
                )
            }
        }
    }

    if (showHealthSheet) {
        HealthConnectSheet(
            status = state.healthStatus,
            bodyAccess = state.healthBodyAccess,
            onConnect = {
                showHealthSheet = false
                // Steps and sleep are needed; scale and heart are offered on the same screen and optional.
                runCatching {
                    healthPermissionLauncher.launch(
                        HealthConnectManager.READ_PERMISSIONS + HealthConnectManager.BODY_PERMISSIONS
                    )
                }.onFailure { onNotify("Health Connect couldn't open. Check it's installed and up to date.") }
            },
            onAddBody = {
                showHealthSheet = false
                runCatching { healthPermissionLauncher.launch(HealthConnectManager.BODY_PERMISSIONS) }
                    .onFailure { onNotify("Health Connect couldn't open. Check it's installed and up to date.") }
            },
            onDisconnect = {
                showHealthSheet = false
                onEvent(MoreEvent.DisconnectHealthConnect)
            },
            onDismiss = { showHealthSheet = false }
        )
    }

    if (showAutoBackupSheet) {
        AutoBackupSheet(
            state = state.autoBackup,
            includesCycle = state.cycle.settings.includeInBackup,
            onChoosePlace = {
                showAutoBackupSheet = false
                runCatching { autoBackupLauncher.launch(AutoBackup.FILE_NAME) }
                    .onFailure { onNotify("Android's save screen couldn't open on this phone.") }
            },
            onBackUpNow = {
                showAutoBackupSheet = false
                onEvent(MoreEvent.BackUpNow)
            },
            onTurnOff = {
                showAutoBackupSheet = false
                onEvent(MoreEvent.TurnOffAutoBackup)
            },
            onDismiss = { showAutoBackupSheet = false }
        )
    }

    if (showCycleSheet) {
        CycleSettingsSheet(
            insights = state.cycle,
            sync = state.cycleSync,
            onConnectSync = {
                runCatching { cyclePermissionLauncher.launch(healthPeriodPermissions(context)) }
                    .onFailure { onNotify("Health Connect couldn't open. Check it's installed and up to date.") }
            },
            onEvent = onEvent,
            onDismiss = { showCycleSheet = false }
        )
    }

    if (showPictureSheet) {
        ProfilePictureSheet(
            picture = state.profilePicture,
            photoStamp = state.profilePhotoStamp,
            onUploadPhoto = {
                showPictureSheet = false
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onChooseAvatar = { onEvent(MoreEvent.ChooseProfileAvatar(it.id)) },
            onRemove = {
                onEvent(MoreEvent.RemoveProfilePicture)
                showPictureSheet = false
            },
            onDismiss = { showPictureSheet = false }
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

    if (showBatteryHelpDialog) {
        AlertDialog(
            onDismissRequest = { showBatteryHelpDialog = false },
            title = {
                Text(
                    "Allow background activity",
                    fontFamily = DisheBrand.Sora,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "On realme / OPPO (ColorOS):\n\n" +
                        "Settings > Battery > App battery management > dishé > Allow background activity, Allow foreground activity, Allow auto launch."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatteryHelpDialog = false
                        BatteryHelp.openSettings(context)
                    }
                ) { Text("Open settings", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBatteryHelpDialog = false }) { Text("Close") }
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
                text = "Goals and body profile",
                style = SculptText.SheetTitle,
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
                Text("Goal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyGoalFocus.entries.forEach { focus ->
                        SculptChip(label = focus.label, selected = focus == selectedFocus, onClick = { selectedFocus = focus })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLevel.entries.forEach { level ->
                        SculptChip(label = level.label, selected = level == selectedActivity, onClick = { selectedActivity = level })
                    }
                }
            }

            Button(
                onClick = { onSaveProfile(age, selectedActivity, selectedFocus, heightCm.toDouble()) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = SculptShapes.PillRadius,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save profile and goals", fontWeight = FontWeight.Bold, color = readableOn(accentColor))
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
            style = SculptText.SectionTitle,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp)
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
    subtitleColor: Color? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sculptPressScale(interaction, SculptMotion.CARD_PRESS_SCALE)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(
            icon = icon,
            color = accentColor
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = SculptText.SettingLabel,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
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
                color = accentColor.asText(),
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
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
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
            .widthIn(min = 44.dp)
            .clip(SculptShapes.PillRadius)
            // Held down, it keeps stepping and speeds up.
            .repeatingClickable(interactionSource = interaction, onStep = onClick),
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

/** The phone's own clock face for the gym reminder; times outside 5:00 to 22:59 move to the nearest end. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(hour: Int, minute: Int, onPick: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val pickerState = rememberTimePickerState(
        initialHour = hour,
        initialMinute = minute,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily gym reminder") },
        text = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = pickerState) }
        },
        confirmButton = {
            TextButton(onClick = { onPick(pickerState.hour, pickerState.minute) }) { Text("Set") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

/** Steppers in More save this long after the last step, so holding + doesn't save 28 times a second. */
private const val SAVE_AFTER_MS = 450L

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
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, color = accent.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = SculptText.SettingLabel,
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

private fun healthPeriodPermissions(context: Context): Set<String> =
    (context.applicationContext as SculptFlowApp).container.healthConnect.periodPermissions()
