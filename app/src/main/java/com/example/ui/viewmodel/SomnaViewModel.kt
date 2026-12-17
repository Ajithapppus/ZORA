package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatRole
import com.example.ai.CoachChatMessage
import com.example.ai.CoachLanguageMode
import com.example.ai.CoachTaskMode
import com.example.ai.LiveAiVoiceProfile
import com.example.ai.LiveVoiceGender
import com.example.ai.LiveVoiceServiceBridge
import com.example.ai.LiveVoiceSpeedMode
import com.example.ai.LiveVoiceState
import com.example.ai.OrviAiCoachManager
import com.example.data.model.ActivityLevel
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ConnectedDevice
import com.example.data.model.DetectionSource
import com.example.data.model.DeviceSource
import com.example.data.model.DeviceSyncStatus
import com.example.data.model.MotivationHistoryEntry
import com.example.data.model.RecoveryRecord
import com.example.data.model.SessionStatus
import com.example.data.model.SleepAchievement
import com.example.data.model.SleepSession
import com.example.data.local.DailyWellnessTipState
import com.example.data.local.DailyWellnessTipsStore
import com.example.data.local.GymActiveSessionState
import com.example.data.local.GymWorkoutStore
import com.example.data.local.SleepGoalPreferences
import com.example.data.local.SleepGoalPreferencesStore
import com.example.data.model.GymWorkoutLog
import com.example.data.model.UserProfile
import com.example.data.remote.SomnaRepository
import com.example.domain.AppOveruseAlertEngine
import com.example.domain.MotivationEngine
import com.example.domain.OrviReportExporter
import com.example.domain.OveruseAlertConfig
import com.example.domain.OveruseDetectionAlert
import com.example.domain.OveruseRoastTone
import com.example.domain.OveruseVoicePersona
import com.example.domain.RecoveryCalculator
import com.example.notifications.VoicePlaybackOutcome
import com.example.domain.SleepCalculator
import com.example.domain.SmartAlarmCalculator
import com.example.domain.SmartAlarmRecommendation
import com.example.domain.WellnessTipCategory
import com.example.gym.GymDailySummary
import com.example.gym.GymDietGoal
import com.example.gym.GymDietMeal
import com.example.gym.GymExerciseItem
import com.example.gym.GymPlannerEngine
import com.example.gym.GymRecoveryStep
import com.example.gym.GymWorkoutCategory
import com.example.health.DiscoveredSmartwatch
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectEnrichmentReport
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSleepEnrichmentService
import com.example.health.HealthConnectSleepReadResult
import com.example.health.HealthConnectSleepRepository
import com.example.health.HealthConnectVitalsSummary
import com.example.health.HeartRatePoint
import com.example.health.SmartwatchBleManager
import com.example.health.SmartwatchConnectionState
import com.example.health.WatchConnectionMode
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageReport
import com.example.tracking.AppUsageWindow
import com.example.tracking.DetectionSyncOutcome
import com.example.tracking.DeviceClockSnapshot
import com.example.tracking.DeviceStepSensorManager
import com.example.tracking.DeviceTimeTracker
import com.example.tracking.NightScannerRuntimeStatus
import com.example.tracking.NightSleepScannerService
import com.example.tracking.PendingRestState
import com.example.tracking.PendingSessionStore
import com.example.tracking.SleepDetectionCoordinator
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.theme.SomnaThemeOption
import com.example.ui.theme.formatColorHex
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
data class DevicePermissionSnapshot(
    val hasUsageAccess: Boolean = false,
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasHealthConnectPermissions: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasActivityRecognition: Boolean = false,
    val hasStepSensorHardware: Boolean = false,
    val hasRecordAudioPermission: Boolean = false,
    val isBluetoothSupported: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val hasBluetoothPermissions: Boolean = false,
    val isLocationEnabledForBleScan: Boolean = true
)

@Immutable
data class VitalsSnapshot(
    val hcVitals: HealthConnectVitalsSummary? = null,
    val latestSleepHeartRateSamples: List<HeartRatePoint> = emptyList(),
    val phoneSensorStepsToday: Long? = null,
    val liveWatchBpm: Long? = null,
    val liveWatchBatteryPercent: Int? = null,
    val liveWatchName: String? = null,
    val isRefreshing: Boolean = false,
    val lastUpdatedMs: Long = 0L
) {
    val effectiveLatestHeartRateBpm: Long?
        get() = liveWatchBpm ?: hcVitals?.latestHeartRateBpm

    val effectiveStepsToday: Long?
        get() {
            val hc = hcVitals?.todaySteps
            val phone = phoneSensorStepsToday
            return when {
                hc != null && phone != null -> maxOf(hc, phone)
                hc != null -> hc
                phone != null -> phone
                else -> null
            }
        }

    val stepsSourceLabel: String
        get() {
            val hc = hcVitals?.todaySteps
            val phone = phoneSensorStepsToday
            return when {
                hc != null && (phone == null || hc >= phone) -> "Health Connect"
                phone != null -> "Phone Step Sensor"
                else -> "Connect Health Connect or Step Sensor"
            }
        }
}

@Immutable
data class SomnaDashboardBundle(
    val profile: UserProfile?,
    val sessions: List<SleepSession>,
    val recoveryRecords: List<RecoveryRecord>,
    val motivationHistory: List<MotivationHistoryEntry>,
    val achievements: List<SleepAchievement>,
    val connectedDevices: List<ConnectedDevice>,
    val gymWorkouts: List<GymWorkoutLog> = emptyList(),
    val gymDailySummary: GymDailySummary? = null
)

@Immutable
data class GymCompletionBanner(
    val workoutNames: List<String>,
    val exercisesCompletedCount: Int,
    val durationMinutes: Long,
    val waterLiters: Double,
    val waterTargetLiters: Double,
    val motivationMessage: String
)

@Immutable
data class GymWorkoutUiState(
    val active: GymActiveSessionState = GymActiveSessionState(),
    val selectedCategories: Set<GymWorkoutCategory> = setOf(GymWorkoutCategory.PUSH_UPPER),
    val plannedExercises: List<GymExerciseItem> = GymPlannerEngine.exercisesForCategories(setOf(GymWorkoutCategory.PUSH_UPPER)),
    val waterTargetLiters: Double = 3.0,
    val waterSchedule: List<Pair<String, String>> = GymPlannerEngine.buildWaterSchedule(3.0),
    val recoverySteps: List<GymRecoveryStep> = GymPlannerEngine.buildRecoveryPlan(setOf(GymWorkoutCategory.PUSH_UPPER)),
    val dietMeals: List<GymDietMeal> = GymPlannerEngine.buildDietPlan(GymDietGoal.BALANCED_MUSCLE, setOf(GymWorkoutCategory.PUSH_UPPER), 3.0),
    val latestRecoveryScore: Long? = null,
    val completedWorkouts: List<GymWorkoutLog> = emptyList(),
    val isLoggingWorkout: Boolean = false,
    val latestCompletionBanner: GymCompletionBanner? = null
)

