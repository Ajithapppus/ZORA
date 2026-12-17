package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyWellnessTipState
import com.example.data.local.SleepGoalPreferences
import com.example.data.local.SleepGoalPreferencesStore
import com.example.data.model.DeviceSource
import com.example.data.model.DeviceSyncStatus
import com.example.data.model.DetectionSource
import com.example.data.model.MotivationHistoryEntry
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.domain.SleepCalculator
import com.example.domain.SleepScoreCalculator
import com.example.domain.SmartAlarmCalculator
import com.example.domain.SmartAlarmRecommendation
import com.example.domain.WellnessTipCategory
import com.example.health.SmartwatchConnectionState
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.DeviceClockSnapshot
import com.example.tracking.NightScannerRuntimeStatus
import com.example.tracking.PendingRestState
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.AdaptivePair
import com.example.ui.components.DailySleepHeartRateSummaryCard
import com.example.ui.components.DailyWellnessTipsCard
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.components.ScoreBarStylePickerDialog
import com.example.ui.components.SleepJournalMicDialog
import com.example.ui.components.SmartAlarmCard
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaLayoutMetrics
import com.example.ui.components.SomnaRadialGauge
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.components.WeeklySleepChartMode
import com.example.ui.components.WeeklySleepQualityChart
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryPurple
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaTheme
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.DevicePermissionSnapshot
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun HomeDashboardScreen(
    bundle: SomnaDashboardBundle,
    pendingState: PendingRestState,
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    deviceClock: DeviceClockSnapshot,
    smartwatchState: SmartwatchConnectionState,
    isScanning: Boolean,
    onRunScan: () -> Unit,
    onOpenSleepReport: () -> Unit,
    onOpenVitals: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenLiveAi: () -> Unit = onOpenCoach,
    onOpenFunGames: () -> Unit = {},
    onOpenConnectSmartwatch: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenAnalytics: () -> Unit = {},
    sleepGoalPreferences: SleepGoalPreferences = SleepGoalPreferences(),
    onOpenSleepGoals: () -> Unit = {},
    wellnessTipState: DailyWellnessTipState = DailyWellnessTipState(),
    onNextWellnessTip: () -> Unit = {},
    onToggleWellnessTipCompleted: () -> Unit = {},
    onToggleAvoidCompletedTips: (Boolean) -> Unit = {},
    onToggleWellnessCategory: (WellnessTipCategory) -> Unit = {},
    onResetWellnessTipHistory: () -> Unit = {},
    nightScannerStatus: NightScannerRuntimeStatus = NightScannerRuntimeStatus(),
    onStartNightScanner: () -> Unit = {},
    onStopNightScanner: () -> Unit = {},
    onSelectMinScreenOffMinutes: (Long) -> Unit = {},
    onOpenSleepSettings: () -> Unit = {},
    isNightMode: Boolean = false,
    onToggleNightMode: (Boolean) -> Unit = {},
    smartAlarmRecommendation: SmartAlarmRecommendation = SmartAlarmCalculator.calculateOptimalWakeTime(
        setAlarmMinutes = pendingState.smartAlarmTargetMinutes,
        recoveryScore = null,
        enabled = pendingState.smartAlarmEnabled
    ),
    onToggleSmartAlarm: (Boolean) -> Unit = {},
    onUpdateSmartAlarmTarget: (Long) -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    onOpenGym: () -> Unit = {},
    onSaveJournalNote: (String?, String) -> Unit = { _, _ -> },
    scoreBarModel: ScoreBarModel = ScoreBarModel.fromRaw(pendingState.scoreBarModel),
    scoreBarConfig: ScoreBarConfig = pendingState.toScoreBarConfig().copy(model = scoreBarModel),
    onSelectScoreBarModel: (ScoreBarModel) -> Unit = {},
    onUpdateScoreBarConfig: (ScoreBarConfig) -> Unit = { onSelectScoreBarModel(it.model) },
    onResetScoreBarConfig: () -> Unit = { onUpdateScoreBarConfig(ScoreBarConfig()) }
) {
    var showJournalMicDialog by remember { mutableStateOf(false) }
    var showScoreBarPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var fireTestAlarmAfterGrant by remember { mutableStateOf(false) }
    val alarmNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        if (granted && fireTestAlarmAfterGrant) {
            fireTestAlarmAfterGrant = false
            SomnaNotificationManager.showSmartAlarmNotification(
                context = context,
                suggestedWakeLabel = smartAlarmRecommendation.suggestedWakeLabel,
                setAlarmLabel = smartAlarmRecommendation.setAlarmLabel,
                offsetLabel = smartAlarmRecommendation.offsetLabel,
                recoveryScore = smartAlarmRecommendation.recoveryScore,
                rationale = smartAlarmRecommendation.rationale
            )
        } else {
            fireTestAlarmAfterGrant = false
        }
    }
    val triggerTestAlarm: () -> Unit = {
        if (!permissions.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            fireTestAlarmAfterGrant = true
            alarmNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            SomnaNotificationManager.showSmartAlarmNotification(
                context = context,
                suggestedWakeLabel = smartAlarmRecommendation.suggestedWakeLabel,
                setAlarmLabel = smartAlarmRecommendation.setAlarmLabel,
                offsetLabel = smartAlarmRecommendation.offsetLabel,
                recoveryScore = smartAlarmRecommendation.recoveryScore,
                rationale = smartAlarmRecommendation.rationale
            )
        }
    }
    val handleSmartAlarmToggle: (Boolean) -> Unit = { enabled ->
        if (enabled && !permissions.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            alarmNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        onToggleSmartAlarm(enabled)
    }

    val profile = bundle.profile
    val latestSession = bundle.sessions.firstOrNull()
    val latestRecovery = bundle.recoveryRecords.firstOrNull()
    val latestMotivation = bundle.motivationHistory.firstOrNull()
    val thresholdMin = pendingState.minScreenOffMinutes.coerceIn(30L, 360L)
    val thresholdLabel = if (thresholdMin % 60L == 0L) {
        "${thresholdMin / 60L}h"
    } else {
        SleepCalculator.formatDuration(thresholdMin)
    }

    val greeting = deviceClock.greeting
    val hour = (deviceClock.currentMinuteOfDay / 60L).toInt()
    val greetingIcon = if (hour in 5..17) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = metrics.horizontalPadding,
                    vertical = metrics.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                item(key = "home_header", contentType = "header") {
                    HomeHeaderSection(
                        greeting = greeting,
                        greetingIcon = greetingIcon,
                        deviceClock = deviceClock,
                        profile = profile,
                        pendingState = pendingState,
                        permissions = permissions,
                        isScanning = isScanning,
                        nightScannerStatus = nightScannerStatus,
                        metrics = metrics,
                        onRunScan = onRunScan,
                        onOpenUsageSettings = onOpenUsageSettings,
                        onStartNightScanner = onStartNightScanner,
                        onStopNightScanner = onStopNightScanner,
                        onSelectMinScreenOffMinutes = onSelectMinScreenOffMinutes,
                        onOpenSleepSettings = onOpenSleepSettings,
                        isNightMode = isNightMode,
                        onToggleNightMode = onToggleNightMode
                    )
                }

                if (metrics.useTwoPane) {
                    item(key = "home_two_pane_body", contentType = "two_pane") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                HomeDualScoreCards(
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    thresholdLabel = thresholdLabel,
                                    scoreBarConfig = scoreBarConfig,
                                    metrics = metrics,
                                    onOpenSleepReport = onOpenSleepReport,
                                    onOpenRecovery = onOpenRecovery,
                                    onOpenScoreBarPicker = { showScoreBarPicker = true }
                                )
                                WeeklySleepQualityTrendCard(
                                    bundle = bundle,
                                    nowMs = deviceClock.nowMs,
                                    thresholdLabel = thresholdLabel,
                                    metrics = metrics,
                                    onOpenAnalytics = onOpenAnalytics
                                )
                                LastNightSummaryCard(
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    pendingState = pendingState,
                                    nowMs = deviceClock.nowMs,
                                    thresholdLabel = thresholdLabel,
                                    metrics = metrics,
                                    onOpenSleepReport = onOpenSleepReport
                                )
                                DailySleepHeartRateSummaryCardSection(
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    profile = profile,
                                    pendingState = pendingState,
                                    vitals = vitals,
                                    nowMs = deviceClock.nowMs,
                                    metrics = metrics,
                                    onOpenVitals = onOpenVitals,
                                    onOpenConnectSmartwatch = onOpenConnectSmartwatch
                                )
                                DailyVitalsQuickCard(
                                    vitals = vitals,
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    pendingState = pendingState,
                                    metrics = metrics,
                                    onOpenVitals = onOpenVitals
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                DailyMotivationCard(
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    latestMotivation = latestMotivation,
                                    metrics = metrics,
                                    onOpenSleepReport = onOpenSleepReport
                                )
                                MilestonesCard(
                                    bundle = bundle,
                                    profile = profile,
                                    sleepGoalPreferences = sleepGoalPreferences,
                                    metrics = metrics
                                )
                                DailyWellnessCard(
                                    sleepGoalPreferences = sleepGoalPreferences,
                                    latestSession = latestSession,
                                    latestRecovery = latestRecovery,
                                    sessions = bundle.sessions,
                                    stepsToday = vitals.effectiveStepsToday,
                                    profile = profile,
                                    metrics = metrics,
                                    onOpenSleepGoals = onOpenSleepGoals
                                )
                                SmartAlarmCard(
                                    recommendation = smartAlarmRecommendation,
                                    metrics = metrics,
                                    onToggleEnabled = handleSmartAlarmToggle,
                                    onAdjustTargetAlarmMinutes = onUpdateSmartAlarmTarget,
                                    onOpenSleepSettings = onOpenSleepSettings,
                                    onTestSmartAlarm = triggerTestAlarm
                                )
                                DailyWellnessTipsCard(
                                    tipState = wellnessTipState,
                                    metrics = metrics,
                                    onNextTip = onNextWellnessTip,
                                    onToggleCompleted = onToggleWellnessTipCompleted,
                                    onToggleAvoidCompleted = onToggleAvoidCompletedTips,
                                    onToggleCategory = onToggleWellnessCategory,
                                    onResetHistory = onResetWellnessTipHistory
                                )
                                AiCoachQuickCard(
                                    metrics = metrics,
                                    onOpenCoach = onOpenCoach,
                                    onOpenLiveAi = onOpenLiveAi
                                )
                                FunGamesQuickCard(
                                    metrics = metrics,
                                    onOpenFunGames = onOpenFunGames
                                )
                                GymStudioQuickCard(
                                    bundle = bundle,
                                    metrics = metrics,
                                    onOpenGym = onOpenGym
                                )
                                QuickSleepJournalCard(
                                    latestSession = latestSession,
                                    metrics = metrics,
                                    onOpenDictateDialog = { showJournalMicDialog = true }
                                )
                                SmartwatchQuickCard(
                                    bundle = bundle,
                                    smartwatchState = smartwatchState,
                                    metrics = metrics,
                                    onOpenConnectSmartwatch = onOpenConnectSmartwatch
                                )
                            }
                        }
                    }
                } else {
                    item(key = "home_dual_scores", contentType = "scores") {
                        HomeDualScoreCards(
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            thresholdLabel = thresholdLabel,
                            scoreBarConfig = scoreBarConfig,
                            metrics = metrics,
                            onOpenSleepReport = onOpenSleepReport,
                            onOpenRecovery = onOpenRecovery,
                            onOpenScoreBarPicker = { showScoreBarPicker = true }
                        )
                    }
                    item(key = "home_weekly_trend", contentType = "chart") {
                        WeeklySleepQualityTrendCard(
                            bundle = bundle,
                            nowMs = deviceClock.nowMs,
                            thresholdLabel = thresholdLabel,
                            metrics = metrics,
                            onOpenAnalytics = onOpenAnalytics
                        )
                    }
                    item(key = "home_smartwatch_quick", contentType = "card") {
                        SmartwatchQuickCard(
                            bundle = bundle,
                            smartwatchState = smartwatchState,
                            metrics = metrics,
                            onOpenConnectSmartwatch = onOpenConnectSmartwatch
                        )
                    }
                    item(key = "home_daily_vitals", contentType = "card") {
                        DailyVitalsQuickCard(
                            vitals = vitals,
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            pendingState = pendingState,
                            metrics = metrics,
                            onOpenVitals = onOpenVitals
                        )
                    }
                    item(key = "home_ai_coach", contentType = "card") {
                        AiCoachQuickCard(
                            metrics = metrics,
                            onOpenCoach = onOpenCoach,
                            onOpenLiveAi = onOpenLiveAi
                        )
                    }
                    item(key = "home_fun_games", contentType = "card") {
                        FunGamesQuickCard(
                            metrics = metrics,
                            onOpenFunGames = onOpenFunGames
                        )
                    }
                    item(key = "home_gym_studio", contentType = "card") {
                        GymStudioQuickCard(
                            bundle = bundle,
                            metrics = metrics,
                            onOpenGym = onOpenGym
                        )
                    }
                    item(key = "home_quick_journal", contentType = "card") {
                        QuickSleepJournalCard(
                            latestSession = latestSession,
                            metrics = metrics,
                            onOpenDictateDialog = { showJournalMicDialog = true }
                        )
                    }
                    item(key = "home_last_night_summary", contentType = "card") {
                        LastNightSummaryCard(
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            pendingState = pendingState,
                            nowMs = deviceClock.nowMs,
                            thresholdLabel = thresholdLabel,
                            metrics = metrics,
                            onOpenSleepReport = onOpenSleepReport
                        )
                    }
                    item(key = "home_hr_summary", contentType = "card") {
                        DailySleepHeartRateSummaryCardSection(
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            profile = profile,
                            pendingState = pendingState,
                            vitals = vitals,
                            nowMs = deviceClock.nowMs,
                            metrics = metrics,
                            onOpenVitals = onOpenVitals,
                            onOpenConnectSmartwatch = onOpenConnectSmartwatch
                        )
                    }
                    item(key = "home_daily_motivation", contentType = "card") {
                        DailyMotivationCard(
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            latestMotivation = latestMotivation,
                            metrics = metrics,
                            onOpenSleepReport = onOpenSleepReport
                        )
                    }
                    item(key = "home_milestones", contentType = "card") {
                        MilestonesCard(
                            bundle = bundle,
                            profile = profile,
                            sleepGoalPreferences = sleepGoalPreferences,
                            metrics = metrics
                        )
                    }
                    item(key = "home_smart_alarm", contentType = "card") {
                        SmartAlarmCard(
                            recommendation = smartAlarmRecommendation,
                            metrics = metrics,
                            onToggleEnabled = handleSmartAlarmToggle,
                            onAdjustTargetAlarmMinutes = onUpdateSmartAlarmTarget,
                            onOpenSleepSettings = onOpenSleepSettings,
                            onTestSmartAlarm = triggerTestAlarm
                        )
                    }
                    item(key = "home_daily_wellness", contentType = "card") {
                        DailyWellnessCard(
                            sleepGoalPreferences = sleepGoalPreferences,
                            latestSession = latestSession,
                            latestRecovery = latestRecovery,
                            sessions = bundle.sessions,
                            stepsToday = vitals.effectiveStepsToday,
                            profile = profile,
                            metrics = metrics,
                            onOpenSleepGoals = onOpenSleepGoals
                        )
                    }
                    item(key = "home_wellness_tips", contentType = "card") {
                        DailyWellnessTipsCard(
                            tipState = wellnessTipState,
                            metrics = metrics,
                            onNextTip = onNextWellnessTip,
                            onToggleCompleted = onToggleWellnessTipCompleted,
                            onToggleAvoidCompleted = onToggleAvoidCompletedTips,
                            onToggleCategory = onToggleWellnessCategory,
                            onResetHistory = onResetWellnessTipHistory
                        )
                    }
                }

                item(key = "home_footer", contentType = "footer") {
                    com.example.ui.components.CreatedByFooter(
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }
            }
        }
    }

    if (showJournalMicDialog) {
        SleepJournalMicDialog(
            initialNotes = latestSession?.notes.orEmpty(),
            onDismiss = { showJournalMicDialog = false },
            onSave = { dictatedNote ->
                onSaveJournalNote(latestSession?.id, dictatedNote)
                showJournalMicDialog = false
            }
        )
    }

    if (showScoreBarPicker) {
        ScoreBarStylePickerDialog(
            selectedConfig = scoreBarConfig,
            previewSleepScore = latestSession?.sleepScore,
            previewRecoveryScore = latestRecovery?.recoveryScore,
            onUpdateConfig = onUpdateScoreBarConfig,
            onResetDefault = onResetScoreBarConfig,
            onDismiss = { showScoreBarPicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeHeaderSection(
    greeting: String,
    greetingIcon: ImageVector,
    deviceClock: DeviceClockSnapshot,
    profile: UserProfile?,
    pendingState: PendingRestState,
    permissions: DevicePermissionSnapshot,
    isScanning: Boolean,
    nightScannerStatus: NightScannerRuntimeStatus,
    metrics: SomnaLayoutMetrics,
    onRunScan: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onStartNightScanner: () -> Unit,
    onStopNightScanner: () -> Unit,
    onSelectMinScreenOffMinutes: (Long) -> Unit,
    onOpenSleepSettings: () -> Unit,
    isNightMode: Boolean,
    onToggleNightMode: (Boolean) -> Unit
) {
    val thresholdMin = pendingState.minScreenOffMinutes.coerceIn(30L, 360L)
    val thresholdLabel = if (thresholdMin % 60L == 0L) {
        "${thresholdMin / 60L}h"
    } else {
        SleepCalculator.formatDuration(thresholdMin)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val headerLogoScale = remember { Animatable(0.55f) }
                val headerRingSweep = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    launch {
                        headerLogoScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                    }
                    launch {
                        headerRingSweep.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
                        )
                    }
                }
                val logoSize = if (metrics.isNarrow) 46.dp else 50.dp
                val ringPrimary = SomnaPrimaryPurple
                val ringTeal = SomnaRecoveryTeal
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(logoSize)
                        .graphicsLayer {
                            scaleX = headerLogoScale.value
                            scaleY = headerLogoScale.value
                        }
                        .testTag("home_brand_logo")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.dp.toPx()
                        val inset = strokePx / 2f
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    ringPrimary,
                                    ringTeal,
                                    ringPrimary
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * headerRingSweep.value,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFFEFEFE),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.zora_brand_logo),
                            contentDescription = "ZORA Brand Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = greetingIcon,
                            contentDescription = null,
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$greeting, ${profile?.displayName ?: "Sleeper"}",
                            style = if (metrics.isNarrow) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                            color = SomnaTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (pendingState.sessionStatus == SessionStatus.REST_ACTIVE.name) {
                            val activeStart = pendingState.observedScreenOffStartMs
                                ?: pendingState.screenOffAtMs
                                ?: pendingState.estimatedRestStartMs
                            "ZORA • Tracking ${thresholdLabel}+ screen-off sleep since ${SleepCalculator.formatTimeOfDay(activeStart)}"
                        } else if (permissions.hasUsageAccess) {
                            "ZORA • Auto ${thresholdLabel}+ screen-off tracking (closes on wake)"
                        } else {
                            "ZORA • Screen-off ${thresholdLabel}+ tracking active (grant Usage Access for deeper stats)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onToggleNightMode(!isNightMode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isNightMode) SomnaPrimaryPurple.copy(alpha = 0.22f) else SomnaCard,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isNightMode) SomnaPrimaryPurple else SomnaBorder
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_night_mode_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = if (isNightMode) {
                                "Night Mode enabled, tap to disable"
                            } else {
                                "Night Mode disabled, tap to enable high-contrast dark mode"
                            },
                            tint = if (isNightMode) SomnaPrimaryPurple else SomnaTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onRunScan,
                    enabled = !isScanning,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scan_now_button"),
                    contentPadding = PaddingValues(horizontal = if (metrics.isNarrow) 10.dp else 14.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = SomnaPrimaryPurple,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = SomnaPrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Scan",
                            color = SomnaPrimaryPurple,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Live Mobile Clock & Circadian Schedule Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_mobile_clock_banner"),
            shape = RoundedCornerShape(16.dp),
            color = SomnaCard,
            border = BorderStroke(
                1.dp,
                if (deviceClock.isInNightWindow) SomnaPrimaryPurple.copy(alpha = 0.55f) else SomnaBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "${deviceClock.phaseTitle} • Mobile Time",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (deviceClock.isInNightWindow) SomnaPrimaryPurple else SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (deviceClock.countdownText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = deviceClock.countdownText,
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = deviceClock.formattedClock.ifBlank { "--:--" },
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaPrimaryPurple,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = listOfNotNull(
                            deviceClock.formattedDate.takeIf { it.isNotBlank() },
                            deviceClock.timeZoneDisplay.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
        }

        // Night Sleep Control & Background Screen-Off Scanner Card (10:00 PM+ • 1h Off Default -> Closes on Wake)
        val nightStartMin = profile?.nightWindowStartMinutes ?: UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES
        val nightEndMin = profile?.nightWindowEndMinutes ?: UsageInactivityTracker.DEFAULT_NIGHT_END_MINUTES
        val nightStartLabel = SleepCalculator.formatMinutesOfDay(nightStartMin)
        val nightEndLabel = SleepCalculator.formatMinutesOfDay(nightEndMin)
        val isScannerRunning = nightScannerStatus.isRunning
        val isSleepControlActive = nightScannerStatus.reachedThreshold ||
            pendingState.sessionStatus == SessionStatus.REST_ACTIVE.name
        val scannerAccent = when {
            isSleepControlActive -> SomnaRecoveryTeal
            isScannerRunning -> SomnaPrimaryPurple
            deviceClock.isInNightWindow -> SomnaPrimaryPurple
            else -> SomnaTextSecondary
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("night_sleep_control_card"),
            shape = RoundedCornerShape(16.dp),
            color = SomnaCard,
            border = BorderStroke(
                1.dp,
                if (isScannerRunning || isSleepControlActive) scannerAccent.copy(alpha = 0.6f) else SomnaBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = scannerAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Night Sleep Control ($nightStartLabel+ • $thresholdLabel Off)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SomnaTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    SomnaStatusBadge(
                        text = when {
                            isSleepControlActive -> "$thresholdLabel Sleep Active"
                            isScannerRunning -> "Scanner Running"
                            deviceClock.isInNightWindow -> "Night Window Open"
                            else -> "Standby"
                        },
                        icon = if (isScannerRunning || isSleepControlActive) Icons.Rounded.Sensors else Icons.Rounded.Bedtime,
                        tint = scannerAccent
                    )
                }

                Text(
                    text = when {
                        isScannerRunning -> nightScannerStatus.statusMessage
                        deviceClock.isInNightWindow ->
                            "Night window active ($nightStartLabel – $nightEndLabel). Start the background scanner so ${thresholdLabel}+ screen-off sleep tracks automatically until your phone wakes."
                        else ->
                            "Monitors device time ($nightStartLabel – $nightEndLabel). Runs a background screen-off scanner after $nightStartLabel for ${thresholdLabel}+ until your mobile turns back on."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Time option:",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                        listOf(60L, 120L, 180L).forEach { optionMin ->
                            val selected = thresholdMin == optionMin
                            val optionLabel = "${optionMin / 60L}h"
                            Surface(
                                onClick = { onSelectMinScreenOffMinutes(optionMin) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SomnaPrimaryPurple else SomnaBorder
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("night_threshold_option_$optionLabel")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = optionLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onOpenSleepSettings,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_open_sleep_settings_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SomnaBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize sleep window and inactivity settings",
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Customize",
                                color = SomnaTextPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (isScannerRunning) {
                            OutlinedButton(
                                onClick = onStopNightScanner,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("night_scanner_toggle_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = stringResource(R.string.night_scanner_stop),
                                    color = SomnaSoftRose,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Button(
                                onClick = onStartNightScanner,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("night_scanner_toggle_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sensors,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Run Night Scanner",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!permissions.hasUsageAccess) {
            SomnaGlowCard(
                glowColor = SomnaWarningAmber,
                glowAlpha = 0.14f,
                contentPadding = metrics.cardPadding,
                onClick = onOpenUsageSettings
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = SomnaWarningAmber
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Usage Access for Automatic Sleep Tracking",
                            style = MaterialTheme.typography.titleMedium,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = "Tap to allow ZORA to detect your last phone screen-off at night and first morning activity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDualScoreCards(
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    thresholdLabel: String,
    scoreBarConfig: ScoreBarConfig,
    metrics: SomnaLayoutMetrics,
    onOpenSleepReport: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenScoreBarPicker: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            onClick = onOpenScoreBarPicker,
            shape = RoundedCornerShape(14.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("home_customize_score_bar_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Score Bar: ${scoreBarConfig.model.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${scoreBarConfig.sizeScale.label} • Customize",
                        style = MaterialTheme.typography.labelMedium,
                        color = SomnaRecoveryTeal
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Customize score bar model",
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        val sleepSideProgress = remember { Animatable(0f) }
        val recoverySideProgress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            launch {
                sleepSideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(90L)
                recoverySideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
        }

        AdaptivePair(
            stackVertically = metrics.isUltraNarrow,
            spacing = 12.dp,
            first = { mod ->
                val p = sleepSideProgress.value
                SomnaGlowCard(
                    modifier = mod
                        .graphicsLayer {
                            translationX = -(1f - p) * 28.dp.toPx()
                            val scale = 0.94f + (0.06f * p)
                            scaleX = scale
                            scaleY = scale
                            alpha = p.coerceIn(0f, 1f)
                        }
                        .testTag("home_sleep_score_card"),
                    glowColor = SomnaPrimaryPurple,
                    glowAlpha = 0.18f,
                    contentPadding = metrics.cardPadding,
                    onClick = onOpenSleepReport
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = SomnaPrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sleep Score",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SomnaRadialGauge(
                            score = latestSession?.sleepScore,
                            label = "out of 100",
                            accentColor = SomnaPrimaryPurple,
                            size = metrics.compactGaugeSize,
                            strokeWidth = if (metrics.isNarrow) 8.dp else 10.dp,
                            scoreBarModel = scoreBarConfig.model,
                            scoreBarConfig = scoreBarConfig,
                            animateFromZeroOnAppear = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val sleepDurText = if (latestSession != null) {
                            SleepCalculator.formatDuration(
                                latestSession.actualSleepMinutes ?: latestSession.totalRestMinutes
                            )
                        } else {
                            "No session yet"
                        }
                        Text(
                            text = sleepDurText,
                            style = MaterialTheme.typography.labelLarge,
                            color = SomnaPrimaryPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (latestSession != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${SleepCalculator.formatShortDate(latestSession.sessionDateKey)} • ${SleepCalculator.formatTimeOfDay(latestSession.effectiveStartMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            second = { mod ->
                val p = recoverySideProgress.value
                SomnaGlowCard(
                    modifier = mod
                        .graphicsLayer {
                            translationX = (1f - p) * 28.dp.toPx()
                            val scale = 0.94f + (0.06f * p)
                            scaleX = scale
                            scaleY = scale
                            alpha = p.coerceIn(0f, 1f)
                        }
                        .testTag("home_recovery_score_card"),
                    glowColor = SomnaRecoveryTeal,
                    glowAlpha = 0.18f,
                    contentPadding = metrics.cardPadding,
                    onClick = onOpenRecovery
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = SomnaRecoveryTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Recovery",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SomnaRadialGauge(
                            score = latestRecovery?.recoveryScore,
                            label = RecoveryStatus.fromRaw(latestRecovery?.recoveryStatus).label,
                            accentColor = SomnaRecoveryTeal,
                            size = metrics.compactGaugeSize,
                            strokeWidth = if (metrics.isNarrow) 8.dp else 10.dp,
                            scoreBarModel = scoreBarConfig.model,
                            scoreBarConfig = scoreBarConfig,
                            animateFromZeroOnAppear = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = latestRecovery?.hrvRmssdMs?.let { "HRV ${it.toInt()} ms" }
                                ?: latestRecovery?.restingHeartRateBpm?.let { "RHR ${it.toInt()} bpm" }
                                ?: latestRecovery?.stepsCount?.let { "$it steps" }
                                ?: latestRecovery?.recoveryScore?.let { "Readiness $it/100" }
                                ?: "Needs ${thresholdLabel}+ sleep",
                            style = MaterialTheme.typography.labelLarge,
                            color = SomnaRecoveryTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (latestRecovery != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = SleepCalculator.formatShortDate(latestRecovery.measurementDateKey),
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklySleepQualityTrendCard(
    bundle: SomnaDashboardBundle,
    nowMs: Long,
    thresholdLabel: String,
    metrics: SomnaLayoutMetrics,
    onOpenAnalytics: () -> Unit
) {
    val todayDateKey = SleepCalculator.dateKeyForEpoch(nowMs)
    val weeklyPoints = remember(bundle.sessions, bundle.recoveryRecords, todayDateKey) {
        SleepCalculator.buildWeeklySleepTrend(
            sessions = bundle.sessions,
            recoveryRecords = bundle.recoveryRecords,
            anchorNowMs = nowMs
        )
    }
    val defaultSelectedIdx = remember(weeklyPoints) {
        weeklyPoints.indexOfLast { it.sleepScore != null }.takeIf { it >= 0 } ?: 6
    }
    var selectedIdx by remember(defaultSelectedIdx) {
        mutableIntStateOf(defaultSelectedIdx)
    }
    var chartMode by remember { mutableStateOf(WeeklySleepChartMode.COMPOSED) }
    val activePoint = weeklyPoints.getOrNull(selectedIdx)

    val loggedPoints = remember(weeklyPoints) { weeklyPoints.mapNotNull { it.sleepScore } }
    val (weeklyAvg, weeklyBest, progressDelta) = remember(loggedPoints) {
        val avg = if (loggedPoints.isNotEmpty()) loggedPoints.average().roundToLong() else null
        val best = loggedPoints.maxOrNull()
        val delta = if (loggedPoints.size >= 2) loggedPoints.last() - loggedPoints.first() else null
        Triple(avg, best, delta)
    }

    SomnaGlowCard(
        modifier = Modifier.testTag("home_weekly_sleep_trend_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.16f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Weekly Sleep Scores",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${loggedPoints.size}/7 days")
                            if (weeklyAvg != null) append(" • Avg $weeklyAvg")
                            if (weeklyBest != null) append(" • Best $weeklyBest")
                            if (progressDelta != null) {
                                val sign = if (progressDelta >= 0) "+" else ""
                                append(" • $sign$progressDelta pts")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if ((progressDelta ?: 0L) >= 0L) SomnaRecoveryTeal else SomnaWarningAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            TextButton(
                onClick = onOpenAnalytics,
                modifier = Modifier.testTag("weekly_trend_open_analytics_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaPrimaryPurple
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chart View Switcher (Composed / Daily Bars / Trend Line)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeeklySleepChartMode.entries.forEach { mode ->
                val isModeSelected = chartMode == mode
                Surface(
                    onClick = { chartMode = mode },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isModeSelected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (isModeSelected) SomnaPrimaryPurple else SomnaBorder
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("weekly_chart_mode_${mode.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isModeSelected) SomnaPrimaryPurple else SomnaTextSecondary,
                            fontWeight = if (isModeSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (activePoint != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SomnaElevatedCard,
                border = BorderStroke(1.dp, SomnaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${activePoint.dayLabel}, ${activePoint.shortDateLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaTextPrimary
                    )
                    if (activePoint.sleepScore != null) {
                        val vsAvgText = weeklyAvg?.let { avg ->
                            val diff = activePoint.sleepScore - avg
                            val sign = if (diff >= 0L) "+" else ""
                            " ($sign$diff vs avg)"
                        } ?: ""
                        val recText = activePoint.recoveryScore?.let { " • Rec $it/100" } ?: ""
                        Text(
                            text = "Score ${activePoint.sleepScore}/100$vsAvgText • ${SleepCalculator.formatDuration(activePoint.totalSleepMinutes)}$recText",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activePoint.sleepScore >= 80L) SomnaRecoveryTeal else SomnaPrimaryPurple
                        )
                    } else {
                        Text(
                            text = "No ${thresholdLabel}+ sleep logged",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        WeeklySleepQualityChart(
            points = weeklyPoints,
            selectedIndex = selectedIdx,
            onSelectIndex = { selectedIdx = it },
            chartHeight = metrics.chartHeight.coerceAtMost(168.dp),
            chartMode = chartMode
        )

        if (loggedPoints.size < 2) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap any day bar or label above to inspect details. Log 2+ days of ${thresholdLabel}+ sleep to plot your full weekly trend curve.",
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LastNightSummaryCard(
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    pendingState: PendingRestState,
    nowMs: Long,
    thresholdLabel: String,
    metrics: SomnaLayoutMetrics,
    onOpenSleepReport: () -> Unit
) {
    SomnaGlowCard(
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.12f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenSleepReport
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (latestSession != null) {
                    "Sleep & Recovery • ${SleepCalculator.formatShortDate(latestSession.sessionDateKey)}"
                } else {
                    "Sleep & Recovery Summary"
                },
                style = MaterialTheme.typography.titleLarge,
                color = SomnaTextPrimary
            )
            if (latestSession != null) {
                val isMeasured = latestSession.hasVerifiedSleepDuration
                val isCompleted = latestSession.sessionStatus == SessionStatus.COMPLETED.name
                SomnaStatusBadge(
                    text = when {
                        isMeasured -> "Measured Sleep"
                        isCompleted -> "Closed Session"
                        else -> "Active Tracking"
                    },
                    icon = if (isMeasured || isCompleted) Icons.Rounded.Verified else Icons.Rounded.Sensors,
                    tint = if (isMeasured || isCompleted) SomnaRecoveryTeal else SomnaPrimaryPurple
                )
            }
        }

        if (pendingState.sessionStatus == SessionStatus.REST_ACTIVE.name &&
            pendingState.estimatedRestStartMs > 0L
        ) {
            val liveElapsedMin = ((nowMs - pendingState.estimatedRestStartMs) / 60000L).coerceAtLeast(0L)
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SomnaPrimaryPurple.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Screen-off sleep tracking active (${SleepCalculator.formatDuration(liveElapsedMin)} since ${SleepCalculator.formatTimeOfDay(pendingState.estimatedRestStartMs)}). Automatically closes when mobile wakes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaPrimaryPurple,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (latestSession == null) {
            Text(
                text = "No completed ${thresholdLabel}+ screen-off sleep yet. Leave your mobile screen off for $thresholdLabel or more after 10:00 PM — tracking runs automatically and closes with your full sleep & recovery report as soon as your phone wakes.",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.sleep_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary.copy(alpha = 0.8f)
            )
        } else {
            val restText = SleepCalculator.formatDuration(latestSession.totalRestMinutes)
            val sleepText = latestSession.actualSleepMinutes?.let { SleepCalculator.formatDuration(it) }
            val totalSleptDisplay = sleepText ?: restText
            val recScore = latestRecovery?.recoveryScore
            val recStatus = RecoveryStatus.fromRaw(latestRecovery?.recoveryStatus).label
            val recoveryDisplay = if (recScore != null) "$recScore/100 ($recStatus)" else recStatus

            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = "Screen Off / Start",
                    value = SleepCalculator.formatTimeOfDay(latestSession.effectiveStartMs)
                )
                SummaryMetricColumn(
                    label = "Mobile Working / Wake",
                    value = latestSession.effectiveWakeMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "Active"
                )
                SummaryMetricColumn(
                    label = if (sleepText != null) "Actual Sleep" else "Total Slept",
                    value = totalSleptDisplay,
                    highlight = SomnaPrimaryPurple
                )
                SummaryMetricColumn(
                    label = "Recovery",
                    value = recoveryDisplay,
                    highlight = SomnaRecoveryTeal
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            val wakeSummary = latestSession.effectiveWakeMs?.let {
                SleepCalculator.formatTimeOfDay(it)
            } ?: "currently resting"
            Text(
                text = "Slept $totalSleptDisplay (${SleepCalculator.formatTimeOfDay(latestSession.effectiveStartMs)} → $wakeSummary) • Recovery: $recoveryDisplay • ${DetectionSource.fromRaw(latestSession.detectionSource).label}",
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
        }
    }
}

@Composable
private fun DailySleepHeartRateSummaryCardSection(
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    profile: UserProfile?,
    pendingState: PendingRestState,
    vitals: VitalsSnapshot,
    nowMs: Long,
    metrics: SomnaLayoutMetrics,
    onOpenVitals: () -> Unit,
    onOpenConnectSmartwatch: () -> Unit
) {
    val nightStartMin = profile?.nightWindowStartMinutes ?: pendingState.nightWindowStartMinutes
    val nightEndMin = profile?.nightWindowEndMinutes ?: pendingState.nightWindowEndMinutes
    val (winStart, winEnd) = remember(latestSession, nightStartMin, nightEndMin, nowMs) {
        SleepCalculator.resolveSleepWindowBounds(
            session = latestSession,
            nightWindowStartMinutes = nightStartMin,
            nightWindowEndMinutes = nightEndMin,
            anchorNowMs = nowMs
        )
    }
    val combinedSamples = remember(vitals.latestSleepHeartRateSamples, vitals.hcVitals) {
        vitals.latestSleepHeartRateSamples.ifEmpty {
            vitals.hcVitals?.heartRateSamples.orEmpty()
        }
    }
    val restingBpm = vitals.hcVitals?.restingHeartRateBpm
        ?: latestRecovery?.restingHeartRateBpm
        ?: profile?.baselineRestingHr
    val hrSummary = remember(combinedSamples, winStart, winEnd, restingBpm) {
        SleepCalculator.buildSleepWindowHeartRateSummary(
            samples = combinedSamples,
            windowStartMs = winStart,
            windowEndMs = winEnd,
            restingHeartRateBpm = restingBpm
        )
    }
    val subtitle = if (latestSession != null) {
        "${SleepCalculator.formatShortDate(latestSession.sessionDateKey)} • ${SleepCalculator.formatTimeOfDay(winStart)} – ${SleepCalculator.formatTimeOfDay(winEnd)}"
    } else {
        "Sleep Window • ${SleepCalculator.formatTimeOfDay(winStart)} – ${SleepCalculator.formatTimeOfDay(winEnd)}"
    }
    DailySleepHeartRateSummaryCard(
        summary = hrSummary,
        metrics = metrics,
        title = "Daily Sleep Heart Rate",
        subtitle = subtitle,
        onOpenVitals = onOpenVitals,
        onConnectWearable = onOpenConnectSmartwatch
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyMotivationCard(
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    latestMotivation: MotivationHistoryEntry?,
    metrics: SomnaLayoutMetrics,
    onOpenSleepReport: () -> Unit
) {
    val context = LocalContext.current
    val displayScore = latestSession?.sleepScore
    val displayRec = latestRecovery?.recoveryScore
    val displayDur = latestSession?.let {
        SleepCalculator.formatDuration(it.actualSleepMinutes ?: it.totalRestMinutes)
    }
    val motivationText = latestMotivation?.messageText
        ?: "Every restful evening matters. ZORA automatically watches for your nighttime wind-down so you can rest peacefully without extra steps."

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = SomnaCard,
        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f))
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_somna_aurora_1795427483484),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SomnaSecondaryPurple.copy(alpha = 0.14f),
                                SomnaCard.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
            Column(modifier = Modifier.padding(metrics.cardPadding)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "DAILY MOTIVATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaPrimaryPurple
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "\"$motivationText\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = SomnaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                if (displayScore != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SomnaStatusBadge(
                            text = "Sleep $displayScore/100",
                            icon = Icons.Rounded.Bedtime,
                            tint = SomnaPrimaryPurple
                        )
                        if (displayRec != null) {
                            SomnaStatusBadge(
                                text = "Recovery $displayRec/100",
                                icon = Icons.Rounded.Bolt,
                                tint = SomnaRecoveryTeal
                            )
                        }
                        if (displayDur != null) {
                            SomnaStatusBadge(
                                text = displayDur,
                                icon = Icons.Rounded.CheckCircle,
                                tint = SomnaTextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                AdaptivePair(
                    stackVertically = metrics.isUltraNarrow,
                    spacing = 10.dp,
                    first = { mod ->
                        OutlinedButton(
                            onClick = {
                                val shareBody = buildString {
                                    append("ZORA Morning Report\n")
                                    if (displayScore != null) append("Sleep Score: $displayScore/100\n")
                                    if (displayRec != null) append("Recovery Score: $displayRec/100\n")
                                    if (displayDur != null) append("Duration: $displayDur\n")
                                    append("\"$motivationText\"")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        intent,
                                        context.getString(R.string.share_motivation_chooser)
                                    )
                                )
                            },
                            modifier = mod
                                .height(48.dp)
                                .testTag("share_motivation_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SomnaBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = SomnaTextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    },
                    second = { mod ->
                        Button(
                            onClick = onOpenSleepReport,
                            modifier = mod
                                .height(48.dp)
                                .testTag("view_sleep_report_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SomnaPrimaryPurple,
                                contentColor = SomnaOnAccent
                            )
                        ) {
                            Text("Sleep Report", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MilestonesCard(
    bundle: SomnaDashboardBundle,
    profile: UserProfile?,
    sleepGoalPreferences: SleepGoalPreferences,
    metrics: SomnaLayoutMetrics
) {
    val activeGoalMinutes = if (sleepGoalPreferences.hasSavedCustomGoal) {
        sleepGoalPreferences.targetSleepDurationMinutes
    } else {
        profile?.sleepGoalMinutes ?: sleepGoalPreferences.targetSleepDurationMinutes
    }
    SomnaGlowCard(
        glowColor = SomnaRecoveryTeal,
        glowAlpha = 0.1f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = SomnaWarningAmber
                )
                Text(
                    text = "Consistency & Milestones",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
            }
            Text(
                text = "${profile?.streakCount ?: 0L}d Streak",
                style = MaterialTheme.typography.labelLarge,
                color = SomnaRecoveryTeal
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        val best = profile?.personalBestSleepMinutes ?: 0L
        Text(
            text = if (best > 0L) {
                "Personal best rest: ${SleepCalculator.formatDuration(best)} • Goal: ${SleepCalculator.formatDuration(activeGoalMinutes)}"
            } else {
                "Sleep Goal: ${SleepCalculator.formatDuration(activeGoalMinutes)} • Build consistency at your own pace."
            },
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )

        if (bundle.achievements.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bundle.achievements, key = { it.id }) { ach ->
                    SomnaStatusBadge(
                        text = ach.title,
                        icon = Icons.Rounded.EmojiEvents,
                        tint = SomnaWarningAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyWellnessCard(
    sleepGoalPreferences: SleepGoalPreferences,
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    sessions: List<SleepSession>,
    stepsToday: Long?,
    profile: UserProfile?,
    metrics: SomnaLayoutMetrics,
    onOpenSleepGoals: () -> Unit
) {
    val goalInsight = remember(sleepGoalPreferences, latestSession) {
        SleepGoalPreferencesStore.buildPersonalizedInsight(
            preferences = sleepGoalPreferences,
            latestSession = latestSession
        )
    }
    val recoveryIndex = remember(sessions, latestRecovery, stepsToday, profile) {
        SleepScoreCalculator.calculateRecoveryIndexFromRecords(
            sessions = sessions,
            latestRecovery = latestRecovery,
            stepsToday = stepsToday ?: latestRecovery?.stepsCount,
            profile = profile
        )
    }
    SomnaGlowCard(glowAlpha = 0.08f, contentPadding = metrics.cardPadding) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Personalized Sleep Insight",
                style = MaterialTheme.typography.titleMedium,
                color = SomnaTextPrimary,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenSleepGoals) {
                Text(
                    text = "Edit Goal",
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaPrimaryPurple
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = goalInsight,
            style = MaterialTheme.typography.bodyMedium,
            color = SomnaTextSecondary
        )
        if (latestSession != null || latestRecovery != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Recovery Index: ${recoveryIndex.readinessScore}/100 (${recoveryIndex.tier.label}) • ${recoveryIndex.correlationMode.label}",
                style = MaterialTheme.typography.labelMedium,
                color = SomnaRecoveryTeal
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = recoveryIndex.summaryInsight,
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
        }
        if (latestRecovery != null) {
            Spacer(modifier = Modifier.height(12.dp))
            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = "HRV",
                    value = latestRecovery.hrvRmssdMs?.let { "${it.toInt()} ms" } ?: "--"
                )
                SummaryMetricColumn(
                    label = "Resting HR",
                    value = latestRecovery.restingHeartRateBpm?.let { "${it.toInt()} bpm" } ?: "--"
                )
                SummaryMetricColumn(
                    label = "Steps",
                    value = (stepsToday ?: latestRecovery.stepsCount)?.toString() ?: "--"
                )
            }
        }
    }
}

@Composable
private fun DailyVitalsQuickCard(
    vitals: VitalsSnapshot,
    latestSession: SleepSession?,
    latestRecovery: RecoveryRecord?,
    pendingState: PendingRestState,
    metrics: SomnaLayoutMetrics,
    onOpenVitals: () -> Unit
) {
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val stepsToday = vitals.effectiveStepsToday ?: latestRecovery?.stepsCount
    val wakeMs = latestSession?.effectiveWakeMs ?: pendingState.estimatedWakeMs
    val bpm = vitals.effectiveLatestHeartRateBpm
        ?: vitals.hcVitals?.restingHeartRateBpm?.roundToLong()
        ?: latestRecovery?.restingHeartRateBpm?.roundToLong()

    SomnaGlowCard(
        modifier = Modifier.testTag("home_vitals_quick_card"),
        glowColor = SomnaSoftRose,
        glowAlpha = 0.12f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenVitals
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonitorHeart,
                    contentDescription = null,
                    tint = SomnaSoftRose,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Steps, Waking & Heartbeat",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Vitals",
                tint = SomnaTextSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AdaptiveMetricRow {
            SummaryMetricColumn(
                label = "Steps Today",
                value = stepsToday?.let { numberFmt.format(it) } ?: "--",
                highlight = SomnaRecoveryTeal
            )
            SummaryMetricColumn(
                label = "Wake-Up",
                value = wakeMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "--",
                highlight = SomnaWarningAmber
            )
            SummaryMetricColumn(
                label = "Heartbeat",
                value = bpm?.let { "$it bpm" } ?: "--",
                highlight = SomnaSoftRose
            )
        }
    }
}

@Composable
private fun AiCoachQuickCard(
    metrics: SomnaLayoutMetrics,
    onOpenCoach: () -> Unit,
    onOpenLiveAi: () -> Unit = onOpenCoach
) {
    SomnaGlowCard(
        modifier = Modifier.testTag("home_ai_coach_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.2f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenCoach
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaPrimaryPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SomnaPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZORA AI • Live Voice & Chat",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Talk to Female / Male human AI in English & മലയാളം",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenLiveAi)
                    .testTag("home_open_live_ai_button"),
                shape = RoundedCornerShape(999.dp),
                color = SomnaRecoveryTeal.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Live AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaRecoveryTeal,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open Live AI voice character",
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FunGamesQuickCard(
    metrics: SomnaLayoutMetrics,
    onOpenFunGames: () -> Unit
) {
    SomnaGlowCard(
        modifier = Modifier.testTag("home_fun_games_card"),
        glowColor = SomnaRecoveryTeal,
        glowAlpha = 0.22f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenFunGames
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaRecoveryTeal.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.5f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZORA Fun Arcade • Beat App Overuse",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "2048, Reflex Tap, Memory Match & Pattern Glow — മറ്റ് ആപ്പുകൾ മാറ്റി വെച്ച് കളിക്കാം!",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ZORA Fun Arcade",
                tint = SomnaRecoveryTeal
            )
        }
    }
}

@Composable
private fun GymStudioQuickCard(
    bundle: SomnaDashboardBundle,
    metrics: SomnaLayoutMetrics,
    onOpenGym: () -> Unit
) {
    val gymSummary = bundle.gymDailySummary
    val workoutFocus = gymSummary?.selectedWorkoutTitles?.takeIf { it.isNotEmpty() }
        ?.joinToString(" + ") ?: "Push Day"
    val waterLine = if (gymSummary != null) {
        String.format(Locale.US, "%.1f / %.1f L water", gymSummary.waterIntakeLiters, gymSummary.waterTargetLiters)
    } else {
        "Track water (L) & recovery"
    }
    val completedTotal = gymSummary?.completedWorkoutsTotal ?: bundle.gymWorkouts.size

    SomnaGlowCard(
        modifier = Modifier.testTag("home_gym_card"),
        glowColor = SomnaWarningAmber,
        glowAlpha = 0.18f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenGym
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaWarningAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = null,
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZORA GYM • Workouts, Diet & Water",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$workoutFocus • $waterLine • $completedTotal logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open ZORA GYM Studio",
                tint = SomnaWarningAmber
            )
        }
    }
}

@Composable
private fun QuickSleepJournalCard(
    latestSession: SleepSession?,
    metrics: SomnaLayoutMetrics,
    onOpenDictateDialog: () -> Unit
) {
    SomnaGlowCard(
        modifier = Modifier.testTag("home_sleep_journal_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.16f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenDictateDialog
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaPrimaryPurple.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = SomnaPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Morning Sleep & Dream Journal",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = latestSession?.notes?.takeIf { it.isNotBlank() }
                            ?: "Tap to dictate quick morning sleep feel or dreams by voice",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenDictateDialog,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("home_dictate_journal_button"),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Dictate", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SmartwatchQuickCard(
    bundle: SomnaDashboardBundle,
    smartwatchState: SmartwatchConnectionState,
    metrics: SomnaLayoutMetrics,
    onOpenConnectSmartwatch: () -> Unit
) {
    val savedWatches = bundle.connectedDevices.filter { it.platformSource == DeviceSource.WEAR_OS.name }
    val activeWatch = smartwatchState as? SmartwatchConnectionState.Connected
    val connectedSaved = savedWatches.firstOrNull { it.syncStatus == DeviceSyncStatus.CONNECTED.name }

    val titleText = when {
        activeWatch != null -> "Smartwatch • ${activeWatch.deviceName}"
        connectedSaved != null -> "Smartwatch • ${connectedSaved.deviceName}"
        savedWatches.isNotEmpty() -> "Smartwatch • ${savedWatches.first().deviceName}"
        else -> "Connect Smartwatch"
    }
    val subtitleText = when {
        activeWatch != null -> buildList {
            activeWatch.liveHeartRateBpm?.let { add("$it BPM live") }
            activeWatch.batteryPercent?.let { add("Battery $it%") }
            if (isEmpty()) add("BLE connected • Tap to manage")
        }.joinToString(" • ")
        connectedSaved != null -> "Syncing via Health Connect • Tap to scan Bluetooth"
        savedWatches.isNotEmpty() -> "Tap to reconnect BLE or grant Health Connect sync"
        else -> "Pair Pixel Watch, Galaxy Watch, Wear OS or BLE HR watch"
    }

    SomnaGlowCard(
        modifier = Modifier.testTag("home_connect_smartwatch_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = if (activeWatch != null || connectedSaved != null) 0.2f else 0.12f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenConnectSmartwatch
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaPrimaryPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = SomnaPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Connect Smartwatch",
                tint = SomnaPrimaryPurple
            )
        }
    }
}

@Composable
fun SummaryMetricColumn(
    label: String,
    value: String,
    highlight: Color = SomnaTextPrimary
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SomnaTextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = highlight,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(
    name = "ZORA Home • Standby (Pre-10 PM)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun HomeDashboardStandbyPreview() {
    val previewNowMs = 1_795_560_000_000L
    val sampleBundle = SomnaDashboardBundle(
        profile = UserProfile(
            userId = "preview_user",
            displayName = "Ajith",
            sleepGoalMinutes = 480L,
            preferredBedtimeMinutes = 22L * 60L + 30L,
            preferredWakeMinutes = 6L * 60L + 30L,
            nightWindowStartMinutes = 22L * 60L,
            nightWindowEndMinutes = 11L * 60L,
            streakCount = 4L
        ),
        sessions = listOf(76L, 82L, 88L, 79L, 85L, 91L, 88L).mapIndexed { idx, score ->
            val daysAgo = (6 - idx).toLong()
            val anchorMs = previewNowMs - daysAgo * 24L * 3600_000L
            val dateKey = SleepCalculator.dateKeyForEpoch(anchorMs)
            SleepSession(
                id = "session_$dateKey",
                sessionDateKey = dateKey,
                estimatedRestStartMs = anchorMs - 20L * 3600_000L,
                estimatedWakeMs = anchorMs - 12L * 3600_000L,
                totalRestMinutes = 420L + (idx * 15L),
                sleepScore = score,
                sleepConsistencyScore = 88L,
                sessionStatus = SessionStatus.COMPLETED.name
            )
        }.reversed(),
        recoveryRecords = listOf(72L, 78L, 84L, 76L, 82L, 88L, 86L).mapIndexed { idx, rec ->
            val daysAgo = (6 - idx).toLong()
            val anchorMs = previewNowMs - daysAgo * 24L * 3600_000L
            val dateKey = SleepCalculator.dateKeyForEpoch(anchorMs)
            RecoveryRecord(
                id = "rec_$dateKey",
                measurementDateKey = dateKey,
                recoveryScore = rec,
                recoveryStatus = RecoveryStatus.EXCELLENT.name,
                hrvRmssdMs = 58.0,
                restingHeartRateBpm = 59.0,
                stepsCount = 7850L
            )
        }.reversed(),
        motivationHistory = emptyList(),
        achievements = emptyList(),
        connectedDevices = emptyList()
    )
    SomnaTheme {
        HomeDashboardScreen(
            bundle = sampleBundle,
            pendingState = PendingRestState(),
            permissions = DevicePermissionSnapshot(hasUsageAccess = true),
            vitals = VitalsSnapshot(phoneSensorStepsToday = 7850L, liveWatchBpm = 68L),
            deviceClock = DeviceClockSnapshot(
                nowMs = previewNowMs,
                formattedClock = "9:20 PM",
                formattedDate = "Wed, Nov 25",
                timeZoneDisplay = "IST",
                currentMinuteOfDay = 21L * 60L + 20L,
                isPm = true,
                meridiemLabel = "PM",
                isInNightWindow = false,
                greeting = "Good Evening",
                phaseTitle = "Pre-Sleep Wind-Down",
                countdownText = "Night window starts in 40m"
            ),
            smartwatchState = SmartwatchConnectionState.Disconnected,
            isScanning = false,
            onRunScan = {},
            onOpenSleepReport = {},
            onOpenVitals = {},
            onOpenRecovery = {},
            onOpenCoach = {},
            onOpenConnectSmartwatch = {},
            onOpenUsageSettings = {}
        )
    }
}

@Preview(
    name = "ZORA Home • Night Scanner 1h Active",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun HomeDashboardNightScannerActivePreview() {
    val previewNowMs = 1_795_590_000_000L
    val restStartMs = previewNowMs - 85L * 60_000L
    val sampleBundle = SomnaDashboardBundle(
        profile = UserProfile(
            userId = "preview_user",
            displayName = "Ajith",
            sleepGoalMinutes = 480L,
            nightWindowStartMinutes = 22L * 60L,
            nightWindowEndMinutes = 11L * 60L,
            streakCount = 4L
        ),
        sessions = emptyList(),
        recoveryRecords = emptyList(),
        motivationHistory = emptyList(),
        achievements = emptyList(),
        connectedDevices = emptyList()
    )
    SomnaTheme {
        HomeDashboardScreen(
            bundle = sampleBundle,
            pendingState = PendingRestState(
                estimatedRestStartMs = restStartMs,
                observedScreenOffStartMs = restStartMs,
                minScreenOffMinutes = 60L,
                sessionStatus = SessionStatus.REST_ACTIVE.name
            ),
            permissions = DevicePermissionSnapshot(hasUsageAccess = true),
            vitals = VitalsSnapshot(),
            deviceClock = DeviceClockSnapshot(
                nowMs = previewNowMs,
                formattedClock = "11:45 PM",
                formattedDate = "Wed, Nov 25",
                timeZoneDisplay = "IST",
                currentMinuteOfDay = 23L * 60L + 45L,
                isPm = true,
                meridiemLabel = "PM",
                isInNightWindow = true,
                greeting = "Good Evening",
                phaseTitle = "Night Rest Window Active",
                countdownText = "Auto rest tracking active until 11:00 AM"
            ),
            smartwatchState = SmartwatchConnectionState.Disconnected,
            isScanning = false,
            onRunScan = {},
            onOpenSleepReport = {},
            onOpenVitals = {},
            onOpenRecovery = {},
            onOpenCoach = {},
            onOpenConnectSmartwatch = {},
            onOpenUsageSettings = {},
            nightScannerStatus = NightScannerRuntimeStatus(
                isRunning = true,
                isDeviceScreenOff = true,
                screenOffStartMs = restStartMs,
                nightOverlapMs = 85L * 60_000L,
                thresholdMinutes = 60L,
                remainingToThresholdMs = 0L,
                reachedThreshold = true,
                statusMessage = "Sleep Control Active (1h 25m since 10:20 PM)"
            )
        )
    }
}
