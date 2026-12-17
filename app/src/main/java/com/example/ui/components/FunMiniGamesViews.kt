package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.games.FunGamesEngine
import com.example.games.FunGamesStats
import com.example.games.MemoryCard
import com.example.games.SlideDirection
import com.example.ui.theme.SomnaAwakeAmber
import com.example.ui.theme.SomnaBorder
import com.example.ui.theme.SomnaCard
import com.example.ui.theme.SomnaDeepSleepBlue
import com.example.ui.theme.SomnaElevatedCard
import com.example.ui.theme.SomnaLightSleepCyan
import com.example.ui.theme.SomnaOnAccent
import com.example.ui.theme.SomnaPrimaryPurple
import com.example.ui.theme.SomnaRecoveryTeal
import com.example.ui.theme.SomnaRemViolet
import com.example.ui.theme.SomnaSecondaryBg
import com.example.ui.theme.SomnaSecondaryPurple
import com.example.ui.theme.SomnaSoftRose
import com.example.ui.theme.SomnaSurfaceBright
import com.example.ui.theme.SomnaTextPrimary
import com.example.ui.theme.SomnaTextSecondary
import com.example.ui.theme.SomnaWarningAmber
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun Neon2048GameView(
    stats: FunGamesStats,
    onScoreProgress: (score: Int, bestTile: Int, levelCleared: Boolean, level: Int) -> Unit,
    onFinishedRound: (didClearLevel: Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var activeLevel by remember { mutableIntStateOf(stats.level2048.coerceAtLeast(1)) }
    val levelSpec = remember(activeLevel) { FunGamesEngine.spec2048ForLevel(activeLevel) }
    val nextLevelSpec = remember(activeLevel) { FunGamesEngine.spec2048ForLevel(activeLevel + 1) }

    var boardState by remember { mutableStateOf(FunGamesEngine.createInitial2048Board(activeLevel)) }
    var reportedLevelClear by remember { mutableStateOf(false) }
    var reportedGameOver by remember { mutableStateOf(false) }

    fun loadLevel(targetLevel: Int) {
        activeLevel = targetLevel
        reportedLevelClear = false
        reportedGameOver = false
        boardState = FunGamesEngine.createInitial2048Board(targetLevel)
    }

    fun applyMove(direction: SlideDirection) {
        if (boardState.levelCleared || boardState.gameOver) return
        val next = FunGamesEngine.slide2048(boardState, direction)
        if (next != boardState) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            boardState = next
            val newlyCleared = next.levelCleared && !reportedLevelClear
            if (newlyCleared) {
                reportedLevelClear = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onScoreProgress(next.score, next.bestTile, true, activeLevel)
                onFinishedRound(true)
            } else {
                onScoreProgress(next.score, next.bestTile, false, activeLevel)
            }
            if (next.gameOver && !next.levelCleared && !reportedGameOver) {
                reportedGameOver = true
                onFinishedRound(false)
            }
        }
    }

    val undosRemaining = (levelSpec.maxUndos - boardState.undosUsed).coerceAtLeast(0)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameLevelBanner(
            activeLevel = activeLevel,
            unlockedLevel = stats.level2048,
            winStreak = stats.winStreak,
            challengeSummary = levelSpec.challengeSummary,
            testTagPrefix = "game_2048",
            onSelectLevel = { chosenLevel -> loadLevel(chosenLevel) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameStatChip(
                label = "Score",
                value = "${boardState.score}",
                accent = SomnaPrimaryPurple,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Goal Tile",
                value = "${boardState.bestTile}/${levelSpec.targetTile}",
                accent = if (boardState.levelCleared) SomnaRecoveryTeal else SomnaWarningAmber,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Undos",
                value = "$undosRemaining left",
                accent = if (undosRemaining == 0) SomnaSoftRose else SomnaRecoveryTeal,
                modifier = Modifier.weight(1f)
            )
        }

        LevelClearedCard(
            visible = boardState.levelCleared,
            clearedLevel = activeLevel,
            resultHeadline = "Hit ${boardState.bestTile} tile with ${boardState.score} pts!",
            nextChallengePreview = nextLevelSpec.challengeSummary,
            winStreak = stats.winStreak,
            testTagPrefix = "game_2048",
            onAdvanceNextLevel = { loadLevel(activeLevel + 1) },
            onReplayLevel = { loadLevel(activeLevel) }
        )

        LevelFailedCard(
            visible = boardState.gameOver && !boardState.levelCleared,
            level = activeLevel,
            reasonHeadline = "No moves left at ${boardState.bestTile} tile (Goal: ${levelSpec.targetTile}).",
            encouragementNote = "Try keeping your highest tile anchored in one corner away from Locked Cores!",
            testTagPrefix = "game_2048",
            onRetryLevel = { loadLevel(activeLevel) }
        )

        var dragX = 0f
        var dragY = 0f
        var movedThisDrag = false
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SomnaSecondaryBg,
            border = BorderStroke(1.5.dp, tierAccentColor(levelSpec.tier).copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .pointerInput(boardState.gameOver, boardState.levelCleared) {
                    detectDragGestures(
                        onDragStart = {
                            dragX = 0f
                            dragY = 0f
                            movedThisDrag = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (movedThisDrag) return@detectDragGestures
                            dragX += dragAmount.x
                            dragY += dragAmount.y
                            val threshold = 42f
                            if (abs(dragX) > threshold || abs(dragY) > threshold) {
                                movedThisDrag = true
                                val dir = if (abs(dragX) > abs(dragY)) {
                                    if (dragX > 0f) SlideDirection.RIGHT else SlideDirection.LEFT
                                } else {
                                    if (dragY > 0f) SlideDirection.DOWN else SlideDirection.UP
                                }
                                applyMove(dir)
                            }
                        }
                    )
                }
                .testTag("game_2048_board")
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
                            val value = boardState.grid[r * 4 + c]
                            Neon2048Tile(
                                value = value,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectionPadButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDesc = "Slide Left",
                testTag = "game_2048_left",
                onClick = { applyMove(SlideDirection.LEFT) }
            )
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDesc = "Slide Up",
                testTag = "game_2048_up",
                onClick = { applyMove(SlideDirection.UP) }
            )
            DirectionPadButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDesc = "Slide Down",
                testTag = "game_2048_down",
                onClick = { applyMove(SlideDirection.DOWN) }
            )
            DirectionPadButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDesc = "Slide Right",
                testTag = "game_2048_right",
                onClick = { applyMove(SlideDirection.RIGHT) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { boardState = FunGamesEngine.undo2048(boardState) },
                enabled = boardState.previousGrid != null && undosRemaining > 0 && !boardState.levelCleared,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("game_2048_undo"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SomnaBorder)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Undo ($undosRemaining)")
            }
            Button(
                onClick = {
                    if (boardState.score > 0 && !reportedGameOver && !reportedLevelClear) {
                        onFinishedRound(false)
                    }
                    loadLevel(activeLevel)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("game_2048_restart"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SomnaPrimaryPurple,
                    contentColor = SomnaOnAccent
                )
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Lv.$activeLevel")
            }
        }
    }
}

