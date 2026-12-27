package com.sculptflow.app

import androidx.compose.ui.graphics.toArgb
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sculptflow.app.data.backup.WorkoutBackupCodec
import com.sculptflow.app.designsystem.brand.DisheBrand
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sculptflow.app.designsystem.components.AmbientAuraBackground
import com.sculptflow.app.designsystem.components.SculptBottomBar
import com.sculptflow.app.designsystem.components.SculptBottomBarDefaults
import com.sculptflow.app.designsystem.components.SculptTab
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptTheme
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.GymReminderScheduler
import com.sculptflow.app.platform.RestTimerService
import com.sculptflow.app.platform.SculptWidgetUpdater
import com.sculptflow.app.platform.widget.TodayWorkoutWidget
import com.sculptflow.domain.model.WorkoutDayType
import com.sculptflow.app.presentation.calendar.CalendarScreen
import com.sculptflow.app.presentation.calendar.CalendarViewModel
import com.sculptflow.app.presentation.calendar.CalendarEffect
import com.sculptflow.app.presentation.components.ScratchCardModal
import com.sculptflow.app.presentation.library.LibraryEvent
import com.sculptflow.app.presentation.library.LibraryScreen
import com.sculptflow.app.presentation.library.LibraryViewModel
import com.sculptflow.app.presentation.more.BodyCheckInScreen
import com.sculptflow.app.presentation.more.MoreEffect
import com.sculptflow.app.presentation.more.DisheAboutPage
import com.sculptflow.app.presentation.more.MoreScreen
import com.sculptflow.app.presentation.more.MoreViewModel
import com.sculptflow.app.presentation.progress.ProgressEvent
import com.sculptflow.app.presentation.progress.ProgressScreen
import com.sculptflow.app.presentation.progress.ProgressViewModel
import com.sculptflow.app.presentation.train.TrainEffect
import com.sculptflow.app.presentation.train.TrainEvent
import com.sculptflow.app.presentation.train.TrainScreen
import com.sculptflow.app.presentation.train.TrainViewModel
import com.sculptflow.domain.model.AppThemeMode
import com.sculptflow.domain.model.BodyMetricType
import com.sculptflow.domain.model.BoyfriendPerk
import kotlinx.serialization.Serializable
import com.sculptflow.domain.usecase.PersonalRecordHit
import com.sculptflow.app.presentation.train.LiveWorkoutScreen
import com.sculptflow.app.presentation.onboarding.ProfileSetupViewModel
import com.sculptflow.app.presentation.onboarding.WelcomeScreen
import com.sculptflow.app.presentation.components.PersonalRecordCelebration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@Serializable data object TrainRoute
@Serializable data object CalendarRoute
@Serializable data object ProgressRoute
@Serializable data object MoreRoute
@Serializable data object LibraryRoute
@Serializable data object BodyCheckInRoute
@Serializable data object LiveWorkoutRoute

class MainActivity : ComponentActivity() {
    /** Bumped by the welcome preview intent (see [EXTRA_PREVIEW_WELCOME]). */
    private val previewWelcomeRequests = mutableIntStateOf(0)

    /** Bumped by the setup preview intent (see [EXTRA_PREVIEW_SETUP]). */
    private val previewSetupRequests = mutableIntStateOf(0)

