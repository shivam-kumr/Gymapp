package com.sculptflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sculptflow.app.designsystem.components.AmbientAuraBackground
import com.sculptflow.app.designsystem.components.LocalHazeState
import com.sculptflow.app.designsystem.theme.LocalDarkTheme
import com.sculptflow.app.designsystem.theme.LocalReducedMotion
import com.sculptflow.app.designsystem.theme.LocalSplitAccent
import com.sculptflow.app.designsystem.theme.SculptMotion
import com.sculptflow.app.designsystem.theme.SculptPalette
import com.sculptflow.app.designsystem.theme.SculptShapes
import com.sculptflow.app.designsystem.theme.SculptTheme
import com.sculptflow.app.designsystem.theme.sculptPressScale
import com.sculptflow.app.di.AppContainer
import com.sculptflow.app.platform.GymReminderScheduler
import com.sculptflow.app.platform.RestTimerService
import com.sculptflow.app.platform.SculptWidgetUpdater
import com.sculptflow.app.presentation.calendar.CalendarScreen
import com.sculptflow.app.presentation.calendar.CalendarViewModel
import com.sculptflow.app.presentation.calendar.CalendarEffect
import com.sculptflow.app.presentation.components.ScratchCardModal
import com.sculptflow.app.presentation.library.LibraryEvent
import com.sculptflow.app.presentation.library.LibraryScreen
import com.sculptflow.app.presentation.library.LibraryViewModel
import com.sculptflow.app.presentation.more.BodyCheckInScreen
import com.sculptflow.app.presentation.more.MoreEffect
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
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.serialization.Serializable
import com.sculptflow.domain.usecase.PersonalRecordHit
import com.sculptflow.app.presentation.train.LiveWorkoutScreen
import com.sculptflow.app.presentation.onboarding.WelcomeScreen
import com.sculptflow.app.presentation.more.MoreEvent
import com.sculptflow.app.presentation.components.PersonalRecordCelebration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.activity.compose.BackHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.LocalDateTime

@Serializable data object TrainRoute
@Serializable data object CalendarRoute
@Serializable data object ProgressRoute
@Serializable data object MoreRoute
@Serializable data object LibraryRoute
@Serializable data object BodyCheckInRoute
@Serializable data object LiveWorkoutRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SculptFlowApp).container
        if (savedInstanceState == null) handleLiveWorkoutIntent(intent)
        setContent {
            SculptFlowRoot(container = container)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLiveWorkoutIntent(intent)
    }

    /** A tap on the live workout notification (or its Edit button) opens the workout here. */
    private fun handleLiveWorkoutIntent(intent: Intent?) {
        if (intent?.action != RestTimerService.ACTION_OPEN_LIVE_WORKOUT) return
        val container = (application as SculptFlowApp).container
        container.liveWorkout.requestOpenInApp(intent.getStringExtra(RestTimerService.EXTRA_EXERCISE_ID))
    }
}