@Composable
private fun Neon2048Tile(value: Int, modifier: Modifier) {
    val bgColor by animateColorAsState(
        targetValue = when (value) {
            FunGamesEngine.WALL_TILE -> SomnaElevatedCard
            0 -> SomnaCard
            2 -> SomnaSurfaceBright
            4 -> SomnaDeepSleepBlue.copy(alpha = 0.55f)
            8 -> SomnaPrimaryPurple.copy(alpha = 0.65f)
            16 -> SomnaPrimaryPurple
            32 -> SomnaLightSleepCyan.copy(alpha = 0.78f)
            64 -> SomnaRecoveryTeal
            128 -> SomnaWarningAmber.copy(alpha = 0.82f)
            256 -> SomnaWarningAmber
            512 -> SomnaRemViolet
            1024 -> SomnaSoftRose
            else -> SomnaAwakeAmber
        },
        animationSpec = tween(140),
        label = "tile_color"
    )
    val isWall = value == FunGamesEngine.WALL_TILE
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (isWall) 1.5.dp else 1.dp,
            color = when {
                isWall -> SomnaSoftRose.copy(alpha = 0.7f)
                value == 0 -> SomnaBorder.copy(alpha = 0.45f)
                else -> SomnaTextPrimary.copy(alpha = 0.22f)
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                isWall -> Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked Core Obstacle",
                    tint = SomnaSoftRose,
                    modifier = Modifier.size(22.dp)
                )
                value > 0 -> Text(
                    text = value.toString(),
                    style = if (value >= 1024) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = SomnaTextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DirectionPadButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = SomnaElevatedCard,
        border = BorderStroke(1.dp, SomnaPrimaryPurple.copy(alpha = 0.45f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = SomnaTextPrimary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun MemoryFlipGameView(
    stats: FunGamesStats,
    onMatchedAll: (moves: Int, levelCleared: Boolean, level: Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var activeLevel by remember { mutableIntStateOf(stats.levelMemory.coerceAtLeast(1)) }
    val levelSpec = remember(activeLevel) { FunGamesEngine.specMemoryForLevel(activeLevel) }
    val nextLevelSpec = remember(activeLevel) { FunGamesEngine.specMemoryForLevel(activeLevel + 1) }

    var deck by remember { mutableStateOf(FunGamesEngine.createShuffledMemoryDeck(activeLevel)) }
    var firstIndex by remember { mutableStateOf<Int?>(null) }
    var secondIndex by remember { mutableStateOf<Int?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var moves by remember { mutableIntStateOf(0) }
    var timerStarted by remember { mutableStateOf(false) }
    var timeLeftSec by remember { mutableIntStateOf(levelSpec.timeLimitSec ?: 0) }
    var won by remember { mutableStateOf(false) }
    var failedReason by remember { mutableStateOf<String?>(null) }

    fun loadLevel(targetLevel: Int) {
        val nextSpec = FunGamesEngine.specMemoryForLevel(targetLevel)
        activeLevel = targetLevel
        deck = FunGamesEngine.createShuffledMemoryDeck(targetLevel)
        firstIndex = null
        secondIndex = null
        isChecking = false
        moves = 0
        timerStarted = false
        timeLeftSec = nextSpec.timeLimitSec ?: 0
        won = false
        failedReason = null
    }

    val iconsList = listOf(
        Icons.Rounded.Bedtime,
        Icons.Rounded.Star,
        Icons.Rounded.Bolt,
        Icons.Rounded.MusicNote,
        Icons.Rounded.EmojiEvents,
        Icons.Rounded.RocketLaunch,
        Icons.Rounded.LocalFireDepartment,
        Icons.Rounded.Diamond,
        Icons.Rounded.Shield,
        Icons.Rounded.Visibility,
        Icons.Rounded.Waves,
        Icons.Rounded.AutoAwesome
    )
    val pairColors = listOf(
        SomnaPrimaryPurple,
        SomnaWarningAmber,
        SomnaRecoveryTeal,
        SomnaSoftRose,
        SomnaLightSleepCyan,
        SomnaAwakeAmber,
        SomnaDeepSleepBlue,
        SomnaRemViolet,
        SomnaSecondaryPurple,
        SomnaRecoveryTeal,
        SomnaPrimaryPurple,
        SomnaWarningAmber
    )

    // Countdown timer for Hard timed stages (Level 3+)
    LaunchedEffect(activeLevel, timerStarted, won, failedReason) {
        val limit = levelSpec.timeLimitSec ?: return@LaunchedEffect
        if (!timerStarted || won || failedReason != null) return@LaunchedEffect
        if (timeLeftSec <= 0) timeLeftSec = limit
        while (timeLeftSec > 0 && !won && failedReason == null) {
            delay(1000L)
            if (!won && failedReason == null) {
                timeLeftSec = (timeLeftSec - 1).coerceAtLeast(0)
                if (timeLeftSec == 0 && !deck.all { it.isMatched }) {
                    failedReason = "Time expired on ${levelSpec.rows}×${levelSpec.cols} Hard board!"
                    onMatchedAll(moves, false, activeLevel)
                }
            }
        }
    }

    LaunchedEffect(secondIndex, activeLevel) {
        val i1 = firstIndex
        val i2 = secondIndex
        if (i1 != null && i2 != null) {
            isChecking = true
            delay(levelSpec.flipPreviewDelayMs)
            val c1 = deck[i1]
            val c2 = deck[i2]
            deck = deck.mapIndexed { idx, card ->
                when {
                    idx == i1 || idx == i2 -> if (c1.pairIndex == c2.pairIndex) {
                        card.copy(isFaceUp = true, isMatched = true)
                    } else {
                        card.copy(isFaceUp = false)
                    }
                    else -> card
                }
            }
            firstIndex = null
            secondIndex = null
            isChecking = false

            val allMatched = deck.all { it.isMatched }
            val moveLimit = levelSpec.moveLimit
            if (allMatched && !won && failedReason == null) {
                won = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onMatchedAll(moves, true, activeLevel)
            } else if (moveLimit != null && moves >= moveLimit && !allMatched && failedReason == null) {
                failedReason = "Reached max $moveLimit moves before matching all ${levelSpec.pairCount} pairs."
                onMatchedAll(moves, false, activeLevel)
            }
        }
    }

    val matchedPairs = deck.count { it.isMatched } / 2

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GameLevelBanner(
            activeLevel = activeLevel,
            unlockedLevel = stats.levelMemory,
            winStreak = stats.winStreak,
            challengeSummary = levelSpec.challengeSummary,
            testTagPrefix = "game_memory",
            onSelectLevel = { loadLevel(it) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameStatChip(
                label = "Pairs",
                value = "$matchedPairs / ${levelSpec.pairCount}",
                accent = SomnaRecoveryTeal,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = "Moves",
                value = levelSpec.moveLimit?.let { "$moves / $it" } ?: "$moves",
                accent = if (levelSpec.moveLimit != null && moves >= levelSpec.moveLimit - 3) SomnaSoftRose else SomnaPrimaryPurple,
                modifier = Modifier.weight(1f)
            )
            GameStatChip(
                label = if (levelSpec.timeLimitSec != null) "Timer" else "Best",
                value = when {
                    levelSpec.timeLimitSec != null -> "${timeLeftSec}s"
                    stats.bestMemoryMoves > 0 -> "${stats.bestMemoryMoves} mv"
                    else -> "--"
                },
                accent = if (levelSpec.timeLimitSec != null && timeLeftSec <= 10) SomnaSoftRose else SomnaWarningAmber,
                modifier = Modifier.weight(1f)
            )
        }

        LevelClearedCard(
            visible = won,
            clearedLevel = activeLevel,
            resultHeadline = "Matched all ${levelSpec.pairCount} pairs in $moves moves!",
            nextChallengePreview = nextLevelSpec.challengeSummary,
            winStreak = stats.winStreak,
            testTagPrefix = "game_memory",
            onAdvanceNextLevel = { loadLevel(activeLevel + 1) },
            onReplayLevel = { loadLevel(activeLevel) }
        )

        LevelFailedCard(
            visible = failedReason != null,
            level = activeLevel,
            reasonHeadline = failedReason.orEmpty(),
            encouragementNote = "Reveal pairs systematically row-by-row to save moves!",
            testTagPrefix = "game_memory",
            onRetryLevel = { loadLevel(activeLevel) }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("game_memory_board"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0 until levelSpec.rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until levelSpec.cols) {
                        val idx = r * levelSpec.cols + c
                        val card: MemoryCard = deck[idx]
                        val revealed = card.isFaceUp || card.isMatched
                        val tint = pairColors[card.pairIndex % pairColors.size]
                        val scale by animateFloatAsState(
                            targetValue = if (card.isMatched) 0.96f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "mem_scale"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(if (levelSpec.rows >= 5) 1.05f else 0.95f)
                                .scale(scale)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isChecking && !revealed && !won && failedReason == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!timerStarted) timerStarted = true
                                    deck = deck.mapIndexed { i, item ->
                                        if (i == idx) item.copy(isFaceUp = true) else item
                                    }
                                    if (firstIndex == null) {
                                        firstIndex = idx
                                    } else {
                                        secondIndex = idx
                                        moves += 1
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                card.isMatched -> tint.copy(alpha = 0.24f)
                                revealed -> SomnaElevatedCard
                                else -> SomnaSecondaryBg
                            },
                            border = BorderStroke(
                                1.5.dp,
                                if (revealed) tint else SomnaBorder
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (revealed) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = iconsList[card.pairIndex % iconsList.size],
                                            contentDescription = card.label,
                                            tint = tint,
                                            modifier = Modifier.size(if (levelSpec.rows >= 5) 22.dp else 28.dp)
                                        )
                                        Text(
                                            text = card.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SomnaTextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.QuestionMark,
                                        contentDescription = "Hidden memory card",
                                        tint = SomnaTextSecondary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { loadLevel(activeLevel) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("game_memory_restart"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SomnaPrimaryPurple,
                contentColor = SomnaOnAccent
            )
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (won) "Replay Level $activeLevel" else "Shuffle Level $activeLevel Board")
        }
    }
}
