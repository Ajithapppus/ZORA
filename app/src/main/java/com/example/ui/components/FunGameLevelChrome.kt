package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.games.GameDifficultyTier
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaLightSleepCyan
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaRemViolet
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber

@Composable
@ReadOnlyComposable
fun tierAccentColor(tier: GameDifficultyTier): Color = when (tier) {
    GameDifficultyTier.NORMAL -> SomnaRecoveryTeal
    GameDifficultyTier.HARD -> SomnaWarningAmber
    GameDifficultyTier.VERY_HARD -> SomnaSoftRose
    GameDifficultyTier.EXTREME -> SomnaPrimaryPurple
    GameDifficultyTier.INSANE -> SomnaRemViolet
    GameDifficultyTier.MASTER -> SomnaAwakeAmber
}

@Composable
fun GameLevelBanner(
    activeLevel: Int,
    unlockedLevel: Int,
    winStreak: Int,
    challengeSummary: String,
    testTagPrefix: String,
    onSelectLevel: (Int) -> Unit
) {
    val tier = GameDifficultyTier.forLevel(activeLevel)
    val tierColor = tierAccentColor(tier)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SomnaSecondaryBg,
        border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_level_banner")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tierColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (activeLevel >= 2) Icons.Rounded.Whatshot else Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = tierColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Level $activeLevel • ${tier.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = tierColor,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = "Unlocked: Lv.$unlockedLevel",
                        style = MaterialTheme.typography.labelSmall,
                        color = SomnaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (winStreak > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SomnaWarningAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SomnaWarningAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Win streak",
                                tint = SomnaWarningAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$winStreak",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SomnaWarningAmber
                            )
                        }
                    }
                }
            }

            Text(
                text = challengeSummary,
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextPrimary,
                fontWeight = FontWeight.Medium
            )

            // Quick level ladder showing cleared levels, current level, and next locked hard tier
            val maxDisplayedLevel = maxOf(unlockedLevel + 1, 4).coerceAtMost(unlockedLevel + 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (lvl in 1..maxDisplayedLevel) {
                    val isUnlocked = lvl <= unlockedLevel
                    val isCurrent = lvl == activeLevel
                    val isCleared = lvl < unlockedLevel
                    val chipTier = GameDifficultyTier.forLevel(lvl)
                    val chipColor = tierAccentColor(chipTier)
                    Surface(
                        onClick = { if (isUnlocked) onSelectLevel(lvl) },
                        enabled = isUnlocked,
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isCurrent -> chipColor.copy(alpha = 0.22f)
                            isUnlocked -> SomnaElevatedCard
                            else -> SomnaSecondaryBg
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = when {
                                isCurrent -> chipColor
                                isUnlocked -> chipColor.copy(alpha = 0.35f)
                                else -> SomnaBorder.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_level_chip_$lvl")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            when {
                                !isUnlocked -> Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Level $lvl locked",
                                    tint = SomnaTextSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(13.dp)
                                )
                                isCleared -> Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Level $lvl cleared",
                                    tint = SomnaRecoveryTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Level $lvl active",
                                    tint = chipColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (lvl >= 2) "Lv.$lvl ${chipTier.shortBadge}" else "Lv.$lvl",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    !isUnlocked -> SomnaTextSecondary.copy(alpha = 0.6f)
                                    isCurrent -> chipColor
                                    else -> SomnaTextPrimary
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelClearedCard(
    visible: Boolean,
    clearedLevel: Int,
    resultHeadline: String,
    nextChallengePreview: String,
    winStreak: Int,
    testTagPrefix: String,
    onAdvanceNextLevel: () -> Unit,
    onReplayLevel: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val nextLevel = clearedLevel + 1
        val clearedTier = GameDifficultyTier.forLevel(clearedLevel)
        val nextTier = GameDifficultyTier.forLevel(nextLevel)
        val nextColor = tierAccentColor(nextTier)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.6.dp, nextColor.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_level_cleared_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            contentDescription = "Level cleared",
                            tint = SomnaWarningAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "LEVEL $clearedLevel CLEARED!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = SomnaRecoveryTeal
                            )
                            Text(
                                text = resultHeadline,
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextPrimary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SomnaPrimaryPurple.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "+${clearedTier.xpReward} XP",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SomnaPrimaryPurple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = nextColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, nextColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = nextColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Next Unlock: Level $nextLevel (${nextTier.label})" +
                                    if (winStreak >= 2) " • Streak $winStreak!" else "",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = nextColor
                            )
                        }
                        Text(
                            text = nextChallengePreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = SomnaTextPrimary
                        )
                        Text(
                            text = nextTier.malayalamHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = SomnaLightSleepCyan
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplayLevel,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_replay_level_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SomnaBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = SomnaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Replay", color = SomnaTextPrimary)
                    }
                    Button(
                        onClick = onAdvanceNextLevel,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_next_level_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = nextColor,
                            contentColor = SomnaOnAccent
                        )
                    ) {
                        Text(
                            text = "Play Level $nextLevel (${nextTier.shortBadge})",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Advance to next level",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LevelFailedCard(
    visible: Boolean,
    level: Int,
    reasonHeadline: String,
    encouragementNote: String,
    testTagPrefix: String,
    onRetryLevel: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        val tier = GameDifficultyTier.forLevel(level)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SomnaElevatedCard,
            border = BorderStroke(1.3.dp, SomnaSoftRose.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_level_failed_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Level $level (${tier.label}) — Almost There!",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SomnaSoftRose
                )
                Text(
                    text = reasonHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextPrimary
                )
                Text(
                    text = encouragementNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = SomnaTextSecondary
                )
                Button(
                    onClick = onRetryLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_retry_level_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SomnaSoftRose,
                        contentColor = SomnaOnAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Level $level (${tier.shortBadge})", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GameStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SomnaSecondaryBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SomnaTextSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
