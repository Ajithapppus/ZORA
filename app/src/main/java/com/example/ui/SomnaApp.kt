package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ai.OrviAiCoachManager
import com.example.data.local.DailyWellnessTipsStore
import com.example.data.local.GymWorkoutStore
import com.example.data.local.ProfileAvatarStorage
import com.example.data.local.SleepGoalPreferencesStore
import com.example.data.remote.SomnaRepository
import com.example.domain.OrviReportExporter
import com.example.domain.SleepCalculator
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSleepRepository
import com.example.health.SmartwatchBleManager
import com.example.notifications.OveruseVoicePlayer
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.AppOveruseMonitorService
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.DeviceStepSensorManager
import com.example.tracking.DeviceTimeTracker
import com.example.tracking.NightSleepScannerService
import com.example.tracking.PendingSessionStore
import com.example.tracking.SleepDetectionCoordinator
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.AppOverusePopupDialog
import com.example.ui.components.CreatedByFooter
import com.example.ui.components.LiveVoiceEdgeGlowOverlay
import com.example.ui.components.LocalScoreBarConfig
import com.example.ui.components.SmartwatchConnectDialog
import com.example.ui.components.ZoraAnimatedLogoMedallion
import com.example.ui.components.optionClickSoundObserver
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FunGamesHubScreen
import com.example.ui.screens.GymWorkoutScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrviCoachScreen
import com.example.ui.screens.ProfileDevicesScreen
import com.example.ui.screens.RecoveryScreen
import com.example.ui.screens.SleepReportScreen
import com.example.ui.screens.SleepSettingsScreen
import com.example.ui.screens.SomnaSplashScreen
import com.example.ui.screens.VitalsActivityScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaThemeOption
import com.example.ui.viewmodel.SomnaViewModel
import com.example.ui.viewmodel.UiState
import com.example.worker.AppOveruseAlertWorker
import com.example.worker.MorningSleepSummaryWorker
import com.example.worker.SleepWindowReminderWorker
import com.example.worker.SmartAlarmWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.Serializable

@Serializable
sealed interface SomnaTabRoute {
    @Serializable data object Home : SomnaTabRoute
    @Serializable data object Sleep : SomnaTabRoute
    @Serializable data object Vitals : SomnaTabRoute
    @Serializable data object Recovery : SomnaTabRoute
    @Serializable data object Analytics : SomnaTabRoute
    @Serializable data object Coach : SomnaTabRoute
    @Serializable data object Games : SomnaTabRoute
    @Serializable data object Gym : SomnaTabRoute
    @Serializable data object Profile : SomnaTabRoute
    @Serializable data object SleepSettings : SomnaTabRoute
}

