package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.games.FunGamesEngine
import com.example.games.FunGamesStats
import com.example.games.TapTargetKind
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaLightSleepCyan
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun TapRushGameView(
    stats: FunGamesStats,
    onGameFinished: (score: Int, levelCleared: Boolean, level: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var activeLevel by remember { mutableIntStateOf(stats.levelTapRush.coerceAtLeast(1)) }
    val levelSpec = remember(activeLevel) { FunGamesEngine.specTapRushForLevel(activeLevel) }
    val nextLevelSpec = remember(activeLevel) { FunGamesEngine.specTapRushForLevel(activeLevel + 1) }

    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var didClearLevel by remember { mutableStateOf(false) }
    var timeLeftSec by remember { mutableIntStateOf(levelSpec.durationSec) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var cells by remember { mutableStateOf(List(16) { TapTargetKind.EMPTY }) }

    fun startLevel(targetLevel: Int, startImmediately: Boolean) {
        val nextSpec = FunGamesEngine.specTapRushForLevel(targetLevel)
        activeLevel = targetLevel
        score = 0
        combo = 0
        timeLeftSec = nextSpec.durationSec
        isFinished = false
        didClearLevel = false
        cells = List(16) { TapTargetKind.EMPTY }
        isRunning = startImmediately
    }

    LaunchedEffect(isRunning, activeLevel) {
        if (!isRunning) return@LaunchedEffect
        val spec = FunGamesEngine.specTapRushForLevel(activeLevel)
        var tickMs = 0L
        while (isRunning && timeLeftSec > 0) {
            val waveInterval = if (combo >= 6) spec.minWaveIntervalMs else spec.waveIntervalMs
            cells = FunGamesEngine.generateTapRushWave(
                cellCount = 16,
                comboCount = combo,
                level = activeLevel
            )
            delay(waveInterval)
            tickMs += waveInterval
            if (tickMs >= 1000L) {
                val secDrop = (tickMs / 1000L).toInt()
                tickMs %= 1000L
                timeLeftSec = (timeLeftSec - secDrop).coerceAtLeast(0)
            }
        }
        if (isRunning) {
            isRunning = false
            isFinished = true
            cells = List(16) { TapTargetKind.EMPTY }
            val cleared = score >= spec.targetScore
            didClearLevel = cleared
            if (cleared) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onGameFinished(score, cleared, activeLevel)
        }
    }

    val goalFraction = (score.toFloat() / levelSpec.targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameLevelBanner(
            activeLevel = activeLevel,
            unlockedLevel = stats.levelTapRush,
            winStreak = stats.winStreak,
            challengeSummary = levelSpec.challengeSummary,
            testTagPrefix = "game_tap_rush",
            onSelectLevel = { chosen -> startLevel(chosen, startImmediately = false) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameStatChip(
                label = "Goal ${levelSpec.targetScore}",
                value = "$score",
                accent = if (score >= levelSpec.targetScore) SomnaRecoveryTeal else SomnaWarningAmber,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Time",
                value = "${timeLeftSec}s",
                accent = if (timeLeftSec <= 5 && isRunning) SomnaSoftRose else SomnaWarningAmber,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Combo",
                value = "x${1 + combo / 3}",
                accent = SomnaPrimaryPurple,
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LinearProgressIndicator(
                progress = { goalFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (score >= levelSpec.targetScore) SomnaRecoveryTeal else tierAccentColor(levelSpec.tier),
                trackColor = SomnaBorder
            )
            Text(
                text = "Tap Orbs (+10) & Stars (+30) • Dodge Bombs (-20, breaks combo)!",
                style = MaterialTheme.typography.bodySmall,
                color = SomnaTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        LevelClearedCard(
            visible = isFinished && didClearLevel,
            clearedLevel = activeLevel,
            resultHeadline = "Scored $score pts (Target ${levelSpec.targetScore})!",
            nextChallengePreview = nextLevelSpec.challengeSummary,
            winStreak = stats.winStreak,
            testTagPrefix = "game_tap_rush",
            onAdvanceNextLevel = { startLevel(activeLevel + 1, startImmediately = true) },
            onReplayLevel = { startLevel(activeLevel, startImmediately = true) }
        )

        LevelFailedCard(
            visible = isFinished && !didClearLevel,
            level = activeLevel,
            reasonHeadline = "Scored $score / ${levelSpec.targetScore} pts needed.",
            encouragementNote = "Build 3+ streak combos fast and avoid Rose Bombs to clear Hard tiers!",
            testTagPrefix = "game_tap_rush",
            onRetryLevel = { startLevel(activeLevel, startImmediately = true) }
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SomnaSecondaryBg,
            border = BorderStroke(1.5.dp, tierAccentColor(levelSpec.tier).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .testTag("game_tap_rush_board")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until 4) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 4) {
                            val idx = r * 4 + c
                            val kind = cells[idx]
                            val cellColor = when (kind) {
                                TapTargetKind.EMPTY -> SomnaCard
                                TapTargetKind.ORB_TEAL -> SomnaRecoveryTeal
                                TapTargetKind.STAR_GOLD -> SomnaWarningAmber
                                TapTargetKind.BOMB_ROSE -> SomnaSoftRose
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = isRunning && kind != TapTargetKind.EMPTY) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val nextCells = cells.toMutableList()
                                        nextCells[idx] = TapTargetKind.EMPTY
                                        cells = nextCells
                                        if (kind == TapTargetKind.BOMB_ROSE) {
                                            combo = 0
                                            score = (score + kind.points).coerceAtLeast(0)
                                        } else {
                                            combo += 1
                                            val mult = 1 + combo / 3
                                            score += kind.points * mult
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (kind == TapTargetKind.EMPTY) SomnaCard else cellColor.copy(alpha = 0.25f),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (kind == TapTargetKind.EMPTY) SomnaBorder.copy(alpha = 0.45f) else cellColor
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (kind) {
                                        TapTargetKind.ORB_TEAL -> Icon(
                                            Icons.Rounded.Bolt,
                                            contentDescription = "Tap Orb",
                                            tint = SomnaRecoveryTeal,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        TapTargetKind.STAR_GOLD -> Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = "Bonus Star",
                                            tint = SomnaWarningAmber,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        TapTargetKind.BOMB_ROSE -> Icon(
                                            Icons.Rounded.Dangerous,
                                            contentDescription = "Bomb Avoid",
                                            tint = SomnaSoftRose,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        TapTargetKind.EMPTY -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { startLevel(activeLevel, startImmediately = true) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("game_tap_rush_start"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaRecoveryTeal,
                contentColor = SomnaOnAccent
            )
        ) {
            Icon(
                if (isRunning) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = when {
                    isRunning -> "Restart Lv.$activeLevel (${levelSpec.durationSec}s)"
                    else -> "Start Level $activeLevel (${levelSpec.tier.shortBadge})"
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SequenceGlowGameView(
    stats: FunGamesStats,
    onRoundFinished: (roundReached: Int, levelCleared: Boolean, level: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var activeLevel by remember { mutableIntStateOf(stats.levelSequence.coerceAtLeast(1)) }
    val levelSpec = remember(activeLevel) { FunGamesEngine.specSequenceForLevel(activeLevel) }
    val nextLevelSpec = remember(activeLevel) { FunGamesEngine.specSequenceForLevel(activeLevel + 1) }

    var sequence by remember { mutableStateOf<List<Int>>(emptyList()) }
    var userIndex by remember { mutableIntStateOf(0) }
    var activePad by remember { mutableStateOf<Int?>(null) }
    var isShowingSequence by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var didClearLevel by remember { mutableStateOf(false) }
    var gameOverRound by remember { mutableStateOf<Int?>(null) }
    var playbackTrigger by remember { mutableIntStateOf(0) }

    val padColors = listOf(
        SomnaRecoveryTeal,
        SomnaPrimaryPurple,
        SomnaWarningAmber,
        SomnaSoftRose,
        SomnaLightSleepCyan,
        SomnaAwakeAmber
    )
    val padNames = listOf("Teal", "Violet", "Amber", "Rose", "Cyan", "Gold")

    fun loadAndStartLevel(targetLevel: Int, startImmediately: Boolean) {
        val spec = FunGamesEngine.specSequenceForLevel(targetLevel)
        activeLevel = targetLevel
        didClearLevel = false
        gameOverRound = null
        userIndex = 0
        activePad = null
        if (startImmediately) {
            sequence = List(spec.startLength) { Random.nextInt(spec.padCount) }
            isPlaying = true
            playbackTrigger += 1
        } else {
            sequence = emptyList()
            isPlaying = false
            isShowingSequence = false
        }
    }

    LaunchedEffect(playbackTrigger, activeLevel) {
        if (!isPlaying || sequence.isEmpty()) return@LaunchedEffect
        val spec = FunGamesEngine.specSequenceForLevel(activeLevel)
        isShowingSequence = true
        activePad = null
        delay(300L)
        val stepDelay = (spec.baseStepMs - (sequence.size - spec.startLength) * 18L)
            .coerceAtLeast(spec.minStepMs)
        for (padIdx in sequence) {
            activePad = padIdx
            delay(stepDelay)
            activePad = null
            delay(spec.gapMs)
        }
        isShowingSequence = false
    }

    val rows = if (levelSpec.padCount > 4) 3 else 2

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameLevelBanner(
            activeLevel = activeLevel,
            unlockedLevel = stats.levelSequence,
            winStreak = stats.winStreak,
            challengeSummary = levelSpec.challengeSummary,
            testTagPrefix = "game_sequence",
            onSelectLevel = { loadAndStartLevel(it, startImmediately = false) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameStatChip(
                label = "Step Goal",
                value = "${sequence.size} / ${levelSpec.targetRound}",
                accent = SomnaPrimaryPurple,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Pads",
                value = "${levelSpec.padCount}x",
                accent = SomnaRecoveryTeal,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Status",
                value = when {
                    didClearLevel -> "Cleared!"
                    !isPlaying && gameOverRound != null -> "Missed"
                    !isPlaying -> "Ready"
                    isShowingSequence -> "Watch"
                    else -> "Your Turn"
                },
                accent = when {
                    didClearLevel -> SomnaRecoveryTeal
                    isShowingSequence -> SomnaWarningAmber
                    !isPlaying && gameOverRound != null -> SomnaSoftRose
                    else -> SomnaRecoveryTeal
                },
                modifier = Modifier.weight(1f)
            )
        }

        LevelClearedCard(
            visible = didClearLevel,
            clearedLevel = activeLevel,
            resultHeadline = "Nailed all ${levelSpec.targetRound} glowing steps!",
            nextChallengePreview = nextLevelSpec.challengeSummary,
            winStreak = stats.winStreak,
            testTagPrefix = "game_sequence",
            onAdvanceNextLevel = { loadAndStartLevel(activeLevel + 1, startImmediately = true) },
            onReplayLevel = { loadAndStartLevel(activeLevel, startImmediately = true) }
        )

        LevelFailedCard(
            visible = gameOverRound != null && !didClearLevel,
            level = activeLevel,
            reasonHeadline = "Completed ${gameOverRound ?: 0} / ${levelSpec.targetRound} steps.",
            encouragementNote = "Watch the rhythm flash closely — ${levelSpec.padCount} pads require laser focus!",
            testTagPrefix = "game_sequence",
            onRetryLevel = { loadAndStartLevel(activeLevel, startImmediately = true) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("game_sequence_board"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0 until 2) {
                        val padIdx = r * 2 + c
                        val padColor = padColors[padIdx % padColors.size]
                        val lit = activePad == padIdx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(if (rows >= 3) 1.45f else 1.15f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = isPlaying && !isShowingSequence && !didClearLevel) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activePad = padIdx
                                    if (sequence.getOrNull(userIndex) == padIdx) {
                                        val nextUserIdx = userIndex + 1
                                        if (nextUserIdx >= sequence.size) {
                                            if (sequence.size >= levelSpec.targetRound) {
                                                // Level Cleared!
                                                isPlaying = false
                                                didClearLevel = true
                                                activePad = null
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRoundFinished(sequence.size, true, activeLevel)
                                            } else {
                                                userIndex = 0
                                                sequence = sequence + Random.nextInt(levelSpec.padCount)
                                                playbackTrigger += 1
                                            }
                                        } else {
                                            userIndex = nextUserIdx
                                        }
                                    } else {
                                        val reached = (sequence.size - 1).coerceAtLeast(0)
                                        isPlaying = false
                                        activePad = null
                                        gameOverRound = reached
                                        onRoundFinished(reached, false, activeLevel)
                                    }
                                },
                            shape = RoundedCornerShape(20.dp),
                            color = if (lit) padColor.copy(alpha = 0.85f) else padColor.copy(alpha = 0.16f),
                            border = BorderStroke(if (lit) 3.dp else 1.5.dp, padColor)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (lit) 26.dp else 16.dp)
                                            .background(
                                                if (lit) SomnaTextPrimary else padColor,
                                                CircleShape
                                            )
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = padNames[padIdx % padNames.size],
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (lit) SomnaTextPrimary else padColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        LaunchedEffect(activePad, isShowingSequence) {
            if (!isShowingSequence && activePad != null) {
                delay(160L)
                activePad = null
            }
        }

        Button(
            onClick = { loadAndStartLevel(activeLevel, startImmediately = true) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("game_sequence_start"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaPrimaryPurple,
                contentColor = SomnaOnAccent
            )
        ) {
            Icon(
                if (isPlaying) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isPlaying) {
                    "Restart Level $activeLevel"
                } else {
                    "Start Level $activeLevel (${levelSpec.tier.shortBadge})"
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}
