package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RecoveryStatus
import com.example.domain.SmartAlarmCalculator
import com.example.domain.SmartAlarmRecommendation
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartAlarmCard(
    recommendation: SmartAlarmRecommendation,
    metrics: SomnaLayoutMetrics,
    onToggleEnabled: (Boolean) -> Unit,
    onAdjustTargetAlarmMinutes: (Long) -> Unit,
    onOpenSleepSettings: () -> Unit,
    onTestSmartAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recoveryAccent = when {
        !recommendation.hasRecoveryData -> SomnaTextSecondary
        recommendation.recoveryStatus == RecoveryStatus.EXCELLENT -> SomnaRecoveryTeal
        recommendation.recoveryStatus == RecoveryStatus.GOOD -> SomnaPrimaryPurple
        recommendation.recoveryStatus == RecoveryStatus.MODERATE -> SomnaWarningAmber
        else -> SomnaSoftRose
    }
    val cardAccent = if (recommendation.enabled) recoveryAccent else SomnaPrimaryPurple

    SomnaGlowCard(
        modifier = modifier.testTag("home_smart_alarm_card"),
        glowColor = cardAccent,
        glowAlpha = if (recommendation.enabled) 0.18f else 0.08f,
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
                    imageVector = if (recommendation.enabled) Icons.Rounded.AlarmOn else Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = cardAccent,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Smart Alarm • 30m Window",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Set Alarm: ${recommendation.setAlarmLabel} (${recommendation.windowSpanLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Switch(
                checked = recommendation.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("smart_alarm_enable_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = cardAccent,
                    checkedTrackColor = cardAccent.copy(alpha = 0.28f)
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = "OPTIMAL WAKE-UP",
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = recommendation.suggestedWakeLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (recommendation.enabled) recoveryAccent else SomnaTextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("smart_alarm_suggested_time")
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = recoveryAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, recoveryAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = recommendation.offsetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = recoveryAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            SomnaStatusBadge(
                text = recommendation.recoveryScore?.let { "Recovery $it%" } ?: "Awaiting Sync",
                icon = Icons.Rounded.NotificationsActive,
                tint = recoveryAccent
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 30-Minute Wake Window Timeline Visualizer
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val trackWidth = maxWidth
            val markerFraction = recommendation.progressFractionInWindow
            val markerSize = 16.dp
            val markerOffset = ((trackWidth - markerSize) * markerFraction).coerceAtLeast(0.dp)

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        SomnaRecoveryTeal.copy(alpha = 0.45f),
                                        SomnaPrimaryPurple.copy(alpha = 0.45f),
                                        SomnaSoftRose.copy(alpha = 0.35f)
                                    )
                                )
                            )
                            .border(1.dp, SomnaBorder, RoundedCornerShape(999.dp))
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = markerOffset)
                            .size(markerSize)
                            .clip(CircleShape)
                            .background(recoveryAccent)
                            .border(2.dp, SomnaTextPrimary, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${recommendation.windowStartLabel} (-30m)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                    Text(
                        text = "${recommendation.setAlarmLabel} (Set Alarm)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = recommendation.rationale,
            style = MaterialTheme.typography.bodySmall,
            color = SomnaTextSecondary
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onAdjustTargetAlarmMinutes(
                        SmartAlarmCalculator.wrapMinuteOfDay(recommendation.setAlarmMinutes - 15L)
                    )
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("smart_alarm_minus_15m_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaBorder),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SomnaElevatedCard)
            ) {
                Text(
                    text = "-15m Alarm",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextPrimary
                )
            }

            OutlinedButton(
                onClick = {
                    onAdjustTargetAlarmMinutes(
                        SmartAlarmCalculator.wrapMinuteOfDay(recommendation.setAlarmMinutes + 15L)
                    )
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("smart_alarm_plus_15m_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaBorder),
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = SomnaElevatedCard)
            ) {
                Text(
                    text = "+15m Alarm",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextPrimary
                )
            }

            OutlinedButton(
                onClick = onTestSmartAlarm,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("smart_alarm_test_alert_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.55f)),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = cardAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Test Alert",
                    style = MaterialTheme.typography.labelLarge,
                    color = cardAccent
                )
            }

            OutlinedButton(
                onClick = onOpenSleepSettings,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("smart_alarm_customize_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SomnaBorder),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Customize Smart Alarm",
                    tint = SomnaPrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaTextPrimary
                )
            }
        }
    }
}