private data class NavTabItem(
    val route: SomnaTabRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val somnaTabs = listOf(
    NavTabItem(SomnaTabRoute.Home, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTabItem(SomnaTabRoute.Sleep, R.string.nav_sleep, Icons.Rounded.Bedtime, Icons.Outlined.Bedtime, "nav_sleep"),
    NavTabItem(SomnaTabRoute.Vitals, R.string.nav_vitals, Icons.Rounded.MonitorHeart, Icons.Outlined.MonitorHeart, "nav_vitals"),
    NavTabItem(SomnaTabRoute.Recovery, R.string.nav_recovery, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_recovery"),
    NavTabItem(SomnaTabRoute.Analytics, R.string.nav_analytics, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_analytics"),
    NavTabItem(SomnaTabRoute.Profile, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

private enum class UnauthStep {
    WELCOME,
    REGISTER_AUTH,
    LOGIN_AUTH
}

@Composable
fun SomnaApp(
    requestedDestination: String? = null,
    onConsumeRequestedDestination: () -> Unit = {},
    clickSoundsEnabled: Boolean = true
) {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var unauthStep by remember { mutableStateOf(UnauthStep.WELCOME) }

    LaunchedEffect(Unit) {
        delay(1650L)
        showSplash = false
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                unauthStep = UnauthStep.WELCOME
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .optionClickSoundObserver(enabled = clickSoundsEnabled)
    ) {
        Crossfade(
            targetState = showSplash,
            animationSpec = tween(durationMillis = 420),
            label = "somna_splash_crossfade"
        ) { splashVisible ->
            if (splashVisible) {
                SomnaSplashScreen()
            } else {
            val user = currentUser
            if (user == null) {
                when (unauthStep) {
                    UnauthStep.WELCOME -> WelcomeScreen(
                        onGetStarted = { unauthStep = UnauthStep.REGISTER_AUTH },
                        onLogin = { unauthStep = UnauthStep.LOGIN_AUTH }
                    )
                    UnauthStep.REGISTER_AUTH -> AuthScreen(
                        isRegistrationIntent = true,
                        onBackToWelcome = { unauthStep = UnauthStep.WELCOME },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                    UnauthStep.LOGIN_AUTH -> AuthScreen(
                        isRegistrationIntent = false,
                        onBackToWelcome = { unauthStep = UnauthStep.WELCOME },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                }
            } else {
                key(user.uid) {
                    AuthenticatedSomnaHost(
                        currentUserId = user.uid,
                        userDisplayName = user.displayName ?: "Sleeper",
                        userEmail = user.email,
                        requestedDestination = requestedDestination,
                        onConsumeRequestedDestination = onConsumeRequestedDestination
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AuthenticatedSomnaHost(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    requestedDestination: String? = null,
    onConsumeRequestedDestination: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val usageTracker = remember(appContext) { UsageInactivityTracker(appContext) }
    val healthConnectManager = remember(appContext) { HealthConnectManager(appContext) }
    val smartwatchBleManager = remember(appContext) { SmartwatchBleManager(appContext) }
    val deviceTimeTracker = remember(appContext) { DeviceTimeTracker(appContext) }
    var showSmartwatchDialog by remember { mutableStateOf(false) }

    val viewModel: SomnaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = SomnaRepository(db)
                val tracker = UsageInactivityTracker(app)
                val hcSleepRepo = HealthConnectSleepRepository(app)
                val hc = HealthConnectManager(app, hcSleepRepo)
                val stepSensor = DeviceStepSensorManager(app)
                val aiCoach = OrviAiCoachManager(app)
                val pending = PendingSessionStore(app)
                val sleepGoalStore = SleepGoalPreferencesStore(app)
                val wellnessTipsStore = DailyWellnessTipsStore(app)
                val gymWorkoutStore = GymWorkoutStore(app)
                val coordinator = SleepDetectionCoordinator(app, repo, tracker, hc, pending, hcSleepRepo)
                SomnaViewModel(
                    repository = repo,
                    coordinator = coordinator,
                    usageTracker = tracker,
                    healthConnectManager = hc,
                    stepSensorManager = stepSensor,
                    smartwatchBleManager = smartwatchBleManager,
                    deviceTimeTracker = deviceTimeTracker,
                    aiCoachManager = aiCoach,
                    pendingStore = pending,
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    initialEmail = userEmail,
                    notificationPermissionChecker = {
                        SomnaNotificationManager.hasNotificationPermission(app)
                    },
                    healthConnectSleepRepository = hcSleepRepo,
                    sleepGoalPreferencesStore = sleepGoalStore,
                    dailyWellnessTipsStore = wellnessTipsStore,
                    gymWorkoutStore = gymWorkoutStore,
                    onScheduleMorningSummary = { wakeMinuteOfDay, enabled ->
                        if (enabled) {
                            MorningSleepSummaryWorker.scheduleDaily(
                                context = app,
                                targetMinuteOfDay = wakeMinuteOfDay,
                                replaceExisting = true
                            )
                        } else {
                            MorningSleepSummaryWorker.cancelDaily(app)
                        }
                    },
                    onScheduleSleepWindowReminder = { windowStartMinutes, enabled ->
                        SleepWindowReminderWorker.clearNotifiedDateForEdit(app)
                        SleepWindowReminderWorker.scheduleDaily(
                            context = app,
                            nightWindowStartMinutes = windowStartMinutes,
                            enabled = enabled,
                            replaceExisting = true
                        )
                    },
                    onScheduleSmartAlarm = { suggestedWakeMinuteOfDay, enabled ->
                        SmartAlarmWorker.clearTriggeredDateForEdit(app)
                        SmartAlarmWorker.scheduleDaily(
                            context = app,
                            targetWakeMinuteOfDay = suggestedWakeMinuteOfDay,
                            enabled = enabled,
                            replaceExisting = true
                        )
                    },
                    onStartNightScanner = { NightSleepScannerService.startScanner(app) },
                    onStopNightScanner = { NightSleepScannerService.stopScanner(app) },
                    appUsageAnalyzer = AppUsageAnalyzer(app),
                    onSaveAvatarUri = { uid, uri ->
                        ProfileAvatarStorage.savePickedAvatar(app, uid, uri)
                    },
                    onDeleteAvatarFile = { uid, path ->
                        ProfileAvatarStorage.deleteSavedAvatar(app, uid, path)
                    },
                    onClearCachedReports = {
                        OrviReportExporter.clearCachedReports(app)
                        OveruseVoicePlayer.clearCachedVoices(app)
                    },
                    onClearWorkerPrefs = {
                        MorningSleepSummaryWorker.clearHistory(app)
                        SleepWindowReminderWorker.clearNotifiedDateForEdit(app)
                        SmartAlarmWorker.clearTriggeredDateForEdit(app)
                        AppOveruseAlertWorker.clearHistory(app)
                    },
                    onDeleteAuthAccount = {
                        runCatching { Firebase.auth.currentUser?.delete()?.await() }
                    },
                    selfPackageName = app.packageName,
                    onScheduleAppOveruseAlert = { enabled ->
                        AppOveruseAlertWorker.schedule(
                            context = app,
                            enabled = enabled,
                            replaceExisting = true
                        )
                    },
                    onReadOveruseNotifiedMap = { dateKey ->
                        AppOveruseAlertWorker.readLastNotifiedMap(app, dateKey)
                    },
                    onSaveOveruseNotifiedAt = { dateKey, pkg, tsMs ->
                        AppOveruseAlertWorker.saveLastNotifiedTimestamp(app, dateKey, pkg, tsMs)
                    },
                    onSpeakOveruseAlert = { alert, respectSilent ->
                        OveruseVoicePlayer.speakOveruseAlert(
                            context = app,
                            alert = alert,
                            respectSilentRinger = respectSilent
                        )
                    },
                    onStopOveruseVoice = {
                        OveruseVoicePlayer.stopSpeaking()
                    },
                    onPrewarmOveruseVoice = { alert ->
                        OveruseVoicePlayer.prewarmAlertVoice(app, alert)
                    },
                    onSyncOveruseMonitorService = { enabled ->
                        if (enabled) {
                            AppOveruseMonitorService.start(app)
                        } else {
                            AppOveruseMonitorService.stop(app)
                            OveruseVoicePlayer.stopSpeaking()
                            SomnaNotificationManager.cancelAppOverusePopupNotification(app)
                        }
                    },
                    onSetExplicitOveruseEnabled = { enabled ->
                        AppOveruseAlertWorker.setExplicitEnabled(app, enabled)
                    },
                    onIsOveruseEffectivelyEnabled = { datastoreEnabled ->
                        AppOveruseAlertWorker.isEffectiveEnabled(app, datastoreEnabled)
                    },
                    onCancelOveruseNotification = {
                        SomnaNotificationManager.cancelAppOverusePopupNotification(app)
                    },
                    onIsOveruseChannelBlocked = {
                        SomnaNotificationManager.isOveruseChannelBlockedByUser(app)
                    }
                )
            }
        }
    )

    // Refresh permissions whenever user returns from system settings or Health Connect sheet
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndDevices()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val pendingState by viewModel.pendingRestState.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val vitalsSnapshot by viewModel.vitalsSnapshot.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanMessage by viewModel.scanStatusMessage.collectAsStateWithLifecycle()
    val liveVoiceState by viewModel.liveVoiceState.collectAsStateWithLifecycle()
    val smartwatchState by viewModel.smartwatchConnectionState.collectAsStateWithLifecycle()
    val deviceClock by viewModel.deviceClockState.collectAsStateWithLifecycle()
    val activeOverusePopup by viewModel.activeOverusePopup.collectAsStateWithLifecycle()

    val overuseNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissionsAndDevices()
        if (granted) {
            activeOverusePopup?.let { alert ->
                SomnaNotificationManager.showAppOverusePopupNotification(
                    context = appContext,
                    alert = alert,
                    silentNotificationSound = viewModel.overuseAlertConfig.value.shouldSpeakOnNotification
                )
            }
        }
    }

    var isMalayalamVoiceInstalled by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        isMalayalamVoiceInstalled = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            OveruseVoicePlayer.checkMalayalamVoiceAvailable(appContext)
        }
    }

    val todayDateKey = SleepCalculator.dateKeyForEpoch(deviceClock.nowMs)
    LaunchedEffect(todayDateKey) {
        viewModel.ensureDailyWellnessTip(todayDateKey)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(scanMessage) {
        val msg = scanMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearScanMessage()
        }
    }

    when (val state = dashboardState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SomnaBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SomnaPrimaryPurple)
                    Spacer(Modifier.height(14.dp))
                    Text("Syncing ZORA sleep vault...", style = MaterialTheme.typography.bodyMedium, color = SomnaTextSecondary)
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SomnaBackground)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Unable to load sleep data", style = MaterialTheme.typography.headlineMedium, color = SomnaSoftRose)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium, color = SomnaTextSecondary)
                    Button(
                        onClick = { viewModel.refreshPermissionsAndDevices() },
                        colors = ButtonDefaults.buttonColors(containerColor = SomnaPrimaryPurple, contentColor = SomnaOnAccent)
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        is UiState.Success -> {
            val bundle = state.data
            if (bundle.profile != null && !bundle.profile.onboardingCompleted) {
                OnboardingScreen(
                    profile = bundle.profile,
                    permissions = permissions,
                    usageTracker = usageTracker,
                    healthConnectManager = healthConnectManager,
                    onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() },
                    onCompleteOnboarding = { name, age, bed, wake, goal, activity, morningNotif, bedNotif ->
                        viewModel.completeOnboarding(
                            displayName = name,
                            age = age,
                            preferredBedtimeMinutes = bed,
                            preferredWakeMinutes = wake,
                            sleepGoalMinutes = goal,
                            activityLevel = activity,
                            morningReportNotifEnabled = morningNotif,
                            bedtimeReminderEnabled = bedNotif,
                            onDone = { viewModel.runAutomaticScan() }
                        )
                    }
                )
            } else {
                val selectedScoreBarConfig = pendingState.toScoreBarConfig()
                val selectedScoreBarModel = selectedScoreBarConfig.model
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                fun navigateToTab(route: SomnaTabRoute) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                val openSleepSettings: () -> Unit = {
                    navController.navigate(SomnaTabRoute.SleepSettings) {
                        launchSingleTop = true
                    }
                }

                LaunchedEffect(requestedDestination) {
                    when (requestedDestination) {
                        SomnaNotificationManager.DEST_SLEEP_INSIGHTS -> {
                            navigateToTab(SomnaTabRoute.Analytics)
                            onConsumeRequestedDestination()
                        }
                        SomnaNotificationManager.DEST_SLEEP_REPORT -> {
                            navigateToTab(SomnaTabRoute.Sleep)
                            onConsumeRequestedDestination()
                        }
                        SomnaNotificationManager.DEST_SLEEP_SETTINGS -> {
                            openSleepSettings()
                            onConsumeRequestedDestination()
                        }
                        SomnaNotificationManager.DEST_APP_OVERUSE_POPUP -> {
                            navigateToTab(SomnaTabRoute.Analytics)
                            viewModel.openPendingOverusePopupFromNotification()
                            onConsumeRequestedDestination()
                        }
                    }
                }

                CompositionLocalProvider(LocalScoreBarConfig provides selectedScoreBarConfig) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SomnaBackground)
                ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val isLandscapePhone = maxWidth > maxHeight && maxWidth >= 560.dp
                    val useNavRail = maxWidth >= 600.dp || isLandscapePhone
                    val isShortHeight = maxHeight < 480.dp
                    val showAllBottomLabels = maxWidth >= 420.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = SomnaSecondaryBg,
                                contentColor = SomnaTextPrimary,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(
                                            WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Start
                                        )
                                    )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = if (isShortHeight) Arrangement.Top else Arrangement.spacedBy(4.dp)
                                ) {
                                    Spacer(Modifier.height(if (isShortHeight) 6.dp else 14.dp))
                                    ZoraAnimatedLogoMedallion(
                                        logoSize = if (isShortHeight) 32.dp else 40.dp,
                                        contentDescription = "ZORA Brand Logo",
                                        enableFloat = false,
                                        continuousAnimation = false
                                    )
                                    Spacer(Modifier.height(if (isShortHeight) 4.dp else 8.dp))
                                    somnaTabs.forEach { tab ->
                                        val selected = currentDestination?.hierarchy?.any {
                                            it.hasRoute(tab.route::class)
                                        } == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = if (isShortHeight) null else {
                                                {
                                                    Text(
                                                        text = stringResource(tab.labelRes),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag(tab.testTag),
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = SomnaPrimaryPurple,
                                                selectedTextColor = SomnaPrimaryPurple,
                                                indicatorColor = SomnaPrimaryPurple.copy(alpha = 0.16f),
                                                unselectedIconColor = SomnaTextSecondary,
                                                unselectedTextColor = SomnaTextSecondary
                                            )
                                        )
                                    }
                                    val coachSelected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(SomnaTabRoute.Coach::class)
                                    } == true
                                    NavigationRailItem(
                                        selected = coachSelected,
                                        onClick = { navigateToTab(SomnaTabRoute.Coach) },
                                        icon = {
                                            Icon(
                                                imageVector = if (coachSelected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome,
                                                contentDescription = stringResource(R.string.nav_coach)
                                            )
                                        },
                                        label = if (isShortHeight) null else {
                                            {
                                                Text(
                                                    text = stringResource(R.string.nav_coach),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("nav_coach"),
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SomnaPrimaryPurple,
                                            selectedTextColor = SomnaPrimaryPurple,
                                            indicatorColor = SomnaPrimaryPurple.copy(alpha = 0.16f),
                                            unselectedIconColor = SomnaTextSecondary,
                                            unselectedTextColor = SomnaTextSecondary
                                        )
                                    )
                                    val gamesSelected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(SomnaTabRoute.Games::class)
                                    } == true
                                    NavigationRailItem(
                                        selected = gamesSelected,
                                        onClick = { navigateToTab(SomnaTabRoute.Games) },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SportsEsports,
                                                contentDescription = stringResource(R.string.nav_games)
                                            )
                                        },
                                        label = if (isShortHeight) null else {
                                            {
                                                Text(
                                                    text = stringResource(R.string.nav_games),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("nav_games"),
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SomnaPrimaryPurple,
                                            selectedTextColor = SomnaPrimaryPurple,
                                            indicatorColor = SomnaPrimaryPurple.copy(alpha = 0.16f),
                                            unselectedIconColor = SomnaTextSecondary,
                                            unselectedTextColor = SomnaTextSecondary
                                        )
                                    )
                                    val gymSelected = currentDestination?.hierarchy?.any {
                                        it.hasRoute(SomnaTabRoute.Gym::class)
                                    } == true
                                    NavigationRailItem(
                                        selected = gymSelected,
                                        onClick = { navigateToTab(SomnaTabRoute.Gym) },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.FitnessCenter,
                                                contentDescription = stringResource(R.string.nav_gym)
                                            )
                                        },
                                        label = if (isShortHeight) null else {
                                            {
                                                Text(
                                                    text = stringResource(R.string.nav_gym),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("nav_gym"),
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SomnaPrimaryPurple,
                                            selectedTextColor = SomnaPrimaryPurple,
                                            indicatorColor = SomnaPrimaryPurple.copy(alpha = 0.16f),
                                            unselectedIconColor = SomnaTextSecondary,
                                            unselectedTextColor = SomnaTextSecondary
                                        )
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    CreatedByFooter(
                                        compact = true,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(SomnaBorder)
                            )
                        }

                        val nonImeSafeDrawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
                        val scaffoldInsets = if (useNavRail) {
                            nonImeSafeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End
                            )
                        } else {
                            nonImeSafeDrawing
                        }

                        val isOnCoachScreen = currentDestination?.hierarchy?.any {
                            it.hasRoute(SomnaTabRoute.Coach::class)
                        } == true
                        val isOnSleepSettingsScreen = currentDestination?.hierarchy?.any {
                            it.hasRoute(SomnaTabRoute.SleepSettings::class)
                        } == true
                        val isOnGamesScreen = currentDestination?.hierarchy?.any {
                            it.hasRoute(SomnaTabRoute.Games::class)
                        } == true
                        val isOnGymScreen = currentDestination?.hierarchy?.any {
                            it.hasRoute(SomnaTabRoute.Gym::class)
                        } == true

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = SomnaBackground,
                            contentWindowInsets = scaffoldInsets,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            floatingActionButton = {
                                val showCoachFab = !isOnCoachScreen &&
                                    !isOnSleepSettingsScreen &&
                                    !isOnGamesScreen &&
                                    !isOnGymScreen &&
                                    !useNavRail
                                AnimatedVisibility(
                                    visible = showCoachFab,
                                    enter = fadeIn(tween(200)) + scaleIn(
                                        initialScale = 0.8f,
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ),
                                    exit = fadeOut(tween(150)) + scaleOut(
                                        targetScale = 0.8f,
                                        animationSpec = tween(150)
                                    )
                                ) {
                                    FloatingActionButton(
                                        onClick = { navigateToTab(SomnaTabRoute.Coach) },
                                        containerColor = SomnaPrimaryPurple,
                                        contentColor = SomnaOnAccent,
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("open_ai_coach_fab")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Open ZORA AI Coach"
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useNavRail && !isOnSleepSettingsScreen) {
                                    Surface(
                                        color = SomnaSecondaryBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.navigationBars),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            HorizontalDivider(color = SomnaBorder, thickness = 1.dp)
                                            NavigationBar(
                                                containerColor = SomnaSecondaryBg,
                                                contentColor = SomnaTextPrimary,
                                                windowInsets = WindowInsets(0)
                                            ) {
                                                somnaTabs.forEach { tab ->
                                                    val selected = currentDestination?.hierarchy?.any {
                                                        it.hasRoute(tab.route::class)
                                                    } == true
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { navigateToTab(tab.route) },
                                                        alwaysShowLabel = showAllBottomLabels || selected,
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = stringResource(tab.labelRes)
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = stringResource(tab.labelRes),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        modifier = Modifier.testTag(tab.testTag),
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = SomnaPrimaryPurple,
                                                            selectedTextColor = SomnaPrimaryPurple,
                                                            indicatorColor = SomnaPrimaryPurple.copy(alpha = 0.16f),
                                                            unselectedIconColor = SomnaTextSecondary,
                                                            unselectedTextColor = SomnaTextSecondary
                                                        )
                                                    )
                                                }
                                            }
                                            CreatedByFooter(
                                                compact = true,
                                                modifier = Modifier.padding(top = 1.dp, bottom = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            val tabEnter = fadeIn(
                                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                            )
                            val tabExit = fadeOut(
                                animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                            )
                            val subScreenEnter = fadeIn(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) + slideInHorizontally(
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                            ) { fullWidth -> fullWidth / 6 }
                            val subScreenExit = fadeOut(
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                            ) + slideOutHorizontally(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) { fullWidth -> -fullWidth / 10 }
                            val subScreenPopEnter = fadeIn(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            ) + slideInHorizontally(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                            ) { fullWidth -> -fullWidth / 8 }
                            val subScreenPopExit = fadeOut(
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                            ) + slideOutHorizontally(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                            ) { fullWidth -> fullWidth / 5 }

                            NavHost(
                                navController = navController,
                                startDestination = SomnaTabRoute.Home,
                                enterTransition = { tabEnter },
                                exitTransition = { tabExit },
                                popEnterTransition = { tabEnter },
                                popExitTransition = { tabExit },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .consumeWindowInsets(innerPadding)
                            ) {
                                composable<SomnaTabRoute.Home> {
                                    val sleepGoalPreferences by viewModel.sleepGoalPreferences.collectAsStateWithLifecycle()
                                    val wellnessTipState by viewModel.wellnessTipState.collectAsStateWithLifecycle()
                                    val nightScannerStatus by viewModel.nightScannerStatus.collectAsStateWithLifecycle()
                                    val smartAlarmRecommendation by viewModel.smartAlarmRecommendation.collectAsStateWithLifecycle()
                                    HomeDashboardScreen(
                                        bundle = bundle,
                                        pendingState = pendingState,
                                        permissions = permissions,
                                        vitals = vitalsSnapshot,
                                        deviceClock = deviceClock,
                                        smartwatchState = smartwatchState,
                                        isScanning = isScanning,
                                        onRunScan = { viewModel.runAutomaticScan() },
                                        onOpenSleepReport = { navigateToTab(SomnaTabRoute.Sleep) },
                                        onOpenVitals = { navigateToTab(SomnaTabRoute.Vitals) },
                                        onOpenRecovery = { navigateToTab(SomnaTabRoute.Recovery) },
                                        onOpenCoach = { navigateToTab(SomnaTabRoute.Coach) },
                                        onOpenLiveAi = {
                                            viewModel.requestOpenLiveVoice()
                                            navigateToTab(SomnaTabRoute.Coach)
                                        },
                                        onOpenFunGames = { navigateToTab(SomnaTabRoute.Games) },
                                        onOpenConnectSmartwatch = { showSmartwatchDialog = true },
                                        onOpenUsageSettings = {
                                            context.startActivity(usageTracker.openUsageAccessSettingsIntent())
                                        },
                                        onOpenAnalytics = { navigateToTab(SomnaTabRoute.Analytics) },
                                        sleepGoalPreferences = sleepGoalPreferences,
                                        onOpenSleepGoals = { navigateToTab(SomnaTabRoute.Profile) },
                                        wellnessTipState = wellnessTipState,
                                        onNextWellnessTip = { viewModel.nextDailyWellnessTip(todayDateKey) },
                                        onToggleWellnessTipCompleted = { viewModel.toggleDailyWellnessTipCompleted() },
                                        onToggleAvoidCompletedTips = { viewModel.setAvoidCompletedWellnessTips(it) },
                                        onToggleWellnessCategory = { category ->
                                            viewModel.toggleWellnessTipCategory(category, todayDateKey)
                                        },
                                        onResetWellnessTipHistory = {
                                            viewModel.resetWellnessTipHistory(todayDateKey)
                                        },
                                        nightScannerStatus = nightScannerStatus,
                                        onStartNightScanner = { viewModel.startNightSleepScanner() },
                                        onStopNightScanner = { viewModel.stopNightSleepScanner() },
                                        onSelectMinScreenOffMinutes = { viewModel.updateMinScreenOffMinutes(it) },
                                        onOpenSleepSettings = openSleepSettings,
                                        isNightMode = pendingState.nightModeEnabled,
                                        onToggleNightMode = { viewModel.setNightModeEnabled(it) },
                                        smartAlarmRecommendation = smartAlarmRecommendation,
                                        onToggleSmartAlarm = { enabled ->
                                            viewModel.updateSmartAlarmSettings(enabled = enabled)
                                        },
                                        onUpdateSmartAlarmTarget = { targetMin ->
                                            viewModel.updateSmartAlarmSettings(
                                                enabled = pendingState.smartAlarmEnabled,
                                                targetMinutes = targetMin
                                            )
                                        },
                                        onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() },
                                        onOpenGym = { navigateToTab(SomnaTabRoute.Gym) },
                                        onSaveJournalNote = { sessionId, noteText ->
                                            viewModel.saveMorningSleepJournalNote(sessionId, noteText)
                                        },
                                        scoreBarModel = selectedScoreBarModel,
                                        scoreBarConfig = selectedScoreBarConfig,
                                        onSelectScoreBarModel = { viewModel.selectScoreBarModel(it) },
                                        onUpdateScoreBarConfig = { viewModel.updateScoreBarConfig(it) },
                                        onResetScoreBarConfig = { viewModel.resetScoreBarConfig() }
                                    )
                                }
                                composable<SomnaTabRoute.Sleep> {
                                    val selectedSessionHeartRateSamples by viewModel.selectedSessionHeartRateSamples.collectAsStateWithLifecycle()
                                    val enrichmentReport by viewModel.enrichmentReport.collectAsStateWithLifecycle()
                                    SleepReportScreen(
                                        bundle = bundle,
                                        pendingState = pendingState,
                                        permissions = permissions,
                                        vitals = vitalsSnapshot,
                                        deviceClock = deviceClock,
                                        isScanning = isScanning,
                                        sessionHeartRateSamples = selectedSessionHeartRateSamples,
                                        enrichmentReport = enrichmentReport,
                                        onLoadSessionHeartRate = { startMs, endMs ->
                                            viewModel.loadHeartRateForSleepWindow(startMs, endMs)
                                        },
                                        onSyncEnrichment = {
                                            viewModel.refreshSleepEnrichment(userInitiated = true)
                                        },
                                        onOpenConnectSmartwatch = { showSmartwatchDialog = true },
                                        onRunScan = { viewModel.runAutomaticScan() },
                                        onConfirmOrEditSession = { session, start, wake, notes ->
                                            viewModel.confirmOrEditSleepSession(session, start, wake, notes)
                                        },
                                        onLogManualSession = { start, wake, notes ->
                                            viewModel.logManualRestSession(start, wake, notes)
                                        },
                                        onDeleteSession = { id ->
                                            viewModel.deleteSleepSession(id)
                                        },
                                        onSaveJournalNote = { sessionId, noteText ->
                                            viewModel.saveMorningSleepJournalNote(sessionId, noteText)
                                        },
                                        scoreBarModel = selectedScoreBarModel,
                                        scoreBarConfig = selectedScoreBarConfig
                                    )
                                }
                                composable<SomnaTabRoute.Vitals> {
                                    VitalsActivityScreen(
                                        bundle = bundle,
                                        pendingState = pendingState,
                                        permissions = permissions,
                                        vitals = vitalsSnapshot,
                                        deviceNowMs = deviceClock.nowMs,
                                        healthConnectManager = healthConnectManager,
                                        onRefreshVitals = { viewModel.refreshVitals() },
                                        onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() },
                                        onOpenConnectSmartwatch = { showSmartwatchDialog = true },
                                        onUpdateStepGoal = { newGoal -> viewModel.updateDailyStepGoal(newGoal) }
                                    )
                                }
                                composable<SomnaTabRoute.Recovery> {
                                    RecoveryScreen(
                                        bundle = bundle,
                                        isScanning = isScanning,
                                        onSyncHealthConnect = { viewModel.runAutomaticScan() },
                                        vitals = vitalsSnapshot,
                                        onOpenGym = { navigateToTab(SomnaTabRoute.Gym) },
                                        scoreBarModel = selectedScoreBarModel,
                                        scoreBarConfig = selectedScoreBarConfig,
                                        onSelectScoreBarModel = { viewModel.selectScoreBarModel(it) },
                                        onUpdateScoreBarConfig = { viewModel.updateScoreBarConfig(it) },
                                        onResetScoreBarConfig = { viewModel.resetScoreBarConfig() }
                                    )
                                }
                                composable<SomnaTabRoute.Analytics> {
                                    val appUsageReport by viewModel.appUsageReport.collectAsStateWithLifecycle()
                                    val isRefreshingAppUsage by viewModel.isRefreshingAppUsage.collectAsStateWithLifecycle()
                                    val overuseAlertConfig by viewModel.overuseAlertConfig.collectAsStateWithLifecycle()
                                    val isGeneratingOveruseVoice by viewModel.isGeneratingOveruseVoice.collectAsStateWithLifecycle()
                                    val isLiveOveruseMonitorActive by AppOveruseMonitorService.isRunning.collectAsStateWithLifecycle()
                                    AnalyticsScreen(
                                        bundle = bundle,
                                        deviceClock = deviceClock,
                                        appUsageReport = appUsageReport,
                                        isRefreshingAppUsage = isRefreshingAppUsage,
                                        onSelectAppUsageWindow = { viewModel.selectAppUsageWindow(it) },
                                        onRefreshAppUsage = { viewModel.refreshAppUsageAnalysis() },
                                        onOpenUsageSettings = {
                                            context.startActivity(usageTracker.openUsageAccessSettingsIntent())
                                        },
                                        overuseAlertConfig = overuseAlertConfig,
                                        onToggleOveruseAlert = { enabled ->
                                            if (enabled &&
                                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !SomnaNotificationManager.hasNotificationPermission(appContext)
                                            ) {
                                                overuseNotificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            } else if (enabled &&
                                                SomnaNotificationManager.isOveruseChannelBlockedByUser(appContext)
                                            ) {
                                                val channelIntent = android.content.Intent(
                                                    android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                                                ).apply {
                                                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, appContext.packageName)
                                                }
                                                runCatching { context.startActivity(channelIntent) }
                                            }
                                            viewModel.updateOveruseAlertEnabled(enabled)
                                        },
                                        onUpdateOveruseThreshold = { viewModel.updateOveruseThresholdMinutes(it) },
                                        onUpdateOveruseCooldown = { viewModel.updateOveruseCooldownMinutes(it) },
                                        onToggleOveruseMonitorAll = { viewModel.updateOveruseMonitorAll(it) },
                                        onToggleOverusePackage = { viewModel.toggleOveruseWatchedPackage(it) },
                                        onSelectOveruseTone = { viewModel.selectOveruseTone(it) },
                                        onSaveOveruseCustomMessage = { viewModel.saveOveruseCustomMessage(it) },
                                        onTestOverusePopup = {
                                            viewModel.triggerTestOverusePopup { alert ->
                                                if (SomnaNotificationManager.hasNotificationPermission(appContext)) {
                                                    SomnaNotificationManager.showAppOverusePopupNotification(
                                                        context = appContext,
                                                        alert = alert,
                                                        silentNotificationSound = overuseAlertConfig.shouldSpeakOnNotification
                                                    )
                                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    overuseNotificationPermissionLauncher.launch(
                                                        Manifest.permission.POST_NOTIFICATIONS
                                                    )
                                                }
                                            }
                                        },
                                        isMalayalamVoiceInstalled = isMalayalamVoiceInstalled,
                                        isGeneratingOveruseVoice = isGeneratingOveruseVoice,
                                        onSelectOveruseVoicePersona = { persona ->
                                            viewModel.selectOveruseVoicePersona(persona)
                                        },
                                        onToggleOveruseSpeakOnNotification = { enabled ->
                                            viewModel.updateOveruseSpeakOnNotification(enabled)
                                        },
                                        onPreviewOveruseVoice = { persona ->
                                            viewModel.previewOveruseVoice(persona)
                                        },
                                        onInstallMalayalamVoice = {
                                            runCatching {
                                                context.startActivity(
                                                    OveruseVoicePlayer.installMalayalamVoiceIntent()
                                                )
                                            }
                                        },
                                        hasNotificationPermission = permissions.hasNotificationPermission,
                                        isLiveMonitorActive = isLiveOveruseMonitorActive,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                overuseNotificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            }
                                        },
                                        onOpenFunGames = { navigateToTab(SomnaTabRoute.Games) }
                                    )
                                }
                                composable<SomnaTabRoute.Coach>(
                                    enterTransition = { subScreenEnter },
                                    exitTransition = { subScreenExit },
                                    popEnterTransition = { subScreenPopEnter },
                                    popExitTransition = { subScreenPopExit }
                                ) {
                                    val coachMode by viewModel.coachMode.collectAsStateWithLifecycle()
                                    val coachLanguage by viewModel.coachLanguage.collectAsStateWithLifecycle()
                                    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
                                    val isChatGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
                                    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
                                    val liveVoiceSpeedMode by viewModel.liveVoiceSpeedMode.collectAsStateWithLifecycle()
                                    val liveVoiceProfile by viewModel.liveVoiceProfile.collectAsStateWithLifecycle()
                                    val openLiveVoiceRequested by viewModel.openLiveVoiceRequested.collectAsStateWithLifecycle()
                                    val isWorldBriefingReady by viewModel.isWorldBriefingReady.collectAsStateWithLifecycle()
                                    OrviCoachScreen(
                                        bundle = bundle,
                                        permissions = permissions,
                                        vitals = vitalsSnapshot,
                                        coachMode = coachMode,
                                        coachLanguage = coachLanguage,
                                        chatMessages = chatMessages,
                                        isChatGenerating = isChatGenerating,
                                        chatError = chatError,
                                        liveVoiceState = liveVoiceState,
                                        liveVoiceSpeedMode = liveVoiceSpeedMode,
                                        liveVoiceProfile = liveVoiceProfile,
                                        openLiveVoiceRequested = openLiveVoiceRequested,
                                        onConsumeOpenLiveVoiceRequest = { viewModel.consumeOpenLiveVoiceRequest() },
                                        isWorldBriefingReady = isWorldBriefingReady,
                                        onSelectCoachMode = { viewModel.selectCoachMode(it) },
                                        onSelectCoachLanguage = { viewModel.selectCoachLanguage(it) },
                                        onSelectLiveVoiceSpeedMode = { viewModel.selectLiveVoiceSpeedMode(it) },
                                        onSelectLiveVoiceGender = { viewModel.selectLiveVoiceGender(it) },
                                        onSelectLiveVoiceProfile = { viewModel.selectLiveVoiceProfile(it) },
                                        onWarmUpAi = { viewModel.warmUpAiServices() },
                                        onSendChatMessage = { viewModel.sendCoachMessage(it) },
                                        onStopChatGeneration = { viewModel.stopChatGeneration() },
                                        onRetryLastChat = { viewModel.retryLastCoachMessage() },
                                        onClearChat = { viewModel.clearChatHistory() },
                                        onDismissChatError = { viewModel.clearChatError() },
                                        onStartLiveVoice = { viewModel.startLiveVoice() },
                                        onSendLiveVoicePrompt = { viewModel.sendLiveVoicePrompt(it) },
                                        onFlushLiveVoiceTurn = { viewModel.flushLiveVoiceTurn() },
                                        onStopLiveVoice = { viewModel.stopLiveVoice() },
                                        onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() }
                                    )
                                }
                                composable<SomnaTabRoute.Profile> {
                                    val sleepGoalPreferences by viewModel.sleepGoalPreferences.collectAsStateWithLifecycle()
                                    val profileAvatarPath by viewModel.profileAvatarPath.collectAsStateWithLifecycle()
                                    ProfileDevicesScreen(
                                        bundle = bundle,
                                        pendingState = pendingState,
                                        permissions = permissions,
                                        vitals = vitalsSnapshot,
                                        sleepGoalPreferences = sleepGoalPreferences,
                                        smartwatchState = smartwatchState,
                                        usageTracker = usageTracker,
                                        healthConnectManager = healthConnectManager,
                                        onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() },
                                        onSyncNow = { viewModel.runAutomaticScan() },
                                        onOpenConnectSmartwatch = { showSmartwatchDialog = true },
                                        onDisconnectSmartwatch = { deviceId ->
                                            viewModel.disconnectSmartwatch(deviceId)
                                        },
                                        onSaveSleepGoalPreferences = { durationMin, bedtimeMin ->
                                            viewModel.saveSleepGoalPreferences(durationMin, bedtimeMin)
                                        },
                                        onUpdateGoals = { goal, bed, wake, wStart, wEnd ->
                                            viewModel.updateGoalsAndWindow(goal, bed, wake, wStart, wEnd)
                                        },
                                        onUpdateNotifications = { morning, bedtime ->
                                            viewModel.updateNotificationPrefs(morning, bedtime)
                                        },
                                         onOpenSleepSettings = openSleepSettings,
                                        isNightMode = pendingState.nightModeEnabled,
                                        onToggleNightMode = { viewModel.setNightModeEnabled(it) },
                                        clickSoundsEnabled = pendingState.clickSoundsEnabled,
                                        onToggleClickSounds = { viewModel.setClickSoundsEnabled(it) },
                                        selectedThemeOption = SomnaThemeOption.fromRaw(pendingState.themeOption),
                                        onSelectThemeOption = { viewModel.selectThemeOption(it) },
                                        customAccentArgb = pendingState.customAccentArgb,
                                        onSetCustomAccentArgb = { viewModel.setCustomAccentArgb(it) },
                                        scoreBarModel = selectedScoreBarModel,
                                        scoreBarConfig = selectedScoreBarConfig,
                                        onSelectScoreBarModel = { viewModel.selectScoreBarModel(it) },
                                        onUpdateScoreBarConfig = { viewModel.updateScoreBarConfig(it) },
                                        onResetScoreBarConfig = { viewModel.resetScoreBarConfig() },
                                        githubDownloadUrl = pendingState.githubDownloadUrl,
                                        onSaveGithubDownloadUrl = { viewModel.setGithubDownloadUrl(it) },
                                        avatarPath = profileAvatarPath,
                                        onPickProfileImage = { viewModel.saveProfileAvatar(it) },
                                        onRemoveProfileImage = { viewModel.removeProfileAvatar() },
                                        onUpdateDisplayName = { viewModel.updateProfileDisplayName(it) },
                                        onSignOut = { performAuthSignOut ->
                                            viewModel.signOutAndCleanupLocalState(performAuthSignOut)
                                        },
                                        onDeleteAccountData = { onDone ->
                                            viewModel.deleteAccountAndData(onDone)
                                        }
                                    )
                                }
                                composable<SomnaTabRoute.SleepSettings>(
                                    enterTransition = { subScreenEnter },
                                    exitTransition = { subScreenExit },
                                    popEnterTransition = { subScreenPopEnter },
                                    popExitTransition = { subScreenPopExit }
                                ) {
                                    val smartAlarmRecommendation by viewModel.smartAlarmRecommendation.collectAsStateWithLifecycle()
                                    SleepSettingsScreen(
                                        profile = bundle.profile,
                                        pendingState = pendingState,
                                        hasNotificationPermission = permissions.hasNotificationPermission,
                                        onRefreshPermissions = { viewModel.refreshPermissionsAndDevices() },
                                        isNightMode = pendingState.nightModeEnabled,
                                        onToggleNightMode = { viewModel.setNightModeEnabled(it) },
                                        clickSoundsEnabled = pendingState.clickSoundsEnabled,
                                        onToggleClickSounds = { viewModel.setClickSoundsEnabled(it) },
                                        selectedThemeOption = SomnaThemeOption.fromRaw(pendingState.themeOption),
                                        onSelectThemeOption = { viewModel.selectThemeOption(it) },
                                        customAccentArgb = pendingState.customAccentArgb,
                                        onSetCustomAccentArgb = { viewModel.setCustomAccentArgb(it) },
                                        scoreBarModel = selectedScoreBarModel,
                                        scoreBarConfig = selectedScoreBarConfig,
                                        onSelectScoreBarModel = { viewModel.selectScoreBarModel(it) },
                                        onUpdateScoreBarConfig = { viewModel.updateScoreBarConfig(it) },
                                        onResetScoreBarConfig = { viewModel.resetScoreBarConfig() },
                                        smartAlarmRecommendation = smartAlarmRecommendation,
                                        onSaveSmartAlarmSettings = { enabled, targetMin ->
                                            viewModel.updateSmartAlarmSettings(
                                                enabled = enabled,
                                                targetMinutes = targetMin,
                                                showFeedback = false
                                            )
                                        },
                                        onNavigateBack = { navController.popBackStack() },
                                        onSaveSettings = { wStart, wEnd, minOff, enabled, reminderEnabled ->
                                            viewModel.saveSleepControlSettings(
                                                nightWindowStartMinutes = wStart,
                                                nightWindowEndMinutes = wEnd,
                                                minScreenOffMinutes = minOff,
                                                monitoringEnabled = enabled,
                                                preSleepReminderEnabled = reminderEnabled,
                                                onDone = { navController.popBackStack() }
                                            )
                                        }
                                    )
                                }
                                composable<SomnaTabRoute.Games>(
                                    enterTransition = { subScreenEnter },
                                    exitTransition = { subScreenExit },
                                    popEnterTransition = { subScreenPopEnter },
                                    popExitTransition = { subScreenPopExit }
                                ) {
                                    FunGamesHubScreen(
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                                composable<SomnaTabRoute.Gym>(
                                    enterTransition = { subScreenEnter },
                                    exitTransition = { subScreenExit },
                                    popEnterTransition = { subScreenPopEnter },
                                    popExitTransition = { subScreenPopExit }
                                ) {
                                    val gymState by viewModel.gymState.collectAsStateWithLifecycle()
                                    GymWorkoutScreen(
                                        bundle = bundle,
                                        gymState = gymState,
                                        vitals = vitalsSnapshot,
                                        deviceClock = deviceClock,
                                        onEnsureGymDate = { viewModel.ensureGymDate(it) },
                                        onToggleWorkoutCategory = { viewModel.toggleGymWorkoutCategory(it) },
                                        onToggleExerciseChecked = { viewModel.toggleGymExerciseChecked(it) },
                                        onSelectAllExercises = { viewModel.selectAllGymExercises() },
                                        onClearExerciseChecks = { viewModel.clearGymExerciseChecks() },
                                        onToggleRecoveryStep = { viewModel.toggleGymRecoveryChecked(it) },
                                        onAdjustWaterLiters = { viewModel.adjustGymWaterLiters(it) },
                                        onAdjustBodyWeightKg = { viewModel.adjustGymBodyWeightKg(it) },
                                        onSelectDietGoal = { viewModel.setGymDietGoal(it) },
                                        onAdjustDurationMinutes = { viewModel.adjustGymDurationMinutes(it) },
                                        onCompleteWorkout = { viewModel.completeAndLogGymWorkout() },
                                        onDeleteWorkoutLog = { viewModel.deleteGymWorkoutLog(it) },
                                        onDismissCelebration = { viewModel.dismissGymCompletionBanner() },
                                        onNavigateBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }

                val isOnCoachTab = currentDestination?.hierarchy?.any {
                    it.hasRoute(SomnaTabRoute.Coach::class)
                } == true
                LiveVoiceEdgeGlowOverlay(
                    liveVoiceState = liveVoiceState,
                    isOnCoachScreen = isOnCoachTab,
                    onOpenCoach = {
                        viewModel.requestOpenLiveVoice()
                        navigateToTab(SomnaTabRoute.Coach)
                    },
                    onStopLiveVoice = { viewModel.stopLiveVoice() }
                )
                }

                if (showSmartwatchDialog) {
                    val smartwatchScanResults by viewModel.smartwatchScanResults.collectAsStateWithLifecycle()
                    val isScanningSmartwatches by viewModel.isScanningSmartwatches.collectAsStateWithLifecycle()
                    val smartwatchDialogFeedback by viewModel.smartwatchDialogFeedback.collectAsStateWithLifecycle()
                    SmartwatchConnectDialog(
                        permissions = permissions,
                        smartwatchBleManager = smartwatchBleManager,
                        healthConnectManager = healthConnectManager,
                        discoveredWatches = smartwatchScanResults,
                        detectedWatchApps = vitalsSnapshot.hcVitals?.detectedWatchApps.orEmpty(),
                        dialogFeedback = smartwatchDialogFeedback,
                        isScanningBle = isScanningSmartwatches,
                        connectionState = smartwatchState,
                        savedConnectedDevices = bundle.connectedDevices,
                        onStartScan = { viewModel.startSmartwatchScan() },
                        onStopScan = { viewModel.stopSmartwatchScan() },
                        onConnectBle = { address, name ->
                            viewModel.connectBleSmartwatch(address, name)
                        },
                        onLinkHealthConnectWatch = { watchLabel ->
                            viewModel.linkHealthConnectSmartwatch(watchLabel)
                        },
                        onSyncWatchNow = { viewModel.syncWatchHealthConnectNow() },
                        onDisconnectWatch = { deviceId ->
                            viewModel.disconnectSmartwatch(deviceId)
                        },
                        onRefreshPermissions = { viewModel.refreshSmartwatchInventory() },
                        onSetFeedback = { msg -> viewModel.setSmartwatchFeedback(msg) },
                        onDismiss = { showSmartwatchDialog = false }
                    )
                }

                activeOverusePopup?.let { popupAlert ->
                    val isGeneratingOveruseVoice by viewModel.isGeneratingOveruseVoice.collectAsStateWithLifecycle()
                    AppOverusePopupDialog(
                        alert = popupAlert,
                        onDismiss = { viewModel.dismissOverusePopup() },
                        onOpenCustomize = {
                            viewModel.dismissOverusePopup()
                            navigateToTab(SomnaTabRoute.Analytics)
                        },
                        onOpenFunGames = {
                            viewModel.dismissOverusePopup()
                            navigateToTab(SomnaTabRoute.Games)
                        },
                        onPlayVoice = {
                            viewModel.playAlertVoice(popupAlert)
                        },
                        isGeneratingVoice = isGeneratingOveruseVoice
                    )
                }
                }
            }
        }
    }
}
