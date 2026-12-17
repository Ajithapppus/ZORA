package com.example.games

import android.content.Context
import kotlin.random.Random

enum class MiniGameKind(
    val title: String,
    val subtitle: String,
    val malayalamTagline: String,
    val badge: String
) {
    NEON_2048(
        title = "Neon 2048 Slide",
        subtitle = "Merge tiles, conquer locked cores & climb levels",
        malayalamTagline = "നമ്പറുകൾ ചേർത്ത് അടുത്ത ഹാർഡ് ലെവൽ തുറക്കാം",
        badge = "Puzzle"
    ),
    TAP_RUSH(
        title = "Quick Tap Rush",
        subtitle = "Beat target score as waves speed up & bombs surge",
        malayalamTagline = "വേഗത്തിൽ ടാപ്പ് ചെയ്ത് ഹാർഡ് ലെവൽ ജയിക്കാം",
        badge = "Reflex"
    ),
    MEMORY_FLIP(
        title = "Cosmic Card Match",
        subtitle = "Clear expanding grids within tight move & time limits",
        malayalamTagline = "ഓർമ്മശക്തി പരീക്ഷിച്ച് പുതിയ ലെവലിലേക്ക് പോകാം",
        badge = "Memory"
    ),
    SEQUENCE_GLOW(
        title = "Neon Pattern Glow",
        subtitle = "Master faster sequences and 6-pad overdrive stages",
        malayalamTagline = "കളർ പാറ്റേൺ തെറ്റാതെ ഹാർഡ് റൗണ്ട് കടക്കാം",
        badge = "Focus"
    )
}

enum class GameDifficultyTier(
    val label: String,
    val shortBadge: String,
    val malayalamHint: String,
    val xpReward: Int
) {
    NORMAL("Normal", "Normal", "സൗമ്യമായ തുടക്കം — ലെവൽ ജയിച്ച് ഹാർഡിലേക്ക് കടക്കാം!", 40),
    HARD("Hard", "Hard", "ഹാർഡ് മോഡ്! വേഗതയും ചലഞ്ചും ഇരട്ടിച്ചു!", 80),
    VERY_HARD("Very Hard", "V.Hard", "അതീവ ശ്രദ്ധ വേണം — ഓരോ നീക്കവും നിർണ്ണായകം!", 125),
    EXTREME("Extreme", "Extreme", "പ്രോ ചലഞ്ച്! സ്ട്രീക്ക് നിലനിർത്തൂ!", 180),
    INSANE("Insane", "Insane", "മിന്നൽ വേഗതയും കടുപ്പമേറിയ കടമ്പകളും!", 250),
    MASTER("Grandmaster", "Master", "ലെജൻഡ് ലെവൽ — അൺസ്റ്റോപ്പബിൾ ഫോക്കസ്!", 340);

    companion object {
        fun forLevel(level: Int): GameDifficultyTier = when {
            level <= 1 -> NORMAL
            level == 2 -> HARD
            level == 3 -> VERY_HARD
            level == 4 -> EXTREME
            level in 5..6 -> INSANE
            else -> MASTER
        }
    }
}

data class FunGamesStats(
    val best2048Score: Int = 0,
    val best2048Tile: Int = 0,
    val bestTapRushScore: Int = 0,
    val bestMemoryMoves: Int = 0,
    val bestSequenceRound: Int = 0,
    val totalGamesPlayed: Int = 0,
    val level2048: Int = 1,
    val levelTapRush: Int = 1,
    val levelMemory: Int = 1,
    val levelSequence: Int = 1,
    val xp: Int = 0,
    val winStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val levelsCleared: Int = 0
) {
    fun levelFor(kind: MiniGameKind): Int = when (kind) {
        MiniGameKind.NEON_2048 -> level2048
        MiniGameKind.TAP_RUSH -> levelTapRush
        MiniGameKind.MEMORY_FLIP -> levelMemory
        MiniGameKind.SEQUENCE_GLOW -> levelSequence
    }.coerceAtLeast(1)

    val totalLevelSum: Int
        get() = level2048 + levelTapRush + levelMemory + levelSequence

    val arcadeRankTitle: String
        get() = when {
            xp >= 2000 -> "Arcade Legend"
            xp >= 1100 -> "Grandmaster"
            xp >= 600 -> "Focus Pro"
            xp >= 250 -> "Hard Challenger"
            xp >= 80 -> "Rising Striker"
            else -> "Arcade Rookie"
        }

    val nextRankXpTarget: Int
        get() = when {
            xp < 80 -> 80
            xp < 250 -> 250
            xp < 600 -> 600
            xp < 1100 -> 1100
            xp < 2000 -> 2000
            else -> ((xp / 500) + 1) * 500
        }
}

class FunGamesStatsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readStats(): FunGamesStats = FunGamesStats(
        best2048Score = prefs.getInt(KEY_BEST_2048_SCORE, 0),
        best2048Tile = prefs.getInt(KEY_BEST_2048_TILE, 0),
        bestTapRushScore = prefs.getInt(KEY_BEST_TAP_RUSH, 0),
        bestMemoryMoves = prefs.getInt(KEY_BEST_MEMORY_MOVES, 0),
        bestSequenceRound = prefs.getInt(KEY_BEST_SEQUENCE_ROUND, 0),
        totalGamesPlayed = prefs.getInt(KEY_TOTAL_GAMES, 0),
        level2048 = prefs.getInt(KEY_LEVEL_2048, 1).coerceAtLeast(1),
        levelTapRush = prefs.getInt(KEY_LEVEL_TAP_RUSH, 1).coerceAtLeast(1),
        levelMemory = prefs.getInt(KEY_LEVEL_MEMORY, 1).coerceAtLeast(1),
        levelSequence = prefs.getInt(KEY_LEVEL_SEQUENCE, 1).coerceAtLeast(1),
        xp = prefs.getInt(KEY_XP, 0).coerceAtLeast(0),
        winStreak = prefs.getInt(KEY_WIN_STREAK, 0).coerceAtLeast(0),
        bestWinStreak = prefs.getInt(KEY_BEST_WIN_STREAK, 0).coerceAtLeast(0),
        levelsCleared = prefs.getInt(KEY_LEVELS_CLEARED, 0).coerceAtLeast(0)
    )

    fun record2048Result(
        score: Int,
        bestTile: Int,
        levelCleared: Boolean = false,
        playedLevel: Int = 1
    ): FunGamesStats {
        val current = readStats()
        val editor = prefs.edit()
            .putInt(KEY_BEST_2048_SCORE, maxOf(current.best2048Score, score))
            .putInt(KEY_BEST_2048_TILE, maxOf(current.best2048Tile, bestTile))

        if (levelCleared) {
            applyLevelClear(
                editor = editor,
                current = current,
                levelKey = KEY_LEVEL_2048,
                currentUnlocked = current.level2048,
                playedLevel = playedLevel
            )
        }
        editor.apply()
        return readStats()
    }

    fun recordTapRushFinished(
        score: Int,
        levelCleared: Boolean = false,
        playedLevel: Int = 1
    ): FunGamesStats {
        val current = readStats()
        val editor = prefs.edit()
            .putInt(KEY_BEST_TAP_RUSH, maxOf(current.bestTapRushScore, score))
            .putInt(KEY_TOTAL_GAMES, current.totalGamesPlayed + 1)

        if (levelCleared) {
            applyLevelClear(
                editor = editor,
                current = current,
                levelKey = KEY_LEVEL_TAP_RUSH,
                currentUnlocked = current.levelTapRush,
                playedLevel = playedLevel
            )
        } else {
            editor.putInt(KEY_WIN_STREAK, 0)
        }
        editor.apply()
        return readStats()
    }

    fun recordMemoryMatchFinished(
        moves: Int,
        levelCleared: Boolean = true,
        playedLevel: Int = 1
    ): FunGamesStats {
        val current = readStats()
        val editor = prefs.edit()
            .putInt(KEY_TOTAL_GAMES, current.totalGamesPlayed + 1)

        if (levelCleared) {
            val nextBest = if (current.bestMemoryMoves <= 0) moves else minOf(current.bestMemoryMoves, moves)
            editor.putInt(KEY_BEST_MEMORY_MOVES, nextBest)
            applyLevelClear(
                editor = editor,
                current = current,
                levelKey = KEY_LEVEL_MEMORY,
                currentUnlocked = current.levelMemory,
                playedLevel = playedLevel
            )
        } else {
            editor.putInt(KEY_WIN_STREAK, 0)
        }
        editor.apply()
        return readStats()
    }

    fun recordSequenceFinished(
        roundReached: Int,
        levelCleared: Boolean = false,
        playedLevel: Int = 1
    ): FunGamesStats {
        val current = readStats()
        val editor = prefs.edit()
            .putInt(KEY_BEST_SEQUENCE_ROUND, maxOf(current.bestSequenceRound, roundReached))
            .putInt(KEY_TOTAL_GAMES, current.totalGamesPlayed + 1)

        if (levelCleared) {
            applyLevelClear(
                editor = editor,
                current = current,
                levelKey = KEY_LEVEL_SEQUENCE,
                currentUnlocked = current.levelSequence,
                playedLevel = playedLevel
            )
        } else {
            editor.putInt(KEY_WIN_STREAK, 0)
        }
        editor.apply()
        return readStats()
    }

    fun incrementGamesPlayed(resetStreak: Boolean = false): FunGamesStats {
        val current = readStats()
        val editor = prefs.edit()
            .putInt(KEY_TOTAL_GAMES, current.totalGamesPlayed + 1)
        if (resetStreak) {
            editor.putInt(KEY_WIN_STREAK, 0)
        }
        editor.apply()
        return readStats()
    }

    private fun applyLevelClear(
        editor: android.content.SharedPreferences.Editor,
        current: FunGamesStats,
        levelKey: String,
        currentUnlocked: Int,
        playedLevel: Int
    ) {
        val safePlayed = playedLevel.coerceAtLeast(1)
        val nextUnlocked = maxOf(currentUnlocked, safePlayed + 1)
        val nextStreak = current.winStreak + 1
        val rewardXp = GameDifficultyTier.forLevel(safePlayed).xpReward + (nextStreak.coerceAtMost(6) * 10)
        editor
            .putInt(levelKey, nextUnlocked)
            .putInt(KEY_XP, current.xp + rewardXp)
            .putInt(KEY_WIN_STREAK, nextStreak)
            .putInt(KEY_BEST_WIN_STREAK, maxOf(current.bestWinStreak, nextStreak))
            .putInt(KEY_LEVELS_CLEARED, current.levelsCleared + 1)
    }

    companion object {
        private const val PREFS_NAME = "orvi_fun_games_stats"
        private const val KEY_BEST_2048_SCORE = "best_2048_score"
        private const val KEY_BEST_2048_TILE = "best_2048_tile"
        private const val KEY_BEST_TAP_RUSH = "best_tap_rush"
        private const val KEY_BEST_MEMORY_MOVES = "best_memory_moves"
        private const val KEY_BEST_SEQUENCE_ROUND = "best_sequence_round"
        private const val KEY_TOTAL_GAMES = "total_games_played"
        private const val KEY_LEVEL_2048 = "level_2048"
        private const val KEY_LEVEL_TAP_RUSH = "level_tap_rush"
        private const val KEY_LEVEL_MEMORY = "level_memory"
        private const val KEY_LEVEL_SEQUENCE = "level_sequence"
        private const val KEY_XP = "arcade_xp"
        private const val KEY_WIN_STREAK = "win_streak"
        private const val KEY_BEST_WIN_STREAK = "best_win_streak"
        private const val KEY_LEVELS_CLEARED = "levels_cleared"
    }
}