@Composable
private fun SculptFlowRoot(container: AppContainer) {
    val trainViewModel: TrainViewModel = viewModel(factory = TrainViewModel.Factory(container))
    val calendarViewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory(container))
    val progressViewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory(container))
    val moreViewModel: MoreViewModel = viewModel(factory = MoreViewModel.Factory(container))
    val libraryViewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory(container))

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
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()
    var pendingCelebrationPerk by remember { mutableStateOf<BoyfriendPerk?>(null) }
    var pendingRecord by remember { mutableStateOf<PersonalRecordHit?>(null) }
    // null = still checking; first open only shows the welcome to people with no workouts yet.
    var showWelcome by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        val prefs = container.preferencesStore.state.value
        showWelcome = if (prefs.hasSeenWelcome) {
            false
        } else {
            val hasHistory = runCatching { container.workoutLogRepository.getAllLogsOnce().isNotEmpty() }
                .getOrDefault(false)
            if (hasHistory) container.preferencesStore.markWelcomeSeen()
            !hasHistory
        }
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

    val isDark = when (moreState.themeMode) {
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
                        actionLabel = if (effect.undoExercise != null) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.undoExercise != null) {
                        trainViewModel.onEvent(TrainEvent.ToggleExercise(effect.undoExercise))
                    }
                }
                is TrainEffect.OpenScratchCard -> {
                    pendingCelebrationPerk = effect.perk
                }
                is TrainEffect.PersonalRecord -> {
                    pendingRecord = effect.hit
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
            }
        }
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
            if (navController.currentDestination?.hasRoute<LiveWorkoutRoute>() != true) {
                navController.navigate(LiveWorkoutRoute) { launchSingleTop = true }
            }
        }
        container.liveWorkout.consumeOpenRequest(request.token)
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

        CompositionLocalProvider(LocalHazeState provides hazeState) {
            AmbientAuraBackground(
                activeDayType = trainDayType,
                overridePrimaryAccent = activeRoutePrimary,
                overrideSecondaryAccent = activeRouteSecondary
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Content extends edge-to-edge under the compact fixed Liquid Glass bottom bar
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
                            .hazeSource(state = hazeState)
                            .statusBarsPadding()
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
                                onOpenUnlockedPerk = { perk -> pendingCelebrationPerk = perk },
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
                                onEvent = trainViewModel::onEvent,
                                onMinimize = { navController.popBackStack() },
                                onFinish = {
                                    if (trainState.completedExerciseCount > 0) {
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
                                }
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
                            LibraryScreen(
                                state = libraryState,
                                onEvent = libraryViewModel::onEvent,
                                weightUnit = moreState.weightUnit,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    val isFullScreenSubRoute =
                        currentDestination?.hasRoute<BodyCheckInRoute>() == true ||
                        currentDestination?.hasRoute<LibraryRoute>() == true ||
                        currentDestination?.hasRoute<LiveWorkoutRoute>() == true

                    val isBodyCheckIn = currentDestination?.hasRoute<BodyCheckInRoute>() == true
                    val snackbarBottom = when {
                        isBodyCheckIn -> 86.dp
                        isFullScreenSubRoute -> 20.dp
                        else -> 72.dp
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                bottom = snackbarBottom,
                                start = 16.dp,
                                end = 16.dp
                            )
                    )

                    pendingCelebrationPerk?.let { perk ->
                        val livePerk = progressState.perks.firstOrNull { it.id == perk.id } ?: perk
                        ScratchCardModal(
                            perk = livePerk,
                            onMarkScratched = { id ->
                                progressViewModel.onEvent(ProgressEvent.MarkPerkScratched(id))
                            },
                            onToggleClaimed = { id ->
                                progressViewModel.onEvent(ProgressEvent.TogglePerkClaimed(id))
                            },
                            onDismiss = { pendingCelebrationPerk = null }
                        )
                    }

                    PersonalRecordCelebration(
                        hit = pendingRecord,
                        weightUnit = progressState.weightUnit,
                        onDismiss = { pendingRecord = null }
                    )

                    // Floating Studio Liquid Glass Navigation Capsule (slides out on full-screen sub-routes)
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
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        CompactFixedLiquidGlassBar(
                            isTrainSelected = currentDestination?.hasRoute<TrainRoute>() == true,
                            isCalendarSelected = currentDestination?.hasRoute<CalendarRoute>() == true,
                            isProgressSelected = currentDestination?.hasRoute<ProgressRoute>() == true,
                            isMoreSelected = currentDestination?.hasRoute<MoreRoute>() == true ||
                                currentDestination?.hasRoute<LibraryRoute>() == true ||
                                currentDestination?.hasRoute<BodyCheckInRoute>() == true,
                            liveTimerRemainingSec = { timerSecondsState.value },
                            readyPerksCount = progressState.readyToScratchCount,
                            onSelectTrain = {
                                navController.navigate(TrainRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSelectCalendar = {
                                navController.navigate(CalendarRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSelectProgress = {
                                navController.navigate(ProgressRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onSelectMore = {
                                navController.navigate(MoreRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showWelcome == true,
                        enter = fadeIn(SculptMotion.fastTween(reducedMotion)),
                        exit = if (reducedMotion) {
                            fadeOut(tween(SculptMotion.DURATION_INSTANT_MS))
                        } else {
                            fadeOut(SculptMotion.exitTween(false)) +
                                scaleOut(SculptMotion.exitTween(false), targetScale = 1.03f)
                        }
                    ) {
                        val finishWelcome = {
                            container.preferencesStore.markWelcomeSeen()
                            showWelcome = false
                        }
                        BackHandler(onBack = finishWelcome)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) { detectTapGestures { } }
                        ) {
                            WelcomeScreen(
                                weightUnit = moreState.weightUnit,
                                onSelectWeightUnit = { unit -> moreViewModel.onEvent(MoreEvent.SetWeightUnit(unit)) },
                                onDone = finishWelcome
                            )
                        }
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

@Composable
private fun CompactFixedLiquidGlassBar(
    isTrainSelected: Boolean,
    isCalendarSelected: Boolean,
    isProgressSelected: Boolean,
    isMoreSelected: Boolean,
    liveTimerRemainingSec: () -> Int,
    readyPerksCount: Int,
    onSelectTrain: () -> Unit,
    onSelectCalendar: () -> Unit,
    onSelectProgress: () -> Unit,
    onSelectMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hazeState = LocalHazeState.current
    val darkTheme = LocalDarkTheme.current

    val glassTint = if (darkTheme) {
        SculptPalette.CanvasDark.copy(alpha = 0.88f)
    } else {
        SculptPalette.SurfaceLight.copy(alpha = 0.90f)
    }
    val topHairline = MaterialTheme.colorScheme.outline.copy(alpha = if (darkTheme) 0.8f else 0.9f)

    val hazeStyle = HazeStyle(
        backgroundColor = glassTint,
        tint = HazeTint(glassTint),
        blurRadius = 22.dp,
        noiseFactor = 0.0f
    )

    val remainingSec = liveTimerRemainingSec()
    val timerBadge = if (remainingSec > 0) {
        val m = remainingSec / 60
        val s = remainingSec % 60
        if (m > 0) "$m:${"%02d".format(s)}" else "${s}s"
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .let { m ->
                if (hazeState != null) {
                    m.hazeEffect(state = hazeState, style = hazeStyle)
                } else {
                    m.background(glassTint)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(topHairline)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(58.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompactGlassTabItem(
                label = "Train",
                icon = Icons.Rounded.FitnessCenter,
                selected = isTrainSelected,
                badgeText = timerBadge,
                showPulseDot = false,
                onClick = onSelectTrain,
                modifier = Modifier.weight(1f)
            )
            CompactGlassTabItem(
                label = "Calendar",
                icon = Icons.Rounded.CalendarMonth,
                selected = isCalendarSelected,
                badgeText = null,
                showPulseDot = false,
                onClick = onSelectCalendar,
                modifier = Modifier.weight(1f)
            )
            CompactGlassTabItem(
                label = "Progress",
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                selected = isProgressSelected,
                badgeText = null,
                showPulseDot = readyPerksCount > 0,
                onClick = onSelectProgress,
                modifier = Modifier.weight(1f)
            )
            CompactGlassTabItem(
                label = "More",
                icon = Icons.Rounded.MoreHoriz,
                selected = isMoreSelected,
                badgeText = null,
                showPulseDot = false,
                onClick = onSelectMore,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CompactGlassTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeText: String?,
    showPulseDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSplitAccent.current
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }

    val fgColor by animateColorAsState(
        targetValue = if (selected) accent.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "tabFg"
    )
    val activePillColor by animateColorAsState(
        targetValue = if (selected) accent.primary.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = SculptMotion.dayColorSpec(reducedMotion),
        label = "tabPillBg"
    )
    val pillScaleX by animateFloatAsState(
        targetValue = if (selected) 1f else 0.55f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
        label = "tabPillScaleX"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.08f else 1f,
        animationSpec = if (reducedMotion) tween(0) else SculptMotion.snappySpring(),
        label = "tabIconPop"
    )

    val pulseScaleState: State<Float>? = if (showPulseDot && !reducedMotion) {
        rememberInfiniteTransition(label = "perkDotPulse").animateFloat(
            initialValue = 0.85f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "perkDotScale"
        )
    } else {
        null
    }

    Column(
        modifier = modifier
            .sculptPressScale(interaction, 0.94f)
            .height(54.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 2.dp)
                .width(50.dp)
                .height(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { scaleX = pillScaleX }
                    .clip(SculptShapes.PillRadius)
                    .background(activePillColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = badgeText != null,
                enter = scaleIn(
                    animationSpec = if (reducedMotion) tween(0) else SculptMotion.bouncySpring(),
                    initialScale = 0.5f
                ) + fadeIn(SculptMotion.fastTween(reducedMotion)),
                exit = scaleOut(SculptMotion.fastExitTween(reducedMotion), targetScale = 0.6f) +
                    fadeOut(SculptMotion.fastExitTween(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
            ) {
                Surface(
                    shape = SculptShapes.PillRadius,
                    color = accent.primary
                ) {
                    Text(
                        text = badgeText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (badgeText == null && showPulseDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-6).dp, y = 2.dp)
                        .size(7.dp)
                        .graphicsLayer {
                            val pulseScale = pulseScaleState?.value ?: 1f
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .clip(CircleShape)
                        .background(SculptPalette.GluteRose)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = fgColor,
            maxLines = 1
        )
    }
}
