package com.example.domain

import com.example.data.model.ActivityLevel
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.health.HealthConnectSleepSession
import com.example.health.HealthConnectSleepStage
import com.example.health.HealthConnectSleepSummary
import com.example.health.HrvSample
import com.example.health.SleepStageKind
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SleepQualityTier(val label: String) {
    OPTIMAL("Optimal"),
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Needs Rest")
}

enum class ReadinessTier(val label: String) {
    PEAK_READINESS("Peak Readiness"),
    READY("Ready"),
    BALANCED("Balanced"),
    PRIORITIZE_REST("Prioritize Rest")
}

enum class RecoveryCorrelationMode(val label: String) {
    HRV_AND_ACTIVITY("HRV × Activity"),
    CONSISTENCY_AND_ACTIVITY("Consistency × Activity")
}

data class DailySleepScoreInput(
    val durationMinutes: Long,
    val goalMinutes: Long = 480L,
    val efficiencyPercent: Long? = null,
    val consistencyScore: Long,
    val deepMinutes: Long? = null,
    val remMinutes: Long? = null,
    val lightMinutes: Long? = null
)

data class DailySleepScoreResult(
    val score: Long,
    val tier: SleepQualityTier,
    val durationComponentScore: Long,
    val consistencyComponentScore: Long,
    val efficiencyComponentScore: Long?,
    val stageBalanceComponentScore: Long?,
    val summaryInsight: String
)

data class RecoveryIndexInput(
    val sleepScore: Long,
    val hrvRmssdMs: Double? = null,
    val baselineHrvMs: Double = 48.0,
    val recentConsistencyScores: List<Long> = emptyList(),
    val stepsCount: Long? = null,
    val dailyStepGoal: Long = 8000L,
    val activeMinutes: Long? = null,
    val restingHeartRateBpm: Double? = null,
    val baselineRestingHr: Double = 60.0
)

data class RecoveryIndexResult(
    val readinessScore: Long,
    val tier: ReadinessTier,
    val correlationMode: RecoveryCorrelationMode,
    val primaryRecoveryComponent: Long,
    val activityComponent: Long,
    val sleepComponent: Long,
    val correlationAdjustment: Long,
    val activityRatio: Double,
    val summaryInsight: String
)

data class DailyRecoveryFromHealthConnectInput(
    val stages: List<HealthConnectSleepStage> = emptyList(),
    val sleepSummary: HealthConnectSleepSummary? = null,
    val hrvSamples: List<HrvSample> = emptyList(),
    val fallbackHrvRmssdMs: Double? = null,
    val baselineHrvMs: Double? = null,
    val deepMinutes: Long? = sleepSummary?.deepMinutes,
    val remMinutes: Long? = sleepSummary?.remMinutes,
    val lightMinutes: Long? = sleepSummary?.lightMinutes,
    val awakeMinutes: Long? = sleepSummary?.awakeMinutes,
    val totalSleepMinutes: Long? = sleepSummary?.totalSleepMinutes,
    val efficiencyPercent: Long? = sleepSummary?.efficiencyPercent,
    val sleepGoalMinutes: Long = 480L,
    val restingHeartRateBpm: Double? = null,
    val baselineRestingHr: Double = 60.0
)

data class DailyRecoveryPercentageResult(
    val recoveryPercentage: Int,
    val hasMeasuredData: Boolean,
    val recoveryStatus: RecoveryStatus,
    val hrvComponentScore: Int?,
    val sleepStagesComponentScore: Int?,
    val restingHrComponentScore: Int?,
    val overnightHrvRmssdMs: Double?,
    val hrvDeltaFromBaselinePercent: Double?,
    val deepSleepMinutes: Long,
    val remSleepMinutes: Long,
    val lightSleepMinutes: Long,
    val awakeMinutes: Long,
    val restorativeSleepPercent: Int?,
    val sleepEfficiencyPercent: Int?,
    val summaryInsight: String
) {
    val formattedPercentage: String
        get() = if (hasMeasuredData) "$recoveryPercentage%" else "--"
}

/**
 * Singleton calculator that processes collected Health Connect sleep stages and HRV data
 * to produce a daily recovery percentage (0..100%), daily sleep scores, and readiness metrics.
 */
object SleepScoreCalculator {

    private const val WEIGHT_DURATION = 0.40
    private const val WEIGHT_CONSISTENCY = 0.25
    private const val WEIGHT_EFFICIENCY = 0.20
    private const val WEIGHT_STAGES = 0.15

    private const val RECOVERY_WEIGHT_SLEEP = 0.30
    private const val RECOVERY_WEIGHT_PRIMARY = 0.45
    private const val RECOVERY_WEIGHT_ACTIVITY = 0.25

