package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.domain.SleepCalculator
import com.example.domain.SmartAlarmCalculator
import com.example.domain.SmartAlarmRecommendation
import com.example.notifications.SomnaNotificationManager
import com.example.tracking.PendingRestState
import com.example.tracking.UsageInactivityTracker
import com.example.ui.components.CustomColorPickerDialog
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.components.ScoreBarStylePickerDialog
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaTheme
import com.example.ui.theme.SomnaThemeOption
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.palette
import com.example.worker.SleepWindowReminderWorker
import kotlin.math.roundToLong

private val SLEEP_WINDOW_START_PRESETS = listOf(
    21L * 60L,        // 9:00 PM
    21L * 60L + 30L,  // 9:30 PM
    22L * 60L,        // 10:00 PM (default)
    22L * 60L + 30L,  // 10:30 PM
    23L * 60L,        // 11:00 PM
    23L * 60L + 30L   // 11:30 PM
)

private val INACTIVITY_DURATION_PRESETS_MIN = listOf(
    30L,  // 30m
    60L,  // 1h (default)
    90L,  // 1h 30m
    120L, // 2h
    180L, // 3h
    240L  // 4h
)

private val SMART_ALARM_TARGET_PRESETS = listOf(
    5L * 60L + 30L, // 5:30 AM
    6L * 60L,       // 6:00 AM
    6L * 60L + 30L, // 6:30 AM
    7L * 60L,       // 7:00 AM (default)
    7L * 60L + 30L, // 7:30 AM
    8L * 60L        // 8:00 AM
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepSettingsScreen(
    profile: UserProfile?,
    pendingState: PendingRestState,
    hasNotificationPermission: Boolean = true,
    onRefreshPermissions: () -> Unit = {},
    isNightMode: Boolean = pendingState.nightModeEnabled,
    onToggleNightMode: (Boolean) -> Unit = {},
    clickSoundsEnabled: Boolean = pendingState.clickSoundsEnabled,
    onToggleClickSounds: (Boolean) -> Unit = {},
    selectedThemeOption: SomnaThemeOption = SomnaThemeOption.fromRaw(pendingState.themeOption),
    onSelectThemeOption: (SomnaThemeOption) -> Unit = {},
    customAccentArgb: Long? = pendingState.customAccentArgb,
    onSetCustomAccentArgb: (Long?) -> Unit = {},
    scoreBarModel: ScoreBarModel = ScoreBarModel.fromRaw(pendingState.scoreBarModel),
    scoreBarConfig: ScoreBarConfig = pendingState.toScoreBarConfig().copy(model = scoreBarModel),
    onSelectScoreBarModel: (ScoreBarModel) -> Unit = {},
    onUpdateScoreBarConfig: (ScoreBarConfig) -> Unit = { onSelectScoreBarModel(it.model) },
    onResetScoreBarConfig: () -> Unit = { onUpdateScoreBarConfig(ScoreBarConfig()) },
    smartAlarmRecommendation: SmartAlarmRecommendation = SmartAlarmCalculator.calculateOptimalWakeTime(
        setAlarmMinutes = pendingState.smartAlarmTargetMinutes,
        recoveryScore = null,
        enabled = pendingState.smartAlarmEnabled
    ),
    onSaveSmartAlarmSettings: (enabled: Boolean, targetMinutes: Long) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit,
    onSaveSettings: (
        nightWindowStartMinutes: Long,
        nightWindowEndMinutes: Long,
        minScreenOffMinutes: Long,
        monitoringEnabled: Boolean,
        preSleepReminderEnabled: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val initialStartMin = (profile?.nightWindowStartMinutes ?: pendingState.nightWindowStartMinutes)
        .coerceIn(0L, 1439L)
    val initialEndMin = (profile?.nightWindowEndMinutes ?: pendingState.nightWindowEndMinutes)
        .coerceIn(0L, 1439L)
    val initialDurationMin = pendingState.minScreenOffMinutes.coerceIn(30L, 360L)
    val initialMonitoring = pendingState.monitoringEnabled
    val initialReminderEnabled = profile?.bedtimeReminderEnabled ?: pendingState.preSleepReminderEnabled
    val initialSmartAlarmEnabled = pendingState.smartAlarmEnabled
    val initialSmartAlarmTarget = SmartAlarmCalculator.wrapMinuteOfDay(pendingState.smartAlarmTargetMinutes)

    var draftStartMin by remember(initialStartMin) { mutableLongStateOf(initialStartMin) }
    var draftEndMin by remember(initialEndMin) { mutableLongStateOf(initialEndMin) }
    var draftDurationMin by remember(initialDurationMin) { mutableLongStateOf(initialDurationMin) }
    var draftMonitoringEnabled by remember(initialMonitoring) { mutableStateOf(initialMonitoring) }
    var draftReminderEnabled by remember(initialReminderEnabled) { mutableStateOf(initialReminderEnabled) }
    var draftSmartAlarmEnabled by remember(initialSmartAlarmEnabled) { mutableStateOf(initialSmartAlarmEnabled) }
    var draftSmartAlarmTarget by remember(initialSmartAlarmTarget) { mutableLongStateOf(initialSmartAlarmTarget) }
    var notifPermissionGranted by remember(hasNotificationPermission) { mutableStateOf(hasNotificationPermission) }
    var sendReminderAfterGrant by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }
    var showScoreBarPicker by remember { mutableStateOf(false) }

    val draftSmartAlarmPreview = remember(
        draftSmartAlarmTarget,
        draftSmartAlarmEnabled,
        smartAlarmRecommendation.recoveryScore,
        smartAlarmRecommendation.recoveryStatus
    ) {
        SmartAlarmCalculator.calculateOptimalWakeTime(
            setAlarmMinutes = draftSmartAlarmTarget,
            recoveryScore = smartAlarmRecommendation.recoveryScore,
            recoveryStatus = smartAlarmRecommendation.recoveryStatus,
            sleepGoalMinutes = profile?.sleepGoalMinutes ?: 480L,
            enabled = draftSmartAlarmEnabled
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
        onRefreshPermissions()
        if (granted && sendReminderAfterGrant) {
            sendReminderAfterGrant = false
            SomnaNotificationManager.showSleepWindowReminderNotification(
                context = context,
                windowStartLabel = SleepCalculator.formatMinutesOfDay(draftStartMin),
                inactivityThresholdLabel = SleepCalculator.formatDuration(draftDurationMin)
            )
        } else {
            sendReminderAfterGrant = false
        }
    }

    val hasChanges = draftStartMin != initialStartMin ||
        draftEndMin != initialEndMin ||
        draftDurationMin != initialDurationMin ||
        draftMonitoringEnabled != initialMonitoring ||
        draftReminderEnabled != initialReminderEnabled ||
        draftSmartAlarmEnabled != initialSmartAlarmEnabled ||
        draftSmartAlarmTarget != initialSmartAlarmTarget

    val startLabel = SleepCalculator.formatMinutesOfDay(draftStartMin)
    val endLabel = SleepCalculator.formatMinutesOfDay(draftEndMin)
    val durationLabel = SleepCalculator.formatDuration(draftDurationMin)
    val reminderLabel = SleepCalculator.formatMinutesOfDay(
        SleepWindowReminderWorker.computeReminderMinuteOfDay(draftStartMin)
    )

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = metrics.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = metrics.horizontalPadding,
                    vertical = metrics.verticalPadding
                ),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sleep_settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = SomnaTextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sleep Control Settings",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SomnaTextPrimary
                            )
                            Text(
                                text = "Customize sleep window start time & inactivity trigger",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                        }
                    }
                }

                // Live Trigger Summary Card
                item {
                    SomnaGlowCard(
                        modifier = Modifier.testTag("sleep_settings_summary_card"),
                        glowColor = if (draftMonitoringEnabled) SomnaPrimaryPurple else SomnaTextSecondary,
                        glowAlpha = if (draftMonitoringEnabled) 0.2f else 0.08f,
                        contentPadding = metrics.cardPadding
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Active Detection Rule",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SomnaTextPrimary
                                )
                            }
                            SomnaStatusBadge(
                                text = if (draftMonitoringEnabled) "Auto Active" else "Paused",
                                icon = if (draftMonitoringEnabled) Icons.Rounded.Sensors else Icons.Rounded.Bedtime,
                                tint = if (draftMonitoringEnabled) SomnaRecoveryTeal else SomnaTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (draftMonitoringEnabled) {
                                val reminderNote = if (draftReminderEnabled) {
                                    " Gentle reminder arrives at $reminderLabel (30m prior)."
                                } else {
                                    ""
                                }
                                "Starting at $startLabel (until $endLabel), when your phone stays screen-off for $durationLabel, ZORA runs the background sleep scanner until your mobile turns back on.$reminderNote"
                            } else {
                                "Automatic background night sleep scanning is paused. Enable the toggle below to resume triggers starting at $startLabel after $durationLabel of inactivity."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SomnaTextSecondary
                        )
                    }
                }

                // Section 1: Sleep Window Start Time (& Morning Cutoff)
                item {
                    SomnaGlowCard(
                        modifier = Modifier.testTag("sleep_settings_window_card"),
                        glowColor = SomnaPrimaryPurple,
                        glowAlpha = 0.14f,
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
                                    imageVector = Icons.Rounded.NightsStay,
                                    contentDescription = null,
                                    tint = SomnaPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Sleep Window Start Time",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                    Text(
                                        text = "Earliest time screen-off counts toward night sleep",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SomnaTextSecondary
                                    )
                                }
                            }
                            Text(
                                text = startLabel,
                                style = MaterialTheme.typography.titleLarge,
                                color = SomnaPrimaryPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Quick Start Time",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SLEEP_WINDOW_START_PRESETS.forEach { presetMin ->
                                val selected = draftStartMin == presetMin
                                Surface(
                                    onClick = { draftStartMin = presetMin },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SomnaPrimaryPurple else SomnaBorder
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sleep_window_preset_$presetMin")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = SleepCalculator.formatMinutesOfDay(presetMin),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        TimeAdjustRow(
                            label = "Fine-Tune Window Start",
                            minutesOfDay = draftStartMin,
                            onAdjust = { delta ->
                                draftStartMin = ((draftStartMin + delta) % 1440L + 1440L) % 1440L
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TimeAdjustRow(
                            label = "Morning Cutoff Time",
                            minutesOfDay = draftEndMin,
                            onAdjust = { delta ->
                                draftEndMin = ((draftEndMin + delta) % 1440L + 1440L) % 1440L
                            }
                        )
                    }
                }

                // Section 2: Required Phone Inactivity Duration
                item {
                    SomnaGlowCard(
                        modifier = Modifier.testTag("sleep_settings_duration_card"),
                        glowColor = SomnaRecoveryTeal,
                        glowAlpha = 0.14f,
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
                                    imageVector = Icons.Rounded.HourglassBottom,
                                    contentDescription = null,
                                    tint = SomnaRecoveryTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Required Phone Inactivity",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                    Text(
                                        text = "Screen-off time needed before sleep analysis triggers",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SomnaTextSecondary
                                    )
                                }
                            }
                            Text(
                                text = durationLabel,
                                style = MaterialTheme.typography.titleLarge,
                                color = SomnaRecoveryTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Slider(
                            value = draftDurationMin.toFloat(),
                            onValueChange = { raw ->
                                val stepped = ((raw / 15f).roundToLong() * 15L).coerceIn(30L, 360L)
                                draftDurationMin = stepped
                            },
                            valueRange = 30f..360f,
                            steps = 21,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sleep_inactivity_duration_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = SomnaRecoveryTeal,
                                activeTrackColor = SomnaRecoveryTeal,
                                inactiveTrackColor = SomnaBorder
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("30m", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                            Text("3h", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                            Text("6h", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Duration Presets",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            INACTIVITY_DURATION_PRESETS_MIN.forEach { presetMin ->
                                val selected = draftDurationMin == presetMin
                                val presetLabel = if (presetMin % 60L == 0L) {
                                    "${presetMin / 60L}h"
                                } else {
                                    SleepCalculator.formatDuration(presetMin)
                                }
                                Surface(
                                    onClick = { draftDurationMin = presetMin },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) SomnaRecoveryTeal.copy(alpha = 0.2f) else SomnaElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SomnaRecoveryTeal else SomnaBorder
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sleep_duration_preset_$presetMin")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = presetLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) SomnaRecoveryTeal else SomnaTextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SomnaElevatedCard,
                            border = BorderStroke(1.dp, SomnaBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SomnaRecoveryTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "1h is ideal for overnight sleep control; use 30m for shorter rests or 2h–3h to ignore late-night pauses.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                        }
                    }
                }

                // Section 3: Background Monitoring, 30m Pre-Sleep Reminder & Save / Reset
                item {
                    SomnaGlowCard(
                        glowColor = SomnaPrimaryPurple,
                        glowAlpha = 0.10f,
                        contentPadding = metrics.cardPadding
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "Automatic Night Monitoring",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SomnaTextPrimary
                                )
                                Text(
                                    text = "Automatically start background screen-off scanning during your sleep window",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = draftMonitoringEnabled,
                                onCheckedChange = { draftMonitoringEnabled = it },
                                modifier = Modifier.testTag("sleep_settings_monitoring_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = SomnaBorder
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DarkMode,
                                        contentDescription = null,
                                        tint = SomnaPrimaryPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Night Mode (High-Contrast)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isNightMode) {
                                        "Active app-wide • Low-glare warm contrast for late-night checks"
                                    } else {
                                        "Forces a high-contrast dark palette across every screen to reduce eye strain"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = isNightMode,
                                onCheckedChange = onToggleNightMode,
                                modifier = Modifier.testTag("sleep_settings_night_mode_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = SomnaBorder
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = SomnaRecoveryTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Option Click Sounds",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (clickSoundsEnabled) {
                                        "Plays a crisp tap sound whenever you click any button, tab, or option"
                                    } else {
                                        "Muted — enable to hear a gentle tap sound on every option"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = clickSoundsEnabled,
                                onCheckedChange = onToggleClickSounds,
                                modifier = Modifier.testTag("sleep_settings_click_sounds_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SomnaRecoveryTeal)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                isNightMode -> "App Theme (tap any swatch or Custom Color to switch from Night Mode)"
                                customAccentArgb != null ->
                                    "App Theme: ${selectedThemeOption.displayName} • Custom ${formatColorHex(customAccentArgb)}"
                                else -> "App Theme: ${selectedThemeOption.displayName}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SomnaThemeOption.entries.forEach { option ->
                                val selected = !isNightMode && selectedThemeOption == option && customAccentArgb == null
                                val swatch = option.palette()
                                Surface(
                                    onClick = { onSelectThemeOption(option) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.18f) else SomnaElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SomnaPrimaryPurple else SomnaBorder
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sleep_settings_theme_${option.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(swatch.background)
                                                .border(1.5.dp, swatch.primaryPurple, CircleShape)
                                        )
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            val isCustomActive = !isNightMode && customAccentArgb != null
                            val customChipColor = customAccentArgb?.let { Color(it.toInt()) }
                            Surface(
                                onClick = { showCustomColorPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCustomActive) SomnaPrimaryPurple.copy(alpha = 0.18f) else SomnaElevatedCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCustomActive) SomnaPrimaryPurple else SomnaBorder
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sleep_settings_custom_color_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (customChipColor != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(customChipColor)
                                                .border(1.5.dp, SomnaTextPrimary.copy(alpha = 0.7f), CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.sweepGradient(
                                                        listOf(
                                                            Color(0xFFFF3B30),
                                                            Color(0xFFFACC15),
                                                            Color(0xFF2EE6A8),
                                                            Color(0xFF3B82F6),
                                                            Color(0xFFE879F9),
                                                            Color(0xFFFF3B30)
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                    Text(
                                        text = if (isCustomActive) "Custom (${formatColorHex(customAccentArgb!!)})" else "Custom Color",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isCustomActive) SomnaPrimaryPurple else SomnaTextSecondary,
                                        fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ColorLens,
                                        contentDescription = "Customize accent color",
                                        tint = if (isCustomActive) SomnaPrimaryPurple else SomnaTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            onClick = { showScoreBarPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            color = SomnaElevatedCard,
                            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sleep_settings_score_bar_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = SomnaPrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Score Bar Customization",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SomnaTextPrimary
                                        )
                                        Text(
                                            text = "${scoreBarConfig.model.displayName} • ${scoreBarConfig.sizeScale.label} • ${scoreBarConfig.thickness.label} • ${scoreBarConfig.colorStyle.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SomnaTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "10 Models",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SomnaRecoveryTeal
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Choose score bar model",
                                        tint = SomnaRecoveryTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = SomnaBorder
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = SomnaRecoveryTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Gentle Pre-Sleep Reminder",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (draftReminderEnabled) {
                                        "Sends a gentle wind-down notification at $reminderLabel (30m before $startLabel)"
                                    } else {
                                        "Enable to get a gentle wind-down alert 30m before your $startLabel sleep window"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = draftReminderEnabled,
                                onCheckedChange = { enabled ->
                                    draftReminderEnabled = enabled
                                    if (enabled && !notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier.testTag("sleep_settings_reminder_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SomnaRecoveryTeal)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (notifPermissionGranted) {
                                    "Scheduled daily at $reminderLabel"
                                } else {
                                    "Notification permission needed on Android 13+"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (notifPermissionGranted) SomnaRecoveryTeal else SomnaWarningAmber,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        sendReminderAfterGrant = true
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        SomnaNotificationManager.showSleepWindowReminderNotification(
                                            context = context,
                                            windowStartLabel = startLabel,
                                            inactivityThresholdLabel = durationLabel
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sleep_settings_test_reminder_button")
                            ) {
                                Text(
                                    text = if (notifPermissionGranted) "Send Test Alert" else "Allow Alerts",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SomnaRecoveryTeal
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = SomnaBorder
                        )

                        // Smart Alarm 30-Minute Optimal Window Configuration
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Alarm,
                                        contentDescription = null,
                                        tint = SomnaPrimaryPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Smart Alarm (30m Window)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Optimal wake: ${draftSmartAlarmPreview.suggestedWakeLabel} (${draftSmartAlarmPreview.offsetLabel}) inside ${draftSmartAlarmPreview.windowSpanLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = draftSmartAlarmEnabled,
                                onCheckedChange = { enabled ->
                                    draftSmartAlarmEnabled = enabled
                                    if (enabled && !notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier.testTag("sleep_settings_smart_alarm_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SomnaPrimaryPurple)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SMART_ALARM_TARGET_PRESETS.forEach { presetMin ->
                                val selected = draftSmartAlarmTarget == presetMin
                                Surface(
                                    onClick = { draftSmartAlarmTarget = presetMin },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SomnaPrimaryPurple else SomnaBorder
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("smart_alarm_preset_$presetMin")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = SleepCalculator.formatMinutesOfDay(presetMin),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    draftSmartAlarmTarget = SmartAlarmCalculator.wrapMinuteOfDay(draftSmartAlarmTarget - 15L)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sleep_settings_smart_alarm_minus_15m"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SomnaBorder)
                            ) {
                                Text("-15m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = {
                                    draftSmartAlarmTarget = SmartAlarmCalculator.wrapMinuteOfDay(draftSmartAlarmTarget + 15L)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sleep_settings_smart_alarm_plus_15m"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SomnaBorder)
                            ) {
                                Text("+15m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    draftStartMin = UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES
                                    draftEndMin = UsageInactivityTracker.DEFAULT_NIGHT_END_MINUTES
                                    draftDurationMin = UsageInactivityTracker.MIN_SCREEN_OFF_SLEEP_MINUTES
                                    draftMonitoringEnabled = true
                                    draftReminderEnabled = true
                                    draftSmartAlarmEnabled = false
                                    draftSmartAlarmTarget = SmartAlarmCalculator.DEFAULT_SET_ALARM_MINUTES
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sleep_settings_reset_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SomnaBorder)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = SomnaTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reset Default",
                                    color = SomnaTextSecondary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = {
                                    if (draftSmartAlarmEnabled != initialSmartAlarmEnabled ||
                                        draftSmartAlarmTarget != initialSmartAlarmTarget
                                    ) {
                                        onSaveSmartAlarmSettings(draftSmartAlarmEnabled, draftSmartAlarmTarget)
                                    }
                                    onSaveSettings(
                                        draftStartMin,
                                        draftEndMin,
                                        draftDurationMin,
                                        draftMonitoringEnabled,
                                        draftReminderEnabled
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sleep_settings_save_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SomnaPrimaryPurple,
                                    contentColor = SomnaOnAccent
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasChanges) "Save Settings" else "Apply & Back",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (showCustomColorPicker) {
        val currentPrimaryArgb = 0xFF000000L or (SomnaPrimaryPurple.toArgb().toLong() and 0xFFFFFFL)
        CustomColorPickerDialog(
            initialAccentArgb = customAccentArgb ?: currentPrimaryArgb,
            hasActiveCustomColor = customAccentArgb != null,
            onDismiss = { showCustomColorPicker = false },
            onApplyColor = { argb ->
                onSetCustomAccentArgb(argb)
                showCustomColorPicker = false
            },
            onResetDefault = {
                onSetCustomAccentArgb(null)
            }
        )
    }

    if (showScoreBarPicker) {
        ScoreBarStylePickerDialog(
            selectedConfig = scoreBarConfig,
            previewSleepScore = null,
            previewRecoveryScore = null,
            onUpdateConfig = onUpdateScoreBarConfig,
            onResetDefault = onResetScoreBarConfig,
            onDismiss = { showScoreBarPicker = false }
        )
    }
}

@Preview(
    name = "ZORA • Sleep Control Settings",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = 412,
    heightDp = 892
)
@Composable
private fun SleepSettingsScreenPreview() {
    SomnaTheme {
        SleepSettingsScreen(
            profile = UserProfile(
                nightWindowStartMinutes = 22L * 60L,
                nightWindowEndMinutes = 11L * 60L,
                bedtimeReminderEnabled = true
            ),
            pendingState = PendingRestState(
                nightWindowStartMinutes = 22L * 60L,
                nightWindowEndMinutes = 11L * 60L,
                minScreenOffMinutes = 60L,
                monitoringEnabled = true,
                preSleepReminderEnabled = true
            ),
            hasNotificationPermission = true,
            onNavigateBack = {},
            onSaveSettings = { _, _, _, _, _ -> }
        )
    }
}
