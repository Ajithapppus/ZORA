package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.domain.OveruseAlertConfig
import com.example.domain.OveruseRoastTone
import com.example.domain.OveruseVoicePersona
import com.example.domain.ReadinessTier
import com.example.ui.components.AppOveruseAlertCard
import com.example.domain.RecoveryCorrelationMode
import com.example.domain.RecoveryIndexResult
import com.example.domain.SleepCalculator
import com.example.domain.SleepScoreCalculator
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageReport
import com.example.tracking.AppUsageWindow
import com.example.tracking.DeviceClockSnapshot
import com.example.tracking.MostUsedAppEntry
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.AdaptivePair
import com.example.ui.components.DualTrendLineChart
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.components.ScoreBarStylePickerDialog
import com.example.ui.components.SleepDurationBarChart
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaLayoutMetrics
import com.example.ui.components.SomnaRadialGauge
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot

@Composable
fun RecoveryScreen(
    bundle: SomnaDashboardBundle,
    isScanning: Boolean,
    onSyncHealthConnect: () -> Unit,
    vitals: VitalsSnapshot = VitalsSnapshot(),
    onOpenGym: () -> Unit = {},
    scoreBarModel: ScoreBarModel = ScoreBarModel.CLASSIC_ARC,
    scoreBarConfig: ScoreBarConfig = ScoreBarConfig(model = scoreBarModel),
    onSelectScoreBarModel: (ScoreBarModel) -> Unit = {},
    onUpdateScoreBarConfig: (ScoreBarConfig) -> Unit = { onSelectScoreBarModel(it.model) },
    onResetScoreBarConfig: () -> Unit = { onUpdateScoreBarConfig(ScoreBarConfig()) }
) {
    var showScoreBarPicker by remember { mutableStateOf(false) }
    val latest = bundle.recoveryRecords.firstOrNull()
    val previous = bundle.recoveryRecords.drop(1).firstOrNull()
    val recoveryIndex = remember(bundle, latest, vitals) {
        SleepScoreCalculator.calculateRecoveryIndexFromRecords(
            sessions = bundle.sessions,
            latestRecovery = latest,
            stepsToday = vitals.effectiveStepsToday ?: latest?.stepsCount,
            profile = bundle.profile
        )
    }
    val status = RecoveryStatus.fromRaw(latest?.recoveryStatus)
    val badgeColor = when (status) {
        RecoveryStatus.EXCELLENT, RecoveryStatus.GOOD -> SomnaRecoveryTeal
        RecoveryStatus.MODERATE -> SomnaWarningAmber
        RecoveryStatus.NEEDS_ATTENTION -> SomnaSoftRose
        RecoveryStatus.INSUFFICIENT_DATA -> SomnaTextSecondary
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Body Recovery",
                                style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                                color = SomnaTextPrimary
                            )
                            Text(
                                text = latest?.measurementDateKey?.let { SleepCalculator.formatShortDate(it) } ?: "Today",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                        }
                        Button(
                            onClick = onSyncHealthConnect,
                            enabled = !isScanning,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("recovery_sync_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SomnaElevatedCard,
                                contentColor = SomnaRecoveryTeal
                            ),
                            border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.4f))
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isScanning) "Syncing" else "Sync", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (metrics.useTwoPane) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(0.95f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                RecoveryHeroCard(
                                    latest = latest,
                                    previous = previous,
                                    status = status,
                                    badgeColor = badgeColor,
                                    scoreBarConfig = scoreBarConfig,
                                    metrics = metrics,
                                    onOpenScoreBarPicker = { showScoreBarPicker = true }
                                )
                                RecoveryIndexReadinessCard(
                                    recoveryIndex = recoveryIndex,
                                    metrics = metrics
                                )
                                RecoveryAdviceCard(latest = latest, metrics = metrics)
                            }
                            Column(
                                modifier = Modifier.weight(1.05f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                RecoveryBiometricsGrid(
                                    bundle = bundle,
                                    latest = latest,
                                    metrics = metrics
                                )
                                RecoveryTrendCard(bundle = bundle, metrics = metrics)
                                GymWorkoutRecoveryCard(
                                    bundle = bundle,
                                    metrics = metrics,
                                    onOpenGym = onOpenGym
                                )
                            }
                        }
                    }
                } else {
                    item {
                        RecoveryHeroCard(
                            latest = latest,
                            previous = previous,
                            status = status,
                            badgeColor = badgeColor,
                            scoreBarConfig = scoreBarConfig,
                            metrics = metrics,
                            onOpenScoreBarPicker = { showScoreBarPicker = true }
                        )
                    }
                    item {
                        RecoveryIndexReadinessCard(
                            recoveryIndex = recoveryIndex,
                            metrics = metrics
                        )
                    }
                    item {
                        RecoveryBiometricsGrid(
                            bundle = bundle,
                            latest = latest,
                            metrics = metrics
                        )
                    }
                    item {
                        RecoveryTrendCard(bundle = bundle, metrics = metrics)
                    }
                    item {
                        RecoveryAdviceCard(latest = latest, metrics = metrics)
                    }
                    item {
                        GymWorkoutRecoveryCard(
                            bundle = bundle,
                            metrics = metrics,
                            onOpenGym = onOpenGym
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    if (showScoreBarPicker) {
        ScoreBarStylePickerDialog(
            selectedConfig = scoreBarConfig,
            previewSleepScore = bundle.sessions.firstOrNull()?.sleepScore,
            previewRecoveryScore = latest?.recoveryScore,
            onUpdateConfig = onUpdateScoreBarConfig,
            onResetDefault = onResetScoreBarConfig,
            onDismiss = { showScoreBarPicker = false }
        )
    }
}

@Composable
private fun RecoveryHeroCard(
    latest: RecoveryRecord?,
    previous: RecoveryRecord?,
    status: RecoveryStatus,
    badgeColor: Color,
    scoreBarConfig: ScoreBarConfig,
    metrics: SomnaLayoutMetrics,
    onOpenScoreBarPicker: () -> Unit
) {
    SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.2f, contentPadding = metrics.cardPadding) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SomnaStatusBadge(
                    text = status.label,
                    icon = Icons.Rounded.Favorite,
                    tint = badgeColor
                )
                Surface(
                    onClick = onOpenScoreBarPicker,
                    shape = RoundedCornerShape(12.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("recovery_customize_score_bar_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Customize score bar style",
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${scoreBarConfig.model.displayName} • ${scoreBarConfig.sizeScale.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            SomnaRadialGauge(
                score = latest?.recoveryScore,
                label = if (latest?.recoveryScore != null) "Recovery" else "Not enough data",
                accentColor = SomnaRecoveryTeal,
                size = metrics.heroGaugeSize,
                strokeWidth = if (metrics.isNarrow) 10.dp else 12.dp,
                scoreBarModel = scoreBarConfig.model,
                scoreBarConfig = scoreBarConfig
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (previous?.recoveryScore != null && latest?.recoveryScore != null) {
                val delta = latest.recoveryScore - previous.recoveryScore
                val deltaLabel = if (delta >= 0) "+$delta vs previous" else "$delta vs previous"
                Text(
                    text = "Previous: ${previous.recoveryScore}/100 ($deltaLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            } else {
                Text(
                    text = "Recovery bands are wellness indicators, not medical thresholds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
        }
    }
}

@Composable
private fun RecoveryIndexReadinessCard(
    recoveryIndex: RecoveryIndexResult,
    metrics: SomnaLayoutMetrics
) {
    val tierColor = when (recoveryIndex.tier) {
        ReadinessTier.PEAK_READINESS, ReadinessTier.READY -> SomnaRecoveryTeal
        ReadinessTier.BALANCED -> SomnaWarningAmber
        ReadinessTier.PRIORITIZE_REST -> SomnaSoftRose
    }
    val driverTitle = if (recoveryIndex.correlationMode == RecoveryCorrelationMode.HRV_AND_ACTIVITY) {
        "HRV Readiness"
    } else {
        "Consistency Trend"
    }
    val corrText = when {
        recoveryIndex.correlationAdjustment > 0L -> "+${recoveryIndex.correlationAdjustment} boost"
        recoveryIndex.correlationAdjustment < 0L -> "${recoveryIndex.correlationAdjustment} strain"
        else -> "Neutral"
    }

    SomnaGlowCard(
        modifier = Modifier.testTag("recovery_index_card"),
        glowColor = tierColor,
        glowAlpha = 0.14f,
        contentPadding = metrics.cardPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Recovery Index",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = "Daily Readiness • ${recoveryIndex.correlationMode.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SomnaStatusBadge(
                text = "${recoveryIndex.readinessScore}/100 • ${recoveryIndex.tier.label}",
                icon = Icons.Rounded.Insights,
                tint = tierColor
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        AdaptiveMetricRow {
            SummaryMetricColumn(
                label = driverTitle,
                value = "${recoveryIndex.primaryRecoveryComponent}/100",
                highlight = SomnaRecoveryTeal
            )
            SummaryMetricColumn(
                label = "Activity Load",
                value = "${recoveryIndex.activityComponent}/100",
                highlight = SomnaWarningAmber
            )
            SummaryMetricColumn(
                label = "Correlation",
                value = corrText,
                highlight = tierColor
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = recoveryIndex.summaryInsight,
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )
    }
}

@Composable
private fun RecoveryBiometricsGrid(
    bundle: SomnaDashboardBundle,
    latest: RecoveryRecord?,
    metrics: SomnaLayoutMetrics
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdaptivePair(
            stackVertically = metrics.isUltraNarrow,
            spacing = 12.dp,
            first = { mod ->
                BiometricTile(
                    modifier = mod,
                    icon = Icons.Rounded.GraphicEq,
                    title = "HRV (RMSSD)",
                    value = latest?.hrvRmssdMs?.let { "${it.toInt()} ms" } ?: "Not available",
                    subtitle = bundle.profile?.baselineHrvMs?.let { "Baseline ${it.toInt()} ms" } ?: "Needs wearable",
                    tint = SomnaRecoveryTeal,
                    cardPadding = metrics.cardPadding
                )
            },
            second = { mod ->
                BiometricTile(
                    modifier = mod,
                    icon = Icons.Rounded.Favorite,
                    title = "Resting HR",
                    value = latest?.restingHeartRateBpm?.let { "${it.toInt()} bpm" } ?: "Not available",
                    subtitle = bundle.profile?.baselineRestingHr?.let { "Baseline ${it.toInt()} bpm" } ?: "Needs wearable",
                    tint = SomnaSoftRose,
                    cardPadding = metrics.cardPadding
                )
            }
        )
        AdaptivePair(
            stackVertically = metrics.isUltraNarrow,
            spacing = 12.dp,
            first = { mod ->
                BiometricTile(
                    modifier = mod,
                    icon = Icons.Rounded.Air,
                    title = "Respiratory Rate",
                    value = latest?.respiratoryRateBrpm?.let { String.format("%.1f br/m", it) } ?: "--",
                    subtitle = "Overnight average",
                    tint = SomnaPrimaryPurple,
                    cardPadding = metrics.cardPadding
                )
            },
            second = { mod ->
                BiometricTile(
                    modifier = mod,
                    icon = Icons.Rounded.DirectionsWalk,
                    title = "24h Activity",
                    value = latest?.stepsCount?.toString() ?: "--",
                    subtitle = "Steps from Health Connect",
                    tint = SomnaWarningAmber,
                    cardPadding = metrics.cardPadding
                )
            }
        )
    }
}

@Composable
private fun RecoveryTrendCard(
    bundle: SomnaDashboardBundle,
    metrics: SomnaLayoutMetrics
) {
    SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.12f, contentPadding = metrics.cardPadding) {
        Text(
            text = "7-Day Recovery Trend",
            style = MaterialTheme.typography.titleMedium,
            color = SomnaTextPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        val points = bundle.recoveryRecords.take(7).reversed().mapNotNull { it.recoveryScore }
        if (points.size < 2) {
            Text(
                text = "Track at least 2 days to visualize your recovery curve.",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary
            )
        } else {
            val recoveryColor = SomnaRecoveryTeal
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.chartHeight.coerceAtMost(140.dp))
            ) {
                val w = size.width
                val h = size.height
                val stepX = w / (points.size - 1).coerceAtLeast(1)
                val path = Path()
                points.forEachIndexed { idx, score ->
                    val x = idx * stepX
                    val y = h - (score.coerceIn(0L, 100L) / 100f) * (h - 16f) - 8f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = recoveryColor,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
                points.forEachIndexed { idx, score ->
                    val x = idx * stepX
                    val y = h - (score.coerceIn(0L, 100L) / 100f) * (h - 16f) - 8f
                    drawCircle(color = recoveryColor, radius = 6f, center = Offset(x, y))
                }
            }
        }
    }
}

@Composable
private fun RecoveryAdviceCard(
    latest: RecoveryRecord?,
    metrics: SomnaLayoutMetrics
) {
    SomnaGlowCard(glowAlpha = 0.08f, contentPadding = metrics.cardPadding) {
        Text(
            text = "Personalized Recovery Advice",
            style = MaterialTheme.typography.titleMedium,
            color = SomnaTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = latest?.recommendationText
                ?: "Complete your next sleep session or connect Health Connect for tailored daily recovery guidance.",
            style = MaterialTheme.typography.bodyMedium,
            color = SomnaTextSecondary
        )
    }
}

@Composable
private fun GymWorkoutRecoveryCard(
    bundle: SomnaDashboardBundle,
    metrics: SomnaLayoutMetrics,
    onOpenGym: () -> Unit
) {
    val summary = bundle.gymDailySummary
    SomnaGlowCard(
        modifier = Modifier.testTag("recovery_gym_card"),
        glowColor = SomnaWarningAmber,
        glowAlpha = 0.14f,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = SomnaWarningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Gym Recovery, Water & Diet Plan",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = if (summary != null) {
                            String.format(
                                java.util.Locale.US,
                                "%.1f / %.1f L water • %d workout(s) logged",
                                summary.waterIntakeLiters,
                                summary.waterTargetLiters,
                                summary.completedWorkoutsTotal
                            )
                        } else {
                            "Choose multi-workouts, hydration liters & recovery steps"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            Button(
                onClick = onOpenGym,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("recovery_open_gym_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaWarningAmber,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("Open Gym", maxLines = 1)
            }
        }
    }
}

@Composable
private fun BiometricTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    tint: Color,
    cardPadding: androidx.compose.ui.unit.Dp
) {
    SomnaGlowCard(modifier = modifier, glowColor = tint, glowAlpha = 0.12f, contentPadding = cardPadding) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = SomnaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = SomnaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SomnaTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AnalyticsScreen(
    bundle: SomnaDashboardBundle,
    deviceClock: DeviceClockSnapshot = DeviceClockSnapshot(),
    appUsageReport: AppUsageReport = AppUsageReport(),
    isRefreshingAppUsage: Boolean = false,
    onSelectAppUsageWindow: (AppUsageWindow) -> Unit = {},
    onRefreshAppUsage: () -> Unit = {},
    onOpenUsageSettings: () -> Unit = {},
    overuseAlertConfig: OveruseAlertConfig = OveruseAlertConfig(),
    onToggleOveruseAlert: (Boolean) -> Unit = {},
    onUpdateOveruseThreshold: (Long) -> Unit = {},
    onUpdateOveruseCooldown: (Long) -> Unit = {},
    onToggleOveruseMonitorAll: (Boolean) -> Unit = {},
    onToggleOverusePackage: (String) -> Unit = {},
    onSelectOveruseTone: (OveruseRoastTone) -> Unit = {},
    onSaveOveruseCustomMessage: (String) -> Unit = {},
    onTestOverusePopup: () -> Unit = {},
    isMalayalamVoiceInstalled: Boolean = true,
    isGeneratingOveruseVoice: Boolean = false,
    onSelectOveruseVoicePersona: (OveruseVoicePersona) -> Unit = {},
    onToggleOveruseSpeakOnNotification: (Boolean) -> Unit = {},
    onPreviewOveruseVoice: (OveruseVoicePersona) -> Unit = {},
    onInstallMalayalamVoice: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    isLiveMonitorActive: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenFunGames: () -> Unit = {}
) {
    var selectedRangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val ranges = listOf(7, 30, 90)
    val selectedDays = ranges[selectedRangeIndex]

    val filteredSessions = remember(bundle.sessions, selectedDays) {
        bundle.sessions.take(selectedDays)
    }
    val filteredRecovery = remember(bundle.recoveryRecords, selectedDays) {
        bundle.recoveryRecords.take(selectedDays)
    }

    val goalMin = bundle.profile?.sleepGoalMinutes ?: 480L
    val avgDuration = remember(filteredSessions) {
        if (filteredSessions.isNotEmpty()) {
            filteredSessions.map { it.actualSleepMinutes ?: it.totalRestMinutes }.average().toLong()
        } else 0L
    }
    val avgSleepScore = remember(filteredSessions) {
        if (filteredSessions.isNotEmpty()) {
            filteredSessions.map { it.sleepScore }.average().toLong()
        } else 0L
    }
    val avgConsistency = remember(filteredSessions) {
        if (filteredSessions.isNotEmpty()) {
            filteredSessions.map { it.sleepConsistencyScore }.average().toLong()
        } else 0L
    }
    val avgRecovery = remember(filteredRecovery) {
        val scoredRecoveries = filteredRecovery.mapNotNull { it.recoveryScore }
        if (scoredRecoveries.isNotEmpty()) scoredRecoveries.average().toLong() else null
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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                Icon(Icons.Rounded.Insights, contentDescription = null, tint = SomnaPrimaryPurple)
                                Text(
                                    text = "Sleep & Recovery Analytics",
                                    style = if (metrics.isNarrow) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge,
                                    color = SomnaTextPrimary
                                )
                            }
                            SomnaStatusBadge(
                                text = deviceClock.formattedClock.ifBlank { deviceClock.meridiemLabel },
                                icon = if (deviceClock.isPm) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
                                tint = if (deviceClock.isPm) SomnaPrimaryPurple else SomnaWarningAmber
                            )
                        }

                        AnalyticsLiveClockCard(
                            deviceClock = deviceClock,
                            metrics = metrics
                        )

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("analytics_range_selector")
                        ) {
                            ranges.forEachIndexed { idx, days ->
                                SegmentedButton(
                                    selected = idx == selectedRangeIndex,
                                    onClick = { selectedRangeIndex = idx },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = ranges.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                                        activeContentColor = SomnaPrimaryPurple,
                                        inactiveContainerColor = SomnaCard,
                                        inactiveContentColor = SomnaTextSecondary,
                                        activeBorderColor = SomnaPrimaryPurple,
                                        inactiveBorderColor = SomnaBorder
                                    )
                                ) {
                                    Text("${days}-Day", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (metrics.useTwoPane) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(0.9f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                AnalyticsKpiCards(
                                    avgDuration = avgDuration,
                                    goalMin = goalMin,
                                    avgSleepScore = avgSleepScore,
                                    avgRecovery = avgRecovery,
                                    avgConsistency = avgConsistency,
                                    metrics = metrics
                                )
                                AnalyticsSummaryCard(
                                    selectedDays = selectedDays,
                                    filteredSessions = filteredSessions,
                                    goalMin = goalMin,
                                    avgConsistency = avgConsistency,
                                    metrics = metrics
                                )
                                MostUsedAppsCard(
                                    report = appUsageReport,
                                    isRefreshing = isRefreshingAppUsage,
                                    metrics = metrics,
                                    onSelectWindow = onSelectAppUsageWindow,
                                    onRefresh = onRefreshAppUsage,
                                    onOpenUsageSettings = onOpenUsageSettings
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1.1f),
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                            ) {
                                SomnaGlowCard(glowColor = SomnaPrimaryPurple, glowAlpha = 0.14f, contentPadding = metrics.cardPadding) {
                                    Text(
                                        text = "Duration vs Goal (${selectedDays}d)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    SleepDurationBarChart(
                                        sessions = filteredSessions,
                                        goalMinutes = goalMin,
                                        chartHeight = metrics.chartHeight
                                    )
                                }
                                SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.12f, contentPadding = metrics.cardPadding) {
                                    Text(
                                        text = "Sleep & Recovery Trends (${selectedDays}d)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SomnaTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    DualTrendLineChart(
                                        sessions = filteredSessions,
                                        recoveryRecords = filteredRecovery,
                                        chartHeight = metrics.chartHeight
                                    )
                                }
                                FunGamesAnalyticsCard(
                                    metrics = metrics,
                                    onOpenFunGames = onOpenFunGames
                                )
                                AppOveruseAlertCard(
                                    config = overuseAlertConfig,
                                    usageReport = appUsageReport,
                                    hasUsagePermission = appUsageReport.hasPermission,
                                    metrics = metrics,
                                    onToggleEnabled = onToggleOveruseAlert,
                                    onUpdateThresholdMinutes = onUpdateOveruseThreshold,
                                    onUpdateCooldownMinutes = onUpdateOveruseCooldown,
                                    onToggleMonitorAllApps = onToggleOveruseMonitorAll,
                                    onToggleWatchedPackage = onToggleOverusePackage,
                                    onSelectTone = onSelectOveruseTone,
                                    onSaveCustomMessage = onSaveOveruseCustomMessage,
                                    onTestFunnyPopup = onTestOverusePopup,
                                    onOpenUsageSettings = onOpenUsageSettings,
                                    isMalayalamVoiceInstalled = isMalayalamVoiceInstalled,
                                    isGeneratingVoice = isGeneratingOveruseVoice,
                                    onSelectVoicePersona = onSelectOveruseVoicePersona,
                                    onToggleSpeakOnNotification = onToggleOveruseSpeakOnNotification,
                                    onPreviewVoicePersona = onPreviewOveruseVoice,
                                    onInstallMalayalamVoice = onInstallMalayalamVoice,
                                    hasNotificationPermission = hasNotificationPermission,
                                    isLiveMonitorActive = isLiveMonitorActive,
                                    onRequestNotificationPermission = onRequestNotificationPermission
                                )
                            }
                        }
                    }
                } else {
                    item {
                        AnalyticsKpiCards(
                            avgDuration = avgDuration,
                            goalMin = goalMin,
                            avgSleepScore = avgSleepScore,
                            avgRecovery = avgRecovery,
                            avgConsistency = avgConsistency,
                            metrics = metrics
                        )
                    }
                    item {
                        SomnaGlowCard(glowColor = SomnaPrimaryPurple, glowAlpha = 0.14f, contentPadding = metrics.cardPadding) {
                            Text(
                                text = "Duration vs Goal (${selectedDays}d)",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SleepDurationBarChart(
                                sessions = filteredSessions,
                                goalMinutes = goalMin,
                                chartHeight = metrics.chartHeight
                            )
                        }
                    }
                    item {
                        SomnaGlowCard(glowColor = SomnaRecoveryTeal, glowAlpha = 0.12f, contentPadding = metrics.cardPadding) {
                            Text(
                                text = "Sleep & Recovery Trends (${selectedDays}d)",
                                style = MaterialTheme.typography.titleMedium,
                                color = SomnaTextPrimary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            DualTrendLineChart(
                                sessions = filteredSessions,
                                recoveryRecords = filteredRecovery,
                                chartHeight = metrics.chartHeight
                            )
                        }
                    }
                    item {
                        AnalyticsSummaryCard(
                            selectedDays = selectedDays,
                            filteredSessions = filteredSessions,
                            goalMin = goalMin,
                            avgConsistency = avgConsistency,
                            metrics = metrics
                        )
                    }
                    item {
                        MostUsedAppsCard(
                            report = appUsageReport,
                            isRefreshing = isRefreshingAppUsage,
                            metrics = metrics,
                            onSelectWindow = onSelectAppUsageWindow,
                            onRefresh = onRefreshAppUsage,
                            onOpenUsageSettings = onOpenUsageSettings
                        )
                    }
                    item {
                        FunGamesAnalyticsCard(
                            metrics = metrics,
                            onOpenFunGames = onOpenFunGames
                        )
                    }
                    item {
                        AppOveruseAlertCard(
                            config = overuseAlertConfig,
                            usageReport = appUsageReport,
                            hasUsagePermission = appUsageReport.hasPermission,
                            metrics = metrics,
                            onToggleEnabled = onToggleOveruseAlert,
                            onUpdateThresholdMinutes = onUpdateOveruseThreshold,
                            onUpdateCooldownMinutes = onUpdateOveruseCooldown,
                            onToggleMonitorAllApps = onToggleOveruseMonitorAll,
                            onToggleWatchedPackage = onToggleOverusePackage,
                            onSelectTone = onSelectOveruseTone,
                            onSaveCustomMessage = onSaveOveruseCustomMessage,
                            onTestFunnyPopup = onTestOverusePopup,
                            onOpenUsageSettings = onOpenUsageSettings,
                            isMalayalamVoiceInstalled = isMalayalamVoiceInstalled,
                            isGeneratingVoice = isGeneratingOveruseVoice,
                            onSelectVoicePersona = onSelectOveruseVoicePersona,
                            onToggleSpeakOnNotification = onToggleOveruseSpeakOnNotification,
                            onPreviewVoicePersona = onPreviewOveruseVoice,
                            onInstallMalayalamVoice = onInstallMalayalamVoice,
                            hasNotificationPermission = hasNotificationPermission,
                            isLiveMonitorActive = isLiveMonitorActive,
                            onRequestNotificationPermission = onRequestNotificationPermission
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun AnalyticsLiveClockCard(
    deviceClock: DeviceClockSnapshot,
    metrics: SomnaLayoutMetrics
) {
    val accent = if (deviceClock.isPm) SomnaPrimaryPurple else SomnaWarningAmber
    val meridiemDescription = if (deviceClock.isPm) {
        "PM • Afternoon / Night Cycle"
    } else {
        "AM • Morning / Daytime Cycle"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_clock_card"),
        shape = RoundedCornerShape(18.dp),
        color = SomnaCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.cardPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = meridiemDescription,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        deviceClock.phaseTitle.takeIf { it.isNotBlank() },
                        deviceClock.countdownText.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = deviceClock.formattedClock.ifBlank { "--:-- ${deviceClock.meridiemLabel}" },
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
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
}

@Composable
private fun AnalyticsKpiCards(
    avgDuration: Long,
    goalMin: Long,
    avgSleepScore: Long,
    avgRecovery: Long?,
    avgConsistency: Long,
    metrics: SomnaLayoutMetrics
) {
    AdaptivePair(
        stackVertically = metrics.isUltraNarrow,
        spacing = 12.dp,
        first = { mod ->
            SomnaGlowCard(modifier = mod, glowColor = SomnaPrimaryPurple, contentPadding = metrics.cardPadding) {
                Text("Avg Rest / Sleep", style = MaterialTheme.typography.labelMedium, color = SomnaTextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (avgDuration > 0L) SleepCalculator.formatDuration(avgDuration) else "--",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SomnaPrimaryPurple
                )
                Text("Goal ${SleepCalculator.formatDuration(goalMin)}", style = MaterialTheme.typography.labelSmall, color = SomnaTextSecondary)
            }
        },
        second = { mod ->
            SomnaGlowCard(modifier = mod, glowColor = SomnaRecoveryTeal, contentPadding = metrics.cardPadding) {
                Text("Avg Sleep Score", style = MaterialTheme.typography.labelMedium, color = SomnaTextSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (avgSleepScore > 0L) "$avgSleepScore / 100" else "--",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SomnaTextPrimary
                )
                Text(
                    text = avgRecovery?.let { "Recovery Avg $it" } ?: "Consistency ${avgConsistency}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaRecoveryTeal
                )
            }
        }
    )
}

@Composable
private fun AnalyticsSummaryCard(
    selectedDays: Int,
    filteredSessions: List<com.example.data.model.SleepSession>,
    goalMin: Long,
    avgConsistency: Long,
    metrics: SomnaLayoutMetrics
) {
    val avgBedtimeMin = remember(filteredSessions) {
        SleepCalculator.averageClockMinutes(
            filteredSessions.map { SleepCalculator.minutesFromMidnight(it.effectiveStartMs) }
        )
    }
    val avgWakeMin = remember(filteredSessions) {
        SleepCalculator.averageClockMinutes(
            filteredSessions.mapNotNull { s -> s.effectiveWakeMs?.let { SleepCalculator.minutesFromMidnight(it) } }
        )
    }

    SomnaGlowCard(glowAlpha = 0.08f, contentPadding = metrics.cardPadding) {
        Text(
            text = "Consistency & Sleep Timing (${selectedDays}-Day Report)",
            style = MaterialTheme.typography.titleMedium,
            color = SomnaTextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        val goalMetCount = filteredSessions.count {
            (it.actualSleepMinutes ?: it.totalRestMinutes) >= (goalMin - 30L)
        }
        val totalNights = filteredSessions.size
        AdaptiveMetricRow {
            SummaryMetricColumn("Nights Logged", "$totalNights")
            SummaryMetricColumn("Goals Met", "$goalMetCount / $totalNights")
            SummaryMetricColumn("Consistency", "${avgConsistency}%", SomnaPrimaryPurple)
        }
        Spacer(modifier = Modifier.height(12.dp))
        AdaptiveMetricRow {
            SummaryMetricColumn(
                label = "Avg Bedtime",
                value = avgBedtimeMin?.let { SleepCalculator.formatMinutesOfDay(it) } ?: "--",
                highlight = SomnaPrimaryPurple
            )
            SummaryMetricColumn(
                label = "Avg Wake Time",
                value = avgWakeMin?.let { SleepCalculator.formatMinutesOfDay(it) } ?: "--",
                highlight = SomnaWarningAmber
            )
        }
    }
}

@Composable
private fun MostUsedAppsCard(
    report: AppUsageReport,
    isRefreshing: Boolean,
    metrics: SomnaLayoutMetrics,
    onSelectWindow: (AppUsageWindow) -> Unit,
    onRefresh: () -> Unit,
    onOpenUsageSettings: () -> Unit
) {
    SomnaGlowCard(
        modifier = Modifier.testTag("analytics_most_used_apps_card"),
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
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Most Used Apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = "Phone screen time & late-night sleep-window impact",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("app_usage_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh app usage analysis",
                    tint = SomnaPrimaryPurple
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppUsageWindow.entries.forEachIndexed { idx, window ->
                val tag = if (window == AppUsageWindow.TODAY) "app_usage_window_today" else "app_usage_window_7d"
                SegmentedButton(
                    selected = report.window == window,
                    onClick = { onSelectWindow(window) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = AppUsageWindow.entries.size),
                    modifier = Modifier.testTag(tag),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                        activeContentColor = SomnaPrimaryPurple,
                        inactiveContainerColor = SomnaElevatedCard,
                        inactiveContentColor = SomnaTextSecondary,
                        activeBorderColor = SomnaPrimaryPurple,
                        inactiveBorderColor = SomnaBorder
                    )
                ) {
                    Text(window.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val selfPackageName = LocalContext.current.packageName
        val externalApps = remember(report.topApps, selfPackageName) {
            report.topApps.filter { it.packageName != selfPackageName }.ifEmpty { report.topApps }
        }
        val topApp = externalApps.firstOrNull()
        val activeApp = remember(report.currentForegroundApp, selfPackageName) {
            report.currentForegroundAppExcluding(selfPackageName)
        }

        when {
            !report.hasPermission -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = SomnaWarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Grant Usage Access to analyze which apps you use most and spot late-night screen habits.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary
                            )
                        }
                        Button(
                            onClick = onOpenUsageSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grant_usage_access_apps_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SomnaPrimaryPurple,
                                contentColor = SomnaOnAccent
                            )
                        ) {
                            Text("Grant Usage Access")
                        }
                    }
                }
            }

            isRefreshing && externalApps.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SomnaPrimaryPurple)
                }
            }

            topApp == null -> {
                Text(
                    text = "No foreground app activity recorded yet for ${report.window.label.lowercase()}. Use your phone briefly and tap Refresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }

            else -> {
                if (activeApp != null) {
                    SomnaStatusBadge(
                        text = "Active Now: ${activeApp.appName} (${AppUsageAnalyzer.formatUsageDuration(activeApp.continuousForegroundMs)})",
                        icon = Icons.Rounded.PhoneAndroid,
                        tint = SomnaRecoveryTeal
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SomnaPrimaryPurple.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("most_used_app_spotlight")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SomnaStatusBadge(
                                text = "#1 Most Used • ${report.window.label}",
                                icon = Icons.Rounded.EmojiEvents,
                                tint = SomnaPrimaryPurple
                            )
                            Text(
                                text = topApp.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${topApp.sharePercent.toInt()}% of screen time • ${topApp.launchCount} opens" +
                                    if (topApp.nightForegroundMs >= 60_000L) {
                                        " • ${AppUsageAnalyzer.formatUsageDuration(topApp.nightForegroundMs)} at night"
                                    } else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = AppUsageAnalyzer.formatUsageDuration(topApp.totalForegroundMs),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = SomnaPrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val avgMinutesPerOpen = if (topApp.launchCount > 0L) {
                    (topApp.totalForegroundMs / 60_000f) / topApp.launchCount.toFloat()
                } else {
                    0f
                }
                val avgOpenLabel = if (avgMinutesPerOpen >= 1f) {
                    "${String.format(java.util.Locale.US, "%.1f", avgMinutesPerOpen)}m/open"
                } else {
                    "<1m/open"
                }
                val dayForegroundMs = (topApp.totalForegroundMs - topApp.nightForegroundMs).coerceAtLeast(0L)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("most_used_app_analysis_summary")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = if (topApp.isNighttimeHeavy) SomnaWarningAmber else SomnaRecoveryTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Most-Used Analysis: ${topApp.appName} takes ${topApp.sharePercent.toInt()}% of your ${report.window.label.lowercase()} phone time ($avgOpenLabel across ${topApp.launchCount} opens). " +
                                if (topApp.isNighttimeHeavy) {
                                    "Heavy sleep-window habit (${AppUsageAnalyzer.formatUsageDuration(topApp.nightForegroundMs)} at night) — consider a tighter alert limit."
                                } else {
                                    "Day vs night split: ${AppUsageAnalyzer.formatUsageDuration(dayForegroundMs)} daytime, ${AppUsageAnalyzer.formatUsageDuration(topApp.nightForegroundMs)} sleep-window."
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AdaptiveMetricRow {
                    SummaryMetricColumn(
                        label = "Total Screen Time",
                        value = AppUsageAnalyzer.formatUsageDuration(report.totalScreenTimeMs),
                        highlight = SomnaTextPrimary
                    )
                    SummaryMetricColumn(
                        label = "Sleep-Window Usage",
                        value = AppUsageAnalyzer.formatUsageDuration(report.nightScreenTimeMs),
                        highlight = if (report.nightScreenTimeMs >= 30L * 60_000L) SomnaWarningAmber else SomnaRecoveryTeal
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    externalApps.forEachIndexed { index, entry ->
                        AppUsageRankRow(rank = index + 1, entry = entry)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUsageRankRow(
    rank: Int,
    entry: MostUsedAppEntry
) {
    val barColor = when (rank) {
        1 -> SomnaPrimaryPurple
        2 -> SomnaRecoveryTeal
        else -> if (entry.isNighttimeHeavy) SomnaWarningAmber else SomnaTextSecondary
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = barColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = barColor
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.appName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (rank == 1) FontWeight.SemiBold else FontWeight.Normal,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${entry.sharePercent.toInt()}% • ${entry.launchCount} opens",
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaTextSecondary
                        )
                        if (entry.nightForegroundMs >= 60_000L) {
                            Icon(
                                imageVector = Icons.Rounded.NightsStay,
                                contentDescription = "Night usage",
                                tint = SomnaWarningAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${AppUsageAnalyzer.formatUsageDuration(entry.nightForegroundMs)} night",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaWarningAmber
                            )
                        }
                    }
                }
            }
            Text(
                text = AppUsageAnalyzer.formatUsageDuration(entry.totalForegroundMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = barColor
            )
        }
        LinearProgressIndicator(
            progress = { (entry.sharePercent / 100f).coerceIn(0.03f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = SomnaBorder
        )
    }
}

@Composable
private fun FunGamesAnalyticsCard(
    metrics: SomnaLayoutMetrics,
    onOpenFunGames: () -> Unit
) {
    SomnaGlowCard(
        modifier = Modifier.testTag("analytics_fun_games_card"),
        glowColor = SomnaRecoveryTeal,
        glowAlpha = 0.2f,
        contentPadding = metrics.cardPadding,
        onClick = onOpenFunGames
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SomnaRecoveryTeal.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = "Open Fun Games",
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Swap Scroll Time for Fun Games",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "മറ്റ് ആപ്പുകൾ കൂടുതൽ ഉപയോഗിക്കാതെ 2048, Reflex Tap & Memory കളിക്കാം!",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }
            Button(
                onClick = onOpenFunGames,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaRecoveryTeal,
                    contentColor = SomnaOnAccent
                )
            ) {
                Text("Play", fontWeight = FontWeight.Bold)
            }
        }
    }
}
