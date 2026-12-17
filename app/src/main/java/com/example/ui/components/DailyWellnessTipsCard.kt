package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyWellnessTipState
import com.example.domain.WellnessTipCategory
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSecondaryPurple
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyWellnessTipsCard(
    tipState: DailyWellnessTipState,
    metrics: SomnaLayoutMetrics,
    onNextTip: () -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleAvoidCompleted: (Boolean) -> Unit,
    onToggleCategory: (WellnessTipCategory) -> Unit,
    onResetHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPreferences by rememberSaveable { mutableStateOf(false) }
    val tip = tipState.currentTip
    val accent = categoryAccent(tip.category)
    val categoryIcon = categoryIcon(tip.category)

    SomnaGlowCard(
        modifier = modifier.testTag("daily_wellness_tips_card"),
        glowColor = accent,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = tip.category.label,
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.daily_wellness_tips_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = SomnaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tipState.exploredCount}/${tipState.totalCatalogCount} unique habits • ${tipState.completedCount} practiced",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { showPreferences = !showPreferences },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("wellness_tips_preferences_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.daily_wellness_tips_preferences),
                    tint = if (showPreferences) SomnaPrimaryPurple else SomnaTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = tip,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "daily_wellness_tip_content"
        ) { activeTip ->
            val tipAccent = categoryAccent(activeTip.category)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SomnaStatusBadge(
                        text = activeTip.evidenceBadge,
                        icon = Icons.Rounded.Science,
                        tint = tipAccent
                    )
                    SomnaStatusBadge(
                        text = activeTip.timingCue,
                        icon = Icons.Rounded.Schedule,
                        tint = SomnaSecondaryPurple
                    )
                }

                Text(
                    text = activeTip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = SomnaTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("wellness_tip_title")
                )

                Text(
                    text = activeTip.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SomnaTextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SomnaSecondaryBg,
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = "Science insight",
                            tint = tipAccent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = activeTip.scienceMechanism,
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isDone = tipState.isCurrentTipCompleted
            Button(
                onClick = onToggleCompleted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDone) accent.copy(alpha = 0.2f) else accent,
                    contentColor = if (isDone) accent else SomnaOnAccent
                ),
                border = if (isDone) BorderStroke(1.dp, accent.copy(alpha = 0.5f)) else null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("wellness_tip_mark_done_button")
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = if (isDone) {
                        stringResource(R.string.daily_wellness_tips_practiced)
                    } else {
                        stringResource(R.string.daily_wellness_tips_mark_done)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onNextTip,
                border = BorderStroke(1.dp, SomnaBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SomnaTextPrimary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wellness_tip_next_button")
            ) {
                Text(
                    text = stringResource(R.string.daily_wellness_tips_next),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.size(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        AnimatedVisibility(visible = showPreferences) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SomnaElevatedCard,
                    border = BorderStroke(1.dp, SomnaBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.daily_wellness_tips_skip_completed),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SomnaTextPrimary
                                )
                                Text(
                                    text = "Saved locally in DataStore to prevent repeating practiced habits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SomnaTextSecondary
                                )
                            }
                            Switch(
                                checked = tipState.avoidCompletedTips,
                                onCheckedChange = onToggleAvoidCompleted,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SomnaOnAccent,
                                    checkedTrackColor = SomnaPrimaryPurple,
                                    uncheckedBorderColor = SomnaBorder
                                ),
                                modifier = Modifier.testTag("wellness_tips_skip_completed_switch")
                            )
                        }

                        Text(
                            text = "Active Topics",
                            style = MaterialTheme.typography.labelMedium,
                            color = SomnaTextSecondary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WellnessTipCategory.entries.forEach { category ->
                                val enabled = category !in tipState.mutedCategories
                                FilterChip(
                                    selected = enabled,
                                    onClick = { onToggleCategory(category) },
                                    label = {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SomnaPrimaryPurple.copy(alpha = 0.20f),
                                        selectedLabelColor = SomnaPrimaryPurple,
                                        containerColor = SomnaSecondaryBg,
                                        labelColor = SomnaTextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = enabled,
                                        borderColor = SomnaBorder,
                                        selectedBorderColor = SomnaPrimaryPurple.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier.testTag("wellness_category_chip_${category.name.lowercase()}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = onResetHistory,
                                modifier = Modifier.testTag("wellness_tips_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = SomnaSecondaryPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = "Reset Seen History",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SomnaSecondaryPurple
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: WellnessTipCategory): ImageVector = when (category) {
    WellnessTipCategory.LIGHT_CIRCADIAN -> Icons.Rounded.LightMode
    WellnessTipCategory.TEMPERATURE -> Icons.Rounded.AcUnit
    WellnessTipCategory.NUTRITION_TIMING -> Icons.Rounded.LocalCafe
    WellnessTipCategory.WIND_DOWN -> Icons.Rounded.SelfImprovement
    WellnessTipCategory.CONSISTENCY -> Icons.Rounded.Schedule
}

@Composable
@ReadOnlyComposable
private fun categoryAccent(category: WellnessTipCategory): Color = when (category) {
    WellnessTipCategory.LIGHT_CIRCADIAN -> SomnaWarningAmber
    WellnessTipCategory.TEMPERATURE -> SomnaPrimaryPurple
    WellnessTipCategory.NUTRITION_TIMING -> SomnaRecoveryTeal
    WellnessTipCategory.WIND_DOWN -> SomnaSecondaryPurple
    WellnessTipCategory.CONSISTENCY -> SomnaPrimaryPurple
}
