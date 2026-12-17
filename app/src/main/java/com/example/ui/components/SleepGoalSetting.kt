package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.SleepGoalPreferences
import com.example.data.local.SleepGoalPreferencesStore
import com.example.data.model.SleepSession
import com.example.domain.SleepCalculator
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

private val DURATION_PRESETS_MIN = listOf(420L, 450L, 480L, 510L, 540L)
private val BEDTIME_PRESETS_MIN = listOf(
    22L * 60L,        // 10:00 PM
    22L * 60L + 30L,  // 10:30 PM
    23L * 60L,        // 11:00 PM
    23L * 60L + 30L   // 11:30 PM
)

/**
 * Interactive component allowing users to configure their target sleep duration
 * and target bedtime, persisting preferences via DataStore for personalized insights.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepGoalSetting(
    preferences: SleepGoalPreferences,
    latestSession: SleepSession? = null,
    onSavePreferences: (targetDurationMinutes: Long, targetBedtimeMinutes: Long) -> Unit,
    onEditNightWindow: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 18.dp
) {
    var draftDurationMin by remember(preferences.targetSleepDurationMinutes) {
        mutableLongStateOf(preferences.targetSleepDurationMinutes)
    }
    var draftBedtimeMin by remember(preferences.targetBedtimeMinutes) {
        mutableLongStateOf(preferences.targetBedtimeMinutes)
    }
    var recentlySaved by remember { mutableStateOf(false) }

    LaunchedEffect(recentlySaved) {
        if (recentlySaved) {
            delay(2500L)
            recentlySaved = false
        }
    }

    val hasUnsavedChanges =
        draftDurationMin != preferences.targetSleepDurationMinutes ||
            draftBedtimeMin != preferences.targetBedtimeMinutes

    val previewPrefs = remember(draftDurationMin, draftBedtimeMin, preferences) {
        preferences.copy(
            targetSleepDurationMinutes = draftDurationMin,
            targetBedtimeMinutes = draftBedtimeMin
        )
    }
    val personalizedInsight = remember(previewPrefs, latestSession) {
        SleepGoalPreferencesStore.buildPersonalizedInsight(
            preferences = previewPrefs,
            latestSession = latestSession
        )
    }

    SomnaGlowCard(
        modifier = modifier.testTag("sleep_goal_setting_card"),
        glowColor = SomnaPrimaryPurple,
        glowAlpha = 0.14f,
        contentPadding = contentPadding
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
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = SomnaPrimaryPurple
                )
                Column {
                    Text(
                        text = "Sleep Goal & Target Bedtime",
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary
                    )
                    Text(
                        text = "Saved locally for personalized coaching insights",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary
                    )
                }
            }
            if (onEditNightWindow != null) {
                OutlinedButton(
                    onClick = onEditNightWindow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SomnaBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("edit_goals_button")
                ) {
                    Text(
                        text = "Window",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaPrimaryPurple
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Target sleep duration selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Target Sleep Duration",
                style = MaterialTheme.typography.bodyMedium,
                color = SomnaTextPrimary,
                fontWeight = FontWeight.Medium
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SomnaPrimaryPurple.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f))
            ) {
                Text(
                    text = SleepCalculator.formatDuration(draftDurationMin),
                    style = MaterialTheme.typography.labelLarge,
                    color = SomnaPrimaryPurple,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = (draftDurationMin / 15f).coerceIn(24f, 40f),
            onValueChange = { step ->
                val snappedMinutes = (step.roundToLong() * 15L).coerceIn(360L, 600L)
                draftDurationMin = snappedMinutes
                recentlySaved = false
            },
            valueRange = 24f..40f,
            steps = 15,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sleep_goal_duration_slider"),
            colors = SliderDefaults.colors(
                thumbColor = SomnaPrimaryPurple,
                activeTrackColor = SomnaPrimaryPurple,
                inactiveTrackColor = SomnaBorder
            )
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DURATION_PRESETS_MIN.forEach { presetMin ->
                val selected = draftDurationMin == presetMin
                FilterChip(
                    selected = selected,
                    onClick = {
                        draftDurationMin = presetMin
                        recentlySaved = false
                    },
                    label = {
                        Text(
                            text = SleepCalculator.formatDuration(presetMin),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.22f),
                        selectedLabelColor = SomnaPrimaryPurple,
                        labelColor = SomnaTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = SomnaBorder,
                        selectedBorderColor = SomnaPrimaryPurple.copy(alpha = 0.6f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Target bedtime selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Target Bedtime",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SomnaTextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = SleepCalculator.formatMinutesOfDay(draftBedtimeMin),
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaRecoveryTeal,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        draftBedtimeMin = ((draftBedtimeMin - 15L) % 1440L + 1440L) % 1440L
                        recentlySaved = false
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sleep_goal_bedtime_minus"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = SomnaElevatedCard,
                        contentColor = SomnaTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Move bedtime 15 minutes earlier"
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        draftBedtimeMin = (draftBedtimeMin + 15L) % 1440L
                        recentlySaved = false
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sleep_goal_bedtime_plus"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = SomnaElevatedCard,
                        contentColor = SomnaTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Move bedtime 15 minutes later"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BEDTIME_PRESETS_MIN.forEach { presetBedMin ->
                val selected = draftBedtimeMin == presetBedMin
                FilterChip(
                    selected = selected,
                    onClick = {
                        draftBedtimeMin = presetBedMin
                        recentlySaved = false
                    },
                    label = {
                        Text(
                            text = SleepCalculator.formatMinutesOfDay(presetBedMin),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SomnaRecoveryTeal.copy(alpha = 0.2f),
                        selectedLabelColor = SomnaRecoveryTeal,
                        labelColor = SomnaTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = SomnaBorder,
                        selectedBorderColor = SomnaRecoveryTeal.copy(alpha = 0.6f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Schedule summary + Personalized Insight Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.dp, SomnaBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbTwilight,
                            contentDescription = null,
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Wind-down ${SleepCalculator.formatMinutesOfDay(previewPrefs.windDownReminderMinutes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextPrimary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = SomnaRecoveryTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Wake ${SleepCalculator.formatMinutesOfDay(previewPrefs.suggestedWakeTimeMinutes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaRecoveryTeal
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SomnaPrimaryPurple,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = personalizedInsight,
                        style = MaterialTheme.typography.bodySmall,
                        color = SomnaTextSecondary,
                        modifier = Modifier.testTag("sleep_goal_insight_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasUnsavedChanges) {
                OutlinedButton(
                    onClick = {
                        draftDurationMin = preferences.targetSleepDurationMinutes
                        draftBedtimeMin = preferences.targetBedtimeMinutes
                        recentlySaved = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SomnaBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Reset", color = SomnaTextSecondary)
                }
            }

            Button(
                onClick = {
                    onSavePreferences(draftDurationMin, draftBedtimeMin)
                    recentlySaved = true
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("sleep_goal_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (recentlySaved && !hasUnsavedChanges) {
                        SomnaRecoveryTeal
                    } else {
                        SomnaPrimaryPurple
                    },
                    contentColor = SomnaOnAccent
                )
            ) {
                if (recentlySaved && !hasUnsavedChanges) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saved Preferences")
                } else {
                    Text(if (hasUnsavedChanges) "Save Sleep Goal" else "Update Sleep Goal")
                }
            }
        }
    }
}