    /**
     * On a 90 or 120 Hz phone, asks for the screen's fastest mode at the same resolution. Some
     * phones keep apps at 60 Hz unless they ask; the phone can still drop the rate to save battery
     * (low power mode, still screen), and nothing changes on a 60 Hz screen like the realme X.
     */
    private fun preferFastestRefreshRate() {
        runCatching {
            @Suppress("DEPRECATION")
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val current = display?.mode ?: return
            val fastest = display.supportedModes
                .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (fastest.refreshRate > current.refreshRate + 1f || window.attributes.preferredDisplayModeId != fastest.modeId) {
                window.attributes = window.attributes.also { it.preferredDisplayModeId = fastest.modeId }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferFastestRefreshRate()
        val container = (application as SculptFlowApp).container
        if (savedInstanceState == null) {
            handleLiveWorkoutIntent(intent)
            handleWidgetIntent(intent)
            handlePreviewWelcomeIntent(intent)
            handlePreviewSetupIntent(intent)
        }
        // The window behind the first frame follows the app's own theme, not only the phone's.
        val dark = when (container.preferencesStore.state.value.themeMode) {
            AppThemeMode.SYSTEM -> null
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
        if (dark != null) {
            val canvas = if (dark) SculptPalette.CanvasDark else SculptPalette.CanvasLight
            window.setBackgroundDrawable(ColorDrawable(canvas.toArgb()))
        }
        setContent {
            SculptFlowRoot(
                container = container,
                previewWelcomeRequest = previewWelcomeRequests.intValue,
                previewSetupRequest = previewSetupRequests.intValue
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLiveWorkoutIntent(intent)
        handleWidgetIntent(intent)
        handlePreviewWelcomeIntent(intent)
        handlePreviewSetupIntent(intent)
    }

    /**
     * Shows the welcome page again on a phone that already has workouts, to check the brand page
     * without clearing data. Started from a computer:
     * adb shell am start -n com.sculptflow.app/.MainActivity --ez dishe_preview_welcome true
     * The preview changes nothing: restore is off and the setup's answers are not saved.
     */
    private fun handlePreviewWelcomeIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_PREVIEW_WELCOME, false) != true) return
        intent.removeExtra(EXTRA_PREVIEW_WELCOME)
        previewWelcomeRequests.intValue += 1
    }

    /**
     * Opens the "about you" setup straight away, as a preview that saves nothing, on a phone that
     * already has her data. Started from a computer:
     * adb shell am start -S -n com.sculptflow.app/.MainActivity --ez dishe_preview_setup true
     */
    private fun handlePreviewSetupIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_PREVIEW_SETUP, false) != true) return
        intent.removeExtra(EXTRA_PREVIEW_SETUP)
        previewSetupRequests.intValue += 1
    }

    /**
     * The "Today" widget: Start (or Resume) opens straight into the live workout for today; any
     * other tap opens Train on today.
     */
    private fun handleWidgetIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action != TodayWorkoutWidget.ACTION_START_TODAY && action != TodayWorkoutWidget.ACTION_OPEN_TODAY) return
        val container = (application as SculptFlowApp).container
        container.refreshToday()
        val todayIso = LocalDate.now().toString()
        if (action == TodayWorkoutWidget.ACTION_START_TODAY) {
            val running = container.liveWorkout.session.value
            if (running == null || running.dateIso != todayIso) {
                val dayType = intent.getStringExtra(EXTRA_DAY_TYPE)
                    ?.let { raw -> runCatching { WorkoutDayType.valueOf(raw) }.getOrNull() }
                    ?: WorkoutDayType.PULL
                container.liveWorkout.start(todayIso, dayType)
            }
            container.liveWorkout.requestOpenInApp(exerciseId = null, alignDayType = true)
        } else {
            container.openTodayRequests.value = container.openTodayRequests.value + 1
        }
        // Handled once: a rotation or process restore must not start it again.
        intent.action = Intent.ACTION_MAIN
    }

    companion object {
        const val EXTRA_DAY_TYPE = "day_type"
        const val EXTRA_PREVIEW_WELCOME = "dishe_preview_welcome"
        const val EXTRA_PREVIEW_SETUP = "dishe_preview_setup"
    }

    /** A tap on the live workout notification (or its Edit button) opens the workout here. */
    private fun handleLiveWorkoutIntent(intent: Intent?) {
        if (intent?.action != RestTimerService.ACTION_OPEN_LIVE_WORKOUT) return
        val container = (application as SculptFlowApp).container
        container.liveWorkout.requestOpenInApp(intent.getStringExtra(RestTimerService.EXTRA_EXERCISE_ID))
    }
}