enum class SlideDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

data class Level2048Spec(
    val level: Int,
    val tier: GameDifficultyTier,
    val targetTile: Int,
    val targetScore: Int,
    val obstacleCount: Int,
    val fourSpawnChance: Float,
    val maxUndos: Int,
    val challengeSummary: String
)

data class Board2048State(
    val grid: List<Int>,
    val score: Int = 0,
    val bestTile: Int = 2,
    val level: Int = 1,
    val undosUsed: Int = 0,
    val levelCleared: Boolean = false,
    val gameOver: Boolean = false,
    val won2048: Boolean = false,
    val previousGrid: List<Int>? = null,
    val previousScore: Int = 0
)

enum class TapTargetKind(val points: Int) {
    EMPTY(0),
    ORB_TEAL(10),
    STAR_GOLD(30),
    BOMB_ROSE(-20)
}

data class TapRushLevelSpec(
    val level: Int,
    val tier: GameDifficultyTier,
    val targetScore: Int,
    val durationSec: Int,
    val waveIntervalMs: Long,
    val minWaveIntervalMs: Long,
    val activeTargetsPerWave: Int,
    val maxBombsPerWave: Int,
    val bombChance: Float,
    val challengeSummary: String
)

data class MemoryCard(
    val id: Int,
    val pairIndex: Int,
    val label: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

data class MemoryLevelSpec(
    val level: Int,
    val tier: GameDifficultyTier,
    val rows: Int,
    val cols: Int,
    val pairCount: Int,
    val flipPreviewDelayMs: Long,
    val moveLimit: Int?,
    val timeLimitSec: Int?,
    val challengeSummary: String
)

data class SequenceLevelSpec(
    val level: Int,
    val tier: GameDifficultyTier,
    val padCount: Int,
    val startLength: Int,
    val targetRound: Int,
    val baseStepMs: Long,
    val minStepMs: Long,
    val gapMs: Long,
    val challengeSummary: String
)

object FunGamesEngine {

    const val GRID_SIZE_2048 = 4
    const val WALL_TILE = -1

    fun spec2048ForLevel(level: Int): Level2048Spec {
        val safe = level.coerceAtLeast(1)
        val tier = GameDifficultyTier.forLevel(safe)
        return when (safe) {
            1 -> Level2048Spec(
                level = 1,
                tier = tier,
                targetTile = 128,
                targetScore = 700,
                obstacleCount = 0,
                fourSpawnChance = 0.12f,
                maxUndos = 5,
                challengeSummary = "Merge tiles up to 128 to unlock Level 2 Hard"
            )
            2 -> Level2048Spec(
                level = 2,
                tier = tier,
                targetTile = 256,
                targetScore = 1800,
                obstacleCount = 1,
                fourSpawnChance = 0.22f,
                maxUndos = 2,
                challengeSummary = "1 Locked Core + 22% 4-spawns + 2 Undos • Reach 256"
            )
            3 -> Level2048Spec(
                level = 3,
                tier = tier,
                targetTile = 512,
                targetScore = 4000,
                obstacleCount = 1,
                fourSpawnChance = 0.28f,
                maxUndos = 1,
                challengeSummary = "1 Locked Core + 28% 4-spawns + 1 Undo • Reach 512"
            )
            4 -> Level2048Spec(
                level = 4,
                tier = tier,
                targetTile = 1024,
                targetScore = 8800,
                obstacleCount = 2,
                fourSpawnChance = 0.34f,
                maxUndos = 1,
                challengeSummary = "2 Locked Cores + heavy 4-spawns • Reach 1024"
            )
            else -> Level2048Spec(
                level = safe,
                tier = tier,
                targetTile = 2048,
                targetScore = 16000 + (safe - 5) * 6000,
                obstacleCount = 2,
                fourSpawnChance = 0.38f,
                maxUndos = 0,
                challengeSummary = "2 Locked Cores + Zero Undos • Conquer 2048+"
            )
        }
    }

    fun specTapRushForLevel(level: Int): TapRushLevelSpec {
        val safe = level.coerceAtLeast(1)
        val tier = GameDifficultyTier.forLevel(safe)
        return when (safe) {
            1 -> TapRushLevelSpec(
                level = 1,
                tier = tier,
                targetScore = 110,
                durationSec = 30,
                waveIntervalMs = 820L,
                minWaveIntervalMs = 640L,
                activeTargetsPerWave = 2,
                maxBombsPerWave = 1,
                bombChance = 0.38f,
                challengeSummary = "Hit 110+ pts in 30s to unlock Hard Surge"
            )
            2 -> TapRushLevelSpec(
                level = 2,
                tier = tier,
                targetScore = 200,
                durationSec = 26,
                waveIntervalMs = 640L,
                minWaveIntervalMs = 500L,
                activeTargetsPerWave = 3,
                maxBombsPerWave = 2,
                bombChance = 0.62f,
                challengeSummary = "Faster waves + up to 2 Rose Bombs in 26s • Goal 200"
            )
            3 -> TapRushLevelSpec(
                level = 3,
                tier = tier,
                targetScore = 300,
                durationSec = 24,
                waveIntervalMs = 520L,
                minWaveIntervalMs = 400L,
                activeTargetsPerWave = 3,
                maxBombsPerWave = 2,
                bombChance = 0.78f,
                challengeSummary = "Blitz reflex! 520ms waves + Double Bomb trap • Goal 300"
            )
            else -> {
                val extra = safe - 3
                val goal = 300 + extra * 110
                val secs = (24 - extra * 2).coerceAtLeast(15)
                val baseMs = (460L - extra * 35L).coerceAtLeast(310L)
                val minMs = (360L - extra * 25L).coerceAtLeast(250L)
                TapRushLevelSpec(
                    level = safe,
                    tier = tier,
                    targetScore = goal,
                    durationSec = secs,
                    waveIntervalMs = baseMs,
                    minWaveIntervalMs = minMs,
                    activeTargetsPerWave = 4,
                    maxBombsPerWave = 3,
                    bombChance = 0.88f,
                    challengeSummary = "Overdrive ${baseMs}ms waves + 3 Bombs in ${secs}s • Goal $goal"
                )
            }
        }
    }

    fun specMemoryForLevel(level: Int): MemoryLevelSpec {
        val safe = level.coerceAtLeast(1)
        val tier = GameDifficultyTier.forLevel(safe)
        return when (safe) {
            1 -> MemoryLevelSpec(
                level = 1,
                tier = tier,
                rows = 3,
                cols = 4,
                pairCount = 6,
                flipPreviewDelayMs = 520L,
                moveLimit = null,
                timeLimitSec = null,
                challengeSummary = "Match all 6 pairs cleanly to enter Hard 4×4 mode"
            )
            2 -> MemoryLevelSpec(
                level = 2,
                tier = tier,
                rows = 4,
                cols = 4,
                pairCount = 8,
                flipPreviewDelayMs = 400L,
                moveLimit = 22,
                timeLimitSec = null,
                challengeSummary = "4×4 Grid (8 Pairs) • Max 22 Moves + faster flip-back"
            )
            3 -> MemoryLevelSpec(
                level = 3,
                tier = tier,
                rows = 5,
                cols = 4,
                pairCount = 10,
                flipPreviewDelayMs = 340L,
                moveLimit = 28,
                timeLimitSec = 50,
                challengeSummary = "4×5 Grid (10 Pairs) • 50s Timer + Max 28 Moves"
            )
            else -> {
                val extra = safe - 4
                val moveCap = (34 - extra * 2).coerceAtLeast(24)
                val timeCap = (58 - extra * 5).coerceAtLeast(32)
                MemoryLevelSpec(
                    level = safe,
                    tier = tier,
                    rows = 6,
                    cols = 4,
                    pairCount = 12,
                    flipPreviewDelayMs = (300L - extra * 20L).coerceAtLeast(220L),
                    moveLimit = moveCap,
                    timeLimitSec = timeCap,
                    challengeSummary = "4×6 Grid (12 Pairs) • ${timeCap}s Timer + Max $moveCap Moves"
                )
            }
        }
    }

    fun specSequenceForLevel(level: Int): SequenceLevelSpec {
        val safe = level.coerceAtLeast(1)
        val tier = GameDifficultyTier.forLevel(safe)
        return when (safe) {
            1 -> SequenceLevelSpec(
                level = 1,
                tier = tier,
                padCount = 4,
                startLength = 1,
                targetRound = 4,
                baseStepMs = 460L,
                minStepMs = 320L,
                gapMs = 150L,
                challengeSummary = "Complete Round 4 on 4 pads to unlock Hard mode"
            )
            2 -> SequenceLevelSpec(
                level = 2,
                tier = tier,
                padCount = 4,
                startLength = 3,
                targetRound = 6,
                baseStepMs = 360L,
                minStepMs = 230L,
                gapMs = 120L,
                challengeSummary = "Starts at 3 steps + fast flash • Clear Round 6"
            )
            3 -> SequenceLevelSpec(
                level = 3,
                tier = tier,
                padCount = 6,
                startLength = 3,
                targetRound = 7,
                baseStepMs = 300L,
                minStepMs = 200L,
                gapMs = 105L,
                challengeSummary = "6-Pad Neon Matrix unlocked! • Clear Round 7"
            )
            else -> {
                val extra = safe - 4
                val startLen = (3 + (extra + 1) / 2).coerceAtMost(5)
                val target = 8 + extra
                val baseStep = (260L - extra * 18L).coerceAtLeast(180L)
                SequenceLevelSpec(
                    level = safe,
                    tier = tier,
                    padCount = 6,
                    startLength = startLen,
                    targetRound = target,
                    baseStepMs = baseStep,
                    minStepMs = 150L,
                    gapMs = 95L,
                    challengeSummary = "6-Pad Blitz (${baseStep}ms flash, starts $startLen) • Goal Round $target"
                )
            }
        }
    }

    fun createInitial2048Board(
        level: Int = 1,
        random: Random = Random.Default
    ): Board2048State {
        val spec = spec2048ForLevel(level)
        val empty = MutableList(16) { 0 }
        // Place locked core obstacles in non-adjacent interior slots so merges stay playable
        val candidateObstacleIndices = listOf(5, 10, 6, 9)
        var placedObstacles = 0
        for (idx in candidateObstacleIndices) {
            if (placedObstacles >= spec.obstacleCount) break
            empty[idx] = WALL_TILE
            placedObstacles += 1
        }
        spawnTileInPlace(empty, spec.fourSpawnChance, random)
        spawnTileInPlace(empty, spec.fourSpawnChance, random)
        val best = empty.filter { it > 0 }.maxOrNull() ?: 2
        return Board2048State(
            grid = empty.toList(),
            score = 0,
            bestTile = best,
            level = spec.level,
            undosUsed = 0,
            levelCleared = false,
            gameOver = false,
            won2048 = false
        )
    }

    fun slide2048(
        state: Board2048State,
        direction: SlideDirection,
        random: Random = Random.Default
    ): Board2048State {
        if (state.gameOver || state.grid.size != 16) return state

        val spec = spec2048ForLevel(state.level)
        val next = state.grid.toMutableList()
        var gainedScore = 0
        var moved = false

        for (lineIdx in 0 until GRID_SIZE_2048) {
            val indices = when (direction) {
                SlideDirection.LEFT -> List(4) { col -> lineIdx * 4 + col }
                SlideDirection.RIGHT -> List(4) { col -> lineIdx * 4 + (3 - col) }
                SlideDirection.UP -> List(4) { row -> row * 4 + lineIdx }
                SlideDirection.DOWN -> List(4) { row -> (3 - row) * 4 + lineIdx }
            }
            val originalLine = indices.map { next[it] }
            val (mergedLine, linePoints) = mergeLineLeft(originalLine)
            if (mergedLine != originalLine) {
                moved = true
            }
            gainedScore += linePoints
            indices.forEachIndexed { pos, gridIndex ->
                next[gridIndex] = mergedLine[pos]
            }
        }

        if (!moved) return state

        spawnTileInPlace(next, spec.fourSpawnChance, random)
        val newScore = state.score + gainedScore
        val maxTile = next.filter { it > 0 }.maxOrNull() ?: state.bestTile
        val immutableGrid = next.toList()
        val updatedBest = maxOf(state.bestTile, maxTile)
        val cleared = state.levelCleared || updatedBest >= spec.targetTile
        return Board2048State(
            grid = immutableGrid,
            score = newScore,
            bestTile = updatedBest,
            level = state.level,
            undosUsed = state.undosUsed,
            levelCleared = cleared,
            gameOver = !has2048Moves(immutableGrid),
            won2048 = state.won2048 || maxTile >= 2048,
            previousGrid = state.grid,
            previousScore = state.score
        )
    }

    fun undo2048(state: Board2048State): Board2048State {
        val spec = spec2048ForLevel(state.level)
        if (state.undosUsed >= spec.maxUndos) return state
        val prev = state.previousGrid ?: return state
        return state.copy(
            grid = prev,
            score = state.previousScore,
            bestTile = prev.filter { it > 0 }.maxOrNull() ?: 2,
            undosUsed = state.undosUsed + 1,
            gameOver = false,
            previousGrid = null,
            previousScore = 0
        )
    }

    internal fun mergeLineLeft(line: List<Int>): Pair<List<Int>, Int> {
        // Segment around WALL_TILE (-1) so locked cores stay anchored while tiles merge between walls
        if (line.none { it == WALL_TILE }) {
            return mergeUnblockedSegmentLeft(line, line.size)
        }
        val result = MutableList(line.size) { WALL_TILE }
        var totalGained = 0
        var segmentStart = 0
        while (segmentStart < line.size) {
            if (line[segmentStart] == WALL_TILE) {
                result[segmentStart] = WALL_TILE
                segmentStart += 1
                continue
            }
            var segmentEnd = segmentStart
            while (segmentEnd < line.size && line[segmentEnd] != WALL_TILE) {
                segmentEnd += 1
            }
            val sub = line.subList(segmentStart, segmentEnd)
            val (mergedSub, gainedSub) = mergeUnblockedSegmentLeft(sub, sub.size)
            totalGained += gainedSub
            for (offset in mergedSub.indices) {
                result[segmentStart + offset] = mergedSub[offset]
            }
            segmentStart = segmentEnd
        }
        return result.toList() to totalGained
    }

    private fun mergeUnblockedSegmentLeft(segment: List<Int>, targetWidth: Int): Pair<List<Int>, Int> {
        val nonZero = segment.filter { it > 0 }
        val merged = mutableListOf<Int>()
        var gained = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val combined = nonZero[i] * 2
                merged.add(combined)
                gained += combined
                i += 2
            } else {
                merged.add(nonZero[i])
                i += 1
            }
        }
        while (merged.size < targetWidth) {
            merged.add(0)
        }
        return merged to gained
    }

    fun has2048Moves(grid: List<Int>): Boolean {
        if (grid.size != 16) return false
        if (grid.any { it == 0 }) return true
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val value = grid[r * 4 + c]
                if (value <= 0) continue
                if (c < 3 && grid[r * 4 + c + 1] == value) return true
                if (r < 3 && grid[(r + 1) * 4 + c] == value) return true
            }
        }
        return false
    }

    private fun spawnTileInPlace(
        grid: MutableList<Int>,
        fourChance: Float,
        random: Random
    ) {
        val emptyIndices = grid.indices.filter { grid[it] == 0 }
        if (emptyIndices.isEmpty()) return
        val pick = emptyIndices[random.nextInt(emptyIndices.size)]
        grid[pick] = if (random.nextFloat() < fourChance) 4 else 2
    }

    fun createShuffledMemoryDeck(random: Random): List<MemoryCard> =
        createShuffledMemoryDeck(level = 1, random = random)

    fun createShuffledMemoryDeck(
        level: Int = 1,
        random: Random = Random.Default
    ): List<MemoryCard> {
        val spec = specMemoryForLevel(level)
        val labels = listOf(
            "Moon", "Star", "Bolt", "Music", "Crown", "Rocket",
            "Flame", "Diamond", "Shield", "Eye", "Wave", "Orbit"
        )
        val chosenLabels = labels.take(spec.pairCount.coerceIn(1, labels.size))
        val raw = chosenLabels.flatMapIndexed { pairIdx, label ->
            listOf(
                MemoryCard(id = pairIdx * 2, pairIndex = pairIdx, label = label),
                MemoryCard(id = pairIdx * 2 + 1, pairIndex = pairIdx, label = label)
            )
        }
        return raw.shuffled(random)
    }

    fun generateTapRushWave(
        cellCount: Int = 16,
        comboCount: Int = 0,
        level: Int = 1,
        random: Random = Random.Default
    ): List<TapTargetKind> {
        val spec = specTapRushForLevel(level)
        val cells = MutableList(cellCount) { TapTargetKind.EMPTY }
        val targetOrbs = if (comboCount >= 6) spec.activeTargetsPerWave + 1 else spec.activeTargetsPerWave
        val bombsToSpawn = (0 until spec.maxBombsPerWave).count { random.nextFloat() < spec.bombChance }
        val totalIndices = (targetOrbs + bombsToSpawn).coerceAtMost(cellCount)
        val chosenIndices = (0 until cellCount).shuffled(random).take(totalIndices)
        chosenIndices.forEachIndexed { idx, cellIndex ->
            cells[cellIndex] = when {
                idx < bombsToSpawn -> TapTargetKind.BOMB_ROSE
                idx == bombsToSpawn && random.nextFloat() < 0.28f -> TapTargetKind.STAR_GOLD
                else -> TapTargetKind.ORB_TEAL
            }
        }
        return cells.toList()
    }
}