    private const val HC_RECOVERY_WEIGHT_HRV = 0.48
    private const val HC_RECOVERY_WEIGHT_STAGES = 0.40
    private const val HC_RECOVERY_WEIGHT_RHR = 0.12

    /** Preserves call-site compatibility for callers invoking `SleepScoreCalculator()`. */
    operator fun invoke(): SleepScoreCalculator = this

    /**
     * Processes collected Health Connect sleep stages ([HealthConnectSleepStage]) and HRV samples
     * ([HrvSample]) to calculate a daily recovery percentage (`0..100`).
     */
    fun calculateDailyRecoveryPercentage(
        input: DailyRecoveryFromHealthConnectInput
    ): DailyRecoveryPercentageResult {
        var stageDeepMin = 0L
        var stageRemMin = 0L
        var stageLightMin = 0L
        var stageAwakeMin = 0L
        var stageGenericSleepMin = 0L

        for (stage in input.stages) {
            val mins = stage.durationMinutes.coerceAtLeast(0L)
            when (stage.stageKind) {
                SleepStageKind.DEEP -> stageDeepMin += mins
                SleepStageKind.REM -> stageRemMin += mins
                SleepStageKind.LIGHT -> stageLightMin += mins
                SleepStageKind.AWAKE,
                SleepStageKind.AWAKE_IN_BED,
                SleepStageKind.OUT_OF_BED -> stageAwakeMin += mins
                SleepStageKind.SLEEPING -> stageGenericSleepMin += mins
                SleepStageKind.UNKNOWN -> Unit
            }
        }

        val hasRawStageList = input.stages.isNotEmpty() &&
            (stageDeepMin + stageRemMin + stageLightMin + stageGenericSleepMin + stageAwakeMin) > 0L

        val deepMin = if (hasRawStageList && (stageDeepMin + stageRemMin + stageLightMin) > 0L) {
            stageDeepMin
        } else {
            (input.deepMinutes ?: 0L).coerceAtLeast(0L)
        }
        val remMin = if (hasRawStageList && (stageDeepMin + stageRemMin + stageLightMin) > 0L) {
            stageRemMin
        } else {
            (input.remMinutes ?: 0L).coerceAtLeast(0L)
        }
        val lightMin = if (hasRawStageList && (stageDeepMin + stageRemMin + stageLightMin) > 0L) {
            stageLightMin
        } else {
            (input.lightMinutes ?: 0L).coerceAtLeast(0L)
        }
        val awakeMin = if (hasRawStageList) {
            stageAwakeMin
        } else {
            (input.awakeMinutes ?: 0L).coerceAtLeast(0L)
        }

        val granularTotal = deepMin + remMin + lightMin
        val hasGranularStages = granularTotal > 0L
        val actualSleepMin = when {
            hasGranularStages -> granularTotal
            stageGenericSleepMin > 0L -> stageGenericSleepMin
            else -> (input.totalSleepMinutes ?: 0L).coerceAtLeast(0L)
        }

        val computedEfficiency = when {
            actualSleepMin > 0L && (hasRawStageList || input.awakeMinutes != null) -> {
                val windowTotal = (actualSleepMin + awakeMin).coerceAtLeast(1L)
                ((actualSleepMin.toDouble() / windowTotal.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
            }
            input.efficiencyPercent != null && input.efficiencyPercent > 0L ->
                input.efficiencyPercent.toInt().coerceIn(0, 100)
            else -> null
        }

        val restorativePct = if (hasGranularStages && actualSleepMin > 0L) {
            (((deepMin + remMin).toDouble() / actualSleepMin.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            null
        }

        val sleepStagesScore: Double? = if (actualSleepMin > 0L) {
            val durScore = calculateDurationScore(actualSleepMin, input.sleepGoalMinutes)
            val stageBalance = if (hasGranularStages) {
                calculateStageBalanceScore(deepMin, remMin, lightMin)
            } else {
                null
            }
            val effScore = computedEfficiency?.let { calculateEfficiencyScore(it.toLong()) }
            when {
                stageBalance != null && effScore != null ->
                    (durScore * 0.40) + (stageBalance * 0.35) + (effScore * 0.25)
                stageBalance != null ->
                    (durScore * 0.55) + (stageBalance * 0.45)
                effScore != null ->
                    (durScore * 0.65) + (effScore * 0.35)
                else -> durScore
            }.coerceIn(0.0, 100.0)
        } else {
            null
        }

        val validHrvSamples = input.hrvSamples
            .filter { it.rmssdMillis in 5.0..300.0 }
            .sortedBy { it.timestampMs }

        val overnightHrvMs: Double? = when {
            validHrvSamples.isNotEmpty() -> {
                val avg = validHrvSamples.map { it.rmssdMillis }.average()
                ((avg * 10.0).roundToInt() / 10.0).coerceIn(5.0, 300.0)
            }
            input.fallbackHrvRmssdMs != null && input.fallbackHrvRmssdMs in 5.0..300.0 ->
                ((input.fallbackHrvRmssdMs * 10.0).roundToInt() / 10.0).coerceIn(5.0, 300.0)
            else -> null
        }

        val effectiveBaselineHrv = input.baselineHrvMs?.takeIf { it in 5.0..300.0 } ?: 48.0
        val hrvDeltaPct = overnightHrvMs?.let { hrv ->
            val pct = ((hrv - effectiveBaselineHrv) / effectiveBaselineHrv) * 100.0
            (pct * 10.0).roundToInt() / 10.0
        }

        val hrvComponentScore: Double? = overnightHrvMs?.let { hrv ->
            val ratio = (hrv / effectiveBaselineHrv).coerceIn(0.4, 1.6)
            val baseScore = (55.0 + (ratio - 0.85) * 95.0).coerceIn(15.0, 100.0)
            // Reward a rising parasympathetic HRV trajectory toward wake-up when multi-sample readings exist
            val trendBonus = if (validHrvSamples.size >= 2) {
                val earlyAvg = validHrvSamples.take(validHrvSamples.size / 2).map { it.rmssdMillis }.average()
                val lateAvg = validHrvSamples.takeLast(validHrvSamples.size / 2).map { it.rmssdMillis }.average()
                val slopeRatio = ((lateAvg - earlyAvg) / effectiveBaselineHrv).coerceIn(-0.20, 0.20)
                slopeRatio * 20.0
            } else {
                0.0
            }
            (baseScore + trendBonus).coerceIn(15.0, 100.0)
        }

        val rhrComponentScore: Double? = input.restingHeartRateBpm
            ?.takeIf { it in 30.0..180.0 }
            ?.let { rhr ->
                val safeBaselineRhr = input.baselineRestingHr.coerceIn(35.0, 120.0)
                (78.0 + (safeBaselineRhr - rhr) * 4.0).coerceIn(25.0, 100.0)
            }

        var weightedSum = 0.0
        var totalWeight = 0.0
        if (hrvComponentScore != null) {
            weightedSum += hrvComponentScore * HC_RECOVERY_WEIGHT_HRV
            totalWeight += HC_RECOVERY_WEIGHT_HRV
        }
        if (sleepStagesScore != null) {
            weightedSum += sleepStagesScore * HC_RECOVERY_WEIGHT_STAGES
            totalWeight += HC_RECOVERY_WEIGHT_STAGES
        }
        if (rhrComponentScore != null) {
            weightedSum += rhrComponentScore * HC_RECOVERY_WEIGHT_RHR
            totalWeight += HC_RECOVERY_WEIGHT_RHR
        }

        val hasMeasuredData = totalWeight > 0.0 && (hrvComponentScore != null || sleepStagesScore != null)
        if (!hasMeasuredData) {
            return DailyRecoveryPercentageResult(
                recoveryPercentage = 0,
                hasMeasuredData = false,
                recoveryStatus = RecoveryStatus.INSUFFICIENT_DATA,
                hrvComponentScore = null,
                sleepStagesComponentScore = null,
                restingHrComponentScore = rhrComponentScore?.roundToInt()?.coerceIn(0, 100),
                overnightHrvRmssdMs = null,
                hrvDeltaFromBaselinePercent = null,
                deepSleepMinutes = deepMin,
                remSleepMinutes = remMin,
                lightSleepMinutes = lightMin,
                awakeMinutes = awakeMin,
                restorativeSleepPercent = restorativePct,
                sleepEfficiencyPercent = computedEfficiency,
                summaryInsight = "Sync Health Connect sleep stages or HRV readings to calculate your daily recovery percentage."
            )
        }

        val recoveryPercentage = (weightedSum / totalWeight).roundToInt().coerceIn(0, 100)
        val status = when {
            recoveryPercentage >= 85 -> RecoveryStatus.EXCELLENT
            recoveryPercentage >= 70 -> RecoveryStatus.GOOD
            recoveryPercentage >= 50 -> RecoveryStatus.MODERATE
            else -> RecoveryStatus.NEEDS_ATTENTION
        }

        val insight = buildHealthConnectRecoveryInsight(
            percentage = recoveryPercentage,
            status = status,
            overnightHrvMs = overnightHrvMs,
            hrvDeltaPct = hrvDeltaPct,
            deepMin = deepMin,
            remMin = remMin,
            restorativePct = restorativePct
        )

        return DailyRecoveryPercentageResult(
            recoveryPercentage = recoveryPercentage,
            hasMeasuredData = true,
            recoveryStatus = status,
            hrvComponentScore = hrvComponentScore?.roundToInt()?.coerceIn(0, 100),
            sleepStagesComponentScore = sleepStagesScore?.roundToInt()?.coerceIn(0, 100),
            restingHrComponentScore = rhrComponentScore?.roundToInt()?.coerceIn(0, 100),
            overnightHrvRmssdMs = overnightHrvMs,
            hrvDeltaFromBaselinePercent = hrvDeltaPct,
            deepSleepMinutes = deepMin,
            remSleepMinutes = remMin,
            lightSleepMinutes = lightMin,
            awakeMinutes = awakeMin,
            restorativeSleepPercent = restorativePct,
            sleepEfficiencyPercent = computedEfficiency,
            summaryInsight = insight
        )
    }

    fun calculateDailyRecoveryPercentage(
        sleepSession: HealthConnectSleepSession?,
        hrvSamples: List<HrvSample>,
        baselineHrvMs: Double? = null,
        sleepGoalMinutes: Long = 480L,
        restingHeartRateBpm: Double? = null,
        baselineRestingHr: Double = 60.0
    ): DailyRecoveryPercentageResult = calculateDailyRecoveryPercentage(
        DailyRecoveryFromHealthConnectInput(
            stages = sleepSession?.stages.orEmpty(),
            sleepSummary = sleepSession?.summary,
            hrvSamples = hrvSamples,
            baselineHrvMs = baselineHrvMs,
            sleepGoalMinutes = sleepGoalMinutes,
            restingHeartRateBpm = restingHeartRateBpm,
            baselineRestingHr = baselineRestingHr
        )
    )

    fun calculateDailyRecoveryPercentage(
        session: SleepSession?,
        hrvSamples: List<HrvSample> = emptyList(),
        fallbackHrvRmssdMs: Double? = null,
        baselineHrvMs: Double? = null,
        sleepGoalMinutes: Long = 480L,
        restingHeartRateBpm: Double? = null,
        baselineRestingHr: Double = 60.0
    ): DailyRecoveryPercentageResult = calculateDailyRecoveryPercentage(
        DailyRecoveryFromHealthConnectInput(
            stages = emptyList(),
            sleepSummary = null,
            hrvSamples = hrvSamples,
            fallbackHrvRmssdMs = fallbackHrvRmssdMs,
            baselineHrvMs = baselineHrvMs,
            deepMinutes = session?.deepMinutes,
            remMinutes = session?.remMinutes,
            lightMinutes = session?.lightMinutes,
            awakeMinutes = session?.awakeMinutes,
            totalSleepMinutes = session?.actualSleepMinutes ?: session?.totalRestMinutes?.takeIf { it >= 60L },
            efficiencyPercent = session?.sleepEfficiencyPercent,
            sleepGoalMinutes = sleepGoalMinutes,
            restingHeartRateBpm = restingHeartRateBpm,
            baselineRestingHr = baselineRestingHr
        )
    )

    fun calculateDailySleepScore(input: DailySleepScoreInput): DailySleepScoreResult {
        val safeDuration = input.durationMinutes.coerceAtLeast(0L)
        val safeGoal = input.goalMinutes.coerceIn(240L, 720L)
        val safeConsistency = input.consistencyScore.coerceIn(0L, 100L)

        val durationScore = calculateDurationScore(safeDuration, safeGoal)
        val consistencyComponent = safeConsistency.toDouble()
        val efficiencyScore = input.efficiencyPercent
            ?.takeIf { it > 0L }
            ?.let { calculateEfficiencyScore(it) }
        val stageScore = calculateStageBalanceScore(
            deepMinutes = input.deepMinutes,
            remMinutes = input.remMinutes,
            lightMinutes = input.lightMinutes
        )

        var weightedSum = (durationScore * WEIGHT_DURATION) +
            (consistencyComponent * WEIGHT_CONSISTENCY)
        var totalWeight = WEIGHT_DURATION + WEIGHT_CONSISTENCY

        if (efficiencyScore != null) {
            weightedSum += efficiencyScore * WEIGHT_EFFICIENCY
            totalWeight += WEIGHT_EFFICIENCY
        }
        if (stageScore != null) {
            weightedSum += stageScore * WEIGHT_STAGES
            totalWeight += WEIGHT_STAGES
        }

        val baseWeightedScore = if (safeDuration <= 0L) 0.0 else (weightedSum / totalWeight)

        // When a user meets most or all of their sleep duration goal (e.g. 8 full hours, even if late),
        // avoid over-penalizing late bedtime so restorative sleep duration drives both score & recovery.
        val effectiveScoreDouble = if (safeDuration <= 0L) {
            0.0
        } else if (durationScore >= 88.0 &&
            (efficiencyScore == null || efficiencyScore >= 72.0) &&
            (stageScore == null || stageScore >= 72.0)
        ) {
            var goalWeightedSum = (durationScore * 0.65) + (consistencyComponent * 0.10)
            var goalTotalWeight = 0.75
            if (efficiencyScore != null) {
                goalWeightedSum += efficiencyScore * 0.15
                goalTotalWeight += 0.15
            }
            if (stageScore != null) {
                goalWeightedSum += stageScore * 0.10
                goalTotalWeight += 0.10
            }
            val rebalanced = goalWeightedSum / goalTotalWeight
            val fullDurationFloor = if (durationScore >= 98.0) {
                86.0 + (consistencyComponent / 100.0) * 4.0
            } else {
                78.0 + ((durationScore - 88.0) / 10.0) * 8.0
            }
            maxOf(baseWeightedScore, maxOf(rebalanced, fullDurationFloor))
        } else {
            baseWeightedScore
        }

        val finalScore = if (safeDuration <= 0L) {
            0L
        } else {
            effectiveScoreDouble.roundToInt().toLong().coerceIn(0L, 100L)
        }

        val tier = qualityTierForScore(finalScore)
        val durCompRounded = durationScore.roundToInt().toLong().coerceIn(0L, 100L)
        val effCompRounded = efficiencyScore?.roundToInt()?.toLong()?.coerceIn(0L, 100L)
        val stageCompRounded = stageScore?.roundToInt()?.toLong()?.coerceIn(0L, 100L)

        return DailySleepScoreResult(
            score = finalScore,
            tier = tier,
            durationComponentScore = durCompRounded,
            consistencyComponentScore = safeConsistency,
            efficiencyComponentScore = effCompRounded,
            stageBalanceComponentScore = stageCompRounded,
            summaryInsight = buildInsight(
                score = finalScore,
                durationScore = durCompRounded,
                consistencyScore = safeConsistency,
                efficiencyScore = effCompRounded
            )
        )
    }

    fun calculateDailySleepScore(
        durationMinutes: Long,
        goalMinutes: Long = 480L,
        efficiencyPercent: Long? = null,
        consistencyScore: Long,
        deepMinutes: Long? = null,
        remMinutes: Long? = null,
        lightMinutes: Long? = null
    ): Long = calculateDailySleepScore(
        DailySleepScoreInput(
            durationMinutes = durationMinutes,
            goalMinutes = goalMinutes,
            efficiencyPercent = efficiencyPercent,
            consistencyScore = consistencyScore,
            deepMinutes = deepMinutes,
            remMinutes = remMinutes,
            lightMinutes = lightMinutes
        )
    ).score

    /**
     * Calculates a daily Recovery Index readiness score (0..100) by correlating HRV
     * (when available) or recent sleep consistency trends with daily physical activity load.
     */
    fun calculateRecoveryIndex(input: RecoveryIndexInput): RecoveryIndexResult {
        val safeSleep = input.sleepScore.coerceIn(0L, 100L)
        val useHrv = input.hrvRmssdMs != null && input.hrvRmssdMs > 0.0
        val correlationMode = if (useHrv) {
            RecoveryCorrelationMode.HRV_AND_ACTIVITY
        } else {
            RecoveryCorrelationMode.CONSISTENCY_AND_ACTIVITY
        }

        val primaryRecoveryScore = if (useHrv) {
            val safeBaselineHrv = input.baselineHrvMs.coerceIn(15.0, 150.0)
            val hrvRatio = (input.hrvRmssdMs!! / safeBaselineHrv).coerceIn(0.4, 1.5)
            val hrvComponent = (52.0 + (hrvRatio - 0.8) * 90.0).coerceIn(15.0, 100.0)
            val rhr = input.restingHeartRateBpm?.takeIf { it > 0.0 }
            if (rhr != null) {
                val rhrComponent = (78.0 + (input.baselineRestingHr - rhr) * 4.0)
                    .coerceIn(25.0, 100.0)
                (hrvComponent * 0.80) + (rhrComponent * 0.20)
            } else {
                hrvComponent
            }
        } else {
            calculateConsistencyTrendScore(input.recentConsistencyScores)
        }

        val safeStepGoal = input.dailyStepGoal.coerceIn(2000L, 25000L).toDouble()
        val hasActivityInput = input.stepsCount != null || input.activeMinutes != null
        val activityRatio = when {
            input.stepsCount != null && input.stepsCount >= 0L ->
                (input.stepsCount.toDouble() / safeStepGoal).coerceIn(0.0, 2.5)
            input.activeMinutes != null && input.activeMinutes >= 0L ->
                (input.activeMinutes.toDouble() / 45.0).coerceIn(0.0, 2.5)
            else -> 0.80
        }

        val activityScore = if (!hasActivityInput) {
            72.0
        } else {
            when {
                activityRatio in 0.65..1.25 -> {
                    val centerAlignment = (1.0 - abs(activityRatio - 0.95) / 0.30).coerceIn(0.0, 1.0)
                    88.0 + centerAlignment * 12.0
                }
                activityRatio < 0.65 -> 56.0 + (activityRatio / 0.65) * 30.0
                else -> (92.0 - (activityRatio - 1.25) * 28.0).coerceIn(48.0, 92.0)
            }
        }

        val correlationDelta = computeCorrelationAdjustment(
            primaryRecoveryScore = primaryRecoveryScore,
            activityRatio = activityRatio,
            hasActivityInput = hasActivityInput
        )

        val baseReadiness = (safeSleep.toDouble() * RECOVERY_WEIGHT_SLEEP) +
            (primaryRecoveryScore * RECOVERY_WEIGHT_PRIMARY) +
            (activityScore * RECOVERY_WEIGHT_ACTIVITY)

        val readinessScore = (baseReadiness + correlationDelta)
            .roundToInt()
            .toLong()
            .coerceIn(0L, 100L)

        val tier = readinessTierForScore(readinessScore)
        val primaryRounded = primaryRecoveryScore.roundToInt().toLong().coerceIn(0L, 100L)
        val activityRounded = activityScore.roundToInt().toLong().coerceIn(0L, 100L)
        val correlationRounded = correlationDelta.roundToInt().toLong()

        return RecoveryIndexResult(
            readinessScore = readinessScore,
            tier = tier,
            correlationMode = correlationMode,
            primaryRecoveryComponent = primaryRounded,
            activityComponent = activityRounded,
            sleepComponent = safeSleep,
            correlationAdjustment = correlationRounded,
            activityRatio = activityRatio,
            summaryInsight = buildReadinessInsight(
                tier = tier,
                mode = correlationMode,
                primaryComponent = primaryRounded,
                correlationAdjustment = correlationRounded,
                activityRatio = activityRatio
            )
        )
    }

    fun calculateRecoveryIndexFromRecords(
        sessions: List<SleepSession>,
        latestRecovery: RecoveryRecord?,
        stepsToday: Long?,
        profile: UserProfile?
    ): RecoveryIndexResult {
        val latestSession = sessions.firstOrNull()
        val sleepScore = latestSession?.sleepScore ?: latestRecovery?.recoveryScore ?: 0L
        val consistencyHistory = sessions.take(7)
            .map { session ->
                val rawConsistency = session.sleepConsistencyScore.coerceIn(0L, 100L)
                val durMins = session.actualSleepMinutes ?: session.totalRestMinutes
                val goalMins = (profile?.sleepGoalMinutes ?: 480L).coerceAtLeast(240L)
                if (durMins >= (goalMins * 90L) / 100L && session.sleepScore >= 80L) {
                    maxOf(rawConsistency, (session.sleepScore * 88L) / 100L)
                } else {
                    rawConsistency
                }
            }
            .ifEmpty {
                latestSession?.let { listOf(it.sleepConsistencyScore.coerceIn(0L, 100L)) }
                    ?: emptyList()
            }
        val activityGoal = when (ActivityLevel.fromRaw(profile?.activityLevel)) {
            ActivityLevel.SEDENTARY -> 5500L
            ActivityLevel.MODERATE -> 8000L
            ActivityLevel.ACTIVE -> 10500L
            ActivityLevel.ATHLETE -> 13000L
        }
        return calculateRecoveryIndex(
            RecoveryIndexInput(
                sleepScore = sleepScore,
                hrvRmssdMs = latestRecovery?.hrvRmssdMs,
                baselineHrvMs = profile?.baselineHrvMs ?: 48.0,
                recentConsistencyScores = consistencyHistory,
                stepsCount = stepsToday ?: latestRecovery?.stepsCount,
                dailyStepGoal = activityGoal,
                restingHeartRateBpm = latestRecovery?.restingHeartRateBpm,
                baselineRestingHr = profile?.baselineRestingHr ?: 60.0
            )
        )
    }

    fun calculateConsistencyTrendScore(recentConsistencyScores: List<Long>): Double {
        if (recentConsistencyScores.isEmpty()) return 60.0
        val clamped = recentConsistencyScores.take(7).map { it.coerceIn(0L, 100L).toDouble() }
        if (clamped.size == 1) return clamped.first()
        val latest = clamped.first()
        val average = clamped.average()
        val trendDelta = (latest - average).coerceIn(-20.0, 20.0)
        return (latest * 0.55 + average * 0.45 + trendDelta * 0.25).coerceIn(15.0, 100.0)
    }

    private fun computeCorrelationAdjustment(
        primaryRecoveryScore: Double,
        activityRatio: Double,
        hasActivityInput: Boolean
    ): Double {
        if (!hasActivityInput) return 0.0
        return when {
            primaryRecoveryScore >= 85.0 && activityRatio in 0.65..1.35 -> 8.0
            primaryRecoveryScore >= 75.0 && activityRatio in 0.65..1.35 -> 5.0
            primaryRecoveryScore >= 78.0 && activityRatio > 1.35 -> 2.0
            primaryRecoveryScore < 60.0 && activityRatio >= 1.25 ->
                -((60.0 - primaryRecoveryScore) * 0.22 + (activityRatio - 1.15) * 7.0).coerceIn(4.0, 12.0)
            primaryRecoveryScore < 60.0 && activityRatio <= 0.70 -> 2.0
            else -> 0.0
        }
    }

    fun readinessTierForScore(score: Long): ReadinessTier = when {
        score >= 85L -> ReadinessTier.PEAK_READINESS
        score >= 70L -> ReadinessTier.READY
        score >= 50L -> ReadinessTier.BALANCED
        else -> ReadinessTier.PRIORITIZE_REST
    }

    fun calculateDurationScore(durationMinutes: Long, goalMinutes: Long = 480L): Double {
        if (durationMinutes <= 0L) return 0.0
        val safeGoal = goalMinutes.coerceIn(240L, 720L).toDouble()
        val ratio = (durationMinutes.toDouble() / safeGoal).coerceIn(0.0, 1.15)
        return when {
            ratio in 0.95..1.10 -> 100.0
            ratio < 0.95 -> (ratio / 0.95) * 95.0
            else -> (100.0 - ((ratio - 1.10) * 80.0)).coerceAtLeast(80.0)
        }.coerceIn(0.0, 100.0)
    }

    fun calculateEfficiencyScore(efficiencyPercent: Long): Double {
        val clamped = efficiencyPercent.coerceIn(0L, 100L).toDouble()
        return ((clamped - 55.0) / 40.0 * 100.0).coerceIn(20.0, 100.0)
    }

    fun calculateStageBalanceScore(
        deepMinutes: Long?,
        remMinutes: Long?,
        lightMinutes: Long?
    ): Double? {
        val totalStageSleep = (deepMinutes ?: 0L).coerceAtLeast(0L) +
            (remMinutes ?: 0L).coerceAtLeast(0L) +
            (lightMinutes ?: 0L).coerceAtLeast(0L)
        if (totalStageSleep <= 0L) return null

        val deepShare = (deepMinutes ?: 0L).coerceAtLeast(0L).toDouble() / totalStageSleep
        val remShare = (remMinutes ?: 0L).coerceAtLeast(0L).toDouble() / totalStageSleep
        val deepScore = (100.0 - abs(deepShare - 0.20) * 280.0).coerceIn(30.0, 100.0)
        val remScore = (100.0 - abs(remShare - 0.22) * 260.0).coerceIn(30.0, 100.0)
        return (deepScore + remScore) / 2.0
    }

    fun calculateConsistencyScore(
        restStartMs: Long,
        preferredBedtimeMinutes: Long,
        recentSessions: List<SleepSession>
    ): Long {
        val startMin = SleepCalculator.minutesFromMidnight(restStartMs)
        val goalDiff = SleepCalculator.circularMinuteDistance(startMin, preferredBedtimeMinutes)
        val effectiveGoalDiff = (goalDiff - 20L).coerceAtLeast(0L)
        val goalScore = (100.0 - (effectiveGoalDiff / 200.0) * 55.0).coerceIn(45.0, 100.0)

        if (recentSessions.isEmpty()) {
            return goalScore.roundToInt().toLong().coerceIn(0L, 100L)
        }

        val avgDiff = recentSessions.take(7).map { session ->
            val otherMin = SleepCalculator.minutesFromMidnight(session.effectiveStartMs)
            SleepCalculator.circularMinuteDistance(startMin, otherMin).toDouble()
        }.average()

        val effectiveAvgDiff = (avgDiff - 15.0).coerceAtLeast(0.0)
        val historyScore = (100.0 - (effectiveAvgDiff / 160.0) * 55.0).coerceIn(45.0, 100.0)
        return ((goalScore * 0.35) + (historyScore * 0.65)).roundToInt().toLong().coerceIn(0L, 100L)
    }

    fun qualityTierForScore(score: Long): SleepQualityTier = when {
        score >= 85L -> SleepQualityTier.OPTIMAL
        score >= 70L -> SleepQualityTier.GOOD
        score >= 50L -> SleepQualityTier.FAIR
        else -> SleepQualityTier.POOR
    }

    private fun buildHealthConnectRecoveryInsight(
        percentage: Int,
        status: RecoveryStatus,
        overnightHrvMs: Double?,
        hrvDeltaPct: Double?,
        deepMin: Long,
        remMin: Long,
        restorativePct: Int?
    ): String {
        val stagePart = if (restorativePct != null) {
            "restorative Deep (${SleepCalculator.formatDuration(deepMin)}) + REM (${SleepCalculator.formatDuration(remMin)}) ($restorativePct%)"
        } else {
            "recent sleep duration"
        }
        val hrvPart = if (overnightHrvMs != null) {
            val deltaLabel = hrvDeltaPct?.let {
                val r = it.roundToInt()
                when {
                    r > 0 -> " (+$r% vs baseline)"
                    r < 0 -> " ($r% vs baseline)"
                    else -> " (at baseline)"
                }
            } ?: ""
            "HRV ${overnightHrvMs.roundToInt()} ms$deltaLabel"
        } else {
            "without HRV sensor samples"
        }
        return when (status) {
            RecoveryStatus.EXCELLENT ->
                "$percentage% daily recovery — $hrvPart paired with $stagePart shows strong readiness."
            RecoveryStatus.GOOD ->
                "$percentage% daily recovery — $hrvPart and $stagePart support steady training and focus."
            RecoveryStatus.MODERATE ->
                "$percentage% daily recovery — $hrvPart and $stagePart suggest moderate pacing today."
            RecoveryStatus.NEEDS_ATTENTION ->
                "$percentage% daily recovery — $hrvPart and $stagePart indicate prioritized rest today."
            RecoveryStatus.INSUFFICIENT_DATA ->
                "Sync Health Connect sleep stages or HRV readings to calculate your daily recovery percentage."
        }
    }

    private fun buildInsight(
        score: Long,
        durationScore: Long,
        consistencyScore: Long,
        efficiencyScore: Long?
    ): String {
        if (score <= 0L) return "No measurable sleep duration recorded."
        val lowestDriver = buildList {
            add("sleep duration" to durationScore)
            add("bedtime consistency" to consistencyScore)
            if (efficiencyScore != null) add("sleep efficiency" to efficiencyScore)
        }.minByOrNull { it.second }

        return when {
            score >= 85L -> "Strong alignment across duration, consistency, and efficiency."
            lowestDriver != null && lowestDriver.second < 70L ->
                "Improving ${lowestDriver.first} will give the biggest boost to your daily score."
            else -> "Balanced night overall—keep a steady bedtime to push into the Optimal range."
        }
    }

    private fun buildReadinessInsight(
        tier: ReadinessTier,
        mode: RecoveryCorrelationMode,
        primaryComponent: Long,
        correlationAdjustment: Long,
        activityRatio: Double
    ): String {
        val driverLabel = if (mode == RecoveryCorrelationMode.HRV_AND_ACTIVITY) {
            "HRV autonomic recovery"
        } else {
            "sleep consistency trend"
        }
        return when {
            correlationAdjustment <= -4L ->
                "High physical activity paired with lower $driverLabel ($primaryComponent/100) signals accumulated strain—prioritize active recovery today."
            tier == ReadinessTier.PEAK_READINESS ->
                "Strong $driverLabel ($primaryComponent/100) aligns well with your activity load—primed for peak focus or higher-intensity training."
            tier == ReadinessTier.READY && activityRatio < 0.65 ->
                "Solid $driverLabel ($primaryComponent/100) ready for steady movement—aim for your daily step goal to sustain readiness."
            tier == ReadinessTier.READY ->
                "Healthy balance between $driverLabel and daily activity load—ready for normal training and focus."
            tier == ReadinessTier.BALANCED ->
                "Moderate readiness driven by $driverLabel ($primaryComponent/100)—pace intensity and protect tonight's wind-down."
            else ->
                "Low readiness across $driverLabel and recent sleep—keep activity light and prioritize earlier rest tonight."
        }
    }
}