class SomnaViewModel(
    private val repository: SomnaRepository,
    private val coordinator: SleepDetectionCoordinator,
    private val usageTracker: UsageInactivityTracker,
    private val healthConnectManager: HealthConnectManager,
    private val stepSensorManager: DeviceStepSensorManager,
    private val smartwatchBleManager: SmartwatchBleManager,
    private val deviceTimeTracker: DeviceTimeTracker,
    private val aiCoachManager: OrviAiCoachManager,
    private val pendingStore: PendingSessionStore,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String?,
    private val notificationPermissionChecker: () -> Boolean,
    private val healthConnectSleepRepository: HealthConnectSleepRepository = healthConnectManager.sleepRepository,
    private val sleepGoalPreferencesStore: SleepGoalPreferencesStore,
    private val dailyWellnessTipsStore: DailyWellnessTipsStore,
    private val gymWorkoutStore: GymWorkoutStore,
    private val onScheduleMorningSummary: (wakeMinuteOfDay: Long, enabled: Boolean) -> Unit = { _, _ -> },
    private val onScheduleSleepWindowReminder: (nightWindowStartMinutes: Long, enabled: Boolean) -> Unit = { _, _ -> },
    private val onScheduleSmartAlarm: (suggestedWakeMinuteOfDay: Long, enabled: Boolean) -> Unit = { _, _ -> },
    private val onStartNightScanner: () -> Boolean = { false },
    private val onStopNightScanner: () -> Unit = {},
    private val appUsageAnalyzer: AppUsageAnalyzer? = null,
    private val onSaveAvatarUri: suspend (userId: String, uri: Uri) -> Result<String> = { _, _ ->
        Result.failure(IllegalStateException("Avatar storage unavailable"))
    },
    private val onDeleteAvatarFile: (userId: String, existingPath: String?) -> Unit = { _, _ -> },
    private val onClearCachedReports: () -> Unit = {},
    private val onClearWorkerPrefs: () -> Unit = {},
    private val onDeleteAuthAccount: suspend () -> Unit = {},
    private val selfPackageName: String = "com.example",
    private val onScheduleAppOveruseAlert: (enabled: Boolean) -> Unit = {},
    private val onReadOveruseNotifiedMap: (dateKey: String) -> Map<String, Long> = { emptyMap() },
    private val onSaveOveruseNotifiedAt: (dateKey: String, packageName: String, timestampMs: Long) -> Unit = { _, _, _ -> },
    private val onSpeakOveruseAlert: suspend (OveruseDetectionAlert, Boolean) -> VoicePlaybackOutcome = { _, _ ->
        VoicePlaybackOutcome(spoken = false, usedNativeMalayalamVoice = false)
    },
    private val onStopOveruseVoice: () -> Unit = {},
    private val onPrewarmOveruseVoice: suspend (OveruseDetectionAlert) -> Unit = {},
    private val onSyncOveruseMonitorService: (enabled: Boolean) -> Unit = {},
    private val onSetExplicitOveruseEnabled: (enabled: Boolean) -> Unit = {},
    private val onIsOveruseEffectivelyEnabled: (datastoreEnabled: Boolean) -> Boolean = { it },
    private val onCancelOveruseNotification: () -> Unit = {},
    private val onIsOveruseChannelBlocked: () -> Boolean = { false }
) : ViewModel() {

    private val _permissions = MutableStateFlow(DevicePermissionSnapshot())
    val permissions: StateFlow<DevicePermissionSnapshot> = _permissions.asStateFlow()

    private val _vitalsSnapshot = MutableStateFlow(VitalsSnapshot())
    val vitalsSnapshot: StateFlow<VitalsSnapshot> = _vitalsSnapshot.asStateFlow()

    private val _systemSleepResult = MutableStateFlow<HealthConnectSleepReadResult>(
        HealthConnectSleepReadResult.Unavailable(HealthConnectAvailability.UNAVAILABLE)
    )
    val systemSleepResult: StateFlow<HealthConnectSleepReadResult> = _systemSleepResult.asStateFlow()

    private val _scanStatusMessage = MutableStateFlow<String?>(null)
    val scanStatusMessage: StateFlow<String?> = _scanStatusMessage.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _coachMode = MutableStateFlow(CoachTaskMode.GENERAL)
    val coachMode: StateFlow<CoachTaskMode> = _coachMode.asStateFlow()

    private val _coachLanguage = MutableStateFlow(CoachLanguageMode.BILINGUAL_AUTO)
    val coachLanguage: StateFlow<CoachLanguageMode> = _coachLanguage.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<CoachChatMessage>>(
        listOf(
            CoachChatMessage(
                role = ChatRole.MODEL,
                text = "Hi! I'm ZORA AI — updated with live Google Search verification through 2026/2027! Ask me anything (news, tech, science, daily life, or body & sleep) in English or മലയാളം for strictly accurate, verified answers.\n\n" +
                    "നമസ്കാരം! 2026/2027 വരെയുള്ള ഏറ്റവും പുതിയതും സത്യസന്ധവുമായ വിവരങ്ങൾ (Live Google Search വഴി) മലയാളത്തിലോ ഇംഗ്ലീഷിലോ ചോദിക്കാം.",
                isWelcome = true
            )
        )
    )
    val chatMessages: StateFlow<List<CoachChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _liveVoiceState = MutableStateFlow<LiveVoiceState>(LiveVoiceState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceState> = _liveVoiceState.asStateFlow()

    private val _liveVoiceSpeedMode = MutableStateFlow(LiveVoiceSpeedMode.TURBO)
    val liveVoiceSpeedMode: StateFlow<LiveVoiceSpeedMode> = _liveVoiceSpeedMode.asStateFlow()

    private val _liveVoiceProfile = MutableStateFlow(aiCoachManager.readSavedVoiceProfile())
    val liveVoiceProfile: StateFlow<LiveAiVoiceProfile> = _liveVoiceProfile.asStateFlow()

    private val _openLiveVoiceRequested = MutableStateFlow(false)
    val openLiveVoiceRequested: StateFlow<Boolean> = _openLiveVoiceRequested.asStateFlow()

    val isWorldBriefingReady: StateFlow<Boolean> = aiCoachManager.isWorldBriefingReady

    private val _smartwatchDialogFeedback = MutableStateFlow<String?>(null)
    val smartwatchDialogFeedback: StateFlow<String?> = _smartwatchDialogFeedback.asStateFlow()

    private val _isGeneratingOveruseVoice = MutableStateFlow(false)
    val isGeneratingOveruseVoice: StateFlow<Boolean> = _isGeneratingOveruseVoice.asStateFlow()

    val smartwatchScanResults: StateFlow<List<DiscoveredSmartwatch>> =
        smartwatchBleManager.discoveredWatches
    val isScanningSmartwatches: StateFlow<Boolean> =
        smartwatchBleManager.isScanning
    val smartwatchConnectionState: StateFlow<SmartwatchConnectionState> =
        smartwatchBleManager.connectionState

    private var lastSyncedWatchAddress: String? = null
    private var lastTrackedNightWindow: Boolean? = null
    private var lastPromptForRetry: String? = null
    private var stepSensorJob: Job? = null
    private var chatJob: Job? = null
    private var liveVoiceJob: Job? = null
    private var activeChatTurnId: Long = 0L
    private var lastAutoScanMs: Long = 0L
    private var isAutoScanning: Boolean = false
    private var hasAutoHealedStaleScores: Boolean = false

    val pendingRestState: StateFlow<PendingRestState> = pendingStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PendingRestState())

    val profileAvatarPath: StateFlow<String?> = pendingStore.observeProfileAvatarPath(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private val _appUsageWindow = MutableStateFlow(AppUsageWindow.TODAY)
    private val _appUsageReport = MutableStateFlow(AppUsageReport())
    val appUsageReport: StateFlow<AppUsageReport> = _appUsageReport.asStateFlow()

    private val _isRefreshingAppUsage = MutableStateFlow(false)
    val isRefreshingAppUsage: StateFlow<Boolean> = _isRefreshingAppUsage.asStateFlow()

    private val _activeOverusePopup = MutableStateFlow<OveruseDetectionAlert?>(null)
    val activeOverusePopup: StateFlow<OveruseDetectionAlert?> = _activeOverusePopup.asStateFlow()

    val overuseAlertConfig: StateFlow<OveruseAlertConfig> = pendingRestState
        .map { state -> configFromPendingState(state) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = OveruseAlertConfig()
        )

    private val _selectedSessionHeartRateSamples = MutableStateFlow<List<HeartRatePoint>>(emptyList())
    val selectedSessionHeartRateSamples: StateFlow<List<HeartRatePoint>> = _selectedSessionHeartRateSamples.asStateFlow()

    private val _enrichmentReport = MutableStateFlow<HealthConnectEnrichmentReport?>(null)
    val enrichmentReport: StateFlow<HealthConnectEnrichmentReport?> = _enrichmentReport.asStateFlow()

    val sleepGoalPreferences: StateFlow<SleepGoalPreferences> = sleepGoalPreferencesStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SleepGoalPreferences())

    val wellnessTipState: StateFlow<DailyWellnessTipState> = dailyWellnessTipsStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DailyWellnessTipState())

    val nightScannerStatus: StateFlow<NightScannerRuntimeStatus> = NightSleepScannerService.runtimeStatus

    private var lastObservedScannerWakeMs: Long? = NightSleepScannerService.runtimeStatus.value.lastFinalizedWakeMs

    private val _isLoggingGymWorkout = MutableStateFlow(false)
    private val _gymCompletionBanner = MutableStateFlow<GymCompletionBanner?>(null)

    val dashboardState: StateFlow<UiState<SomnaDashboardBundle>> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeSleepSessions(currentUserId),
        repository.observeRecoveryRecords(currentUserId),
        repository.observeMotivationHistory(currentUserId),
        repository.observeAchievements(currentUserId),
        repository.observeConnectedDevices(currentUserId),
        repository.observeGymWorkouts(currentUserId),
        gymWorkoutStore.stateFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val gymWorkouts = values[6] as List<GymWorkoutLog>
        val activeGym = values[7] as GymActiveSessionState
        val selectedCats = activeGym.selectedCategories
        val plannedExercises = GymPlannerEngine.exercisesForCategories(selectedCats)
        val waterTarget = GymPlannerEngine.calculateWaterTargetLiters(activeGym.bodyWeightKg, selectedCats)
        val checkedCount = plannedExercises.count { it.id in activeGym.checkedExerciseIds }
        val dailySummary = GymDailySummary(
            selectedWorkoutTitles = selectedCats.map { it.title },
            waterIntakeLiters = activeGym.todayWaterLiters,
            waterTargetLiters = waterTarget,
            bodyWeightKg = activeGym.bodyWeightKg,
            checkedExerciseCount = checkedCount,
            totalPlannedExercises = plannedExercises.size,
            completedWorkoutsTotal = gymWorkouts.size,
            lastMotivationMessage = activeGym.lastMotivationMessage ?: gymWorkouts.firstOrNull()?.motivationMessage
        )
        @Suppress("UNCHECKED_CAST")
        SomnaDashboardBundle(
            profile = values[0] as UserProfile?,
            sessions = values[1] as List<SleepSession>,
            recoveryRecords = values[2] as List<RecoveryRecord>,
            motivationHistory = values[3] as List<MotivationHistoryEntry>,
            achievements = values[4] as List<SleepAchievement>,
            connectedDevices = values[5] as List<ConnectedDevice>,
            gymWorkouts = gymWorkouts,
            gymDailySummary = dailySummary
        )
    }
        .flowOn(Dispatchers.Default)
        .toUiStateFlow("Failed to sync ZORA cloud data")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val gymState: StateFlow<GymWorkoutUiState> = combine(
        gymWorkoutStore.stateFlow,
        dashboardState,
        _isLoggingGymWorkout,
        _gymCompletionBanner
    ) { active, dash, isLogging, banner ->
        val bundle = (dash as? UiState.Success)?.data
        val selectedCats = active.selectedCategories
        val exercises = GymPlannerEngine.exercisesForCategories(selectedCats)
        val waterTarget = GymPlannerEngine.calculateWaterTargetLiters(active.bodyWeightKg, selectedCats)
        val latestRecoveryScore = bundle?.recoveryRecords?.firstOrNull()?.recoveryScore
        GymWorkoutUiState(
            active = active,
            selectedCategories = selectedCats,
            plannedExercises = exercises,
            waterTargetLiters = waterTarget,
            waterSchedule = GymPlannerEngine.buildWaterSchedule(waterTarget),
            recoverySteps = GymPlannerEngine.buildRecoveryPlan(selectedCats, latestRecoveryScore),
            dietMeals = GymPlannerEngine.buildDietPlan(active.dietGoal, selectedCats, waterTarget),
            latestRecoveryScore = latestRecoveryScore,
            completedWorkouts = bundle?.gymWorkouts.orEmpty(),
            isLoggingWorkout = isLogging,
            latestCompletionBanner = banner
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = GymWorkoutUiState()
        )

    val smartAlarmRecommendation: StateFlow<SmartAlarmRecommendation> = combine(
        dashboardState,
        pendingRestState,
        _enrichmentReport
    ) { state, pending, enrichment ->
        val bundle = (state as? UiState.Success)?.data
        SmartAlarmCalculator.resolveFromUserData(
            setAlarmMinutes = pending.smartAlarmTargetMinutes,
            enabled = pending.smartAlarmEnabled,
            profile = bundle?.profile,
            latestSession = bundle?.sessions?.firstOrNull(),
            latestRecovery = bundle?.recoveryRecords?.firstOrNull(),
            enrichmentAnalysis = enrichment?.dailyAnalyses?.firstOrNull()
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SmartAlarmCalculator.calculateOptimalWakeTime(
                setAlarmMinutes = SmartAlarmCalculator.DEFAULT_SET_ALARM_MINUTES,
                recoveryScore = null,
                enabled = false
            )
        )

    val deviceClockState: StateFlow<DeviceClockSnapshot> = combine(
        deviceTimeTracker.observeSystemTimeTicks(),
        dashboardState
    ) { tick, state ->
        val profile = (state as? UiState.Success)?.data?.profile
        deviceTimeTracker.currentSnapshot(
            nowMs = tick.first,
            profile = profile,
            reason = tick.second
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = deviceTimeTracker.currentSnapshot()
        )

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            aiCoachManager.warmUpAiBackend()
        }
        viewModelScope.launch {
            LiveVoiceServiceBridge.stopRequests.collect {
                stopLiveVoice()
            }
        }
        viewModelScope.launch {
            combine(aiCoachManager.voicePhase, aiCoachManager.liveCaption) { phase, caption ->
                phase to caption
            }.collect { (phase, caption) ->
                val current = _liveVoiceState.value
                if (current is LiveVoiceState.Active) {
                    _liveVoiceState.value = current.copy(
                        voicePhase = phase,
                        liveCaption = caption
                    )
                }
            }
        }
        viewModelScope.launch {
            aiCoachManager.liveVoiceErrors.collect { errorMessage ->
                val current = _liveVoiceState.value
                if (current is LiveVoiceState.Active || current is LiveVoiceState.Connecting) {
                    _liveVoiceState.value = LiveVoiceState.Error(errorMessage)
                }
            }
        }
        viewModelScope.launch {
            val profile = repository.getOrCreateProfile(
                displayName = initialDisplayName,
                email = initialEmail
            ).getOrNull()
            if (profile != null) {
                pendingStore.setPreSleepReminderEnabled(profile.bedtimeReminderEnabled)
                onScheduleSleepWindowReminder(
                    profile.nightWindowStartMinutes,
                    profile.bedtimeReminderEnabled
                )
            }
            val pendingSnap = runCatching { pendingStore.getSnapshot() }.getOrNull()
            val effectivelyEnabled = onIsOveruseEffectivelyEnabled(
                pendingSnap?.appOveruseAlertEnabled == true
            )
            if (pendingSnap?.appOveruseAlertEnabled == true && !effectivelyEnabled) {
                pendingStore.updateOveruseAlertSettings(enabled = false)
                onSetExplicitOveruseEnabled(false)
                onScheduleAppOveruseAlert(false)
                onSyncOveruseMonitorService(false)
                onCancelOveruseNotification()
                _activeOverusePopup.value = null
            } else if (effectivelyEnabled) {
                onScheduleAppOveruseAlert(true)
                onSyncOveruseMonitorService(true)
            }
            refreshPermissionsAndDevices()
        }
        // Auto-heal stale sleep/recovery scores from older scoring weights once cloud data arrives
        viewModelScope.launch {
            dashboardState.collect { state ->
                if (state is UiState.Success && !hasAutoHealedStaleScores && state.data.sessions.isNotEmpty()) {
                    hasAutoHealedStaleScores = true
                    runCatching {
                        recalculateCompletedSessionsAndRecovery(bundleOverride = state.data)
                    }
                }
            }
        }
        // Keep app synchronized with real Android mobile clock & timezone changes
        viewModelScope.launch {
            deviceClockState.collect { clock ->
                val prevNight = lastTrackedNightWindow
                lastTrackedNightWindow = clock.isInNightWindow
                val windowCrossed = prevNight != null && prevNight != clock.isInNightWindow
                val explicitClockChange = clock.timeChangedReason != null
                if (explicitClockChange || windowCrossed) {
                    if (clock.timeChangedReason != null) {
                        _scanStatusMessage.value = "${clock.timeChangedReason} (${clock.formattedClock})"
                    }
                    refreshVitals()
                    val profile = (dashboardState.value as? UiState.Success)?.data?.profile
                    runCatching {
                        coordinator.runAutomaticDetectionScan(
                            profile = profile,
                            notifyOnMorningReport = false,
                            phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday
                        )
                    }.getOrNull()?.enrichmentReport?.let { report ->
                        _enrichmentReport.value = report
                    }
                }
            }
        }
        // Sync UI feedback & vitals when NightSleepScannerService finalizes a sleep session on wake
        viewModelScope.launch {
            nightScannerStatus.collect { status ->
                val finalizedWake = status.lastFinalizedWakeMs
                if (finalizedWake != null && finalizedWake != lastObservedScannerWakeMs) {
                    lastObservedScannerWakeMs = finalizedWake
                    _scanStatusMessage.value = status.statusMessage
                    refreshVitals()
                }
            }
        }
        // React immediately when user toggles Bluetooth on/off on phone
        viewModelScope.launch {
            smartwatchBleManager.isBluetoothEnabledFlow.collect { enabled ->
                _permissions.value = _permissions.value.copy(isBluetoothEnabled = enabled)
            }
        }
        viewModelScope.launch {
            smartwatchBleManager.connectionState.collect { watchState ->
                when (watchState) {
                    is SmartwatchConnectionState.Connected -> {
                        _vitalsSnapshot.value = _vitalsSnapshot.value.copy(
                            liveWatchBpm = watchState.liveHeartRateBpm?.toLong()
                                ?: _vitalsSnapshot.value.liveWatchBpm,
                            liveWatchBatteryPercent = watchState.batteryPercent
                                ?: _vitalsSnapshot.value.liveWatchBatteryPercent,
                            liveWatchName = watchState.deviceName,
                            lastUpdatedMs = watchState.lastUpdatedMs
                        )
                        if (lastSyncedWatchAddress != watchState.address) {
                            lastSyncedWatchAddress = watchState.address
                            val docId = SmartwatchBleManager.sanitizeDeviceDocId(watchState.address)
                            repository.upsertConnectedDevice(
                                docId,
                                ConnectedDevice(
                                    userId = currentUserId,
                                    deviceName = watchState.deviceName.take(100),
                                    platformSource = DeviceSource.WEAR_OS.name,
                                    syncStatus = DeviceSyncStatus.CONNECTED.name,
                                    lastSyncedAtMs = System.currentTimeMillis()
                                )
                            )
                            val msg = if (watchState.connectionMode == WatchConnectionMode.BLUETOOTH_COMPANION) {
                                "${watchState.deviceName} connected (Companion + Health Connect)"
                            } else {
                                "${watchState.deviceName} connected"
                            }
                            _scanStatusMessage.value = msg
                            _smartwatchDialogFeedback.value = msg
                            refreshVitals()
                        }
                    }
                    is SmartwatchConnectionState.Disconnected,
                    is SmartwatchConnectionState.Error -> {
                        lastSyncedWatchAddress = null
                        _vitalsSnapshot.value = _vitalsSnapshot.value.copy(
                            liveWatchBpm = null,
                            liveWatchBatteryPercent = null,
                            liveWatchName = null
                        )
                        if (watchState is SmartwatchConnectionState.Error) {
                            _smartwatchDialogFeedback.value = watchState.message
                        }
                    }
                    is SmartwatchConnectionState.Connecting -> Unit
                }
            }
        }
    }

    fun refreshPermissionsAndDevices() {
        viewModelScope.launch {
            val nextPermissions = withContext(Dispatchers.IO) {
                DevicePermissionSnapshot(
                    hasUsageAccess = usageTracker.hasUsageAccessPermission(),
                    healthConnectAvailability = healthConnectManager.getAvailability(),
                    hasHealthConnectPermissions = healthConnectManager.hasAnySleepOrBiometricPermission(),
                    hasNotificationPermission = notificationPermissionChecker(),
                    hasActivityRecognition = stepSensorManager.hasActivityRecognitionPermission(),
                    hasStepSensorHardware = stepSensorManager.hasStepCounterSensor(),
                    hasRecordAudioPermission = aiCoachManager.hasRecordAudioPermission(),
                    isBluetoothSupported = smartwatchBleManager.isBluetoothSupported(),
                    isBluetoothEnabled = smartwatchBleManager.isBluetoothEnabled(),
                    hasBluetoothPermissions = smartwatchBleManager.hasScanAndConnectPermissions(),
                    isLocationEnabledForBleScan = smartwatchBleManager.isLocationEnabledForBleScan()
                )
            }
            if (_permissions.value != nextPermissions) {
                _permissions.value = nextPermissions
            }
            smartwatchBleManager.refreshWatchInventory()
            startStepSensorIfPermitted(nextPermissions.hasActivityRecognition && nextPermissions.hasStepSensorHardware)
            refreshVitals()
            refreshAppUsageAnalysis()
            val (datastoreOveruseEnabled, effectivelyEnabled, channelBlocked) = withContext(Dispatchers.IO) {
                val dsEnabled = runCatching {
                    pendingStore.getSnapshot().appOveruseAlertEnabled
                }.getOrDefault(pendingRestState.value.appOveruseAlertEnabled)
                val eff = onIsOveruseEffectivelyEnabled(dsEnabled)
                val blocked = nextPermissions.hasNotificationPermission && onIsOveruseChannelBlocked()
                Triple(dsEnabled, eff, blocked)
            }
            if (datastoreOveruseEnabled && (!effectivelyEnabled || channelBlocked)) {
                pendingStore.updateOveruseAlertSettings(enabled = false)
                onSetExplicitOveruseEnabled(false)
                onScheduleAppOveruseAlert(false)
                onSyncOveruseMonitorService(false)
                onStopOveruseVoice()
                onCancelOveruseNotification()
                _activeOverusePopup.value = null
                if (channelBlocked) {
                    _scanStatusMessage.value = "App overuse alerts turned off because notifications were disabled"
                }
            } else if (effectivelyEnabled && nextPermissions.hasUsageAccess && nextPermissions.hasNotificationPermission && !channelBlocked) {
                onSyncOveruseMonitorService(true)
            } else {
                onSyncOveruseMonitorService(false)
            }
            coordinator.syncDeviceStatuses(currentUserId)
            runAutomaticScanIfDue()
        }
    }

    private fun runAutomaticScanIfDue(force: Boolean = false) {
        if (isAutoScanning) return
        viewModelScope.launch {
            isAutoScanning = true
            try {
                val now = System.currentTimeMillis()
                val hasPendingWake = withContext(Dispatchers.IO) {
                    runCatching {
                        pendingStore.getSnapshot().observedWakeAtMs != null
                    }.getOrDefault(false)
                }
                if (!force && !hasPendingWake && (now - lastAutoScanMs) < 10_000L) {
                    return@launch
                }
                lastAutoScanMs = now
                val currentProfile = (dashboardState.value as? UiState.Success)?.data?.profile
                    ?: withContext(Dispatchers.IO) {
                        repository.getOrCreateProfile(initialDisplayName, initialEmail).getOrNull()
                    }
                val outcome = runCatching {
                    coordinator.runAutomaticDetectionScan(
                        profile = currentProfile,
                        notifyOnMorningReport = false,
                        phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday
                    )
                }.getOrNull()
                outcome?.enrichmentReport?.let { _enrichmentReport.value = it }
                if (outcome?.morningReportGenerated == true) {
                    _scanStatusMessage.value = outcome.statusSummary
                }
            } finally {
                isAutoScanning = false
            }
        }
    }

    fun refreshSmartwatchInventory() {
        refreshPermissionsAndDevices()
        smartwatchBleManager.refreshWatchInventory()
    }

    fun startSmartwatchScan() {
        refreshPermissionsAndDevices()
        _smartwatchDialogFeedback.value = null
        smartwatchBleManager.startScan()
    }

    fun stopSmartwatchScan() {
        smartwatchBleManager.stopScan()
    }

    fun connectBleSmartwatch(address: String, displayName: String) {
        _smartwatchDialogFeedback.value = null
        smartwatchBleManager.connect(address, displayName)
    }

    fun linkHealthConnectSmartwatch(watchLabel: String) {
        viewModelScope.launch {
            val cleanName = watchLabel.trim().take(100).ifBlank { "Smartwatch" }
            val hasHc = healthConnectManager.hasAnySleepOrBiometricPermission()
            val docId = SmartwatchBleManager.sanitizeDeviceDocId("hc_${cleanName.lowercase()}")
            repository.upsertConnectedDevice(
                docId,
                ConnectedDevice(
                    userId = currentUserId,
                    deviceName = cleanName,
                    platformSource = DeviceSource.WEAR_OS.name,
                    syncStatus = if (hasHc) DeviceSyncStatus.CONNECTED.name else DeviceSyncStatus.PERMISSION_NEEDED.name,
                    lastSyncedAtMs = if (hasHc) System.currentTimeMillis() else null
                )
            ).onSuccess {
                val msg = if (hasHc) {
                    "$cleanName linked — syncing watch data via Health Connect"
                } else {
                    "$cleanName saved — tap 'Grant Health Connect Watch Sync' below to pull sleep & HR"
                }
                _scanStatusMessage.value = msg
                _smartwatchDialogFeedback.value = msg
                if (hasHc) {
                    syncWatchHealthConnectNow()
                }
            }.onFailure { err ->
                _smartwatchDialogFeedback.value = safeDomainErrorMessage(err, "Failed to save smartwatch")
            }
        }
    }

    fun syncWatchHealthConnectNow() {
        viewModelScope.launch {
            _smartwatchDialogFeedback.value = "Syncing watch sleep, steps & heart rate..."
            refreshPermissionsAndDevices()
            val profile = (dashboardState.value as? UiState.Success)?.data?.profile
            val outcome = runCatching {
                coordinator.runAutomaticDetectionScan(
                    profile = profile,
                    notifyOnMorningReport = false,
                    phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday
                )
            }.getOrNull()
            outcome?.enrichmentReport?.let { _enrichmentReport.value = it }
            val (sleepResult, vitals, hasHcAccess) = withContext(Dispatchers.IO) {
                val sr = outcome?.enrichmentReport?.sleepReadResult
                    ?: healthConnectSleepRepository.readSleepSessions(lookbackDays = 7L)
                val v = healthConnectManager.readTodayVitals()
                val hasAccess = healthConnectManager.hasAnySleepOrBiometricPermission()
                Triple(sr, v, hasAccess)
            }
            _systemSleepResult.value = sleepResult
            if (vitals != null) {
                _vitalsSnapshot.value = _vitalsSnapshot.value.copy(
                    hcVitals = vitals,
                    isRefreshing = false,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
            val appsLabel = (vitals?.detectedWatchApps?.takeIf { it.isNotEmpty() }
                ?: (sleepResult as? HealthConnectSleepReadResult.Success)?.sourceApps?.takeIf { it.isNotEmpty() })
                ?.joinToString(", ")
            _smartwatchDialogFeedback.value = when {
                !hasHcAccess ->
                    "Grant Health Connect access below to import smartwatch data."
                appsLabel != null ->
                    "Synced with $appsLabel" + (vitals?.latestHeartRateBpm?.let { " • $it BPM" } ?: "") +
                        (vitals?.todaySteps?.let { " • $it steps" } ?: "")
                outcome != null -> outcome.statusSummary
                else -> "Watch sync complete"
            }
        }
    }

    fun setSmartwatchFeedback(message: String?) {
        _smartwatchDialogFeedback.value = message
    }

    fun disconnectSmartwatch(deviceId: String? = null) {
        viewModelScope.launch {
            val activeState = smartwatchConnectionState.value
            if (activeState is SmartwatchConnectionState.Connected ||
                activeState is SmartwatchConnectionState.Connecting
            ) {
                smartwatchBleManager.disconnect()
            }
            if (!deviceId.isNullOrBlank()) {
                repository.removeConnectedDevice(deviceId)
                _scanStatusMessage.value = "Smartwatch removed"
                _smartwatchDialogFeedback.value = "Smartwatch removed"
            } else if (activeState is SmartwatchConnectionState.Connected) {
                val docId = SmartwatchBleManager.sanitizeDeviceDocId(activeState.address)
                repository.upsertConnectedDevice(
                    docId,
                    ConnectedDevice(
                        userId = currentUserId,
                        deviceName = activeState.deviceName.take(100),
                        platformSource = DeviceSource.WEAR_OS.name,
                        syncStatus = DeviceSyncStatus.DISCONNECTED.name
                    )
                )
                _scanStatusMessage.value = "${activeState.deviceName} disconnected"
                _smartwatchDialogFeedback.value = "${activeState.deviceName} disconnected"
            }
        }
    }

    fun selectCoachMode(mode: CoachTaskMode) {
        _coachMode.value = mode
    }

    fun selectCoachLanguage(language: CoachLanguageMode) {
        _coachLanguage.value = language
    }

    fun selectLiveVoiceSpeedMode(mode: LiveVoiceSpeedMode) {
        if (_liveVoiceSpeedMode.value == mode) return
        _liveVoiceSpeedMode.value = mode
        if (_liveVoiceState.value is LiveVoiceState.Active) {
            startLiveVoice()
        }
    }

    fun selectLiveVoiceGender(gender: LiveVoiceGender) {
        if (_liveVoiceProfile.value.gender == gender) return
        selectLiveVoiceProfile(LiveAiVoiceProfile.defaultForGender(gender))
    }

    fun selectLiveVoiceProfile(profile: LiveAiVoiceProfile) {
        if (_liveVoiceProfile.value == profile) return
        _liveVoiceProfile.value = profile
        aiCoachManager.saveVoiceProfile(profile)
        if (_liveVoiceState.value is LiveVoiceState.Active) {
            startLiveVoice()
        }
    }

    fun requestOpenLiveVoice() {
        _openLiveVoiceRequested.value = true
    }

    fun consumeOpenLiveVoiceRequest() {
        _openLiveVoiceRequested.value = false
    }

    fun warmUpAiServices() {
        aiCoachManager.warmUpAiBackend()
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun stopChatGeneration() {
        activeChatTurnId++
        chatJob?.cancel()
        _isChatGenerating.value = false
        _chatMessages.value = _chatMessages.value
            .filterNot { it.isStreaming && it.text.isBlank() }
            .map { if (it.isStreaming) it.copy(isStreaming = false) else it }
    }

    fun retryLastCoachMessage() {
        val retryPrompt = lastPromptForRetry ?: return
        _chatError.value = null
        if (_isChatGenerating.value) {
            stopChatGeneration()
        }
        sendCoachMessage(retryPrompt)
    }

    fun clearChatHistory() {
        activeChatTurnId++
        chatJob?.cancel()
        lastPromptForRetry = null
        _isChatGenerating.value = false
        _chatError.value = null
        val welcome = when (_coachLanguage.value) {
            CoachLanguageMode.MALAYALAM ->
                "പുതിയ സംഭാഷണം തുടങ്ങി. ആരോഗ്യത്തെക്കുറിച്ചോ മറ്റേത് വിഷയത്തെക്കുറിച്ചോ എന്താണ് ചോദിക്കാനുള്ളത്?"
            CoachLanguageMode.ENGLISH ->
                "Fresh conversation started. Ask me anything — general questions, tech, life, body health, or sleep!"
            CoachLanguageMode.BILINGUAL_AUTO ->
                "Fresh conversation started. Ask anything (health or any topic) in English or Malayalam (ഇംഗ്ലീഷിലോ മലയാളത്തിലോ ചോദിക്കാം)."
        }
        _chatMessages.value = listOf(
            CoachChatMessage(
                role = ChatRole.MODEL,
                text = welcome,
                isWelcome = true
            )
        )
    }

    fun sendCoachMessage(rawPrompt: String) {
        val trimmed = OrviAiCoachManager.sanitizePromptInput(rawPrompt)
        if (trimmed.isEmpty() || _isChatGenerating.value) return
        lastPromptForRetry = trimmed

        val priorHistory = _chatMessages.value
        val lastIsDuplicateRetryUser = priorHistory.lastOrNull()?.let {
            it.role == ChatRole.USER && it.text == trimmed
        } == true
        val userMsg = CoachChatMessage(role = ChatRole.USER, text = trimmed)
        val assistantMsgId = java.util.UUID.randomUUID().toString()
        val selectedMode = _coachMode.value
        val selectedLanguage = _coachLanguage.value
        val placeholderAssistant = CoachChatMessage(
            id = assistantMsgId,
            role = ChatRole.MODEL,
            text = "",
            modelTag = "${selectedMode.label} • ${selectedLanguage.shortBadge}",
            isStreaming = true
        )

        _chatError.value = null
        _isChatGenerating.value = true
        _chatMessages.value = if (lastIsDuplicateRetryUser) {
            priorHistory + placeholderAssistant
        } else {
            priorHistory + userMsg + placeholderAssistant
        }

        val turnId = ++activeChatTurnId
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            val bundle = (dashboardState.value as? UiState.Success)?.data
            val preamble = aiCoachManager.buildUserContextPreamble(
                profile = bundle?.profile,
                sessions = bundle?.sessions.orEmpty(),
                recoveryRecords = bundle?.recoveryRecords.orEmpty(),
                vitals = _vitalsSnapshot.value
            )
            val buffer = StringBuilder()
            val sourcesMap = linkedMapOf<String, com.example.ai.CoachWebSource>()
            try {
                aiCoachManager.streamChatTurn(
                    mode = selectedMode,
                    languageMode = selectedLanguage,
                    historyMessages = priorHistory,
                    userPrompt = trimmed,
                    contextPreamble = preamble
                ).collect { chunk ->
                    if (chunk.text.isNotEmpty()) {
                        buffer.append(chunk.text)
                    }
                    chunk.sources.forEach { src ->
                        sourcesMap.putIfAbsent(src.uri, src)
                    }
                    val currentText = buffer.toString()
                    val currentSources = sourcesMap.values.toList()
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = currentText, sources = currentSources)
                        } else {
                            msg
                        }
                    }
                }
                val finalText = buffer.toString().trim()
                val finalSources = sourcesMap.values.toList()
                if (finalText.isEmpty()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId }
                    if (activeChatTurnId == turnId) {
                        _chatError.value = "ZORA AI returned an empty response. Tap Retry to try again."
                    }
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = finalText, sources = finalSources, isStreaming = false)
                        } else {
                            msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                    .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                if (activeChatTurnId == turnId) {
                    _chatError.value = OrviAiCoachManager.mapFriendlyCoachError(e, isVoice = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                    .map { if (it.id == assistantMsgId) it.copy(isStreaming = false) else it }
                if (activeChatTurnId == turnId) {
                    _chatError.value = OrviAiCoachManager.mapFriendlyCoachError(e, isVoice = false)
                }
            } finally {
                if (activeChatTurnId == turnId) {
                    _isChatGenerating.value = false
                }
            }
        }
    }

    fun startLiveVoice() {
        liveVoiceJob?.cancel()
        liveVoiceJob = viewModelScope.launch {
            _liveVoiceState.value = LiveVoiceState.Connecting
            try {
                val bundle = (dashboardState.value as? UiState.Success)?.data
                val contextSummary = aiCoachManager.buildCompactVoiceContext(
                    profile = bundle?.profile,
                    sessions = bundle?.sessions.orEmpty(),
                    recoveryRecords = bundle?.recoveryRecords.orEmpty(),
                    vitals = _vitalsSnapshot.value
                )
                val selectedProfile = _liveVoiceProfile.value
                val (activeModel, isGrounded) = aiCoachManager.startLiveVoiceConversation(
                    languageMode = _coachLanguage.value,
                    speedMode = _liveVoiceSpeedMode.value,
                    voiceProfile = selectedProfile,
                    contextSummary = contextSummary
                )
                _liveVoiceState.value = LiveVoiceState.Active(
                    startedAtMs = System.currentTimeMillis(),
                    hasAudioPermission = true,
                    activeModelName = activeModel,
                    isSearchGrounded = isGrounded,
                    voiceProfile = selectedProfile
                )
            } catch (e: CancellationException) {
                _liveVoiceState.value = LiveVoiceState.Idle
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live voice connection timed out", e)
                _liveVoiceState.value = LiveVoiceState.Error(OrviAiCoachManager.mapFriendlyCoachError(e, isVoice = true))
            } catch (e: Exception) {
                Log.e(TAG, "Live voice session failed", e)
                _liveVoiceState.value = LiveVoiceState.Error(OrviAiCoachManager.mapFriendlyCoachError(e, isVoice = true))
            }
        }
    }

    fun sendLiveVoicePrompt(prompt: String) {
        val cleanPrompt = OrviAiCoachManager.sanitizePromptInput(prompt)
        if (cleanPrompt.isEmpty()) return
        viewModelScope.launch {
            try {
                aiCoachManager.sendLiveTextPrompt(cleanPrompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to send live voice prompt", e)
                _liveVoiceState.value = LiveVoiceState.Error(OrviAiCoachManager.mapFriendlyCoachError(e, isVoice = true))
            }
        }
    }

    fun flushLiveVoiceTurn() {
        viewModelScope.launch {
            runCatching {
                aiCoachManager.flushUserVoiceTurn()
            }
        }
    }

    fun stopLiveVoice() {
        liveVoiceJob?.cancel()
        liveVoiceJob = null
        viewModelScope.launch {
            aiCoachManager.stopLiveVoiceConversation()
            _liveVoiceState.value = LiveVoiceState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        smartwatchBleManager.close()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            aiCoachManager.stopLiveVoiceConversation()
        }
    }

    private fun startStepSensorIfPermitted(canCollect: Boolean) {
        if (!canCollect) {
            stepSensorJob?.cancel()
            stepSensorJob = null
            return
        }
        if (stepSensorJob?.isActive == true) return
        stepSensorJob = viewModelScope.launch {
            stepSensorManager.observeRawStepCounter().collect { rawCount ->
                val todayKey = SleepCalculator.dateKeyForEpoch(System.currentTimeMillis())
                val todaySteps = pendingStore.computeTodaySensorSteps(rawCount, todayKey)
                _vitalsSnapshot.value = _vitalsSnapshot.value.copy(
                    phoneSensorStepsToday = todaySteps,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun refreshVitals() {
        viewModelScope.launch {
            _vitalsSnapshot.value = _vitalsSnapshot.value.copy(isRefreshing = true)
            try {
                val bundle = (dashboardState.value as? UiState.Success)?.data
                val pending = pendingRestState.value
                val (winStart, winEnd) = SleepCalculator.resolveSleepWindowBounds(
                    session = bundle?.sessions?.firstOrNull(),
                    nightWindowStartMinutes = bundle?.profile?.nightWindowStartMinutes ?: pending.nightWindowStartMinutes,
                    nightWindowEndMinutes = bundle?.profile?.nightWindowEndMinutes ?: pending.nightWindowEndMinutes
                )
                val (sleepResult, summary, sleepWindowHr) = withContext(Dispatchers.IO) {
                    val sr = healthConnectSleepRepository.readSleepSessions(lookbackDays = 7L)
                    val s = healthConnectManager.readTodayVitals()
                    val hr = healthConnectManager.readHeartRateInWindow(winStart, winEnd)
                        .ifEmpty {
                            s?.heartRateSamples
                                ?.filter { it.timestampMs in winStart..winEnd }
                                .orEmpty()
                        }
                    Triple(sr, s, hr)
                }
                _systemSleepResult.value = sleepResult
                _vitalsSnapshot.value = _vitalsSnapshot.value.copy(
                    hcVitals = summary,
                    latestSleepHeartRateSamples = sleepWindowHr,
                    isRefreshing = false,
                    lastUpdatedMs = System.currentTimeMillis()
                )
                if (_enrichmentReport.value == null) {
                    val report = runCatching {
                        coordinator.refreshHistoricalSleepAndHrvEnrichment(
                            userId = currentUserId,
                            profile = bundle?.profile,
                            phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday
                        )
                    }.getOrNull()
                    if (report != null) {
                        _enrichmentReport.value = report
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to read vitals from Health Connect", e)
                _vitalsSnapshot.value = _vitalsSnapshot.value.copy(isRefreshing = false)
            }
        }
    }

    fun refreshSleepEnrichment(
        lookbackDays: Long = HealthConnectSleepEnrichmentService.DEFAULT_LOOKBACK_DAYS,
        userInitiated: Boolean = true
    ) {
        viewModelScope.launch {
            if (userInitiated) _isScanning.value = true
            try {
                val bundle = (dashboardState.value as? UiState.Success)?.data
                val report = coordinator.refreshHistoricalSleepAndHrvEnrichment(
                    userId = currentUserId,
                    profile = bundle?.profile,
                    phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday,
                    lookbackDays = lookbackDays
                )
                _enrichmentReport.value = report
                _systemSleepResult.value = report.sleepReadResult
                if (userInitiated) {
                    _scanStatusMessage.value = when {
                        !report.hasSleepPermission && !report.hasHrvPermission ->
                            "Grant Health Connect Sleep & HRV permissions to enrich daily analysis."
                        report.dailyAnalyses.isEmpty() ->
                            "No historical sleep stages or HRV records found in the past ${report.lookbackDays} days."
                        else ->
                            "Enriched ${report.dailyAnalyses.size} nights (${report.retrievedStageSegmentsCount} stages, ${report.retrievedHrvSamplesCount} HRV samples)."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to enrich sleep analysis from Health Connect", e)
                if (userInitiated) {
                    _scanStatusMessage.value = safeDomainErrorMessage(e, "Unable to sync Health Connect stages & HRV")
                }
            } finally {
                if (userInitiated) _isScanning.value = false
            }
        }
    }

    fun loadHeartRateForSleepWindow(startMs: Long, endMs: Long) {
        if (endMs <= startMs) {
            _selectedSessionHeartRateSamples.value = emptyList()
            return
        }
        viewModelScope.launch {
            val windowSamples = withContext(Dispatchers.IO) {
                healthConnectManager.readHeartRateInWindow(startMs, endMs)
            }
            _selectedSessionHeartRateSamples.value = windowSamples.ifEmpty {
                _vitalsSnapshot.value.hcVitals?.heartRateSamples
                    ?.filter { it.timestampMs in startMs..endMs }
                    .orEmpty()
            }
        }
    }

    fun updateDailyStepGoal(goal: Long) {
        viewModelScope.launch {
            pendingStore.setDailyStepGoal(goal)
            _scanStatusMessage.value = "Daily step goal set to ${goal.coerceIn(2000L, 30000L)}"
        }
    }

    fun runAutomaticScan(onComplete: (DetectionSyncOutcome) -> Unit = {}) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                refreshPermissionsAndDevices()
                lastAutoScanMs = System.currentTimeMillis()
                val currentProfile = (dashboardState.value as? UiState.Success)?.data?.profile
                val outcome = coordinator.runAutomaticDetectionScan(
                    profile = currentProfile,
                    notifyOnMorningReport = false,
                    phoneTodaySteps = _vitalsSnapshot.value.phoneSensorStepsToday
                )
                outcome.enrichmentReport?.let { _enrichmentReport.value = it }
                refreshVitals()
                _scanStatusMessage.value = outcome.statusSummary
                onComplete(outcome)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Automatic detection scan error: ${e.javaClass.simpleName}")
                _scanStatusMessage.value = safeDomainErrorMessage(e, "Unable to complete scan")
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun clearScanMessage() {
        _scanStatusMessage.value = null
    }

    fun startNightSleepScanner() {
        val thresholdMin = pendingRestState.value.minScreenOffMinutes.coerceIn(30L, 360L)
        val thresholdLabel = if (thresholdMin % 60L == 0L) {
            "${thresholdMin / 60L}h"
        } else {
            SleepCalculator.formatDuration(thresholdMin)
        }
        val windowStartLabel = SleepCalculator.formatMinutesOfDay(
            ((pendingRestState.value.nightWindowStartMinutes % 1440L) + 1440L) % 1440L
        )
        val started = onStartNightScanner()
        _scanStatusMessage.value = if (started) {
            "Night Sleep Scanner started — monitors $windowStartLabel+ screen-off ($thresholdLabel threshold) until phone wakes"
        } else {
            "Unable to start foreground scanner right now; background monitoring remains active"
        }
    }

    fun stopNightSleepScanner() {
        onStopNightScanner()
        _scanStatusMessage.value = "Night Sleep Scanner paused"
    }

    fun updateMinScreenOffMinutes(minutes: Long) {
        val safeMinutes = minutes.coerceIn(30L, 360L)
        val label = if (safeMinutes % 60L == 0L) {
            "${safeMinutes / 60L} hour(s)"
        } else {
            SleepCalculator.formatDuration(safeMinutes)
        }
        val windowStartLabel = SleepCalculator.formatMinutesOfDay(
            ((pendingRestState.value.nightWindowStartMinutes % 1440L) + 1440L) % 1440L
        )
        viewModelScope.launch {
            pendingStore.setMinScreenOffMinutes(safeMinutes)
            _scanStatusMessage.value = "Night Sleep Control threshold set to $label after $windowStartLabel"
        }
    }

    fun saveSleepControlSettings(
        nightWindowStartMinutes: Long,
        nightWindowEndMinutes: Long,
        minScreenOffMinutes: Long,
        monitoringEnabled: Boolean,
        preSleepReminderEnabled: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val safeStart = ((nightWindowStartMinutes % 1440L) + 1440L) % 1440L
            val safeEnd = ((nightWindowEndMinutes % 1440L) + 1440L) % 1440L
            val safeDuration = minScreenOffMinutes.coerceIn(30L, 360L)

            pendingStore.updateSleepControlSettings(
                nightWindowStartMinutes = safeStart,
                nightWindowEndMinutes = safeEnd,
                minScreenOffMinutes = safeDuration,
                monitoringEnabled = monitoringEnabled,
                preSleepReminderEnabled = preSleepReminderEnabled
            )
            repository.updateProfileFields(
                mapOf(
                    "nightWindowStartMinutes" to safeStart,
                    "nightWindowEndMinutes" to safeEnd,
                    "bedtimeReminderEnabled" to preSleepReminderEnabled
                )
            )
            onScheduleSleepWindowReminder(safeStart, preSleepReminderEnabled)
            if (!monitoringEnabled && nightScannerStatus.value.isRunning) {
                onStopNightScanner()
            }
            val startLabel = SleepCalculator.formatMinutesOfDay(safeStart)
            val durationLabel = SleepCalculator.formatDuration(safeDuration)
            val reminderAtLabel = SleepCalculator.formatMinutesOfDay(((safeStart - 30L) % 1440L + 1440L) % 1440L)
            _scanStatusMessage.value = if (monitoringEnabled) {
                if (preSleepReminderEnabled) {
                    "Sleep settings saved: $startLabel window ($reminderAtLabel reminder) • $durationLabel inactivity"
                } else {
                    "Sleep settings saved: $startLabel window • $durationLabel inactivity"
                }
            } else {
                "Sleep settings saved ($startLabel • $durationLabel) with auto monitoring paused"
            }
            onDone()
        }
    }

    fun updateSmartAlarmSettings(
        enabled: Boolean,
        targetMinutes: Long = pendingRestState.value.smartAlarmTargetMinutes,
        showFeedback: Boolean = true
    ) {
        viewModelScope.launch {
            val safeTarget = SmartAlarmCalculator.wrapMinuteOfDay(targetMinutes)
            pendingStore.setSmartAlarmSettings(enabled = enabled, targetMinutes = safeTarget)

            val bundle = (dashboardState.value as? UiState.Success)?.data
            val enrichment = _enrichmentReport.value?.dailyAnalyses?.firstOrNull()
            val recommendation = SmartAlarmCalculator.resolveFromUserData(
                setAlarmMinutes = safeTarget,
                enabled = enabled,
                profile = bundle?.profile,
                latestSession = bundle?.sessions?.firstOrNull(),
                latestRecovery = bundle?.recoveryRecords?.firstOrNull(),
                enrichmentAnalysis = enrichment
            )
            onScheduleSmartAlarm(recommendation.suggestedWakeMinutes, enabled)
            if (showFeedback) {
                _scanStatusMessage.value = if (enabled) {
                    "Smart Alarm set for ${recommendation.suggestedWakeLabel} (${recommendation.offsetLabel} in ${recommendation.windowSpanLabel})"
                } else {
                    "Smart Alarm paused (target ${recommendation.setAlarmLabel})"
                }
            }
        }
    }

    fun completeOnboarding(
        displayName: String,
        age: Long?,
        preferredBedtimeMinutes: Long,
        preferredWakeMinutes: Long,
        sleepGoalMinutes: Long,
        activityLevel: ActivityLevel,
        morningReportNotifEnabled: Boolean,
        bedtimeReminderEnabled: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(80).ifBlank { "Sleeper" },
                "preferredBedtimeMinutes" to preferredBedtimeMinutes.coerceIn(0L, 1439L),
                "preferredWakeMinutes" to preferredWakeMinutes.coerceIn(0L, 1439L),
                "sleepGoalMinutes" to sleepGoalMinutes.coerceIn(240L, 720L),
                "activityLevel" to activityLevel.name,
                "morningReportNotifEnabled" to morningReportNotifEnabled,
                "bedtimeReminderEnabled" to bedtimeReminderEnabled,
                "usageAccessEnabled" to usageTracker.hasUsageAccessPermission(),
                "healthConnectEnabled" to healthConnectManager.hasAnySleepOrBiometricPermission(),
                "onboardingCompleted" to true
            )
            if (age != null && age in 13L..120L) {
                updates["age"] = age
            }
            repository.updateProfileFields(updates)
            pendingStore.setPreSleepReminderEnabled(bedtimeReminderEnabled)
            sleepGoalPreferencesStore.saveSleepGoalPreferences(
                targetDurationMinutes = sleepGoalMinutes,
                targetBedtimeMinutes = preferredBedtimeMinutes
            )
            onScheduleMorningSummary((preferredWakeMinutes + 15L) % 1440L, morningReportNotifEnabled)
            val windowStartMin = (dashboardState.value as? UiState.Success)?.data?.profile?.nightWindowStartMinutes
                ?: pendingRestState.value.nightWindowStartMinutes
            onScheduleSleepWindowReminder(windowStartMin, bedtimeReminderEnabled)
            coordinator.syncDeviceStatuses(currentUserId)
            recalculateCompletedSessionsAndRecovery(
                goalOverrideMinutes = sleepGoalMinutes.coerceIn(240L, 720L),
                bedtimeOverrideMinutes = preferredBedtimeMinutes.coerceIn(0L, 1439L)
            )
            onDone()
        }
    }

    fun confirmOrEditSleepSession(
        session: SleepSession,
        confirmedStartMs: Long,
        confirmedWakeMs: Long,
        notes: String?
    ) {
        viewModelScope.launch {
            val bundle = (dashboardState.value as? UiState.Success)?.data
            val profile = bundle?.profile
            val safeEnd = maxOf(confirmedWakeMs, confirmedStartMs + 60_000L)
            val restMinutes = ((safeEnd - confirmedStartMs) / 60_000L).coerceIn(1L, 1440L)
            val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(confirmedStartMs, safeEnd)
            val consistency = SleepCalculator.computeConsistencyScore(
                confirmedStartMs,
                profile?.preferredBedtimeMinutes ?: (22L * 60L + 45L),
                bundle?.sessions?.filterNot { it.id == session.id }.orEmpty()
            )
            val durationForScore = session.actualSleepMinutes ?: restMinutes
            val score = SleepCalculator.computeSleepScore(
                durationMinutes = durationForScore,
                goalMinutes = profile?.sleepGoalMinutes ?: 480L,
                consistencyScore = consistency,
                efficiencyPercent = session.sleepEfficiencyPercent,
                deepMinutes = session.deepMinutes,
                remMinutes = session.remMinutes,
                lightMinutes = session.lightMinutes
            )

            val updated = session.copy(
                sessionDateKey = dateKey,
                confirmedRestStartMs = confirmedStartMs,
                confirmedWakeMs = safeEnd,
                totalRestMinutes = restMinutes,
                sleepScore = score,
                sleepConsistencyScore = consistency,
                detectionSource = if (session.hasVerifiedSleepDuration) session.detectionSource else DetectionSource.MANUAL_CONFIRMATION.name,
                confidenceLevel = ConfidenceLevel.HIGH.name,
                sessionStatus = SessionStatus.COMPLETED.name,
                notes = notes?.take(500)?.ifBlank { null }
            )
            val docId = session.id.ifBlank { "session_$dateKey" }
            repository.saveSleepSession(docId, updated)
                .onSuccess {
                    val rec = RecoveryCalculator.computeRecovery(
                        userId = currentUserId,
                        dateKey = dateKey,
                        latestSession = updated.copy(id = docId),
                        profile = profile,
                        hrvRmssdMs = bundle?.recoveryRecords?.firstOrNull { it.measurementDateKey == dateKey }?.hrvRmssdMs,
                        restingHeartRateBpm = bundle?.recoveryRecords?.firstOrNull { it.measurementDateKey == dateKey }?.restingHeartRateBpm,
                        respiratoryRateBrpm = bundle?.recoveryRecords?.firstOrNull { it.measurementDateKey == dateKey }?.respiratoryRateBrpm,
                        stepsCount = bundle?.recoveryRecords?.firstOrNull { it.measurementDateKey == dateKey }?.stepsCount
                    )
                    repository.saveRecoveryRecord("rec_$dateKey", rec)

                    val mot = MotivationEngine.selectMorningMotivation(
                        userId = currentUserId,
                        dateKey = dateKey,
                        session = updated.copy(id = docId),
                        recovery = rec,
                        streakCount = profile?.streakCount ?: 1L,
                        recentMessageIds = bundle?.motivationHistory?.map { it.messageId }.orEmpty()
                    )
                    repository.recordMotivationEntry("mot_$dateKey", mot)
                    _scanStatusMessage.value = "Sleep session confirmed (${SleepCalculator.formatDuration(restMinutes)})"
                }
                .onFailure {
                    _scanStatusMessage.value = safeDomainErrorMessage(it, "Failed to save changes. Please retry.")
                }
        }
    }

    fun logManualRestSession(
        startMs: Long,
        wakeMs: Long,
        notes: String?
    ) {
        viewModelScope.launch {
            val bundle = (dashboardState.value as? UiState.Success)?.data
            val profile = bundle?.profile
            val safeEnd = maxOf(wakeMs, startMs + 60_000L)
            val restMinutes = ((safeEnd - startMs) / 60_000L).coerceIn(1L, 1440L)
            val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(startMs, safeEnd)
            val sessionId = "session_$dateKey"
            val effectiveGoalMin = profile?.sleepGoalMinutes
                ?: sleepGoalPreferences.value.targetSleepDurationMinutes.takeIf { it in 240L..720L }
                ?: 480L
            val effectiveBedtimeMin = profile?.preferredBedtimeMinutes
                ?: sleepGoalPreferences.value.targetBedtimeMinutes.takeIf { it in 0L..1439L }
                ?: (22L * 60L + 45L)
            val consistency = SleepCalculator.computeConsistencyScore(
                startMs,
                effectiveBedtimeMin,
                bundle?.sessions?.filterNot { it.id == sessionId }.orEmpty()
            )
            val score = SleepCalculator.computeSleepScore(
                durationMinutes = restMinutes,
                goalMinutes = effectiveGoalMin,
                consistencyScore = consistency,
                efficiencyPercent = null,
                deepMinutes = null,
                remMinutes = null,
                lightMinutes = null
            )
            val session = SleepSession(
                userId = currentUserId,
                sessionDateKey = dateKey,
                lastActivityAtMs = startMs,
                estimatedRestStartMs = startMs,
                confirmedRestStartMs = startMs,
                estimatedWakeMs = safeEnd,
                confirmedWakeMs = safeEnd,
                totalRestMinutes = restMinutes,
                sleepScore = score,
                sleepConsistencyScore = consistency,
                detectionSource = DetectionSource.MANUAL_CONFIRMATION.name,
                confidenceLevel = ConfidenceLevel.HIGH.name,
                sessionStatus = SessionStatus.COMPLETED.name,
                notes = notes?.take(500)?.ifBlank { null }
            )
            repository.saveSleepSession(sessionId, session)
                .onSuccess {
                    val existingRec = bundle?.recoveryRecords?.firstOrNull { it.measurementDateKey == dateKey }
                    val todayKey = SleepCalculator.dateKeyForEpoch(System.currentTimeMillis())
                    val vitals = _vitalsSnapshot.value
                    val hrv = existingRec?.hrvRmssdMs
                    val rhr = existingRec?.restingHeartRateBpm
                        ?: vitals.hcVitals?.restingHeartRateBpm?.takeIf { dateKey == todayKey }
                    val resp = existingRec?.respiratoryRateBrpm
                    val steps = existingRec?.stepsCount
                        ?: vitals.effectiveStepsToday.takeIf { dateKey == todayKey }
                    val effectiveProfile = (profile ?: UserProfile(userId = currentUserId)).copy(
                        sleepGoalMinutes = effectiveGoalMin,
                        preferredBedtimeMinutes = effectiveBedtimeMin
                    )
                    val rec = RecoveryCalculator.computeRecovery(
                        userId = currentUserId,
                        dateKey = dateKey,
                        latestSession = session.copy(id = sessionId),
                        profile = effectiveProfile,
                        hrvRmssdMs = hrv,
                        restingHeartRateBpm = rhr,
                        respiratoryRateBrpm = resp,
                        stepsCount = steps
                    )
                    repository.saveRecoveryRecord("rec_$dateKey", rec)
                    val mot = MotivationEngine.selectMorningMotivation(
                        userId = currentUserId,
                        dateKey = dateKey,
                        session = session.copy(id = sessionId),
                        recovery = rec,
                        streakCount = profile?.streakCount ?: 1L,
                        recentMessageIds = bundle?.motivationHistory?.map { it.messageId }.orEmpty()
                    )
                    repository.recordMotivationEntry("mot_$dateKey", mot)
                    _scanStatusMessage.value = "Rest session saved for ${SleepCalculator.formatShortDate(dateKey)} (Score $score)"
                }
        }
    }

    fun deleteSleepSession(sessionId: String) {
        viewModelScope.launch {
            val bundle = (dashboardState.value as? UiState.Success)?.data
            val deletedSession = bundle?.sessions?.firstOrNull { it.id == sessionId }
            repository.deleteSleepSession(sessionId)
                .onSuccess {
                    if (deletedSession != null) {
                        val dateKey = deletedSession.sessionDateKey
                        val remainingForDate = bundle.sessions
                            .filter {
                                it.id != sessionId &&
                                    it.sessionDateKey == dateKey &&
                                    SessionStatus.fromRaw(it.sessionStatus) == SessionStatus.COMPLETED
                            }
                        val existingRec = bundle.recoveryRecords.firstOrNull {
                            it.measurementDateKey == dateKey || it.sleepSessionId == sessionId
                        }
                        val recDocId = existingRec?.id?.ifBlank { "rec_$dateKey" } ?: "rec_$dateKey"
                        val nextSession = remainingForDate.maxByOrNull { it.totalRestMinutes }
                        if (nextSession != null) {
                            val recomputedRec = RecoveryCalculator.computeRecovery(
                                userId = currentUserId,
                                dateKey = dateKey,
                                latestSession = nextSession,
                                profile = bundle.profile,
                                hrvRmssdMs = existingRec?.hrvRmssdMs,
                                restingHeartRateBpm = existingRec?.restingHeartRateBpm,
                                respiratoryRateBrpm = existingRec?.respiratoryRateBrpm,
                                stepsCount = existingRec?.stepsCount
                            )
                            repository.saveRecoveryRecord(recDocId, recomputedRec)
                        } else if (existingRec != null) {
                            if (existingRec.hrvRmssdMs != null || existingRec.restingHeartRateBpm != null) {
                                val recomputedRec = RecoveryCalculator.computeRecovery(
                                    userId = currentUserId,
                                    dateKey = dateKey,
                                    latestSession = null,
                                    profile = bundle.profile,
                                    hrvRmssdMs = existingRec.hrvRmssdMs,
                                    restingHeartRateBpm = existingRec.restingHeartRateBpm,
                                    respiratoryRateBrpm = existingRec.respiratoryRateBrpm,
                                    stepsCount = existingRec.stepsCount
                                )
                                repository.saveRecoveryRecord(recDocId, recomputedRec)
                            } else {
                                repository.deleteRecoveryRecord(recDocId)
                            }
                        }
                    }
                    _scanStatusMessage.value = "Sleep session removed"
                }
                .onFailure { _scanStatusMessage.value = "Unable to delete session" }
        }
    }

    fun saveMorningSleepJournalNote(targetSessionId: String?, noteText: String) {
        val cleanNote = noteText.trim().take(500).ifBlank { return }
        val bundle = (dashboardState.value as? UiState.Success)?.data
        val target = targetSessionId?.let { id ->
            bundle?.sessions?.firstOrNull { it.id == id }
        } ?: bundle?.sessions?.firstOrNull()

        if (target == null) {
            val nowMs = System.currentTimeMillis()
            val defaultStartMs = nowMs - 7L * 3600_000L
            logManualRestSession(startMs = defaultStartMs, wakeMs = nowMs, notes = cleanNote)
            _scanStatusMessage.value = "Morning sleep & dream journal saved!"
            return
        }

        viewModelScope.launch {
            val docId = target.id.ifBlank { "session_${target.sessionDateKey}" }
            val updated = target.copy(notes = cleanNote)
            repository.saveSleepSession(docId, updated)
                .onSuccess {
                    _scanStatusMessage.value = "Morning sleep & dream note saved!"
                }
                .onFailure {
                    _scanStatusMessage.value = safeDomainErrorMessage(it, "Unable to save journal note right now.")
                }
        }
    }

    fun saveSleepGoalPreferences(
        targetDurationMinutes: Long,
        targetBedtimeMinutes: Long
    ) {
        viewModelScope.launch {
            val safeDuration = targetDurationMinutes.coerceIn(
                SleepGoalPreferences.MIN_DURATION_MINUTES,
                SleepGoalPreferences.MAX_DURATION_MINUTES
            )
            val safeBedtime = ((targetBedtimeMinutes % 1440L) + 1440L) % 1440L
            val suggestedWake = ((safeBedtime + safeDuration) % 1440L + 1440L) % 1440L

            sleepGoalPreferencesStore.saveSleepGoalPreferences(
                targetDurationMinutes = safeDuration,
                targetBedtimeMinutes = safeBedtime
            )
            repository.updateProfileFields(
                mapOf(
                    "sleepGoalMinutes" to safeDuration,
                    "preferredBedtimeMinutes" to safeBedtime,
                    "preferredWakeMinutes" to suggestedWake
                )
            )
            val morningEnabled =
                (dashboardState.value as? UiState.Success)?.data?.profile?.morningReportNotifEnabled != false
            onScheduleMorningSummary((suggestedWake + 15L) % 1440L, morningEnabled)
            recalculateCompletedSessionsAndRecovery(
                goalOverrideMinutes = safeDuration,
                bedtimeOverrideMinutes = safeBedtime
            )
            _scanStatusMessage.value =
                "Sleep goal (${SleepCalculator.formatDuration(safeDuration)}) & bedtime (${SleepCalculator.formatMinutesOfDay(safeBedtime)}) saved"
        }
    }

    fun updateGoalsAndWindow(
        sleepGoalMinutes: Long,
        preferredBedtimeMinutes: Long,
        preferredWakeMinutes: Long,
        nightWindowStartMinutes: Long,
        nightWindowEndMinutes: Long
    ) {
        viewModelScope.launch {
            val safeGoal = sleepGoalMinutes.coerceIn(240L, 720L)
            val safeBed = ((preferredBedtimeMinutes % 1440L) + 1440L) % 1440L
            val safeWake = preferredWakeMinutes.coerceIn(0L, 1439L)
            val safeStart = ((nightWindowStartMinutes % 1440L) + 1440L) % 1440L
            val safeEnd = ((nightWindowEndMinutes % 1440L) + 1440L) % 1440L
            val currentPending = pendingRestState.value
            sleepGoalPreferencesStore.saveSleepGoalPreferences(
                targetDurationMinutes = safeGoal,
                targetBedtimeMinutes = safeBed
            )
            pendingStore.updateSleepControlSettings(
                nightWindowStartMinutes = safeStart,
                nightWindowEndMinutes = safeEnd,
                minScreenOffMinutes = currentPending.minScreenOffMinutes.coerceIn(30L, 360L),
                monitoringEnabled = currentPending.monitoringEnabled
            )
            repository.updateProfileFields(
                mapOf(
                    "sleepGoalMinutes" to safeGoal,
                    "preferredBedtimeMinutes" to safeBed,
                    "preferredWakeMinutes" to safeWake,
                    "nightWindowStartMinutes" to safeStart,
                    "nightWindowEndMinutes" to safeEnd
                )
            )
            val morningEnabled =
                (dashboardState.value as? UiState.Success)?.data?.profile?.morningReportNotifEnabled != false
            val bedtimeEnabled =
                (dashboardState.value as? UiState.Success)?.data?.profile?.bedtimeReminderEnabled
                    ?: currentPending.preSleepReminderEnabled
            onScheduleMorningSummary((safeWake + 15L) % 1440L, morningEnabled)
            onScheduleSleepWindowReminder(safeStart, bedtimeEnabled)
            recalculateCompletedSessionsAndRecovery(
                goalOverrideMinutes = safeGoal,
                bedtimeOverrideMinutes = safeBed
            )
            _scanStatusMessage.value = "Sleep goals updated & scores synced"
        }
    }

    private suspend fun recalculateCompletedSessionsAndRecovery(
        goalOverrideMinutes: Long? = null,
        bedtimeOverrideMinutes: Long? = null,
        bundleOverride: SomnaDashboardBundle? = null
    ) {
        val bundle = bundleOverride ?: (dashboardState.value as? UiState.Success)?.data ?: return
        val profile = bundle.profile
        val prefs = sleepGoalPreferences.value
        val effectiveGoalMin = (goalOverrideMinutes
            ?: profile?.sleepGoalMinutes
            ?: prefs.targetSleepDurationMinutes.takeIf { it in 240L..720L }
            ?: 480L).coerceIn(240L, 720L)
        val effectiveBedtimeMin = ((bedtimeOverrideMinutes
            ?: profile?.preferredBedtimeMinutes
            ?: prefs.targetBedtimeMinutes.takeIf { it in 0L..1439L }
            ?: (22L * 60L + 45L)) % 1440L + 1440L) % 1440L
        val effectiveProfile = (profile ?: UserProfile(userId = currentUserId)).copy(
            sleepGoalMinutes = effectiveGoalMin,
            preferredBedtimeMinutes = effectiveBedtimeMin
        )

        val completedSessions = bundle.sessions
            .filter { SessionStatus.fromRaw(it.sessionStatus) == SessionStatus.COMPLETED }
            .take(14)

        val updatedSessionsById = mutableMapOf<String, SleepSession>()
        for (session in completedSessions) {
            val docId = session.id.ifBlank { "session_${session.sessionDateKey}" }
            val otherSessions = bundle.sessions.filterNot { it.id == session.id }
            val durationForScore = session.actualSleepMinutes ?: session.totalRestMinutes
            val recomputedConsistency = SleepCalculator.computeConsistencyScore(
                restStartMs = session.effectiveStartMs,
                preferredBedtimeMinutes = effectiveBedtimeMin,
                recentSessions = otherSessions
            )
            val recomputedScore = SleepCalculator.computeSleepScore(
                durationMinutes = durationForScore,
                goalMinutes = effectiveGoalMin,
                consistencyScore = recomputedConsistency,
                efficiencyPercent = session.sleepEfficiencyPercent,
                deepMinutes = session.deepMinutes,
                remMinutes = session.remMinutes,
                lightMinutes = session.lightMinutes
            )
            val updatedSession = session.copy(
                id = docId,
                sleepScore = recomputedScore,
                sleepConsistencyScore = recomputedConsistency
            )
            updatedSessionsById[docId] = updatedSession
            if (recomputedScore != session.sleepScore || recomputedConsistency != session.sleepConsistencyScore) {
                repository.saveSleepSession(docId, updatedSession)
            }
        }

        // Update corresponding RecoveryRecord for each completed date (primary session per date)
        val primaryByDate = completedSessions
            .groupBy { it.sessionDateKey }
            .mapValues { (_, list) ->
                val best = list.maxByOrNull { it.actualSleepMinutes ?: it.totalRestMinutes }!!
                val docId = best.id.ifBlank { "session_${best.sessionDateKey}" }
                updatedSessionsById[docId] ?: best.copy(id = docId)
            }
        for ((dateKey, primarySession) in primaryByDate) {
            val existingRec = bundle.recoveryRecords.firstOrNull {
                it.measurementDateKey == dateKey || it.sleepSessionId == primarySession.id
            }
            val recomputedRec = RecoveryCalculator.computeRecovery(
                userId = currentUserId,
                dateKey = dateKey,
                latestSession = primarySession,
                profile = effectiveProfile,
                hrvRmssdMs = existingRec?.hrvRmssdMs,
                restingHeartRateBpm = existingRec?.restingHeartRateBpm,
                respiratoryRateBrpm = existingRec?.respiratoryRateBrpm,
                stepsCount = existingRec?.stepsCount
            )
            if (existingRec == null ||
                existingRec.recoveryScore != recomputedRec.recoveryScore ||
                existingRec.recoveryStatus != recomputedRec.recoveryStatus ||
                existingRec.calculationVersion != recomputedRec.calculationVersion
            ) {
                val recDocId = existingRec?.id?.ifBlank { "rec_$dateKey" } ?: "rec_$dateKey"
                repository.saveRecoveryRecord(recDocId, recomputedRec)
            }
        }
    }

    fun updateNotificationPrefs(morningReportEnabled: Boolean, bedtimeReminderEnabled: Boolean) {
        viewModelScope.launch {
            pendingStore.setPreSleepReminderEnabled(bedtimeReminderEnabled)
            repository.updateProfileFields(
                mapOf(
                    "morningReportNotifEnabled" to morningReportEnabled,
                    "bedtimeReminderEnabled" to bedtimeReminderEnabled
                )
            )
            val profile = (dashboardState.value as? UiState.Success)?.data?.profile
            val wakeMin = profile?.preferredWakeMinutes ?: sleepGoalPreferences.value.suggestedWakeTimeMinutes
            val windowStartMin = profile?.nightWindowStartMinutes ?: pendingRestState.value.nightWindowStartMinutes
            onScheduleMorningSummary((wakeMin + 15L) % 1440L, morningReportEnabled)
            onScheduleSleepWindowReminder(windowStartMin, bedtimeReminderEnabled)
        }
    }

    fun setNightModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            pendingStore.setNightModeEnabled(enabled)
        }
    }

    fun setClickSoundsEnabled(enabled: Boolean) {
        com.example.ui.components.UiClickSoundPlayer.setEnabled(enabled)
        viewModelScope.launch {
            pendingStore.setClickSoundsEnabled(enabled)
        }
    }

    fun selectThemeOption(option: SomnaThemeOption) {
        viewModelScope.launch {
            pendingStore.setThemeOption(option, disableNightMode = true)
            _scanStatusMessage.value = "Theme changed to ${option.displayName}"
        }
    }

    fun setCustomAccentArgb(argb: Long?) {
        viewModelScope.launch {
            pendingStore.setCustomAccentArgb(argb, disableNightMode = argb != null)
            _scanStatusMessage.value = if (argb != null) {
                "Custom accent color ${formatColorHex(argb)} applied"
            } else {
                "Custom color reset to theme default"
            }
        }
    }

    fun selectScoreBarModel(model: ScoreBarModel) {
        viewModelScope.launch {
            pendingStore.setScoreBarModel(model)
            _scanStatusMessage.value = "Score bar style: ${model.displayName}"
        }
    }

    fun updateScoreBarConfig(config: ScoreBarConfig) {
        viewModelScope.launch {
            pendingStore.setScoreBarConfig(config)
        }
    }

    fun resetScoreBarConfig() {
        viewModelScope.launch {
            pendingStore.setScoreBarConfig(ScoreBarConfig())
            _scanStatusMessage.value = "Score bar customized options reset to default"
        }
    }

    fun setGithubDownloadUrl(rawUrl: String) {
        viewModelScope.launch {
            val saved = pendingStore.setGithubDownloadUrl(rawUrl)
            _scanStatusMessage.value = when {
                !saved -> "Enter a valid HTTPS GitHub link (e.g. https://github.com/name/zora)"
                rawUrl.isBlank() -> "GitHub APK link cleared"
                else -> "GitHub APK Releases link saved"
            }
        }
    }

    fun saveProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            onSaveAvatarUri(currentUserId, uri)
                .onSuccess { savedPath ->
                    pendingStore.setProfileAvatarPath(currentUserId, savedPath)
                    _scanStatusMessage.value = "Profile photo updated"
                }
                .onFailure {
                    _scanStatusMessage.value =
                        "Could not update profile photo. Please try another image."
                }
        }
    }

    fun removeProfileAvatar() {
        viewModelScope.launch {
            onDeleteAvatarFile(currentUserId, profileAvatarPath.value)
            pendingStore.setProfileAvatarPath(currentUserId, null)
            _scanStatusMessage.value = "Profile photo removed"
        }
    }

    fun selectAppUsageWindow(window: AppUsageWindow) {
        if (_appUsageWindow.value == window && _appUsageReport.value.generatedAtMs > 0L) return
        _appUsageWindow.value = window
        refreshAppUsageAnalysis()
    }

    fun refreshAppUsageAnalysis() {
        val analyzer = appUsageAnalyzer ?: return
        viewModelScope.launch {
            _isRefreshingAppUsage.value = true
            try {
                val pending = runCatching { pendingStore.getSnapshot() }.getOrDefault(PendingRestState())
                val profile = (dashboardState.value as? UiState.Success)?.data?.profile
                val nightStart = profile?.nightWindowStartMinutes ?: pending.nightWindowStartMinutes
                val nightEnd = profile?.nightWindowEndMinutes ?: pending.nightWindowEndMinutes
                val window = _appUsageWindow.value
                val report = withContext(Dispatchers.IO) {
                    analyzer.analyze(
                        window = window,
                        nightStartMinutes = nightStart,
                        nightEndMinutes = nightEnd
                    )
                }
                _appUsageReport.value = report
                if (onIsOveruseEffectivelyEnabled(pending.appOveruseAlertEnabled)) {
                    val todayReport = if (window == AppUsageWindow.TODAY) {
                        report
                    } else {
                        withContext(Dispatchers.IO) {
                            analyzer.analyze(
                                window = AppUsageWindow.TODAY,
                                nightStartMinutes = nightStart,
                                nightEndMinutes = nightEnd
                            )
                        }
                    }
                    evaluateOveruseAndShowIfNeeded(todayReport, pending)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to analyze app usage", e)
            } finally {
                _isRefreshingAppUsage.value = false
            }
        }
    }

    private fun configFromPendingState(state: PendingRestState): OveruseAlertConfig =
        OveruseAlertConfig(
            enabled = state.appOveruseAlertEnabled,
            thresholdMinutes = state.appOveruseThresholdMinutes,
            cooldownMinutes = state.appOveruseCooldownMinutes,
            monitorAllApps = state.appOveruseMonitorAll,
            selectedPackages = AppOveruseAlertEngine.parseSelectedPackages(
                state.appOveruseWatchedPackagesSerialized
            ),
            tone = OveruseRoastTone.fromRaw(state.appOveruseTone),
            customMessageTemplate = state.appOveruseCustomMessage,
            voicePersona = OveruseVoicePersona.fromRaw(state.appOveruseVoicePersona),
            speakOnNotification = state.appOveruseSpeakOnNotification
        )

    private suspend fun evaluateOveruseAndShowIfNeeded(
        todayReport: AppUsageReport,
        pending: PendingRestState,
        notifySystem: (OveruseDetectionAlert) -> Unit = {}
    ) {
        val nowMs = System.currentTimeMillis()
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
        val config = configFromPendingState(pending)
        val alert = withContext(Dispatchers.IO) {
            AppOveruseAlertEngine.evaluateOveruse(
                report = todayReport,
                config = config,
                selfPackageName = selfPackageName,
                lastNotifiedByPkgMs = onReadOveruseNotifiedMap(todayKey),
                nowMs = nowMs,
                requireActiveForegroundApp = true
            )
        } ?: return
        _activeOverusePopup.value = alert
        withContext(Dispatchers.IO) {
            onSaveOveruseNotifiedAt(todayKey, alert.packageName, nowMs)
        }
        notifySystem(alert)
        if (config.shouldSpeakOnNotification) {
            viewModelScope.launch {
                onSpeakOveruseAlert(alert, true)
            }
        }
    }

    fun updateOveruseAlertEnabled(enabled: Boolean) {
        onSetExplicitOveruseEnabled(enabled)
        if (!enabled) {
            onScheduleAppOveruseAlert(false)
            onSyncOveruseMonitorService(false)
            onStopOveruseVoice()
            onCancelOveruseNotification()
            _activeOverusePopup.value = null
        }
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(enabled = enabled)
            if (enabled) {
                onScheduleAppOveruseAlert(true)
                onSyncOveruseMonitorService(true)
                refreshAppUsageAnalysis()
                prewarmConfiguredVoiceAsync()
                _scanStatusMessage.value =
                    "Overuse alerts ON • Only notifies while screen is on & using a watched app"
            } else {
                _activeOverusePopup.value = null
                _scanStatusMessage.value = "App overuse notifications turned OFF"
            }
        }
    }

    fun updateOveruseThresholdMinutes(minutes: Long) {
        val safe = AppOveruseAlertEngine.sanitizeThresholdMinutes(minutes)
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(thresholdMinutes = safe)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
            prewarmConfiguredVoiceAsync()
            _scanStatusMessage.value =
                "Overuse popup limit set to ${SleepCalculator.formatDuration(safe)}"
        }
    }

    fun updateOveruseCooldownMinutes(minutes: Long) {
        val safe = AppOveruseAlertEngine.sanitizeCooldownMinutes(minutes)
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(cooldownMinutes = safe)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
            _scanStatusMessage.value = "Popup cooldown set to every ${safe}m"
        }
    }

    fun updateOveruseMonitorAll(monitorAll: Boolean) {
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(monitorAllApps = monitorAll)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
        }
    }

    fun toggleOveruseWatchedPackage(packageName: String) {
        if (packageName.isBlank()) return
        viewModelScope.launch {
            val current = overuseAlertConfig.value.selectedPackages.toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            pendingStore.updateOveruseAlertSettings(selectedPackages = current)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
        }
    }

    fun selectOveruseTone(tone: OveruseRoastTone) {
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(tone = tone)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
            prewarmConfiguredVoiceAsync(toneOverride = tone)
        }
    }

    fun selectOveruseVoicePersona(persona: OveruseVoicePersona) {
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(voicePersona = persona)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
            if (persona == OveruseVoicePersona.SILENT) {
                onStopOveruseVoice()
                _scanStatusMessage.value = "Voice alert muted (visual popup only)"
            } else {
                _scanStatusMessage.value = "Voice selected: ${persona.displayName}"
            }
        }
    }

    fun updateOveruseSpeakOnNotification(enabled: Boolean) {
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(speakOnNotification = enabled)
            if (overuseAlertConfig.value.enabled) {
                onSyncOveruseMonitorService(true)
            }
            if (!enabled) {
                onStopOveruseVoice()
            } else {
                prewarmConfiguredVoiceAsync()
            }
            _scanStatusMessage.value = if (enabled) {
                "Natural Malayalam voice will speak when overuse notification arrives"
            } else {
                "Auto voice on notification muted"
            }
        }
    }

    private fun prewarmConfiguredVoiceAsync(
        personaOverride: OveruseVoicePersona? = null,
        toneOverride: OveruseRoastTone? = null,
        customTemplateOverride: String? = null
    ) {
        val baseConfig = overuseAlertConfig.value
        val effectiveConfig = baseConfig.copy(
            voicePersona = personaOverride ?: baseConfig.voicePersona,
            tone = toneOverride ?: baseConfig.tone,
            customMessageTemplate = customTemplateOverride ?: baseConfig.customMessageTemplate
        )
        if (effectiveConfig.voicePersona == OveruseVoicePersona.SILENT) return
        val topApp = _appUsageReport.value.mostUsedAppExcluding(selfPackageName)
        val alert = AppOveruseAlertEngine.buildAlertForApp(
            packageName = topApp?.packageName ?: "com.instagram.android",
            appName = topApp?.appName ?: "Instagram",
            foregroundMs = maxOf(
                topApp?.totalForegroundMs ?: 0L,
                maxOf(effectiveConfig.thresholdMinutes, 45L) * 60_000L
            ),
            config = effectiveConfig,
            nowMs = System.currentTimeMillis(),
            isPreview = true,
            mostUsedAppName = topApp?.appName,
            mostUsedAppForegroundMs = topApp?.totalForegroundMs,
            isMostUsedAppToday = topApp != null
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { onPrewarmOveruseVoice(alert) }
        }
    }

    fun previewOveruseVoice(personaOverride: OveruseVoicePersona? = null) {
        val baseConfig = overuseAlertConfig.value
        val targetPersona = personaOverride ?: baseConfig.voicePersona
        if (targetPersona == OveruseVoicePersona.SILENT) {
            onStopOveruseVoice()
            return
        }
        val topApp = _appUsageReport.value.mostUsedAppExcluding(selfPackageName)
        val previewAlert = AppOveruseAlertEngine.buildAlertForApp(
            packageName = topApp?.packageName ?: "com.instagram.android",
            appName = topApp?.appName ?: "Instagram",
            foregroundMs = maxOf(
                topApp?.totalForegroundMs ?: 0L,
                maxOf(baseConfig.thresholdMinutes, 45L) * 60_000L
            ),
            config = baseConfig.copy(voicePersona = targetPersona),
            nowMs = System.currentTimeMillis(),
            isPreview = true,
            mostUsedAppName = topApp?.appName,
            mostUsedAppForegroundMs = topApp?.totalForegroundMs,
            isMostUsedAppToday = topApp != null
        )
        viewModelScope.launch {
            _isGeneratingOveruseVoice.value = true
            try {
                val outcome = onSpeakOveruseAlert(previewAlert, false)
                if (!outcome.spoken) {
                    _scanStatusMessage.value =
                        "Unable to play Malayalam voice right now. Check connection or device media volume."
                }
            } finally {
                _isGeneratingOveruseVoice.value = false
            }
        }
    }

    fun playAlertVoice(alert: OveruseDetectionAlert) {
        if (alert.voicePersona == OveruseVoicePersona.SILENT) return
        viewModelScope.launch {
            _isGeneratingOveruseVoice.value = true
            try {
                val outcome = onSpeakOveruseAlert(alert, false)
                if (!outcome.spoken) {
                    _scanStatusMessage.value =
                        "Unable to play Malayalam voice right now. Check connection or device media volume."
                }
            } finally {
                _isGeneratingOveruseVoice.value = false
            }
        }
    }

    fun saveOveruseCustomMessage(rawMessage: String) {
        val cleaned = AppOveruseAlertEngine.sanitizeCustomMessage(rawMessage)
        viewModelScope.launch {
            pendingStore.updateOveruseAlertSettings(customMessageTemplate = cleaned)
            prewarmConfiguredVoiceAsync(customTemplateOverride = cleaned)
            _scanStatusMessage.value = if (cleaned.isEmpty()) {
                "Using built-in funny Malayalam lines"
            } else {
                "Custom Malayalam popup message saved"
            }
        }
    }

    fun triggerTestOverusePopup(notifySystem: (OveruseDetectionAlert) -> Unit = {}) {
        val config = overuseAlertConfig.value
        val topApp = _appUsageReport.value.mostUsedAppExcluding(selfPackageName)
        val targetPkg = topApp?.packageName ?: "com.instagram.android"
        val targetName = topApp?.appName ?: "Instagram"
        val durationMs = maxOf(
            topApp?.totalForegroundMs ?: 0L,
            maxOf(config.thresholdMinutes, 45L) * 60_000L
        )
        val previewAlert = AppOveruseAlertEngine.buildAlertForApp(
            packageName = targetPkg,
            appName = targetName,
            foregroundMs = durationMs,
            config = config,
            nowMs = System.currentTimeMillis(),
            isPreview = true,
            mostUsedAppName = topApp?.appName,
            mostUsedAppForegroundMs = topApp?.totalForegroundMs,
            isMostUsedAppToday = topApp != null
        )
        _activeOverusePopup.value = previewAlert
        notifySystem(previewAlert)
        if (config.shouldSpeakOnNotification) {
            playAlertVoice(previewAlert)
        }
    }

    fun openPendingOverusePopupFromNotification() {
        val analyzer = appUsageAnalyzer
        viewModelScope.launch {
            val pending = runCatching { pendingStore.getSnapshot() }.getOrDefault(PendingRestState())
            val config = configFromPendingState(pending)
            val nowMs = System.currentTimeMillis()
            val todayReport = if (analyzer != null) {
                withContext(Dispatchers.IO) {
                    analyzer.analyze(
                        window = AppUsageWindow.TODAY,
                        nowMs = nowMs,
                        nightStartMinutes = pending.nightWindowStartMinutes,
                        nightEndMinutes = pending.nightWindowEndMinutes
                    )
                }
            } else {
                _appUsageReport.value
            }
            val directMatch = AppOveruseAlertEngine.evaluateOveruse(
                report = todayReport,
                config = config.copy(enabled = true),
                selfPackageName = selfPackageName,
                lastNotifiedByPkgMs = emptyMap(),
                nowMs = nowMs
            )
            val resolvedAlert = directMatch ?: run {
                val topApp = todayReport.mostUsedAppExcluding(selfPackageName)
                val activeApp = todayReport.currentForegroundAppExcluding(selfPackageName)
                if (activeApp != null) {
                    AppOveruseAlertEngine.buildAlertForApp(
                        packageName = activeApp.packageName,
                        appName = activeApp.appName,
                        foregroundMs = maxOf(
                            activeApp.totalTodayForegroundMs,
                            config.thresholdMinutes * 60_000L
                        ),
                        config = config,
                        nowMs = nowMs,
                        isPreview = false,
                        isActiveForegroundApp = true,
                        activeSessionMs = activeApp.continuousForegroundMs,
                        mostUsedAppName = topApp?.appName ?: activeApp.appName,
                        mostUsedAppForegroundMs = topApp?.totalForegroundMs ?: activeApp.totalTodayForegroundMs,
                        isMostUsedAppToday = topApp == null || topApp.packageName == activeApp.packageName
                    )
                } else {
                    AppOveruseAlertEngine.buildAlertForApp(
                        packageName = topApp?.packageName ?: "com.instagram.android",
                        appName = topApp?.appName ?: "Instagram",
                        foregroundMs = maxOf(
                            topApp?.totalForegroundMs ?: 0L,
                            config.thresholdMinutes * 60_000L
                        ),
                        config = config,
                        nowMs = nowMs,
                        isPreview = topApp == null,
                        mostUsedAppName = topApp?.appName,
                        mostUsedAppForegroundMs = topApp?.totalForegroundMs,
                        isMostUsedAppToday = topApp != null
                    )
                }
            }
            _activeOverusePopup.value = resolvedAlert
            if (config.shouldSpeakOnNotification) {
                onSpeakOveruseAlert(resolvedAlert, false)
            }
        }
    }

    fun dismissOverusePopup() {
        onStopOveruseVoice()
        _activeOverusePopup.value = null
    }

    fun updateProfileDisplayName(newName: String) {
        val sanitized = sanitizeDisplayName(newName)
        if (sanitized == null) {
            _scanStatusMessage.value = "Please enter a valid profile name"
            return
        }
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("displayName" to sanitized))
                .onSuccess {
                    _scanStatusMessage.value = "Profile name updated to $sanitized"
                }
                .onFailure { error ->
                    _scanStatusMessage.value =
                        safeDomainErrorMessage(error, "Failed to update profile name. Please retry.")
                }
        }
    }

    fun buildReadableReportText(): String {
        val bundle = (dashboardState.value as? UiState.Success)?.data
            ?: SomnaDashboardBundle(
                profile = null,
                sessions = emptyList(),
                recoveryRecords = emptyList(),
                motivationHistory = emptyList(),
                achievements = emptyList(),
                connectedDevices = emptyList()
            )
        return OrviReportExporter.buildReadableReportText(bundle, _vitalsSnapshot.value)
    }

    fun ensureDailyWellnessTip(dateKey: String) {
        viewModelScope.launch {
            dailyWellnessTipsStore.ensureTipForDate(dateKey)
        }
    }

    fun nextDailyWellnessTip(dateKey: String) {
        viewModelScope.launch {
            dailyWellnessTipsStore.showNextTip(dateKey)
        }
    }

    fun toggleDailyWellnessTipCompleted() {
        viewModelScope.launch {
            dailyWellnessTipsStore.toggleCurrentTipCompleted()
        }
    }

    fun setAvoidCompletedWellnessTips(enabled: Boolean) {
        viewModelScope.launch {
            dailyWellnessTipsStore.setAvoidCompletedTips(enabled)
        }
    }

    fun toggleWellnessTipCategory(category: WellnessTipCategory, dateKey: String) {
        viewModelScope.launch {
            dailyWellnessTipsStore.toggleCategoryEnabled(category, dateKey)
        }
    }

    fun resetWellnessTipHistory(dateKey: String) {
        viewModelScope.launch {
            dailyWellnessTipsStore.resetHistory(dateKey)
        }
    }

    fun ensureGymDate(dateKey: String) {
        viewModelScope.launch {
            gymWorkoutStore.ensureDate(dateKey)
        }
    }

    fun toggleGymWorkoutCategory(category: GymWorkoutCategory) {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        viewModelScope.launch {
            gymWorkoutStore.toggleWorkoutCategory(category, dateKey)
        }
    }

    fun toggleGymExerciseChecked(exerciseId: String) {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        viewModelScope.launch {
            gymWorkoutStore.toggleExerciseChecked(exerciseId, dateKey)
        }
    }

    fun selectAllGymExercises() {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        val allIds = gymState.value.plannedExercises.mapTo(HashSet()) { it.id }
        viewModelScope.launch {
            gymWorkoutStore.selectAllExercises(allIds, dateKey)
        }
    }

    fun clearGymExerciseChecks() {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        viewModelScope.launch {
            gymWorkoutStore.clearExerciseChecks(dateKey)
        }
    }

    fun toggleGymRecoveryChecked(stepId: String) {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        viewModelScope.launch {
            gymWorkoutStore.toggleRecoveryChecked(stepId, dateKey)
        }
    }

    fun adjustGymWaterLiters(deltaLiters: Double) {
        val dateKey = SleepCalculator.dateKeyForEpoch(deviceClockState.value.nowMs)
        viewModelScope.launch {
            gymWorkoutStore.adjustWaterLiters(deltaLiters, dateKey)
        }
    }

    fun adjustGymBodyWeightKg(deltaKg: Int) {
        viewModelScope.launch {
            gymWorkoutStore.adjustBodyWeightKg(deltaKg)
        }
    }

    fun setGymDietGoal(goal: GymDietGoal) {
        viewModelScope.launch {
            gymWorkoutStore.setDietGoal(goal)
        }
    }

    fun adjustGymDurationMinutes(deltaMinutes: Int) {
        viewModelScope.launch {
            gymWorkoutStore.adjustDurationMinutes(deltaMinutes)
        }
    }

    fun dismissGymCompletionBanner() {
        _gymCompletionBanner.value = null
    }

    fun completeAndLogGymWorkout() {
        if (_isLoggingGymWorkout.value) return
        val nowMs = System.currentTimeMillis()
        val dateKey = SleepCalculator.dateKeyForEpoch(nowMs)
        viewModelScope.launch {
            _isLoggingGymWorkout.value = true
            try {
                val active = gymWorkoutStore.getSnapshot()
                val selectedCats = active.selectedCategories
                val planned = GymPlannerEngine.exercisesForCategories(selectedCats)
                val checkedExercises = planned.filter { it.id in active.checkedExerciseIds }
                val exercisesToRecord = if (checkedExercises.isNotEmpty()) {
                    checkedExercises.map { "${it.name} (${it.setsAndReps})" }
                } else {
                    planned.map { "${it.name} (${it.setsAndReps})" }
                }
                val workoutNames = selectedCats.map { it.title }
                val waterTarget = GymPlannerEngine.calculateWaterTargetLiters(active.bodyWeightKg, selectedCats)
                val existingTotal = (dashboardState.value as? UiState.Success)?.data?.gymWorkouts?.size ?: 0
                val motivationMsg = GymPlannerEngine.pickCompletionMotivation(
                    workoutNames = workoutNames,
                    exercisesDoneCount = exercisesToRecord.size,
                    totalCompletedWorkouts = existingTotal,
                    waterLiters = active.todayWaterLiters,
                    waterTargetLiters = waterTarget
                )
                val docId = "gym_${dateKey}_$nowMs"
                val log = GymWorkoutLog(
                    userId = currentUserId,
                    workoutDateKey = dateKey,
                    workoutNames = workoutNames,
                    exercisesCompleted = exercisesToRecord,
                    totalExercisesPlanned = planned.size.toLong().coerceAtLeast(1L),
                    durationMinutes = active.sessionMinutes.toLong().coerceIn(5L, 360L),
                    waterIntakeLiters = active.todayWaterLiters.coerceIn(0.0, 12.0),
                    waterTargetLiters = waterTarget.coerceIn(1.5, 10.0),
                    recoveryChecklistDone = active.checkedRecoveryIds.size.toLong().coerceIn(0L, 10L),
                    motivationMessage = motivationMsg,
                    completedAtMs = nowMs
                )
                val result = repository.saveGymWorkout(docId, log)
                if (result.isSuccess) {
                    gymWorkoutStore.recordWorkoutLogged(motivationMsg, dateKey)
                    _gymCompletionBanner.value = GymCompletionBanner(
                        workoutNames = workoutNames,
                        exercisesCompletedCount = exercisesToRecord.size,
                        durationMinutes = log.durationMinutes,
                        waterLiters = active.todayWaterLiters,
                        waterTargetLiters = waterTarget,
                        motivationMessage = motivationMsg
                    )
                    _scanStatusMessage.value = "Gym workout logged! ${workoutNames.joinToString(" + ")}"
                } else {
                    _scanStatusMessage.value = "Couldn't save workout — check connection and try again."
                }
            } finally {
                _isLoggingGymWorkout.value = false
            }
        }
    }

    fun deleteGymWorkoutLog(workoutId: String) {
        if (workoutId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteGymWorkout(workoutId)
            if (res.isFailure) {
                _scanStatusMessage.value = "Unable to remove workout log right now."
            }
        }
    }

    fun signOutAndCleanupLocalState(onReadyToSignOut: () -> Unit) {
        viewModelScope.launch {
            stopChatGeneration()
            clearChatHistory()
            runCatching { aiCoachManager.stopLiveVoiceConversation() }
            _liveVoiceState.value = LiveVoiceState.Idle
            onStopNightScanner()
            onStopOveruseVoice()
            onSyncOveruseMonitorService(false)
            runCatching { smartwatchBleManager.disconnect() }
            pendingStore.clearActiveSession()
            onClearCachedReports()
            onReadyToSignOut()
        }
    }

    fun deleteAccountAndData(onComplete: () -> Unit) {
        viewModelScope.launch {
            stopChatGeneration()
            clearChatHistory()
            runCatching { aiCoachManager.stopLiveVoiceConversation() }
            _liveVoiceState.value = LiveVoiceState.Idle
            onStopNightScanner()
            onStopOveruseVoice()
            onSyncOveruseMonitorService(false)
            runCatching { smartwatchBleManager.disconnect() }
            onScheduleMorningSummary(0L, false)
            onScheduleSleepWindowReminder(0L, false)
            onScheduleSmartAlarm(0L, false)
            onScheduleAppOveruseAlert(false)
            onClearWorkerPrefs()
            onClearCachedReports()
            onDeleteAvatarFile(currentUserId, profileAvatarPath.value)
            pendingStore.clearAll()
            sleepGoalPreferencesStore.clear()
            dailyWellnessTipsStore.clearAll()
            gymWorkoutStore.clearAll()
            repository.deleteAllUserData()
            runCatching { onDeleteAuthAccount() }
            onComplete()
        }
    }

    private fun safeDomainErrorMessage(error: Throwable, fallback: String): String {
        val firestoreCode = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
            ?.code
        return when (firestoreCode) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied for this account. Please sign in again."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Session expired. Please sign in again."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Cloud service is temporarily unreachable. Check your connection and retry."
            else -> fallback
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$fallbackMessage: ${rootError.javaClass.simpleName}")
                emit(UiState.Error(safeDomainErrorMessage(rootError, fallbackMessage)))
            }

    companion object {
        private const val TAG = "SomnaVM"
        private const val STOP_TIMEOUT_MS = 5000L
        const val MAX_DISPLAY_NAME_LENGTH = 80

        fun sanitizeDisplayName(rawName: String): String? {
            val normalized = rawName
                .filterNot { it.isISOControl() }
                .trim()
                .replace(Regex("\\s+"), " ")
            if (normalized.isEmpty()) return null
            return normalized.take(MAX_DISPLAY_NAME_LENGTH).trimEnd().ifEmpty { null }
        }
    }
}