@Composable
private fun SculptFlowRoot(
    container: AppContainer,
    previewWelcomeRequest: Int = 0,
    previewSetupRequest: Int = 0
) {
    val trainViewModel: TrainViewModel = viewModel(factory = TrainViewModel.Factory(container))
    val calendarViewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(container))
    val progressViewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory(container))
    val moreViewModel: MoreViewModel = viewModel(factory = MoreViewModel.Factory(container))
    val libraryViewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory(container))
    val profileSetupViewModel: ProfileSetupViewModel = viewModel(factory = ProfileSetupViewModel.Factory(container))

    // The Train state changes every second while the rest timer runs. Only the pieces the root
    // needs are observed here (deduplicated), so the whole app no longer recomposes each tick.
    val trainDayType by remember(trainViewModel) {
        trainViewModel.uiState.map { it.selectedDayType }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = trainViewModel.uiState.value.selectedDayType)
    val isTimerRunning by remember(trainViewModel) {
        trainViewModel.uiState.map { it.isTimerRunning }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val timerSecondsState = remember(trainViewModel) {
        trainViewModel.uiState
            .map { if (it.isTimerRunning) it.timerRemainingSec else 0 }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = 0)
    val calendarState by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val progressState by progressViewModel.uiState.collectAsStateWithLifecycle()
    val moreState by moreViewModel.uiState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCelebrationPerk by remember { mutableStateOf<BoyfriendPerk?>(null) }
    var heldPerk by remember { mutableStateOf<BoyfriendPerk?>(null) }
    // Height of the live workout's bottom panel, so messages sit above "Complete set".
    var livePanelHeightPx by remember { mutableIntStateOf(0) }
    // Height of the live workout's fixed header, so difficulty feedback sits below it and clear of controls.
    var liveHeaderHeightPx by remember { mutableIntStateOf(0) }
    var pendingRecord by remember { mutableStateOf<PersonalRecordHit?>(null) }
    var activeDifficultyFeedback by remember { mutableStateOf<TrainEffect.DifficultyAdjusted?>(null) }
    // null = still checking; first open only shows the welcome to people with no workouts yet.
    var showWelcome by remember { mutableStateOf<Boolean?>(null) }
    // A preview of the welcome page on a phone that has history (adb intent): changes nothing.
    var welcomePreview by remember { mutableStateOf(false) }
    // The setup preview (adb intent) opens the welcome flow straight on the setup's first page.
    var previewStartsInSetup by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val prefs = container.preferencesStore.state.value
        val firstOpen = if (prefs.hasSeenWelcome) {
            false
        } else {
            val hasHistory = runCatching { container.workoutLogRepository.getAllLogsOnce().isNotEmpty() }
                .getOrDefault(false)
            if (hasHistory) container.preferencesStore.markWelcomeSeen()
            !hasHistory
        }
        if (!welcomePreview) showWelcome = firstOpen
    }
    LaunchedEffect(previewWelcomeRequest) {
        if (previewWelcomeRequest > 0) {
            welcomePreview = true
            previewStartsInSetup = false
            profileSetupViewModel.startOver()
            showWelcome = true
        }
    }
    LaunchedEffect(previewSetupRequest) {
        if (previewSetupRequest > 0) {
            welcomePreview = true
            previewStartsInSetup = true
            profileSetupViewModel.startOver()
            showWelcome = true
        }
    }
    var showAbout by remember { mutableStateOf(false) }
    val appVersionLabel = remember(context) {
        runCatching {
            "v" + (context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "")
        }.getOrDefault("")
    }
    var askedNotificationPermission by remember { mutableStateOf(false) }
    var checkInInitialMetric by remember { mutableStateOf<BodyMetricType?>(null) }
    var checkInOpenHeight by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        GymReminderScheduler.syncSchedules(context, container.preferencesStore.state.value)
        SculptWidgetUpdater.refreshSnapshot(context, container)
    }

    // Roll "today" forward when the app comes back to the foreground and at each midnight,
    // so streaks, freezes, hydration and the Train date never stay stuck on yesterday.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        container.refreshToday()
        container.appScope.launch { runCatching { container.cycleSync.sync() } }
        container.appScope.launch { runCatching { container.autoBackup.catchUp() } }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
            delay(Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 1_000L)
            container.refreshToday()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        // If denied, the in-app timer and live workout still run; only the notification is skipped.
        if (granted) container.liveWorkout.refreshNotification()
    }

    DisposableEffect(moreState.keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (moreState.keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning &&
            !askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotificationPermission = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Straight from the saved settings, so the first frame already has the right theme.
    val savedSettings by container.preferencesStore.state.collectAsStateWithLifecycle()
    val isDark = when (savedSettings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    LaunchedEffect(Unit) {
        trainViewModel.effects.collect { effect ->
            when (effect) {
                is TrainEffect.ShowMessage -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = if (effect.undoExercise != null || effect.undoEvent != null) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoEvent != null) {
                        trainViewModel.onEvent(effect.undoEvent)
                    } else if (result == SnackbarResult.ActionPerformed && effect.undoExercise != null) {
                        trainViewModel.onEvent(
                            if (effect.undoSets.isEmpty()) {
                                TrainEvent.ToggleExercise(effect.undoExercise)
                            } else {
                                TrainEvent.SaveExerciseSets(
                                    exercise = effect.undoExercise,
                                    sets = effect.undoSets,
                                    startRestIfNewlyCompleted = false
                                )
                            }
                        )
                    }
                }
                is TrainEffect.OpenScratchCard -> {
                    // Never cover a running workout with a full-screen reward: keep it for the end.
                    if (container.liveWorkout.session.value != null) {
                        heldPerk = effect.perk
                    } else {
                        pendingCelebrationPerk = effect.perk
                    }
                }
                is TrainEffect.PersonalRecord -> {
                    pendingRecord = effect.hit
                }
                is TrainEffect.DifficultyAdjusted -> {
                    activeDifficultyFeedback = effect
                }
                is TrainEffect.DismissDifficultyFeedback -> {
                    val current = activeDifficultyFeedback
                    if (current != null && (effect.exerciseId == null || current.exerciseId == effect.exerciseId)) {
                        activeDifficultyFeedback = null
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        calendarViewModel.effects.collect { effect ->
            when (effect) {
                is CalendarEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is CalendarEffect.OpenScratchCard -> {
                    pendingCelebrationPerk = effect.perk
                }
            }
        }
    }

    var restoreReport by remember { mutableStateOf<MoreEffect.RestoreReport?>(null) }

    LaunchedEffect(Unit) {
        moreViewModel.effects.collect { effect ->
            when (effect) {
                is MoreEffect.StatusMessage -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = effect.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is MoreEffect.RestoreReport -> {
                    restoreReport = effect
                }
            }
        }
    }

    restoreReport?.let { report ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { restoreReport = null },
            title = { androidx.compose.material3.Text(report.title) },
            text = { androidx.compose.material3.Text(report.lines.joinToString("\n")) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { restoreReport = null }) {
                    androidx.compose.material3.Text("Done")
                }
            }
        )
    }

    // Opening the live workout from the notification, at the exercise it was showing.
    val liveOpenRequest by container.liveWorkout.openRequests.collectAsStateWithLifecycle()
    LaunchedEffect(liveOpenRequest?.token) {
        val request = liveOpenRequest ?: return@LaunchedEffect
        val session = container.liveWorkout.session.value
        if (session != null) {
            // Wait until the nav graph is set (the request can arrive before the first frame).
            navController.currentBackStackEntryFlow.first()
            if (trainViewModel.uiState.value.selectedDateIso != session.dateIso) {
                trainViewModel.onEvent(TrainEvent.SelectDate(session.dateIso))
            }
            if (request.alignDayType && trainViewModel.uiState.value.selectedDayType != session.dayType &&
                !trainViewModel.uiState.value.hasLoggedWork
            ) {
                trainViewModel.onEvent(TrainEvent.SelectDayType(session.dayType))
            }
            if (navController.currentDestination?.hasRoute<LiveWorkoutRoute>() != true) {
                navController.navigate(LiveWorkoutRoute) { launchSingleTop = true }
            }
        }
        container.liveWorkout.consumeOpenRequest(request.token)
    }
    // The widget's Open: Train on today.
    val openTodayToken by container.openTodayRequests.collectAsStateWithLifecycle()
    LaunchedEffect(openTodayToken) {
        if (openTodayToken == 0L) return@LaunchedEffect
        navController.currentBackStackEntryFlow.first()
        val todayIso = LocalDate.now().toString()
        if (trainViewModel.uiState.value.selectedDateIso != todayIso) {
            trainViewModel.onEvent(TrainEvent.SelectDate(todayIso))
        }
        if (navController.currentDestination?.hasRoute<TrainRoute>() != true &&
            navController.currentDestination?.hasRoute<LiveWorkoutRoute>() != true
        ) {
            navController.navigate(TrainRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        container.openTodayRequests.value = 0L
    }
    // Finishing from the notification closes the live screen if it is open.
    val liveSession by container.liveWorkout.session.collectAsStateWithLifecycle()
    var hadLiveSession by remember { mutableStateOf(false) }
    LaunchedEffect(liveSession) {
        if (liveSession != null) {
            hadLiveSession = true
            // The lock-screen workout needs notifications; ask once when the first session starts.
            if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askedNotificationPermission = true
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else if (hadLiveSession) {
            hadLiveSession = false
            if (navController.currentDestination?.hasRoute<LiveWorkoutRoute>() == true) {
                navController.popBackStack()
            }
        }
    }

    // A reward earned mid-workout shows once the workout is over and its recap has been closed.
    val isRecapOpen by remember(trainViewModel) {
        trainViewModel.uiState.map { it.activeRecap != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    LaunchedEffect(liveSession == null, isRecapOpen, heldPerk) {
        val perk = heldPerk ?: return@LaunchedEffect
        if (liveSession != null || isRecapOpen) return@LaunchedEffect
        // Finishing opens the recap a moment later; let it go first.
        delay(900L)
        heldPerk = null
        pendingCelebrationPerk = perk
    }

    LaunchedEffect(Unit) {
        libraryViewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    SculptTheme(
        activeDayType = trainDayType,
        darkTheme = isDark
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val reducedMotion = LocalReducedMotion.current
        val activeRoutePrimary: Color? = when {
            currentDestination?.hasRoute<CalendarRoute>() == true -> null
            currentDestination?.hasRoute<ProgressRoute>() == true -> null
            currentDestination?.hasRoute<MoreRoute>() == true -> null
            currentDestination?.hasRoute<BodyCheckInRoute>() == true -> SculptPalette.GluteRose
            currentDestination?.hasRoute<LibraryRoute>() == true -> null
            else -> null
        }
        val activeRouteSecondary: Color? = when {
            currentDestination?.hasRoute<CalendarRoute>() == true -> Color(0xFF0EA5E9)
            currentDestination?.hasRoute<ProgressRoute>() == true -> SculptPalette.GluteRose
            currentDestination?.hasRoute<MoreRoute>() == true -> SculptPalette.PullPrimary
            currentDestination?.hasRoute<BodyCheckInRoute>() == true -> Color(0xFFF59E0B)
            currentDestination?.hasRoute<LibraryRoute>() == true -> Color(0xFF06B6D4)
            else -> null
        }

        AmbientAuraBackground(
            activeDayType = trainDayType,
            overridePrimaryAccent = activeRoutePrimary,
            overrideSecondaryAccent = activeRouteSecondary
        ) {
            // While the welcome or setup covers the app, TalkBack must not reach the screens under it.
            val hiddenUnderWelcome = if (showWelcome != false) Modifier.clearAndSetSemantics { } else Modifier
            val motionUnderCover = reducedMotion || showWelcome != false
            Box(modifier = Modifier.fillMaxSize()) {
                // Content extends edge-to-edge under the floating tab bar
                // While the welcome or setup covers the app, the screens under it hold still: the streak
                // flame and other loops would otherwise keep redrawing the hidden app 60 times a second.
                CompositionLocalProvider(LocalReducedMotion provides motionUnderCover) {
                    NavHost(
                        navController = navController,
                        startDestination = TrainRoute,
                        enterTransition = {
                            val from = routeOrder(initialState.destination.route)
                            val to = routeOrder(targetState.destination.route)
                            SculptMotion.navEnter(forward = to >= from, reducedMotion = reducedMotion)
                        },
                        exitTransition = {
                            val from = routeOrder(initialState.destination.route)
                            val to = routeOrder(targetState.destination.route)
                            SculptMotion.navExit(forward = to >= from, reducedMotion = reducedMotion)
                        },
                        popEnterTransition = {
                            SculptMotion.navPopEnter(reducedMotion = reducedMotion)
                        },
                        popExitTransition = {
                            SculptMotion.navPopExit(reducedMotion = reducedMotion)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .then(hiddenUnderWelcome)
                    ) {
                        composable<TrainRoute>(
                            exitTransition = {
                                if (targetState.destination.hasRoute<LiveWorkoutRoute>()) {
                                    SculptMotion.modalBackdropExit(reducedMotion)
                                } else {
                                    val from = routeOrder(initialState.destination.route)
                                    val to = routeOrder(targetState.destination.route)
                                    SculptMotion.navExit(forward = to >= from, reducedMotion = reducedMotion)
                                }
                            },
                            popEnterTransition = {
                                if (initialState.destination.hasRoute<LiveWorkoutRoute>()) {
                                    SculptMotion.modalBackdropPopEnter(reducedMotion)
                                } else {
                                    SculptMotion.navPopEnter(reducedMotion)
                                }
                            }
                        ) {
                            val trainState by trainViewModel.uiState.collectAsStateWithLifecycle()
                            TrainScreen(
                                state = trainState,
                                onEvent = trainViewModel::onEvent,
                                liveStartedAtMs = liveSession
                                    ?.takeIf { it.dateIso == trainState.selectedDateIso }
                                    ?.startedAtMs,
                                difficultyFeedback = activeDifficultyFeedback?.let { it.exerciseId to it.message },
                                onOpenUnlockedPerk = { perk ->
                                    if (heldPerk?.id == perk.id) heldPerk = null
                                    pendingCelebrationPerk = perk
                                },
                                onStartLiveWorkout = {
                                    trainViewModel.markLiveSessionStarted()
                                    navController.navigate(LiveWorkoutRoute) { launchSingleTop = true }
                                },
                                onOpenAddExercises = { dayType ->
                                    libraryViewModel.onEvent(LibraryEvent.SetTargetRoutineDay(dayType))
                                    navController.navigate(LibraryRoute) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable<LiveWorkoutRoute>(
                            enterTransition = { SculptMotion.modalEnter(reducedMotion) },
                            exitTransition = { SculptMotion.modalExit(reducedMotion) },
                            popEnterTransition = { SculptMotion.modalEnter(reducedMotion) },
                            popExitTransition = { SculptMotion.modalExit(reducedMotion) }
                        ) {
                            val trainState by trainViewModel.uiState.collectAsStateWithLifecycle()
                            val liveStart by trainViewModel.liveSessionStart.collectAsStateWithLifecycle()
                            val view = LocalView.current
                            DisposableEffect(view) {
                                // Keep the screen on for the whole live session.
                                view.keepScreenOn = true
                                onDispose { view.keepScreenOn = false }
                            }
                            LiveWorkoutScreen(
                                state = trainState,
                                sessionStartedAtMs = liveStart
                                    ?.takeIf { it.first == trainState.selectedDateIso }
                                    ?.second,
                                difficultyFeedback = activeDifficultyFeedback?.let { it.exerciseId to it.message },
                                onEvent = trainViewModel::onEvent,
                                onPanelHeightChange = { livePanelHeightPx = it },
                                onHeaderHeightChange = { liveHeaderHeightPx = it },
                                onMinimize = { navController.popBackStack() },
                                onFinish = {
                                    if (trainState.hasLoggedWork) {
                                        trainViewModel.onEvent(TrainEvent.OpenRecap)
                                    }
                                    // The in-app recap is the summary; this clears the notification.
                                    trainViewModel.onEvent(TrainEvent.FinishLiveWorkout)
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable<CalendarRoute> {
                            CalendarScreen(
                                state = calendarState,
                                onEvent = calendarViewModel::onEvent,
                                onQuickStartDateInTrain = { dateIso, dayType ->
                                    trainViewModel.onEvent(TrainEvent.SelectDate(dateIso))
                                    if (dayType != null) {
                                        trainViewModel.onEvent(TrainEvent.SelectDayType(dayType))
                                    }
                                    navController.navigate(TrainRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                        composable<ProgressRoute> {
                            ProgressScreen(
                                state = progressState,
                                onEvent = progressViewModel::onEvent,
                                onOpenBodyCheckIn = { metric, openHeight ->
                                    checkInInitialMetric = metric
                                    checkInOpenHeight = openHeight
                                    navController.navigate(BodyCheckInRoute) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable<MoreRoute> {
                            MoreScreen(
                                state = moreState,
                                onEvent = moreViewModel::onEvent,
                                onExportBackup = { moreViewModel.exportBackupJson() },
                                onImportBackup = { raw -> moreViewModel.restoreBackupJson(raw) },
                                onNotify = { msg -> moreViewModel.notifyMessage(msg) },
                                onOpenBodyCheckIn = {
                                    checkInInitialMetric = BodyMetricType.WEIGHT
                                    checkInOpenHeight = false
                                    navController.navigate(BodyCheckInRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenFormLibrary = {
                                    libraryViewModel.onEvent(LibraryEvent.SetTargetRoutineDay(null))
                                    navController.navigate(LibraryRoute)
                                },
                                onOpenAbout = { showAbout = true }
                            )
                        }
                        composable<BodyCheckInRoute> {
                            BodyCheckInScreen(
                                state = moreState,
                                initialMetric = checkInInitialMetric,
                                openHeightTab = checkInOpenHeight,
                                onEvent = moreViewModel::onEvent,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<LibraryRoute> {
                            val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
                            LibraryScreen(
                                state = libraryState,
                                onEvent = libraryViewModel::onEvent,
                                weightUnit = moreState.weightUnit,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }

                val isFullScreenSubRoute =
                    currentDestination?.hasRoute<BodyCheckInRoute>() == true ||
                    currentDestination?.hasRoute<LibraryRoute>() == true ||
                    currentDestination?.hasRoute<LiveWorkoutRoute>() == true

                val isBodyCheckIn = currentDestination?.hasRoute<BodyCheckInRoute>() == true
                val isLiveWorkout = currentDestination?.hasRoute<LiveWorkoutRoute>() == true
                // The panel already includes the navigation bar inset.
                val aboveLivePanel = isLiveWorkout && livePanelHeightPx > 0
                val snackbarBottom = when {
                    aboveLivePanel -> with(LocalDensity.current) { livePanelHeightPx.toDp() } + 8.dp
                    isBodyCheckIn -> 86.dp
                    isFullScreenSubRoute -> 20.dp
                    else -> SculptBottomBarDefaults.TotalHeight + 8.dp
                }
                // Auto-dismiss temporary Hard difficulty feedback respecting accessibility timeouts.
                LaunchedEffect(activeDifficultyFeedback?.token) {
                    val current = activeDifficultyFeedback ?: return@LaunchedEffect
                    val am = context.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE)
                        as? android.view.accessibility.AccessibilityManager
                    val timeoutMs = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q && am != null) {
                        am.getRecommendedTimeoutMillis(4_500, android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT)
                            .toLong()
                            .coerceAtLeast(4_000L)
                    } else {
                        4_500L
                    }
                    kotlinx.coroutines.delay(timeoutMs)
                    if (activeDifficultyFeedback?.token == current.token) {
                        activeDifficultyFeedback = null
                    }
                }
                LaunchedEffect(currentDestination?.route) {
                    val onWorkoutRoute = currentDestination?.hasRoute<TrainRoute>() == true ||
                        currentDestination?.hasRoute<LiveWorkoutRoute>() == true
                    if (!onWorkoutRoute) {
                        activeDifficultyFeedback = null
                    }
                }

                // Separate non-blocking floating message for Hard easing: never cancels or hides Undo snackbars.
                // When the Form Guide modal sheet is open it renders inside the sheet instead.
                val onWorkoutRoute = currentDestination?.hasRoute<TrainRoute>() == true || isLiveWorkout
                val guideIsOpen = if (onWorkoutRoute && activeDifficultyFeedback != null) {
                    trainViewModel.uiState.collectAsStateWithLifecycle().value.activeGuideExercise != null
                } else {
                    false
                }
                if (onWorkoutRoute && !guideIsOpen) {
                    // Anchor near the top so temporary feedback never overlaps Easy/Right/Hard,
                    // weight/rep fields, Complete set, active rest timer, Undo snackbar, bottom nav, or keyboard.
                    val topOffset = if (isLiveWorkout && liveHeaderHeightPx > 0) {
                        with(LocalDensity.current) { liveHeaderHeightPx.toDp() } + 8.dp
                    } else {
                        8.dp
                    }
                    com.sculptflow.app.presentation.train.DifficultyFeedbackPill(
                        message = activeDifficultyFeedback?.message,
                        slideFromTop = true,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(
                                top = topOffset,
                                start = 16.dp,
                                end = 16.dp
                            )
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(if (aboveLivePanel) Modifier else Modifier.navigationBarsPadding())
                        .padding(
                            bottom = snackbarBottom,
                            start = 16.dp,
                            end = 16.dp
                        )
                )

                pendingCelebrationPerk?.let { perk ->
                    val livePerk = progressState.perks.firstOrNull { it.id == perk.id } ?: perk
                    key(perk.id) { ScratchCardModal(
                        perk = livePerk,
                        onMarkScratched = { id ->
                            progressViewModel.onEvent(ProgressEvent.MarkPerkScratched(id))
                        },
                        onToggleClaimed = { id ->
                            progressViewModel.onEvent(ProgressEvent.TogglePerkClaimed(id))
                        },
                        onDismiss = {
                            if (livePerk.isScratched) {
                                // Two earned at once open one after the other.
                                pendingCelebrationPerk = container.perkToPopUp(
                                    progressState.perks.filter { it.isReadyToScratch && it.id != perk.id }
                                )
                            } else {
                                // Not now means none of them now: they all wait on the Perks tab.
                                container.postponedPerkIds += perk.id
                                container.postponedPerkIds +=
                                    progressState.perks.filter { it.isReadyToScratch }.map { it.id }
                                pendingCelebrationPerk = null
                            }
                        }
                    ) }
                }

                PersonalRecordCelebration(
                    hit = pendingRecord,
                    weightUnit = progressState.weightUnit,
                    onDismiss = { pendingRecord = null }
                )

                // Full-screen routes are not tabs, so the bar keeps its last tab while it slides away.
                val routeTab = when {
                    currentDestination?.hasRoute<TrainRoute>() == true -> SculptTab.TRAIN
                    currentDestination?.hasRoute<CalendarRoute>() == true -> SculptTab.CALENDAR
                    currentDestination?.hasRoute<ProgressRoute>() == true -> SculptTab.PROGRESS
                    currentDestination?.hasRoute<MoreRoute>() == true -> SculptTab.MORE
                    else -> null
                }
                var selectedTab by remember { mutableStateOf(routeTab ?: SculptTab.TRAIN) }
                LaunchedEffect(routeTab) { routeTab?.let { selectedTab = it } }

                // Floating tab bar (slides out on full-screen sub-routes)
                // Same as the screens: the reward dot stops pulsing while the welcome covers it.
                CompositionLocalProvider(LocalReducedMotion provides motionUnderCover) {
                    AnimatedVisibility(
                        visible = !isFullScreenSubRoute,
                        enter = if (reducedMotion) {
                            fadeIn(tween(SculptMotion.DURATION_INSTANT_MS))
                        } else {
                            slideInVertically(SculptMotion.fastTween(false)) { it } +
                                fadeIn(SculptMotion.fastTween(false))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(tween(SculptMotion.DURATION_INSTANT_MS))
                        } else {
                            slideOutVertically(SculptMotion.fastExitTween(false)) { it } +
                                fadeOut(SculptMotion.fastExitTween(false))
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(hiddenUnderWelcome)
                    ) {
                        SculptBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = { tab ->
                                val route: Any = when (tab) {
                                    SculptTab.TRAIN -> TrainRoute
                                    SculptTab.CALENDAR -> CalendarRoute
                                    SculptTab.PROGRESS -> ProgressRoute
                                    SculptTab.MORE -> MoreRoute
                                }
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            timerRemainingSec = { timerSecondsState.value },
                            rewardReady = progressState.readyToScratchCount > 0
                        )
                    }
                }

                // Covers Train while checking whether to show Welcome, and for as long as Welcome is up:
                // the welcome page is still see-through on its first frame, so Train would flash through.
                if (showWelcome != false) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (showWelcome == true) DisheBrand.Carbon else MaterialTheme.colorScheme.background
                            )
                    )
                }

                AnimatedVisibility(
                    visible = showWelcome == true,
                    enter = fadeIn(tween(0)),
                    exit = if (reducedMotion) {
                        fadeOut(tween(SculptMotion.DURATION_INSTANT_MS))
                    } else {
                        fadeOut(SculptMotion.exitTween(false)) +
                            scaleOut(SculptMotion.exitTween(false), targetScale = 1.03f)
                    }
                ) {
                    val finishWelcome = {
                        if (!welcomePreview) container.preferencesStore.markWelcomeSeen()
                        welcomePreview = false
                        previewStartsInSetup = false
                        showWelcome = false
                    }
                    BackHandler {
                        if (welcomePreview) {
                            finishWelcome()
                        } else {
                            (context as? Activity)?.finish()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DisheBrand.Carbon)
                            .pointerInput(Unit) { detectTapGestures { } }
                    ) {
                        WelcomeScreen(
                            setup = profileSetupViewModel,
                            preview = welcomePreview,
                            startInSetup = previewStartsInSetup,
                            onRestoreBackup = { raw ->
                                // First open has no workouts yet, so there is nothing to replace and no confirm step.
                                // The result (restored counts, or why it failed) shows as a message in the app.
                                // A file that isn't a backup keeps her on the welcome page with a short note.
                                if (welcomePreview) {
                                    Toast.makeText(
                                        context,
                                        "This is a preview, so restore is off. Nothing was changed.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else if (raw != null && WorkoutBackupCodec.decodeFull(raw).isSuccess) {
                                    moreViewModel.restoreBackupJson(raw)
                                    finishWelcome()
                                } else {
                                    Toast.makeText(
                                        context,
                                        "That file isn't a dishé backup. Try another one.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onDone = finishWelcome
                        )
                    }
                }

                // More → About dishé: the brand page with the note for Disha, over everything.
                AnimatedVisibility(
                    visible = showAbout,
                    enter = fadeIn(SculptMotion.fastTween(reducedMotion)),
                    exit = fadeOut(SculptMotion.fastExitTween(reducedMotion))
                ) {
                    BackHandler { showAbout = false }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) { detectTapGestures { } }
                    ) {
                        DisheAboutPage(
                            versionLabel = appVersionLabel,
                            onClose = { showAbout = false }
                        )
                    }
                }
            }
        }
    }
}

private fun routeOrder(route: String?): Int = when {
    route?.contains("TrainRoute") == true -> 0
    route?.contains("CalendarRoute") == true -> 1
    route?.contains("ProgressRoute") == true -> 2
    route?.contains("MoreRoute") == true -> 3
    route?.contains("BodyCheckInRoute") == true -> 4
    route?.contains("LibraryRoute") == true -> 5
    route?.contains("LiveWorkoutRoute") == true -> 6
    else -> 0
}
