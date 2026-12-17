package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConfidenceLevel
import com.example.data.model.DetectionSource
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepSession
import com.example.domain.SleepCalculator
import com.example.domain.SleepScoreCalculator
import com.example.health.EnrichedDailySleepAnalysis
import com.example.health.HealthConnectEnrichmentReport
import com.example.health.HeartRatePoint
import kotlin.math.roundToInt
import com.example.tracking.DeviceClockSnapshot
import com.example.tracking.PendingRestState
import com.example.ui.components.AdaptiveMetricRow
import com.example.ui.components.AdaptivePair
import com.example.ui.components.DailySleepHeartRateSummaryCard
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.ScoreBarConfig
import com.example.ui.components.ScoreBarModel
import com.example.ui.components.SleepJournalMicDialog
import com.example.ui.components.SleepStageBreakdownBar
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
import com.example.ui.viewmodel.DevicePermissionSnapshot
import com.example.ui.viewmodel.SomnaDashboardBundle
import com.example.ui.viewmodel.VitalsSnapshot

@Composable
fun SleepReportScreen(
    bundle: SomnaDashboardBundle,
    pendingState: PendingRestState,
    permissions: DevicePermissionSnapshot,
    vitals: VitalsSnapshot,
    deviceClock: DeviceClockSnapshot,
    isScanning: Boolean,
    sessionHeartRateSamples: List<HeartRatePoint> = emptyList(),
    enrichmentReport: HealthConnectEnrichmentReport? = null,
    onLoadSessionHeartRate: (Long, Long) -> Unit = { _, _ -> },
    onSyncEnrichment: () -> Unit = {},
    onOpenConnectSmartwatch: () -> Unit = {},
    onRunScan: () -> Unit,
    onConfirmOrEditSession: (SleepSession, Long, Long, String?) -> Unit,
    onLogManualSession: (Long, Long, String?) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSaveJournalNote: (String?, String) -> Unit = { _, _ -> },
    scoreBarModel: ScoreBarModel = ScoreBarModel.fromRaw(pendingState.scoreBarModel),
    scoreBarConfig: ScoreBarConfig = pendingState.toScoreBarConfig().copy(model = scoreBarModel)
) {
    var selectedSessionId by remember(bundle.sessions) {
        mutableStateOf(bundle.sessions.firstOrNull()?.id)
    }
    val selectedSession = bundle.sessions.firstOrNull { it.id == selectedSessionId } ?: bundle.sessions.firstOrNull()

    LaunchedEffect(
        selectedSession?.id,
        selectedSession?.effectiveStartMs,
        selectedSession?.effectiveWakeMs,
        vitals.lastUpdatedMs
    ) {
        val (winStart, winEnd) = SleepCalculator.resolveSleepWindowBounds(
            session = selectedSession,
            nightWindowStartMinutes = bundle.profile?.nightWindowStartMinutes ?: pendingState.nightWindowStartMinutes,
            nightWindowEndMinutes = bundle.profile?.nightWindowEndMinutes ?: pendingState.nightWindowEndMinutes,
            anchorNowMs = deviceClock.nowMs
        )
        onLoadSessionHeartRate(winStart, winEnd)
    }

    var editingSession by remember { mutableStateOf<SleepSession?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var deletingSession by remember { mutableStateOf<SleepSession?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showJournalMicDialog by remember { mutableStateOf(false) }

    SomnaResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(SomnaBackground)
    ) { metrics ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (metrics.useTwoPane) {
                // Canonical List-Detail two-pane layout for wide/landscape screens and tablets
                Row(
                    modifier = Modifier
                        .widthIn(max = metrics.maxContentWidth)
                        .fillMaxSize()
                        .padding(horizontal = metrics.horizontalPadding, vertical = metrics.verticalPadding),
                    horizontalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                    ) {
                        item {
                            NightMonitoringCard(
                                pendingState = pendingState,
                                permissions = permissions,
                                deviceClock = deviceClock,
                                isScanning = isScanning,
                                metrics = metrics,
                                onRunScan = onRunScan,
                                onOpenManualDialog = { showManualDialog = true }
                            )
                        }
                        item { SleepHistoryHeader() }
                        if (bundle.sessions.isEmpty()) {
                            item {
                                SomnaGlowCard(glowAlpha = 0.05f, contentPadding = metrics.cardPadding) {
                                    Text(
                                        text = "Your nightly rest history will appear here automatically.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SomnaTextSecondary
                                    )
                                }
                            }
                        } else {
                            items(bundle.sessions, key = { it.id.ifBlank { it.sessionDateKey } }) { session ->
                                Box(modifier = Modifier.animateItem()) {
                                    SleepHistoryCardItem(
                                        session = session,
                                        isSelected = session.id == selectedSession?.id,
                                        metrics = metrics,
                                        onClick = { selectedSessionId = session.id }
                                    )
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(8.dp)) }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                    ) {
                        val matchingRecovery = selectedSession?.let { sess ->
                            bundle.recoveryRecords.firstOrNull { it.sleepSessionId == sess.id }
                                ?: bundle.recoveryRecords.firstOrNull { it.measurementDateKey == sess.sessionDateKey }
                        }
                        DetailedSleepReportSection(
                            selectedSession = selectedSession,
                            matchingRecovery = matchingRecovery,
                            sessionHeartRateSamples = sessionHeartRateSamples,
                            enrichmentReport = enrichmentReport,
                            vitals = vitals,
                            pendingState = pendingState,
                            isScanning = isScanning,
                            nowMs = deviceClock.nowMs,
                            metrics = metrics,
                            scoreBarConfig = scoreBarConfig,
                            onEdit = { editingSession = it },
                            onDelete = { deletingSession = it },
                            onExportReport = { showExportDialog = true },
                            onSyncEnrichment = onSyncEnrichment,
                            onConnectWearable = onOpenConnectSmartwatch,
                            onDictateNote = { showJournalMicDialog = true }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            } else {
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
                        NightMonitoringCard(
                            pendingState = pendingState,
                            permissions = permissions,
                            deviceClock = deviceClock,
                            isScanning = isScanning,
                            metrics = metrics,
                            onRunScan = onRunScan,
                            onOpenManualDialog = { showManualDialog = true }
                        )
                    }
                    item {
                        val matchingRecovery = selectedSession?.let { sess ->
                            bundle.recoveryRecords.firstOrNull { it.sleepSessionId == sess.id }
                                ?: bundle.recoveryRecords.firstOrNull { it.measurementDateKey == sess.sessionDateKey }
                        }
                        DetailedSleepReportSection(
                            selectedSession = selectedSession,
                            matchingRecovery = matchingRecovery,
                            sessionHeartRateSamples = sessionHeartRateSamples,
                            enrichmentReport = enrichmentReport,
                            vitals = vitals,
                            pendingState = pendingState,
                            isScanning = isScanning,
                            nowMs = deviceClock.nowMs,
                            metrics = metrics,
                            scoreBarConfig = scoreBarConfig,
                            onEdit = { editingSession = it },
                            onDelete = { deletingSession = it },
                            onExportReport = { showExportDialog = true },
                            onSyncEnrichment = onSyncEnrichment,
                            onConnectWearable = onOpenConnectSmartwatch,
                            onDictateNote = { showJournalMicDialog = true }
                        )
                    }
                    item { SleepHistoryHeader() }
                    if (bundle.sessions.isEmpty()) {
                        item {
                            SomnaGlowCard(glowAlpha = 0.05f, contentPadding = metrics.cardPadding) {
                                Text(
                                    text = "Your nightly rest history will appear here automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SomnaTextSecondary
                                )
                            }
                        }
                    } else {
                        items(bundle.sessions, key = { it.id.ifBlank { it.sessionDateKey } }) { session ->
                            SleepHistoryCardItem(
                                session = session,
                                isSelected = session.id == selectedSession?.id,
                                metrics = metrics,
                                onClick = { selectedSessionId = session.id }
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }

    editingSession?.let { session ->
        SessionTimeEditorDialog(
            title = "Confirm & Edit Rest Times",
            initialStartMs = session.effectiveStartMs,
            initialWakeMs = session.effectiveWakeMs ?: (session.effectiveStartMs + 8L * 3600L * 1000L),
            initialNotes = session.notes ?: "",
            onDismiss = { editingSession = null },
            onSave = { startMs, wakeMs, notes ->
                onConfirmOrEditSession(session, startMs, wakeMs, notes)
                editingSession = null
            }
        )
    }

    if (showManualDialog) {
        val now = System.currentTimeMillis()
        SessionTimeEditorDialog(
            title = "Log Rest Session",
            initialStartMs = now - 8L * 3600L * 1000L,
            initialWakeMs = now,
            initialNotes = "",
            onDismiss = { showManualDialog = false },
            onSave = { startMs, wakeMs, notes ->
                onLogManualSession(startMs, wakeMs, notes)
                showManualDialog = false
            }
        )
    }

    deletingSession?.let { session ->
        AlertDialog(
            onDismissRequest = { deletingSession = null },
            containerColor = SomnaElevatedCard,
            title = { Text("Delete Sleep Session?", color = SomnaTextPrimary) },
            text = {
                Text(
                    "Remove the session for ${SleepCalculator.formatShortDate(session.sessionDateKey)}? This cannot be undone.",
                    color = SomnaTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(session.id)
                        deletingSession = null
                    }
                ) {
                    Text("Delete", color = SomnaSoftRose)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSession = null }) {
                    Text("Cancel", color = SomnaTextSecondary)
                }
            }
        )
    }

    if (showExportDialog) {
        ExportReportDialog(
            bundle = bundle,
            vitals = vitals,
            onDismiss = { showExportDialog = false }
        )
    }

    if (showJournalMicDialog) {
        SleepJournalMicDialog(
            initialNotes = selectedSession?.notes.orEmpty(),
            onDismiss = { showJournalMicDialog = false },
            onSave = { dictatedNote ->
                onSaveJournalNote(selectedSession?.id, dictatedNote)
                showJournalMicDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NightMonitoringCard(
    pendingState: PendingRestState,
    permissions: DevicePermissionSnapshot,
    deviceClock: DeviceClockSnapshot,
    isScanning: Boolean,
    metrics: SomnaLayoutMetrics,
    onRunScan: () -> Unit,
    onOpenManualDialog: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SomnaCard,
        border = BorderStroke(1.dp, SomnaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_night_orbit_1795427483788),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.22f),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(metrics.cardPadding)) {
                val thresholdMin = pendingState.minScreenOffMinutes.coerceIn(30L, 360L)
                val thresholdLabel = if (thresholdMin % 60L == 0L) {
                    "${thresholdMin / 60L}h"
                } else {
                    SleepCalculator.formatDuration(thresholdMin)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column {
                        Text(
                            text = "Auto Screen-Off Monitor (${thresholdLabel}+)",
                            style = MaterialTheme.typography.titleLarge,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = "Tracks ${thresholdLabel}+ screen-off • Closes when mobile wakes (${deviceClock.formattedClock})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (deviceClock.isInNightWindow) SomnaPrimaryPurple else SomnaTextSecondary
                        )
                    }
                    val statusEnum = SessionStatus.fromRaw(pendingState.sessionStatus)
                    SomnaStatusBadge(
                        text = if (pendingState.sessionStatus == SessionStatus.REST_ACTIVE.name) {
                            "${thresholdLabel}+ Active"
                        } else if (permissions.hasUsageAccess) {
                            statusEnum.label
                        } else {
                            "Screen Listener Active"
                        },
                        icon = Icons.Rounded.Sensors,
                        tint = SomnaRecoveryTeal
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                val effectiveScreenOff = pendingState.observedScreenOffStartMs ?: pendingState.screenOffAtMs
                val activeElapsedLabel = pendingState.estimatedRestStartMs.takeIf { it > 0L }?.let { start ->
                    val mins = ((deviceClock.nowMs - start) / 60000L).coerceAtLeast(0L)
                    "${SleepCalculator.formatTimeOfDay(start)} (${SleepCalculator.formatDuration(mins)})"
                } ?: "Waiting ${thresholdLabel}+ off"
                AdaptiveMetricRow {
                    SummaryMetricColumn(
                        label = "Last Activity",
                        value = pendingState.lastActivityAtMs.takeIf { it > 0L }
                            ?.let { SleepCalculator.formatTimeOfDay(it) } ?: "--"
                    )
                    SummaryMetricColumn(
                        label = "Screen Off",
                        value = effectiveScreenOff
                            ?.let { SleepCalculator.formatTimeOfDay(it) } ?: "--"
                    )
                    SummaryMetricColumn(
                        label = "Rest Tracking",
                        value = activeElapsedLabel
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                AdaptivePair(
                    stackVertically = metrics.isUltraNarrow,
                    spacing = 10.dp,
                    first = { mod ->
                        OutlinedButton(
                            onClick = onRunScan,
                            enabled = !isScanning,
                            modifier = mod
                                .height(48.dp)
                                .testTag("sleep_scan_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (isScanning) "Scanning..." else "Detect Now",
                                color = SomnaPrimaryPurple,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    },
                    second = { mod ->
                        Button(
                            onClick = onOpenManualDialog,
                            modifier = mod
                                .height(48.dp)
                                .testTag("log_manual_rest_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SomnaElevatedCard,
                                contentColor = SomnaTextPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Log Session", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DetailedSleepReportSection(
    selectedSession: SleepSession?,
    matchingRecovery: RecoveryRecord?,
    sessionHeartRateSamples: List<HeartRatePoint>,
    enrichmentReport: HealthConnectEnrichmentReport?,
    vitals: VitalsSnapshot,
    pendingState: PendingRestState,
    isScanning: Boolean,
    nowMs: Long,
    metrics: SomnaLayoutMetrics,
    scoreBarConfig: ScoreBarConfig,
    onEdit: (SleepSession) -> Unit,
    onDelete: (SleepSession) -> Unit,
    onExportReport: () -> Unit,
    onSyncEnrichment: () -> Unit,
    onConnectWearable: () -> Unit,
    onDictateNote: () -> Unit = {}
) {
    if (selectedSession == null) {
        SomnaGlowCard(glowColor = SomnaPrimaryPurple, glowAlpha = 0.12f, contentPadding = metrics.cardPadding) {
            Text(
                text = "No Sleep Report Yet",
                style = MaterialTheme.typography.titleLarge,
                color = SomnaTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ZORA automatically creates a report after nighttime inactivity or a Health Connect sync. You can also log or confirm a rest session.",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onDictateNote,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sleep_report_dictate_note_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Dictate Morning & Dream Journal", color = SomnaRecoveryTeal)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onExportReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sleep_export_report_empty_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = SomnaPrimaryPurple, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export Report (PDF / WhatsApp)", color = SomnaTextPrimary)
            }
        }
    } else {
        SomnaGlowCard(glowColor = SomnaPrimaryPurple, glowAlpha = 0.16f, contentPadding = metrics.cardPadding) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = SleepCalculator.formatShortDate(selectedSession.sessionDateKey),
                        style = MaterialTheme.typography.titleLarge,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = "${DetectionSource.fromRaw(selectedSession.detectionSource).label} • ${ConfidenceLevel.fromRaw(selectedSession.confidenceLevel).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary
                    )
                }
                SomnaRadialGauge(
                    score = selectedSession.sleepScore,
                    label = "Score",
                    accentColor = SomnaPrimaryPurple,
                    size = if (metrics.isNarrow) 74.dp else 84.dp,
                    strokeWidth = 8.dp,
                    scoreBarModel = scoreBarConfig.model,
                    scoreBarConfig = scoreBarConfig
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = if (selectedSession.confirmedRestStartMs != null) "Confirmed Start" else "Screen Off / Start",
                    value = SleepCalculator.formatTimeOfDay(selectedSession.effectiveStartMs)
                )
                SummaryMetricColumn(
                    label = if (selectedSession.confirmedWakeMs != null) "Confirmed Wake" else "Mobile Working / Wake",
                    value = selectedSession.effectiveWakeMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "Active"
                )
                SummaryMetricColumn(
                    label = "Consistency",
                    value = "${selectedSession.sleepConsistencyScore}%"
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val recoveryText = matchingRecovery?.recoveryScore?.let {
                "$it/100 (${RecoveryStatus.fromRaw(matchingRecovery.recoveryStatus).label})"
            } ?: "--"
            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = "Total Slept",
                    value = SleepCalculator.formatDuration(
                        selectedSession.actualSleepMinutes ?: selectedSession.totalRestMinutes
                    ),
                    highlight = SomnaPrimaryPurple
                )
                SummaryMetricColumn(
                    label = "Recovery",
                    value = recoveryText,
                    highlight = SomnaRecoveryTeal
                )
                SummaryMetricColumn(
                    label = "Measured Sleep",
                    value = selectedSession.actualSleepMinutes?.let {
                        SleepCalculator.formatDuration(it)
                    } ?: "Screen-Off Est.",
                    highlight = if (selectedSession.hasVerifiedSleepDuration) SomnaRecoveryTeal else SomnaTextSecondary
                )
                SummaryMetricColumn(
                    label = "Efficiency",
                    value = selectedSession.sleepEfficiencyPercent?.let { "$it%" } ?: "--"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedSession.hasMeasuredSleepStages) {
                Text(
                    text = "Sleep Stages (Health Connect)",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                SleepStageBreakdownBar(
                    deepMinutes = selectedSession.deepMinutes ?: 0L,
                    remMinutes = selectedSession.remMinutes ?: 0L,
                    lightMinutes = selectedSession.lightMinutes ?: 0L,
                    awakeMinutes = selectedSession.awakeMinutes ?: 0L
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = SomnaTextSecondary
                        )
                        Text(
                            text = "Sleep stages (Deep, REM, Light) are never fabricated from phone inactivity. Connect a wearable via Health Connect to record sleep stages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SomnaElevatedCard,
                border = BorderStroke(
                    1.dp,
                    if (!selectedSession.notes.isNullOrBlank()) SomnaPrimaryPurple.copy(alpha = 0.45f) else SomnaBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Morning Sleep & Dream Journal",
                            style = MaterialTheme.typography.titleSmall,
                            color = SomnaTextPrimary
                        )
                        OutlinedButton(
                            onClick = onDictateNote,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sleep_report_dictate_note_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (selectedSession.notes.isNullOrBlank()) "Dictate Note" else "Re-Dictate",
                                color = SomnaRecoveryTeal,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Text(
                        text = selectedSession.notes?.takeIf { it.isNotBlank() }
                            ?: "Tap 'Dictate Note' to record a voice note about your morning mood or dreams.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!selectedSession.notes.isNullOrBlank()) SomnaTextPrimary else SomnaTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            val (winStart, winEnd) = remember(selectedSession, pendingState, nowMs) {
                SleepCalculator.resolveSleepWindowBounds(
                    session = selectedSession,
                    nightWindowStartMinutes = pendingState.nightWindowStartMinutes,
                    nightWindowEndMinutes = pendingState.nightWindowEndMinutes,
                    anchorNowMs = nowMs
                )
            }
            val hrSummary = remember(sessionHeartRateSamples, vitals, matchingRecovery, winStart, winEnd) {
                val effectiveSamples = sessionHeartRateSamples.ifEmpty {
                    vitals.latestSleepHeartRateSamples.ifEmpty {
                        vitals.hcVitals?.heartRateSamples.orEmpty()
                    }
                }
                SleepCalculator.buildSleepWindowHeartRateSummary(
                    samples = effectiveSamples,
                    windowStartMs = winStart,
                    windowEndMs = winEnd,
                    restingHeartRateBpm = matchingRecovery?.restingHeartRateBpm
                        ?: vitals.hcVitals?.restingHeartRateBpm
                )
            }
            DailySleepHeartRateSummaryCard(
                summary = hrSummary,
                metrics = metrics,
                title = "Sleep Window Heart Rate",
                onConnectWearable = onConnectWearable
            )

            Spacer(modifier = Modifier.height(14.dp))
            val dailyAnalysis = remember(enrichmentReport, selectedSession.id, selectedSession.sessionDateKey) {
                enrichmentReport?.analysisFor(selectedSession.id, selectedSession.sessionDateKey)
            }
            HealthConnectHrvEnrichmentCard(
                selectedSession = selectedSession,
                matchingRecovery = matchingRecovery,
                dailyAnalysis = dailyAnalysis,
                enrichmentReport = enrichmentReport,
                isSyncing = isScanning,
                onSyncEnrichment = onSyncEnrichment
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onEdit(selectedSession) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_edit_session_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaPrimaryPurple,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (selectedSession.sessionStatus == SessionStatus.COMPLETED.name) "Edit Times" else "Confirm Wake",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { onDelete(selectedSession) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("delete_session_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaSoftRose.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete sleep session",
                        tint = SomnaSoftRose
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onExportReport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sleep_export_report_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Export Report (PDF / WhatsApp)",
                    color = SomnaTextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun HealthConnectHrvEnrichmentCard(
    selectedSession: SleepSession,
    matchingRecovery: RecoveryRecord?,
    dailyAnalysis: EnrichedDailySleepAnalysis?,
    enrichmentReport: HealthConnectEnrichmentReport?,
    isSyncing: Boolean,
    onSyncEnrichment: () -> Unit
) {
    val nightHrvMs = dailyAnalysis?.hrvRmssdMs ?: matchingRecovery?.hrvRmssdMs
    val baselineHrvMs = enrichmentReport?.historicalHrvBaselineMs
    val deltaPct = dailyAnalysis?.hrvDeltaFromBaselinePercent ?: run {
        if (nightHrvMs != null && baselineHrvMs != null && baselineHrvMs > 0.0) {
            (((nightHrvMs - baselineHrvMs) / baselineHrvMs) * 1000.0).roundToInt() / 10.0
        } else {
            null
        }
    }
    val deltaLabel = deltaPct?.let { pct ->
        val rounded = pct.roundToInt()
        when {
            rounded > 0 -> "+$rounded% vs baseline"
            rounded < 0 -> "$rounded% vs baseline"
            else -> "At baseline"
        }
    } ?: "--"

    val calculatedRecovery = remember(selectedSession, matchingRecovery, dailyAnalysis, baselineHrvMs) {
        SleepScoreCalculator.calculateDailyRecoveryPercentage(
            session = selectedSession,
            fallbackHrvRmssdMs = dailyAnalysis?.hrvRmssdMs ?: matchingRecovery?.hrvRmssdMs,
            baselineHrvMs = baselineHrvMs,
            restingHeartRateBpm = dailyAnalysis?.restingHeartRateBpm ?: matchingRecovery?.restingHeartRateBpm
        )
    }
    val recoveryPct = dailyAnalysis?.recoveryPercentage
        ?: matchingRecovery?.recoveryScore?.toInt()
        ?: calculatedRecovery.recoveryPercentage.takeIf { calculatedRecovery.hasMeasuredData }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SomnaElevatedCard,
        border = BorderStroke(1.dp, SomnaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "HRV & Stage Enrichment",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                }
                OutlinedButton(
                    onClick = onSyncEnrichment,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sync_hrv_stages_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSyncing) "Syncing..." else "Sync History",
                        style = MaterialTheme.typography.labelMedium,
                        color = SomnaRecoveryTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            AdaptiveMetricRow {
                SummaryMetricColumn(
                    label = "Daily Recovery",
                    value = recoveryPct?.let { "$it%" } ?: "--",
                    highlight = if (recoveryPct != null) SomnaRecoveryTeal else SomnaTextSecondary
                )
                SummaryMetricColumn(
                    label = "Night HRV (RMSSD)",
                    value = nightHrvMs?.let { "${it.roundToInt()} ms" } ?: "--",
                    highlight = if (nightHrvMs != null) SomnaRecoveryTeal else SomnaTextSecondary
                )
                SummaryMetricColumn(
                    label = "14d HRV Baseline",
                    value = baselineHrvMs?.let { "${it.roundToInt()} ms" } ?: "--"
                )
                SummaryMetricColumn(
                    label = "Baseline Delta",
                    value = deltaLabel,
                    highlight = when {
                        deltaPct == null -> SomnaTextSecondary
                        deltaPct >= 0.0 -> SomnaRecoveryTeal
                        else -> SomnaWarningAmber
                    }
                )
            }

            val summaryNote = dailyAnalysis?.analysisSummary ?: when {
                calculatedRecovery.hasMeasuredData ->
                    calculatedRecovery.summaryInsight
                selectedSession.hasMeasuredSleepStages ->
                    "Health Connect sleep stages recorded. Tap Sync History to match overnight HRV."
                enrichmentReport != null && !enrichmentReport.hasSleepPermission && !enrichmentReport.hasHrvPermission ->
                    "Grant Health Connect Sleep & HRV permissions to enrich daily reports with historical stages and HRV."
                else ->
                    "No Health Connect sleep stages or HRV records retrieved for this night yet."
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = summaryNote,
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary
            )
            if (enrichmentReport != null && enrichmentReport.retrievedSleepSessionsCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Synced ${enrichmentReport.retrievedSleepSessionsCount} nights • ${enrichmentReport.retrievedStageSegmentsCount} stages • ${enrichmentReport.retrievedHrvSamplesCount} HRV readings (${enrichmentReport.lookbackDays}d lookback)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SleepHistoryHeader() {
    Column {
        Text(
            text = "Sleep History",
            style = MaterialTheme.typography.titleLarge,
            color = SomnaTextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.sleep_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )
    }
}

@Composable
private fun SleepHistoryCardItem(
    session: SleepSession,
    isSelected: Boolean,
    metrics: SomnaLayoutMetrics,
    onClick: () -> Unit
) {
    SomnaGlowCard(
        glowColor = if (isSelected) SomnaPrimaryPurple else SomnaBorder,
        glowAlpha = if (isSelected) 0.16f else 0.04f,
        elevated = isSelected,
        contentPadding = metrics.cardPadding,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = SleepCalculator.formatShortDate(session.sessionDateKey),
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Icon(
                        imageVector = if (session.hasVerifiedSleepDuration) Icons.Rounded.Verified else Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = if (session.hasVerifiedSleepDuration) SomnaRecoveryTeal else SomnaPrimaryPurple,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                val wakeLabel = session.effectiveWakeMs?.let { SleepCalculator.formatTimeOfDay(it) } ?: "Ongoing"
                Text(
                    text = "${SleepCalculator.formatTimeOfDay(session.effectiveStartMs)} → $wakeLabel • ${SessionStatus.fromRaw(session.sessionStatus).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SleepCalculator.formatDuration(session.actualSleepMinutes ?: session.totalRestMinutes),
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaPrimaryPurple,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Score ${session.sleepScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SessionTimeEditorDialog(
    title: String,
    initialStartMs: Long,
    initialWakeMs: Long,
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (Long, Long, String?) -> Unit
) {
    var startMs by remember { mutableLongStateOf(initialStartMs) }
    var wakeMs by remember { mutableLongStateOf(initialWakeMs) }
    var notes by remember { mutableStateOf(initialNotes) }
    var showVoiceDictation by remember { mutableStateOf(false) }
    val stepMs = 15L * 60L * 1000L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SomnaElevatedCard,
        title = { Text(title, color = SomnaTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Duration: ${SleepCalculator.formatDuration(((wakeMs - startMs) / 60000L).coerceAtLeast(1L))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaPrimaryPurple
                )
                EpochAdjustRow(
                    label = "Bedtime",
                    epochMs = startMs,
                    accent = SomnaPrimaryPurple,
                    onMinus = { startMs -= stepMs },
                    onPlus = { if (startMs + stepMs < wakeMs - 15 * 60000L) startMs += stepMs }
                )
                EpochAdjustRow(
                    label = "Wake-Up",
                    epochMs = wakeMs,
                    accent = SomnaRecoveryTeal,
                    onMinus = { if (wakeMs - stepMs > startMs + 15 * 60000L) wakeMs -= stepMs },
                    onPlus = { wakeMs += stepMs }
                )
                OutlinedButton(
                    onClick = { showVoiceDictation = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("session_editor_dictate_mic_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = SomnaRecoveryTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dictate Sleep & Dream Note (Mic)", color = SomnaRecoveryTeal)
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Notes & Dream Journal (optional)") },
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SomnaPrimaryPurple,
                        unfocusedBorderColor = SomnaBorder,
                        focusedTextColor = SomnaTextPrimary,
                        unfocusedTextColor = SomnaTextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(startMs, wakeMs, notes.trim().ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SomnaTextSecondary)
            }
        }
    )

    if (showVoiceDictation) {
        SleepJournalMicDialog(
            initialNotes = notes,
            onDismiss = { showVoiceDictation = false },
            onSave = { updated ->
                notes = updated.take(500)
                showVoiceDictation = false
            }
        )
    }
}

@Composable
private fun EpochAdjustRow(
    label: String,
    epochMs: Long,
    accent: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SomnaTextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onMinus, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("-15m", color = accent)
            }
            Text(
                text = SleepCalculator.formatTimeOfDay(epochMs),
                style = MaterialTheme.typography.titleMedium,
                color = SomnaTextPrimary
            )
            TextButton(onClick = onPlus, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("+15m", color = accent)
            }
        }
    }
}
