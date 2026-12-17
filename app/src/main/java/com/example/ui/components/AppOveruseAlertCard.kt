package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppOveruseAlertEngine
import com.example.domain.OveruseAlertConfig
import com.example.domain.OveruseRoastTone
import com.example.domain.OveruseVoicePersona
import com.example.domain.SleepCalculator
import com.example.tracking.AppUsageAnalyzer
import com.example.tracking.AppUsageReport
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppOveruseAlertCard(
    config: OveruseAlertConfig,
    usageReport: AppUsageReport,
    hasUsagePermission: Boolean,
    metrics: SomnaLayoutMetrics,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateThresholdMinutes: (Long) -> Unit,
    onUpdateCooldownMinutes: (Long) -> Unit,
    onToggleMonitorAllApps: (Boolean) -> Unit,
    onToggleWatchedPackage: (String) -> Unit,
    onSelectTone: (OveruseRoastTone) -> Unit,
    onSaveCustomMessage: (String) -> Unit,
    onTestFunnyPopup: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    isMalayalamVoiceInstalled: Boolean = true,
    isGeneratingVoice: Boolean = false,
    onSelectVoicePersona: (OveruseVoicePersona) -> Unit = {},
    onToggleSpeakOnNotification: (Boolean) -> Unit = {},
    onPreviewVoicePersona: (OveruseVoicePersona) -> Unit = {},
    onInstallMalayalamVoice: () -> Unit = {},
    hasNotificationPermission: Boolean = true,
    isLiveMonitorActive: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var draftCustomMessage by remember(config.customMessageTemplate) {
        mutableStateOf(config.customMessageTemplate)
    }

    val selfPackageName = LocalContext.current.packageName
    val topExternalApp = remember(usageReport, selfPackageName) {
        usageReport.mostUsedAppExcluding(selfPackageName)
    }
    val previewAppName = topExternalApp?.appName ?: "Instagram"
    val previewTimeMs = maxOf(
        topExternalApp?.totalForegroundMs ?: 0L,
        config.thresholdMinutes * 60_000L
    )
    val previewAlert = remember(config, draftCustomMessage, previewAppName, previewTimeMs, topExternalApp) {
        AppOveruseAlertEngine.buildAlertForApp(
            packageName = topExternalApp?.packageName ?: "com.instagram.android",
            appName = previewAppName,
            foregroundMs = previewTimeMs,
            config = config.copy(customMessageTemplate = draftCustomMessage),
            nowMs = 0L,
            isPreview = true,
            mostUsedAppName = topExternalApp?.appName,
            mostUsedAppForegroundMs = topExternalApp?.totalForegroundMs,
            isMostUsedAppToday = topExternalApp != null
        )
    }

    val selectableApps = remember(usageReport.topApps, selfPackageName) {
        val merged = linkedMapOf<String, String>()
        AppOveruseAlertEngine.KNOWN_MONITORABLE_APPS.forEach { (pkg, label) ->
            merged[pkg] = label
        }
        usageReport.topApps.forEach { entry ->
            if (entry.packageName.isNotBlank() &&
                entry.packageName != selfPackageName &&
                entry.packageName !in AppUsageAnalyzer.DEFAULT_EXCLUDED_PACKAGES
            ) {
                merged.putIfAbsent(entry.packageName, entry.appName)
            }
        }
        merged.entries.map { it.key to it.value }
    }

    val accent = if (config.enabled) SomnaWarningAmber else SomnaPrimaryPurple

    SomnaGlowCard(
        modifier = modifier.testTag("app_overuse_alert_card"),
        glowColor = accent,
        glowAlpha = if (config.enabled) 0.16f else 0.08f,
        contentPadding = metrics.cardPadding
    ) {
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
                Icon(
                    imageVector = Icons.Rounded.SentimentVerySatisfied,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Overuse Funny Malayalam Alert",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (config.enabled) {
                            "Only alerts while screen is on & using a watched app • ${config.voicePersona.displayName}"
                        } else {
                            "Turned off • Stays off until you turn it on"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("overuse_alert_enable_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SomnaWarningAmber,
                    checkedTrackColor = SomnaWarningAmber.copy(alpha = 0.28f)
                )
            )
        }

        if (config.enabled && hasUsagePermission && hasNotificationPermission) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SomnaRecoveryTeal.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overuse_live_watcher_status")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = SomnaRecoveryTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    val mostUsedSummary = topExternalApp?.let {
                        "\n#1 Most Used Today: ${it.appName} (${AppUsageAnalyzer.formatUsageDuration(it.totalForegroundMs)})"
                    }.orEmpty()
                    Text(
                        text = if (isLiveMonitorActive) {
                            "Live Mobile Watcher Active • Screen-on & active app only (every 15s)$mostUsedSummary"
                        } else {
                            "Watcher Armed • Alerts only while screen is on & using a watched app$mostUsedSummary"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SomnaRecoveryTeal
                    )
                }
            }
        }

        if (!hasUsagePermission) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenUsageSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("overuse_alert_grant_usage_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Grant Usage Access for Auto Detection",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaWarningAmber
                )
            }
        }

        if (!hasNotificationPermission) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRequestNotificationPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("overuse_alert_grant_notification_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Allow Notifications for Popup Alerts",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaWarningAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Time Threshold Customization
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = SomnaPrimaryPurple,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Alert Time Limit: ${SleepCalculator.formatDuration(config.thresholdMinutes)}",
                style = MaterialTheme.typography.labelLarge,
                color = SomnaTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppOveruseAlertEngine.PRESET_THRESHOLD_MINUTES.forEach { presetMin ->
                val selected = config.thresholdMinutes == presetMin
                Surface(
                    onClick = { onUpdateThresholdMinutes(presetMin) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SomnaWarningAmber.copy(alpha = 0.2f) else SomnaElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SomnaWarningAmber else SomnaBorder
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("overuse_threshold_preset_$presetMin")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (presetMin % 60L == 0L) "${presetMin / 60L}h" else "${presetMin}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SomnaWarningAmber else SomnaTextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onUpdateThresholdMinutes(
                        AppOveruseAlertEngine.sanitizeThresholdMinutes(config.thresholdMinutes - 5L)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overuse_threshold_minus_5m"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaBorder)
            ) {
                Text("-5m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = {
                    onUpdateThresholdMinutes(
                        AppOveruseAlertEngine.sanitizeThresholdMinutes(config.thresholdMinutes + 5L)
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overuse_threshold_plus_5m"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaBorder)
            ) {
                Text("+5m", color = SomnaTextPrimary, style = MaterialTheme.typography.labelLarge)
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = SomnaBorder
        )

        // Malayalam Actor-Style Funny Voice Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = SomnaWarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Malayalam Movie & Actor Voices",
                            style = MaterialTheme.typography.labelLarge,
                            color = SomnaTextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SomnaRecoveryTeal.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "HD Natural",
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaRecoveryTeal,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Fluent Malayalam movie hero, comedy & heroine voices on alert",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            Switch(
                checked = config.speakOnNotification,
                onCheckedChange = onToggleSpeakOnNotification,
                modifier = Modifier.testTag("overuse_speak_on_notification_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SomnaRecoveryTeal,
                    checkedTrackColor = SomnaRecoveryTeal.copy(alpha = 0.28f)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OveruseVoicePersona.entries.forEach { persona ->
                val selected = config.voicePersona == persona
                Surface(
                    onClick = {
                        onSelectVoicePersona(persona)
                        if (persona != OveruseVoicePersona.SILENT) {
                            onPreviewVoicePersona(persona)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) SomnaWarningAmber.copy(alpha = 0.16f) else SomnaElevatedCard,
                    border = BorderStroke(
                        1.dp,
                        if (selected) SomnaWarningAmber else SomnaBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("overuse_voice_persona_${persona.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "${persona.displayName} • ${persona.malayalamTag}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) SomnaWarningAmber else SomnaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = persona.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = SomnaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (persona != OveruseVoicePersona.SILENT) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Preview ${persona.displayName}",
                                tint = if (selected) SomnaWarningAmber else SomnaTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (config.voicePersona != OveruseVoicePersona.SILENT) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onPreviewVoicePersona(config.voicePersona) },
                enabled = !isGeneratingVoice,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("overuse_voice_preview_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.6f))
            ) {
                if (isGeneratingVoice) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = SomnaWarningAmber
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Preparing Natural Malayalam Voice...",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaWarningAmber
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = SomnaWarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hear ${config.voicePersona.displayName} Voice",
                        style = MaterialTheme.typography.labelLarge,
                        color = SomnaWarningAmber
                    )
                }
            }
        }

        if (!isMalayalamVoiceInstalled) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SomnaElevatedCard,
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Offline fallback: Install Android's Malayalam (India) voice pack for pure Malayalam pronunciation when offline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                    OutlinedButton(
                        onClick = onInstallMalayalamVoice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("overuse_install_malayalam_voice_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Install Offline Malayalam Pack",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaPrimaryPurple
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = SomnaBorder
        )

        // Repeat Cooldown & App Scope
        Text(
            text = "Repeat Cooldown",
            style = MaterialTheme.typography.labelMedium,
            color = SomnaTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppOveruseAlertEngine.PRESET_COOLDOWN_MINUTES.forEach { cdMin ->
                val selected = config.cooldownMinutes == cdMin
                Surface(
                    onClick = { onUpdateCooldownMinutes(cdMin) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                    border = BorderStroke(1.dp, if (selected) SomnaPrimaryPurple else SomnaBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("overuse_cooldown_$cdMin")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Every ${cdMin}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Apps to Watch",
            style = MaterialTheme.typography.labelMedium,
            color = SomnaTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { onToggleMonitorAllApps(true) },
                shape = RoundedCornerShape(10.dp),
                color = if (config.monitorAllApps) SomnaRecoveryTeal.copy(alpha = 0.2f) else SomnaElevatedCard,
                border = BorderStroke(1.dp, if (config.monitorAllApps) SomnaRecoveryTeal else SomnaBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overuse_scope_all_apps")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "All Heavy Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (config.monitorAllApps) SomnaRecoveryTeal else SomnaTextSecondary
                    )
                }
            }
            Surface(
                onClick = { onToggleMonitorAllApps(false) },
                shape = RoundedCornerShape(10.dp),
                color = if (!config.monitorAllApps) SomnaPrimaryPurple.copy(alpha = 0.2f) else SomnaElevatedCard,
                border = BorderStroke(1.dp, if (!config.monitorAllApps) SomnaPrimaryPurple else SomnaBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("overuse_scope_selected_apps")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Pick Specific Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!config.monitorAllApps) SomnaPrimaryPurple else SomnaTextSecondary
                    )
                }
            }
        }

        if (!config.monitorAllApps) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selectableApps.forEach { (pkg, label) ->
                    val selected = pkg in config.selectedPackages
                    Surface(
                        onClick = { onToggleWatchedPackage(pkg) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) SomnaPrimaryPurple.copy(alpha = 0.22f) else SomnaElevatedCard,
                        border = BorderStroke(1.dp, if (selected) SomnaPrimaryPurple else SomnaBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("overuse_app_chip_$pkg")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) SomnaPrimaryPurple else SomnaTextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = SomnaBorder
        )

        // Malayalam Funny Content Style & Custom Message
        Text(
            text = "Malayalam Popup Style",
            style = MaterialTheme.typography.labelMedium,
            color = SomnaTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OveruseRoastTone.entries.forEach { tone ->
                val selected = config.tone == tone
                Surface(
                    onClick = { onSelectTone(tone) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SomnaWarningAmber.copy(alpha = 0.2f) else SomnaElevatedCard,
                    border = BorderStroke(1.dp, if (selected) SomnaWarningAmber else SomnaBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("overuse_tone_${tone.name}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tone.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) SomnaWarningAmber else SomnaTextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = draftCustomMessage,
            onValueChange = { raw ->
                if (raw.length <= AppOveruseAlertEngine.MAX_CUSTOM_MESSAGE_LENGTH) {
                    draftCustomMessage = raw
                }
            },
            label = { Text("Custom Malayalam Message (Optional)") },
            placeholder = { Text("e.g. നീ {time} ആയി {app} നോക്കിയിരിക്കുന്നു — കണ്ണ് അടിച്ചു പോകും!") },
            supportingText = {
                Text("Use {app} and {time} for automatic app name & duration. Leave blank for auto funny Malayalam lines.")
            },
            singleLine = false,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overuse_custom_message_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = SomnaPrimaryPurple,
                unfocusedBorderColor = SomnaBorder,
                focusedTextColor = SomnaTextPrimary,
                unfocusedTextColor = SomnaTextPrimary,
                focusedLabelColor = SomnaPrimaryPurple,
                unfocusedLabelColor = SomnaTextSecondary
            )
        )

        if (draftCustomMessage.trim() != config.customMessageTemplate) {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = { onSaveCustomMessage(draftCustomMessage) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("overuse_save_custom_message_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "Save Custom Message",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaRecoveryTeal
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Popup & Voice Script Preview Box
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "LIVE POPUP & VOICE PREVIEW (${config.voicePersona.displayName.uppercase()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaWarningAmber
                )
                Text(
                    text = previewAlert.funnyMessageMalayalam,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SomnaTextPrimary
                )
                if (config.voicePersona != OveruseVoicePersona.SILENT) {
                    Text(
                        text = "🔊 \"${previewAlert.spokenMalayalamScript}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaRecoveryTeal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onTestFunnyPopup,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("overuse_alert_test_button"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaWarningAmber,
                contentColor = SomnaOnAccent
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Test Funny Popup & Actor Voice",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
