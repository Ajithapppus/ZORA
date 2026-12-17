package com.example.domain

import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.health.HealthConnectSleepStage
import com.example.health.HrvSample
import kotlin.math.roundToInt

object RecoveryCalculator {

    private const val CALCULATION_VERSION = "v1.1"

    fun computeRecovery(
        userId: String,
        dateKey: String,
        latestSession: SleepSession?,
        profile: UserProfile?,
        hrvRmssdMs: Double?,
        restingHeartRateBpm: Double?,
        respiratoryRateBrpm: Double?,
        stepsCount: Long?,
        stages: List<HealthConnectSleepStage> = emptyList(),
        hrvSamples: List<HrvSample> = emptyList()
    ): RecoveryRecord {
        val hasSleep = latestSession != null && latestSession.totalRestMinutes >= 60L
        val hasStages = stages.isNotEmpty() || latestSession?.hasMeasuredSleepStages == true
        val effectiveHrv = hrvSamples
            .filter { it.rmssdMillis in 5.0..300.0 }
            .takeIf { it.isNotEmpty() }
            ?.let { samples -> (samples.map { it.rmssdMillis }.average() * 10.0).roundToInt() / 10.0 }
            ?: hrvRmssdMs
        val hasBiometrics = effectiveHrv != null || restingHeartRateBpm != null

        if (!hasSleep && !hasBiometrics && !hasStages) {
            return RecoveryRecord(
                userId = userId,
                measurementDateKey = dateKey,
                sleepSessionId = latestSession?.id?.takeIf { it.isNotBlank() },
                recoveryScore = null,
                recoveryStatus = RecoveryStatus.INSUFFICIENT_DATA.name,
                restingHeartRateBpm = restingHeartRateBpm,
                hrvRmssdMs = effectiveHrv,
                respiratoryRateBrpm = respiratoryRateBrpm,
                stepsCount = stepsCount,
                calculationVersion = CALCULATION_VERSION,
                recommendationText = "Complete at least one night of rest tracking or sync Health Connect biometrics to unlock your personalized recovery score."
            )
        }

        // Prefer SleepScoreCalculator when Health Connect sleep stages or HRV readings exist
        if (hasStages || hrvSamples.isNotEmpty() || effectiveHrv != null) {
            val hcRecovery = SleepScoreCalculator.calculateDailyRecoveryPercentage(
                DailyRecoveryFromHealthConnectInput(
                    stages = stages,
                    hrvSamples = hrvSamples,
                    fallbackHrvRmssdMs = effectiveHrv,
                    baselineHrvMs = profile?.baselineHrvMs,
                    deepMinutes = latestSession?.deepMinutes,
                    remMinutes = latestSession?.remMinutes,
                    lightMinutes = latestSession?.lightMinutes,
                    awakeMinutes = latestSession?.awakeMinutes,
                    totalSleepMinutes = latestSession?.actualSleepMinutes
                        ?: latestSession?.totalRestMinutes?.takeIf { it >= 60L },
                    efficiencyPercent = latestSession?.sleepEfficiencyPercent,
                    sleepGoalMinutes = profile?.sleepGoalMinutes ?: 480L,
                    restingHeartRateBpm = restingHeartRateBpm,
                    baselineRestingHr = profile?.baselineRestingHr ?: 60.0
                )
            )
            if (hcRecovery.hasMeasuredData) {
                val activityModifier = when {
                    stepsCount == null || stepsCount <= 0L -> 0
                    stepsCount in 4000L..14000L -> 2
                    stepsCount > 16000L -> -3
                    else -> 0
                }
                val finalScore = (hcRecovery.recoveryPercentage + activityModifier).coerceIn(0, 100).toLong()
                val finalStatus = when {
                    finalScore >= 85L -> RecoveryStatus.EXCELLENT
                    finalScore >= 70L -> RecoveryStatus.GOOD
                    finalScore >= 50L -> RecoveryStatus.MODERATE
                    else -> RecoveryStatus.NEEDS_ATTENTION
                }
                return RecoveryRecord(
                    userId = userId,
                    measurementDateKey = dateKey,
                    sleepSessionId = latestSession?.id?.takeIf { it.isNotBlank() },
                    recoveryScore = finalScore,
                    recoveryStatus = finalStatus.name,
                    restingHeartRateBpm = restingHeartRateBpm,
                    hrvRmssdMs = hcRecovery.overnightHrvRmssdMs ?: effectiveHrv,
                    respiratoryRateBrpm = respiratoryRateBrpm,
                    stepsCount = stepsCount,
                    calculationVersion = CALCULATION_VERSION,
                    recommendationText = hcRecovery.summaryInsight
                )
            }
        }

        var weightedSum = 0.0
        var totalWeight = 0.0

        if (latestSession != null && latestSession.totalRestMinutes >= 60L) {
            val effectiveDuration = latestSession.actualSleepMinutes ?: latestSession.totalRestMinutes
            val goal = (profile?.sleepGoalMinutes ?: 480L).coerceIn(240L, 720L)
            val durationScore = SleepScoreCalculator.calculateDurationScore(effectiveDuration, goal)
            weightedSum += durationScore * 0.45
            totalWeight += 0.45

            weightedSum += latestSession.sleepScore.toDouble() * 0.30
            totalWeight += 0.30

            weightedSum += latestSession.sleepConsistencyScore.toDouble() * 0.08
            totalWeight += 0.08
        }

        if (effectiveHrv != null) {
            val baselineHrv = profile?.baselineHrvMs ?: 48.0
            val hrvRatio = (effectiveHrv / baselineHrv).coerceIn(0.4, 1.5)
            val hrvScore = (50.0 + (hrvRatio - 0.8) * 95.0).coerceIn(15.0, 100.0)
            weightedSum += hrvScore * 0.22
            totalWeight += 0.22
        }

        if (restingHeartRateBpm != null) {
            val baselineRhr = profile?.baselineRestingHr ?: 60.0
            // Lower resting HR relative to personal baseline indicates stronger recovery
            val rhrDelta = baselineRhr - restingHeartRateBpm
            val rhrScore = (78.0 + rhrDelta * 4.5).coerceIn(20.0, 100.0)
            weightedSum += rhrScore * 0.15
            totalWeight += 0.15
        }

        if (stepsCount != null && stepsCount > 0L) {
            // Balanced daytime movement supports recovery; morning low steps should not pull down overnight sleep recovery
            val activityScore = when {
                stepsCount in 4000L..14000L -> 92.0
                stepsCount < 4000L -> 84.0
                else -> 76.0
            }
            weightedSum += activityScore * 0.05
            totalWeight += 0.05
        }

        val score = if (totalWeight > 0.0) {
            (weightedSum / totalWeight).roundToInt().toLong().coerceIn(0L, 100L)
        } else {
            null
        }

        val status = when {
            score == null -> RecoveryStatus.INSUFFICIENT_DATA
            score >= 85L -> RecoveryStatus.EXCELLENT
            score >= 70L -> RecoveryStatus.GOOD
            score >= 50L -> RecoveryStatus.MODERATE
            else -> RecoveryStatus.NEEDS_ATTENTION
        }

        val advice = when (status) {
            RecoveryStatus.EXCELLENT ->
                "Your recovery looks great! You're primed for focused work or higher-intensity training today."
            RecoveryStatus.GOOD ->
                "You're doing well! Maintain your steady hydration and evening wind-down routine."
            RecoveryStatus.MODERATE ->
                "Take a balanced approach today. Schedule light movement and aim for an earlier wind-down tonight."
            RecoveryStatus.NEEDS_ATTENTION ->
                "Your body may need additional rest. Prioritize recovery, keep intensity light, and avoid pushing too hard."
            RecoveryStatus.INSUFFICIENT_DATA ->
                "Not enough data yet. Sync Health Connect or complete tonight's rest session."
        }

        return RecoveryRecord(
            userId = userId,
            measurementDateKey = dateKey,
            sleepSessionId = latestSession?.id?.takeIf { it.isNotBlank() },
            recoveryScore = score,
            recoveryStatus = status.name,
            restingHeartRateBpm = restingHeartRateBpm,
            hrvRmssdMs = effectiveHrv,
            respiratoryRateBrpm = respiratoryRateBrpm,
            stepsCount = stepsCount,
            calculationVersion = CALCULATION_VERSION,
            recommendationText = advice
        )
    }
}
