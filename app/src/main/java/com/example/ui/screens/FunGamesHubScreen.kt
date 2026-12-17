package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.games.FunGamesStatsStore
import com.example.games.GameDifficultyTier
import com.example.games.MiniGameKind
import com.example.ui.components.AdaptivePair
import com.example.ui.components.MemoryFlipGameView
import com.example.ui.components.Neon2048GameView
import com.example.ui.components.SequenceGlowGameView
import com.example.ui.components.SomnaGlowCard
import com.example.ui.components.SomnaResponsiveContainer
import com.example.ui.components.SomnaStatusBadge
import com.example.ui.components.TapRushGameView
import com.example.ui.components.tierAccentColor
import com.example.ui.theme.SomnaBackground
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber

@Composable
fun FunGamesHubScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val statsStore = remember(context.applicationContext) {
        FunGamesStatsStore(context.applicationContext)
    }
    var stats by remember { mutableStateOf(statsStore.readStats()) }
    var selectedGame by rememberSaveable { mutableStateOf<MiniGameKind?>(null) }

    BackHandler(enabled = true) {
        if (selectedGame != null) {
            selectedGame = null
        } else {
            onNavigateBack()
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (selectedGame != null) {
                                    selectedGame = null
                                } else {
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fun_games_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = SomnaTextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedGame?.title ?: "ZORA Fun Arcade",
                                style = if (metrics.isNarrow) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                                color = SomnaTextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedGame?.malayalamTagline
                                    ?: "ലെവലുകൾ ജയിച്ച് ഹാർഡ് ചലഞ്ചിലേക്ക് കടക്കൂ!",
                                style = MaterialTheme.typography.bodySmall,
                                color = SomnaTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SomnaStatusBadge(
                            text = if (stats.winStreak > 0) "${stats.winStreak} Streak" else "${stats.xp} XP",
                            icon = if (stats.winStreak > 0) Icons.Rounded.LocalFireDepartment else Icons.Rounded.EmojiEvents,
                            tint = SomnaWarningAmber
                        )
                    }
                }

                val activeGame = selectedGame
                if (activeGame == null) {
                    item {
                        val xpFraction = (stats.xp.toFloat() / stats.nextRankXpTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                        SomnaGlowCard(
                            glowColor = SomnaRecoveryTeal,
                            glowAlpha = 0.22f,
                            contentPadding = metrics.cardPadding
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SomnaRecoveryTeal.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, SomnaRecoveryTeal.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.SportsEsports,
                                                contentDescription = "ZORA Fun Arcade",
                                                tint = SomnaRecoveryTeal,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${stats.arcadeRankTitle} • Total Lv.${stats.totalLevelSum}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SomnaTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Finish any level to unlock the next Hard mode stage & keep your win streak alive.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SomnaTextSecondary
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Rank XP: ${stats.xp} / ${stats.nextRankXpTarget}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SomnaRecoveryTeal,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Cleared: ${stats.levelsCleared} • Best Streak: ${stats.bestWinStreak}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SomnaTextSecondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { xpFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = SomnaRecoveryTeal,
                                        trackColor = SomnaBorder
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AdaptivePair(
                            stackVertically = metrics.isUltraNarrow,
                            spacing = 12.dp,
                            first = { mod ->
                                FunGameLauncherCard(
                                    modifier = mod,
                                    kind = MiniGameKind.NEON_2048,
                                    level = stats.level2048,
                                    icon = Icons.Rounded.GridView,
                                    accent = SomnaPrimaryPurple,
                                    bestLabel = if (stats.best2048Score > 0) {
                                        "Best ${stats.best2048Score} (${stats.best2048Tile} tile)"
                                    } else {
                                        "Lv.${stats.level2048}: Reach 128"
                                    },
                                    onClick = { selectedGame = MiniGameKind.NEON_2048 }
                                )
                            },
                            second = { mod ->
                                FunGameLauncherCard(
                                    modifier = mod,
                                    kind = MiniGameKind.TAP_RUSH,
                                    level = stats.levelTapRush,
                                    icon = Icons.Rounded.Bolt,
                                    accent = SomnaRecoveryTeal,
                                    bestLabel = if (stats.bestTapRushScore > 0) {
                                        "Best ${stats.bestTapRushScore} pts"
                                    } else {
                                        "Lv.${stats.levelTapRush}: 110+ pts"
                                    },
                                    onClick = { selectedGame = MiniGameKind.TAP_RUSH }
                                )
                            }
                        )
                    }

                    item {
                        AdaptivePair(
                            stackVertically = metrics.isUltraNarrow,
                            spacing = 12.dp,
                            first = { mod ->
                                FunGameLauncherCard(
                                    modifier = mod,
                                    kind = MiniGameKind.MEMORY_FLIP,
                                    level = stats.levelMemory,
                                    icon = Icons.Rounded.Psychology,
                                    accent = SomnaWarningAmber,
                                    bestLabel = if (stats.bestMemoryMoves > 0) {
                                        "Best ${stats.bestMemoryMoves} moves"
                                    } else {
                                        "Lv.${stats.levelMemory}: 6 Pairs"
                                    },
                                    onClick = { selectedGame = MiniGameKind.MEMORY_FLIP }
                                )
                            },
                            second = { mod ->
                                FunGameLauncherCard(
                                    modifier = mod,
                                    kind = MiniGameKind.SEQUENCE_GLOW,
                                    level = stats.levelSequence,
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = SomnaSoftRose,
                                    bestLabel = if (stats.bestSequenceRound > 0) {
                                        "Best Round ${stats.bestSequenceRound}"
                                    } else {
                                        "Lv.${stats.levelSequence}: Round 4"
                                    },
                                    onClick = { selectedGame = MiniGameKind.SEQUENCE_GLOW }
                                )
                            }
                        )
                    }
                } else {
                    item {
                        SomnaGlowCard(
                            glowColor = when (activeGame) {
                                MiniGameKind.NEON_2048 -> SomnaPrimaryPurple
                                MiniGameKind.TAP_RUSH -> SomnaRecoveryTeal
                                MiniGameKind.MEMORY_FLIP -> SomnaWarningAmber
                                MiniGameKind.SEQUENCE_GLOW -> SomnaSoftRose
                            },
                            glowAlpha = 0.2f,
                            contentPadding = metrics.cardPadding
                        ) {
                            when (activeGame) {
                                MiniGameKind.NEON_2048 -> Neon2048GameView(
                                    stats = stats,
                                    onScoreProgress = { score, bestTile, levelCleared, playedLevel ->
                                        stats = statsStore.record2048Result(
                                            score = score,
                                            bestTile = bestTile,
                                            levelCleared = levelCleared,
                                            playedLevel = playedLevel
                                        )
                                    },
                                    onFinishedRound = { didClear ->
                                        stats = statsStore.incrementGamesPlayed(resetStreak = !didClear)
                                    }
                                )
                                MiniGameKind.TAP_RUSH -> TapRushGameView(
                                    stats = stats,
                                    onGameFinished = { score, levelCleared, playedLevel ->
                                        stats = statsStore.recordTapRushFinished(
                                            score = score,
                                            levelCleared = levelCleared,
                                            playedLevel = playedLevel
                                        )
                                    }
                                )
                                MiniGameKind.MEMORY_FLIP -> MemoryFlipGameView(
                                    stats = stats,
                                    onMatchedAll = { moves, levelCleared, playedLevel ->
                                        stats = statsStore.recordMemoryMatchFinished(
                                            moves = moves,
                                            levelCleared = levelCleared,
                                            playedLevel = playedLevel
                                        )
                                    }
                                )
                                MiniGameKind.SEQUENCE_GLOW -> SequenceGlowGameView(
                                    stats = stats,
                                    onRoundFinished = { roundReached, levelCleared, playedLevel ->
                                        stats = statsStore.recordSequenceFinished(
                                            roundReached = roundReached,
                                            levelCleared = levelCleared,
                                            playedLevel = playedLevel
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun FunGameLauncherCard(
    modifier: Modifier,
    kind: MiniGameKind,
    level: Int,
    icon: ImageVector,
    accent: Color,
    bestLabel: String,
    onClick: () -> Unit
) {
    val tier = GameDifficultyTier.forLevel(level)
    val tierColor = tierAccentColor(tier)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("fun_game_card_${kind.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = SomnaElevatedCard,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = kind.title,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                SomnaStatusBadge(
                    text = "Lv.$level ${tier.shortBadge}",
                    icon = Icons.Rounded.Whatshot,
                    tint = tierColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = kind.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SomnaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = kind.malayalamTagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = kind.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SomnaTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SomnaSecondaryBg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = bestLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = SomnaTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
