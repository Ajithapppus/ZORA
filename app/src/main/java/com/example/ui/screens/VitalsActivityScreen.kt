package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.DetectionSource
import com.example.data.model.RecoveryRecord
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.domain.SleepCalculator
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectManager
import com.example.health.HeartRatePoint
import com.example.health.HourlyStepsPoint
import com.example.tracking.PendingRestState
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaLayoutMetrics
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.DevicePermissionSnapshot
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToLong

@Composable
fun VitalsActivityScreen(
    bundle: SomnaDashboardBundle,
    pendingState: PendingRestState,
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    deviceNowMs: Long,
    healthConnectManager: HealthConnectManager,
    onRefreshVitals: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onOpenConnectSmartwatch: () -> Unit,
    onUpdateStepGoal: (Long) -> Unit
) {
    val context = LocalContext.current
    val profile = bundle.profile
    val latestSession = bundle.sessions.firstOrNull()
    val latestRecovery = bundle.recoveryRecords.firstOrNull()

    var showStepGoalDialog by rememberSaveable { mutableStateOf(false) }
    val nowMs = deviceNowMs

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createPermissionRequestContract()
    ) { _ ->
        onRefreshPermissions()
    }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefreshPermissions()
    }

    val onConnectHealthConnect = {
        when (permissions.healthConnectAvailability) {
            HealthConnectAvailability.AVAILABLE ->
                hcPermissionLauncher.launch(healthConnectManager.requiredPermissions)
            HealthConnectAvailability.UPDATE_REQUIRED ->
                context.startActivity(healthConnectManager.buildInstallOrUpdateIntent())
            HealthConnectAvailability.UNAVAILABLE ->
                onRefreshPermissions()
        }
    }

    val onRequestStepPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            onRefreshPermissions()
        }
    }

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
                    VitalsHeaderSection(
                        vitals = vitals,
                        permissions = permissions,
                        metrics = metrics,
                        onRefresh = onRefreshVitals
                    )
                }

                if (metrics.useTwoPane) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                HeartbeatingPulseCard(
                                    vitals = vitals,
                                    latestRecovery = latestRecovery,
                                    permissions = permissions,
                                    metrics = metrics,
                                    onConnectHealthConnect = onConnectHealthConnect,
                                    onOpenConnectSmartwatch = onOpenConnectSmartwatch
                                )
                                WakingRhythmCard(
                                    profile = profile,
                                    latestSession = latestSession,
                                    pendingState = pendingState,
                                    vitals = vitals,
                                    nowMs = nowMs,
                                    metrics = metrics
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                StepsAndWalkingCard(
                                    vitals = vitals,
                                    latestRecovery = latestRecovery,
                                    dailyStepGoal = pendingState.dailyStepGoal,
                                    permissions = permissions,
                                    metrics = metrics,
                                    onEditStepGoal = { showStepGoalDialog = true },
                                    onEnableStepSensor = onRequestStepPermission,
                                    onConnectHealthConnect = onConnectHealthConnect
                                )
                            }
                        }
                    }
                } else {
                    item {
                        HeartbeatingPulseCard(
                            vitals = vitals,
                            latestRecovery = latestRecovery,
                            permissions = permissions,
                            metrics = metrics,
                            onConnectHealthConnect = onConnectHealthConnect,
                            onOpenConnectSmartwatch = onOpenConnectSmartwatch
                        )
                    }
                    item {
                        StepsAndWalkingCard(
                            vitals = vitals,
                            latestRecovery = latestRecovery,
                            dailyStepGoal = pendingState.dailyStepGoal,
                            permissions = permissions,
                            metrics = metrics,
                            onEditStepGoal = { showStepGoalDialog = true },
                            onEnableStepSensor = onRequestStepPermission,
                            onConnectHealthConnect = onConnectHealthConnect
                        )
                    }
                    item {
                        WakingRhythmCard(
                            profile = profile,
                            latestSession = latestSession,
                            pendingState = pendingState,
                            vitals = vitals,
                            nowMs = nowMs,
                            metrics = metrics
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    if (showStepGoalDialog) {
        StepGoalEditorDialog(
            initialGoal = pendingState.dailyStepGoal,
            onDismiss = { showStepGoalDialog = false },
            onSave = { newGoal ->
                onUpdateStepGoal(newGoal)
                showStepGoalDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VitalsHeaderSection(
    vitals: VitalsSnapshot,
    permissions: DevicePermissionSnapshot,
    metrics: SomnaLayoutMetrics,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = "Steps, Waking & Heartbeat",
                    style = if (metrics.isNarrow) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    color = SomnaTextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (vitals.lastUpdatedMs > 0L) {
                        "Updated ${SleepCalculator.formatTimeOfDay(vitals.lastUpdatedMs)}"
                    } else {
                        "Live daytime movement, wake rhythm, and pulse biometrics"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }

            OutlinedButton(
                onClick = onRefresh,
                enabled = !vitals.isRefreshing,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("refresh_vitals_button"),
                contentPadding = PaddingValues(horizontal = if (metrics.isNarrow) 12.dp else 16.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f))
            ) {
                if (vitals.isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = SomnaRecoveryTeal,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Refresh",
                        color = SomnaRecoveryTeal,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SomnaStatusBadge(
                text = if (permissions.hasHealthConnectPermissions) "Health Connect Active" else "Health Connect Needed",
                icon = Icons.Rounded.MonitorHeart,
                tint = if (permissions.hasHealthConnectPermissions) SomnaRecoveryTeal else SomnaWarningAmber
            )
            if (permissions.hasStepSensorHardware) {
                SomnaStatusBadge(
                    text = if (permissions.hasActivityRecognition) "Step Sensor Live" else "Step Permission Needed",
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    tint = if (permissions.hasActivityRecognition) SomnaPrimaryPurple else SomnaWarningAmber
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeartbeatingPulseCard(
    vitals: VitalsSnapshot,
    latestRecovery: RecoveryRecord?,
    permissions: DevicePermissionSnapshot,
    metrics: SomnaLayoutMetrics,
    onConnectHealthConnect: () -> Unit,
    onOpenConnectSmartwatch: () -> Unit
) {
    val hc = vitals.hcVitals
    val liveBpm = vitals.effectiveLatestHeartRateBpm
    val restingBpm = hc?.restingHeartRateBpm ?: latestRecovery?.restingHeartRateBpm
    val activeBeatBpm = liveBpm?.toDouble() ?: restingBpm

    // Synchronize visual pulse cadence with real measured BPM when present
    val beatPeriodMs = if (activeBeatBpm != null && activeBeatBpm > 0.0) {
        (60_000.0 / activeBeatBpm).toInt().coerceIn(400, 1400)
    } else {
        1100
    }
    val heartScaleState = if (activeBeatBpm != null) {
        rememberInfiniteTransition(label = "heartbeat_transition").animateFloat(
            initialValue = 0.92f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = beatPeriodMs / 2, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "heart_scale"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }
    val ecgSweepPhaseState = if (activeBeatBpm != null) {
        rememberInfiniteTransition(label = "ecg_waveform_transition").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = beatPeriodMs * 2, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ecg_sweep"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    SomnaGlowCard(
        modifier = Modifier.testTag("vitals_heartbeat_card"),
        glowColor = SomnaSoftRose,
        glowAlpha = 0.16f,
        contentPadding = metrics.cardPadding
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaSoftRose.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.4f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Heartbeat pulse",
                            tint = SomnaSoftRose,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    val s = heartScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                        )
                    }
                }
                Column {
                    Text(
                        text = "Heartbeating & Pulse",
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = when {
                            vitals.liveWatchBpm != null && vitals.liveWatchName != null ->
                                "Live Bluetooth • ${vitals.liveWatchName}"
                            liveBpm != null && hc?.latestHeartRateTimeMs != null ->
                                "Latest reading ${SleepCalculator.formatTimeOfDay(hc.latestHeartRateTimeMs)}"
                            restingBpm != null ->
                                "Resting heart rate baseline"
                            else ->
                                "Connect smartwatch or Health Connect"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }

            if (activeBeatBpm != null) {
                SomnaStatusBadge(
                    text = "${activeBeatBpm.roundToLong()} BPM",
                    icon = Icons.Rounded.MonitorHeart,
                    tint = SomnaSoftRose
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live animated pulse waveform synced to measured BPM (flat baseline if no measurement)
        HeartbeatWaveformCanvas(
            phaseProvider = { ecgSweepPhaseState.value },
            hasRealSignal = activeBeatBpm != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (metrics.isShortHeight) 56.dp else 72.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (activeBeatBpm == null && hc?.heartRateSamples.isNullOrEmpty()) {
            Text(
                text = if (permissions.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                    "No heart rate samples found in the last 24 hours. Connect a smartwatch or fitness tracker to Health Connect to monitor live pulse, resting BPM, and daily min/max range."
                } else {
                    "Health Connect is unavailable on this Android version (< API 28). Heart rate readings require Health Connect."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenConnectSmartwatch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vitals_connect_smartwatch_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (vitals.liveWatchName != null) {
                        "Manage Smartwatch (${vitals.liveWatchName})"
                    } else {
                        "Connect Smartwatch"
                    }
                )
            }
            if (permissions.healthConnectAvailability != HealthConnectAvailability.UNAVAILABLE) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onConnectHealthConnect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vitals_connect_hr_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorHeart,
                        contentDescription = null,
                        tint = SomnaSoftRose,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect Health Connect Heart Rate", color = SomnaSoftRose)
                }
            }
        } else {
            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = "Latest HR",
                    value = liveBpm?.let { "$it bpm" } ?: "--",
                    highlight = SomnaSoftRose
                )
                SummaryMetricColumn(
                    label = "Resting HR",
                    value = restingBpm?.let { "${it.roundToLong()} bpm" } ?: "--",
                    highlight = SomnaRecoveryTeal
                )
                SummaryMetricColumn(
                    label = "24h Min / Max",
                    value = if (hc?.minHeartRateBpm != null && hc.maxHeartRateBpm != null) {
                        "${hc.minHeartRateBpm}–${hc.maxHeartRateBpm}"
                    } else {
                        "--"
                    }
                )
            }

            if (hc != null && hc.heartRateSamples.size >= 2) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "24-Hour Heart Rate Timeline",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                HeartRateTimelineChart(
                    points = hc.heartRateSamples,
                    chartHeight = if (metrics.isShortHeight) 104.dp else 130.dp
                )
            }
        }
    }
}

@Composable
private fun HeartbeatWaveformCanvas(
    phaseProvider: () -> Float,
    hasRealSignal: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = SomnaBorder
    val softRoseColor = SomnaSoftRose
    val primaryColor = SomnaPrimaryPurple
    val wavePath = remember { Path() }
    val waveBrush = remember(softRoseColor, primaryColor) {
        Brush.horizontalGradient(
            colors = listOf(
                softRoseColor.copy(alpha = 0.2f),
                softRoseColor,
                primaryColor.copy(alpha = 0.85f)
            )
        )
    }
    val waveStroke = remember {
        Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    }
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = SomnaBackground.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val midY = h * 0.56f

            // Subtle baseline grid line
            drawLine(
                color = borderColor.copy(alpha = 0.65f),
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.5f
            )

            if (!hasRealSignal) {
                return@Canvas
            }

            val phase = phaseProvider()
            wavePath.reset()
            val steps = 160
            for (i in 0..steps) {
                val u = i.toFloat() / steps.toFloat()
                val x = u * w
                // Two heartbeat cycles visible across width, scrolling smoothly with phase
                val cycle = ((u * 2.0f - phase) % 1.0f + 1.0f) % 1.0f
                val pWave = 0.14f * exp(-((cycle - 0.18f) / 0.035f).pow(2))
                val qDip = -0.16f * exp(-((cycle - 0.30f) / 0.015f).pow(2))
                val rSpike = 0.85f * exp(-((cycle - 0.34f) / 0.016f).pow(2))
                val sDip = -0.28f * exp(-((cycle - 0.38f) / 0.016f).pow(2))
                val tWave = 0.22f * exp(-((cycle - 0.54f) / 0.05f).pow(2))
                val amplitude = (pWave + qDip + rSpike + sDip + tWave)
                val y = midY - amplitude * (h * 0.44f)
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }

            drawPath(
                path = wavePath,
                brush = waveBrush,
                style = waveStroke
            )
        }
    }
}

@Composable
private fun HeartRateTimelineChart(
    points: List<HeartRatePoint>,
    chartHeight: Dp
) {
    val minVal = (points.minOf { it.beatsPerMinute } - 6L).coerceAtLeast(30L)
    val maxVal = (points.maxOf { it.beatsPerMinute } + 6L).coerceAtLeast(minVal + 10L)
    val span = (maxVal - minVal).toFloat().coerceAtLeast(1f)

    val hrBorderColor = SomnaBorder
    val hrRoseColor = SomnaSoftRose
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val w = size.width
            val h = size.height
            val firstT = points.first().timestampMs
            val lastT = points.last().timestampMs
            val timeSpan = (lastT - firstT).coerceAtLeast(1L).toFloat()

            // Horizontal reference lines
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = h * frac
                drawLine(
                    color = hrBorderColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.2f
                )
            }

            val linePath = Path()
            val offsets = points.mapIndexed { idx, pt ->
                val x = if (points.size <= 1) w / 2f else ((pt.timestampMs - firstT).toFloat() / timeSpan) * w
                val normY = ((pt.beatsPerMinute - minVal).toFloat() / span).coerceIn(0f, 1f)
                val y = h - normY * (h - 14f) - 7f
                if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                Offset(x, y)
            }

            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(hrRoseColor.copy(alpha = 0.7f), hrRoseColor)),
                style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            offsets.lastOrNull()?.let { latest ->
                drawCircle(color = hrRoseColor.copy(alpha = 0.25f), radius = 12f, center = latest)
                drawCircle(color = hrRoseColor, radius = 6f, center = latest)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = SleepCalculator.formatTimeOfDay(points.first().timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
            Text(
                text = "$minVal–$maxVal bpm",
                style = MaterialTheme.typography.labelSmall,
                color = SomnaSoftRose
            )
            Text(
                text = SleepCalculator.formatTimeOfDay(points.last().timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepsAndWalkingCard(
    vitals: VitalsSnapshot,
    latestRecovery: RecoveryRecord?,
    dailyStepGoal: Long,
    permissions: DevicePermissionSnapshot,
    metrics: SomnaLayoutMetrics,
    onEditStepGoal: () -> Unit,
    onEnableStepSensor: () -> Unit,
    onConnectHealthConnect: () -> Unit
) {
    val hc = vitals.hcVitals
    val stepsToday = vitals.effectiveStepsToday ?: latestRecovery?.stepsCount
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val progress = if (stepsToday != null && dailyStepGoal > 0L) {
        (stepsToday.toFloat() / dailyStepGoal.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val percentGoal = if (stepsToday != null && dailyStepGoal > 0L) {
        ((stepsToday.toDouble() / dailyStepGoal.toDouble()) * 100.0).roundToLong().coerceAtLeast(0L)
    } else {
        null
    }

    SomnaGlowCard(
        modifier = Modifier.testTag("vitals_steps_card"),
        glowColor = SomnaRecoveryTeal,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaRecoveryTeal.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.4f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = "Steps and walking",
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Steps & Walking",
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = vitals.stepsSourceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OutlinedButton(
                onClick = onEditStepGoal,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("edit_step_goal_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                border = BorderStroke(1.dp, SomnaBorder)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = SomnaRecoveryTeal,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Goal", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = stepsToday?.let { numberFmt.format(it) } ?: "--",
                style = MaterialTheme.typography.displayMedium,
                color = SomnaTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "/ ${numberFmt.format(dailyStepGoal)} steps",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = SomnaRecoveryTeal,
            trackColor = SomnaBorder
        )

        Spacer(modifier = Modifier.height(12.dp))

        AdaptiveMetricRow {
            SummaryMetricColumn(
                label = "Goal Progress",
                value = percentGoal?.let { "$it%" } ?: "--",
                highlight = SomnaRecoveryTeal
            )
            SummaryMetricColumn(
                label = "Distance",
                value = formatDistanceMeters(hc?.todayDistanceMeters)
            )
            SummaryMetricColumn(
                label = "Last 24h Steps",
                value = hc?.last24hSteps?.let { numberFmt.format(it) } ?: "--"
            )
        }

        if (hc != null && hc.hourlySteps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Today's Walking Cadence by Hour",
                style = MaterialTheme.typography.labelLarge,
                color = SomnaTextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            HourlyStepsBarChart(
                hourlySteps = hc.hourlySteps,
                chartHeight = if (metrics.isShortHeight) 96.dp else 118.dp
            )
        }

        // Actionable permission prompts only when missing
        val needsStepPermission = permissions.hasStepSensorHardware && !permissions.hasActivityRecognition
        val needsHcSteps = hc?.hasStepsPermission != true &&
            permissions.healthConnectAvailability != HealthConnectAvailability.UNAVAILABLE

        if (needsStepPermission || needsHcSteps) {
            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (needsStepPermission) {
                    Button(
                        onClick = onEnableStepSensor,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("enable_step_sensor_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SomnaRecoveryTeal,
                            contentColor = SomnaOnAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enable Phone Step Sensor")
                    }
                }
                if (needsHcSteps) {
                    OutlinedButton(
                        onClick = onConnectHealthConnect,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("vitals_connect_steps_hc_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.6f))
                    ) {
                        Text("Sync Health Connect Steps", color = SomnaPrimaryPurple)
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyStepsBarChart(
    hourlySteps: List<HourlyStepsPoint>,
    chartHeight: Dp
) {
    val maxSteps = hourlySteps.maxOfOrNull { it.steps }?.coerceAtLeast(100L) ?: 100L

    val stepActiveColor = SomnaRecoveryTeal
    val stepInactiveColor = SomnaBorder
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / hourlySteps.size.coerceAtLeast(1)
            val barW = (slotW * 0.62f).coerceIn(4f, 18f)

            hourlySteps.forEachIndexed { idx, pt ->
                val frac = (pt.steps.toFloat() / maxSteps.toFloat()).coerceIn(0f, 1f)
                val barH = if (pt.steps > 0L) (frac * h).coerceAtLeast(6f) else 3f
                val left = idx * slotW + (slotW - barW) / 2f
                val top = h - barH
                val color = if (pt.steps > 0L) stepActiveColor else stepInactiveColor
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("12 AM", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            Text("12 PM", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            Text("11 PM", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WakingRhythmCard(
    profile: UserProfile?,
    latestSession: SleepSession?,
    pendingState: PendingRestState,
    vitals: VitalsSnapshot,
    nowMs: Long,
    metrics: SomnaLayoutMetrics
) {
    val wakeEpochMs = latestSession?.effectiveWakeMs ?: pendingState.estimatedWakeMs
    val awakeMinutes = wakeEpochMs?.let { wake ->
        if (nowMs >= wake) ((nowMs - wake) / 60_000L).coerceIn(0L, 1440L * 2L) else null
    }
    val preferredWakeMin = profile?.preferredWakeMinutes ?: (6L * 60L + 45L)
    val wakeAlignmentText = wakeEpochMs?.let { wake ->
        val actualMin = SleepCalculator.minutesFromMidnight(wake)
        val rawDiff = actualMin - preferredWakeMin
        val wrappedDiff = when {
            rawDiff > 720L -> rawDiff - 1440L
            rawDiff < -720L -> rawDiff + 1440L
            else -> rawDiff
        }
        when {
            abs(wrappedDiff) <= 15L -> "On Target"
            wrappedDiff < 0L -> "${abs(wrappedDiff)}m Early"
            else -> "${wrappedDiff}m Later"
        }
    } ?: "Pending"

    SomnaGlowCard(
        modifier = Modifier.testTag("vitals_waking_card"),
        glowColor = SomnaWarningAmber,
        glowAlpha = 0.14f,
        contentPadding = metrics.cardPadding
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SomnaWarningAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = "Waking rhythm",
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Waking & Daily Rhythm",
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = latestSession?.let {
                            "Source: ${DetectionSource.fromRaw(it.detectionSource).label}"
                        } ?: "Morning wake & circadian pace",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }

            SomnaStatusBadge(
                text = wakeAlignmentText,
                icon = Icons.Rounded.AlarmOn,
                tint = if (wakeAlignmentText == "On Target") SomnaRecoveryTeal else SomnaWarningAmber
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        AdaptiveMetricRow {
            SummaryMetricColumn(
                label = "Detected Wake",
                value = wakeEpochMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "--",
                highlight = SomnaWarningAmber
            )
            SummaryMetricColumn(
                label = "Time Awake",
                value = awakeMinutes?.let { SleepCalculator.formatDuration(it) } ?: "--",
                highlight = SomnaPrimaryPurple
            )
            SummaryMetricColumn(
                label = "Target Wake",
                value = SleepCalculator.formatMinutesOfDay(preferredWakeMin)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val steps = vitals.effectiveStepsToday
        val paceInsight = when {
            wakeEpochMs == null ->
                "ZORA will mark your wake-up automatically from your first morning phone activity or Health Connect sleep record."
            awakeMinutes != null && awakeMinutes >= 120L && (steps == null || steps < 1000L) ->
                "You've been awake ${SleepCalculator.formatDuration(awakeMinutes)}. A brief 10-minute morning walk and natural daylight help lock in tonight's circadian sleep drive."
            steps != null && steps >= 5000L ->
                "Strong daytime movement since waking at ${SleepCalculator.formatTimeOfDay(wakeEpochMs)}! Staying active during waking hours deepens slow-wave sleep tonight."
            else ->
                "Awake since ${SleepCalculator.formatTimeOfDay(wakeEpochMs)}. Balanced daytime steps and steady wake times boost your Sleep Consistency Score."
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SomnaBackground.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = SomnaWarningAmber,
                    modifier = Modifier.size(18.dp).padding(top = 2.dp)
                )
                Text(
                    text = paceInsight,
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepGoalEditorDialog(
    initialGoal: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var goalFloat by remember { mutableFloatStateOf(initialGoal.toFloat().coerceIn(2000f, 20000f)) }
    val presets = listOf(5000L, 8000L, 10000L, 12000L)
    val fmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = { Text("Daily Step Goal", color = SomnaTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val roundedGoal = ((goalFloat / 500f).roundToLong() * 500L).coerceIn(2000L, 20000L)
                Text(
                    text = "${fmt.format(roundedGoal)} steps / day",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SomnaRecoveryTeal
                )
                Slider(
                    value = goalFloat,
                    onValueChange = { goalFloat = it },
                    valueRange = 2000f..20000f,
                    colors = SliderDefaults.colors(
                        thumbColor = SomnaRecoveryTeal,
                        activeTrackColor = SomnaRecoveryTeal
                    )
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = roundedGoal == preset,
                            onClick = { goalFloat = preset.toFloat() },
                            label = { Text(fmt.format(preset)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SomnaRecoveryTeal.copy(alpha = 0.22f),
                                selectedLabelColor = SomnaRecoveryTeal,
                                labelColor = SomnaTextSecondary
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val roundedGoal = ((goalFloat / 500f).roundToLong() * 500L).coerceIn(2000L, 20000L)
                    onSave(roundedGoal)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaRecoveryTeal,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )
}

private fun formatDistanceMeters(meters: Double?): String {
    if (meters == null || meters <= 0.0) return "--"
    return if (meters >= 1000.0) {
        String.format(Locale.getDefault(), "%.2f km", meters / 1000.0)
    } else {
        "${meters.roundToLong()} m"
    }
}
