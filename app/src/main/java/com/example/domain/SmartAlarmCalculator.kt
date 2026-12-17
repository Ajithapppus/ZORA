package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.health.EnrichedDailySleepAnalysis
import kotlin.math.roundToInt

@Immutable
data class SmartAlarmRecommendation(
    val setAlarmMinutes: Long,
    val windowStartMinutes: Long,
    val windowEndMinutes: Long,
    val suggestedWakeMinutes: Long,
    val offsetMinutesBeforeAlarm: Long,
    val recoveryScore: Int?,
    val recoveryStatus: RecoveryStatus,
    val hasRecoveryData: Boolean,
    val setAlarmLabel: String,
    val windowStartLabel: String,
    val suggestedWakeLabel: String,
    val windowSpanLabel: String,
    val offsetLabel: String,
    val rationale: String,
    val enabled: Boolean = false
) {
    /**
     * Normalized position within the 30-minute window:
     * 0f = windowStart (-30m before set alarm), 1f = windowEnd (user's exact set alarm).
     */
    val progressFractionInWindow: Float
        get() = ((SmartAlarmCalculator.WAKE_WINDOW_MINUTES - offsetMinutesBeforeAlarm).toFloat() /
            SmartAlarmCalculator.WAKE_WINDOW_MINUTES.toFloat()).coerceIn(0f, 1f)
}

/**
 * Calculates an optimal wake-up time within a 30-minute window preceding the user's set alarm,
 * guided by their calculated daily recovery percentage, overnight HRV delta, and sleep duration.
 */
object SmartAlarmCalculator {

    const val WAKE_WINDOW_MINUTES: Long = 30L
    const val DEFAULT_SET_ALARM_MINUTES: Long = 7L * 60L // 7:00 AM
    private const val MINUTES_PER_DAY: Long = 1440L

    fun wrapMinuteOfDay(minutes: Long): Long =
        ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY

    fun statusForScore(score: Int): RecoveryStatus = when {
        score >= 85 -> RecoveryStatus.EXCELLENT
        score >= 70 -> RecoveryStatus.GOOD
        score >= 50 -> RecoveryStatus.MODERATE
        else -> RecoveryStatus.NEEDS_ATTENTION
    }

    fun calculateOptimalWakeTime(
        setAlarmMinutes: Long,
        recoveryScore: Int?,
        recoveryStatus: RecoveryStatus? = null,
        sleepGoalMinutes: Long = 480L,
        lastSleepMinutes: Long? = null,
        hrvDeltaPercent: Double? = null,
        restingHeartRateDeltaBpm: Double? = null,
        enabled: Boolean = false
    ): SmartAlarmRecommendation {
        val safeSetAlarm = wrapMinuteOfDay(setAlarmMinutes)
        val windowStart = wrapMinuteOfDay(safeSetAlarm - WAKE_WINDOW_MINUTES)
        val setAlarmLabel = SleepCalculator.formatMinutesOfDay(safeSetAlarm)
        val windowStartLabel = SleepCalculator.formatMinutesOfDay(windowStart)
        val windowSpanLabel = "$windowStartLabel – $setAlarmLabel"

        val hasMeasuredScore = recoveryScore != null && recoveryStatus != RecoveryStatus.INSUFFICIENT_DATA
        if (!hasMeasuredScore) {
            return SmartAlarmRecommendation(
                setAlarmMinutes = safeSetAlarm,
                windowStartMinutes = windowStart,
                windowEndMinutes = safeSetAlarm,
                suggestedWakeMinutes = safeSetAlarm,
                offsetMinutesBeforeAlarm = 0L,
                recoveryScore = null,
                recoveryStatus = RecoveryStatus.INSUFFICIENT_DATA,
                hasRecoveryData = false,
                setAlarmLabel = setAlarmLabel,
                windowStartLabel = windowStartLabel,
                suggestedWakeLabel = setAlarmLabel,
                windowSpanLabel = windowSpanLabel,
                offsetLabel = "At set alarm",
                rationale = "Sync sleep stages or HRV data to unlock a recovery-guided wake time inside your $windowSpanLabel window.",
                enabled = enabled
            )
        }

        val clampedScore = recoveryScore!!.coerceIn(0, 100)
        val effectiveStatus = recoveryStatus
            ?.takeIf { it != RecoveryStatus.INSUFFICIENT_DATA }
            ?: statusForScore(clampedScore)

        val safeGoal = sleepGoalMinutes.coerceIn(240L, 720L)
        val offset = when (effectiveStatus) {
            RecoveryStatus.EXCELLENT -> {
                val hrvBoost = when {
                    (hrvDeltaPercent ?: 0.0) >= 8.0 -> 4L
                    (hrvDeltaPercent ?: 0.0) >= 2.0 -> 2L
                    else -> 0L
                }
                val goalAdjust = when {
                    lastSleepMinutes != null && lastSleepMinutes >= (safeGoal * 0.95).roundToInt() -> 3L
                    lastSleepMinutes != null && lastSleepMinutes < (safeGoal * 0.80).roundToInt() -> -3L
                    else -> 0L
                }
                val rhrBoost = if ((restingHeartRateDeltaBpm ?: 0.0) <= -2.0) 1L else 0L
                (22L + hrvBoost + goalAdjust + rhrBoost).coerceIn(18L, WAKE_WINDOW_MINUTES)
            }
            RecoveryStatus.GOOD -> {
                val hrvBoost = when {
                    (hrvDeltaPercent ?: 0.0) >= 5.0 -> 2L
                    (hrvDeltaPercent ?: 0.0) <= -8.0 -> -2L
                    else -> 0L
                }
                val goalAdjust = when {
                    lastSleepMinutes != null && lastSleepMinutes >= safeGoal -> 2L
                    lastSleepMinutes != null && lastSleepMinutes < (safeGoal * 0.80).roundToInt() -> -2L
                    else -> 0L
                }
                (14L + hrvBoost + goalAdjust).coerceIn(10L, 20L)
            }
            RecoveryStatus.MODERATE -> {
                val goalAdjust = if (lastSleepMinutes != null && lastSleepMinutes < (safeGoal * 0.75).roundToInt()) {
                    -3L
                } else {
                    0L
                }
                val hrvAdjust = if ((hrvDeltaPercent ?: 0.0) >= 3.0) 2L else 0L
                (6L + goalAdjust + hrvAdjust).coerceIn(3L, 10L)
            }
            RecoveryStatus.NEEDS_ATTENTION,
            RecoveryStatus.INSUFFICIENT_DATA -> 0L
        }.coerceIn(0L, WAKE_WINDOW_MINUTES)

        val suggestedWake = wrapMinuteOfDay(safeSetAlarm - offset)
        val suggestedWakeLabel = SleepCalculator.formatMinutesOfDay(suggestedWake)
        val offsetLabel = if (offset > 0L) {
            "${offset}m early"
        } else {
            "Full rest • 0m early"
        }

        val rationale = buildRationale(
            recoveryScore = clampedScore,
            status = effectiveStatus,
            offsetMinutes = offset,
            suggestedWakeLabel = suggestedWakeLabel,
            setAlarmLabel = setAlarmLabel
        )

        return SmartAlarmRecommendation(
            setAlarmMinutes = safeSetAlarm,
            windowStartMinutes = windowStart,
            windowEndMinutes = safeSetAlarm,
            suggestedWakeMinutes = suggestedWake,
            offsetMinutesBeforeAlarm = offset,
            recoveryScore = clampedScore,
            recoveryStatus = effectiveStatus,
            hasRecoveryData = true,
            setAlarmLabel = setAlarmLabel,
            windowStartLabel = windowStartLabel,
            suggestedWakeLabel = suggestedWakeLabel,
            windowSpanLabel = windowSpanLabel,
            offsetLabel = offsetLabel,
            rationale = rationale,
            enabled = enabled
        )
    }

    /**
     * Resolves the best available recovery signal from Firestore recovery records, Health Connect
     * enrichment analysis, or direct stage/HRV calculation via [SleepScoreCalculator].
     */
    fun resolveFromUserData(
        setAlarmMinutes: Long,
        enabled: Boolean,
        profile: UserProfile?,
        latestSession: SleepSession?,
        latestRecovery: RecoveryRecord?,
        enrichmentAnalysis: EnrichedDailySleepAnalysis? = null
    ): SmartAlarmRecommendation {
        val sleepGoal = profile?.sleepGoalMinutes ?: 480L
        val lastSleepMin = latestSession?.actualSleepMinutes
            ?: latestSession?.totalRestMinutes
            ?: enrichmentAnalysis?.totalSleepMinutes

        val directCalculated = if (latestRecovery == null && enrichmentAnalysis == null && latestSession != null) {
            SleepScoreCalculator.calculateDailyRecoveryPercentage(
                session = latestSession,
                fallbackHrvRmssdMs = null,
                baselineHrvMs = profile?.baselineHrvMs,
                sleepGoalMinutes = sleepGoal,
                restingHeartRateBpm = null,
                baselineRestingHr = profile?.baselineRestingHr ?: 60.0
            ).takeIf { it.hasMeasuredData }
        } else {
            null
        }

        val resolvedScore: Int? = (enrichmentAnalysis?.recoveryPercentage ?: enrichmentAnalysis?.recoveryScore?.toInt())
            ?: latestRecovery?.recoveryScore?.toInt()?.takeIf {
                latestRecovery.recoveryStatus != RecoveryStatus.INSUFFICIENT_DATA.name
            }
            ?: directCalculated?.recoveryPercentage

        val resolvedStatus: RecoveryStatus? = enrichmentAnalysis?.recoveryStatus
            ?: latestRecovery?.let { RecoveryStatus.fromRaw(it.recoveryStatus) }
            ?: directCalculated?.recoveryStatus

        val hrvDeltaPct: Double? = enrichmentAnalysis?.hrvDeltaFromBaselinePercent
            ?: run {
                val hrv = latestRecovery?.hrvRmssdMs
                val baseline = profile?.baselineHrvMs ?: 48.0
                if (hrv != null && baseline > 0.0) ((hrv - baseline) / baseline) * 100.0 else null
            }

        val rhrDeltaBpm: Double? = (enrichmentAnalysis?.restingHeartRateBpm ?: latestRecovery?.restingHeartRateBpm)?.let { rhr ->
            val baselineRhr = profile?.baselineRestingHr ?: 60.0
            rhr - baselineRhr
        }

        return calculateOptimalWakeTime(
            setAlarmMinutes = setAlarmMinutes,
            recoveryScore = resolvedScore,
            recoveryStatus = resolvedStatus,
            sleepGoalMinutes = sleepGoal,
            lastSleepMinutes = lastSleepMin,
            hrvDeltaPercent = hrvDeltaPct,
            restingHeartRateDeltaBpm = rhrDeltaBpm,
            enabled = enabled
        )
    }

    private fun buildRationale(
        recoveryScore: Int,
        status: RecoveryStatus,
        offsetMinutes: Long,
        suggestedWakeLabel: String,
        setAlarmLabel: String
    ): String = when (status) {
        RecoveryStatus.EXCELLENT ->
            "$recoveryScore% recovery (${status.label}) — waking ${offsetMinutes}m early at $suggestedWakeLabel captures a light sleep phase before $setAlarmLabel."
        RecoveryStatus.GOOD ->
            "$recoveryScore% recovery (${status.label}) — a ${offsetMinutes}m early shift to $suggestedWakeLabel eases morning grogginess inside your 30m window."
        RecoveryStatus.MODERATE ->
            "$recoveryScore% recovery (${status.label}) — holding close at $suggestedWakeLabel (${offsetMinutes}m before $setAlarmLabel) protects late-morning REM sleep."
        RecoveryStatus.NEEDS_ATTENTION ->
            "$recoveryScore% recovery (${status.label}) — keeping your full $setAlarmLabel alarm maximizes restorative recovery time."
        RecoveryStatus.INSUFFICIENT_DATA ->
            "Alarm set for $setAlarmLabel while awaiting recovery sync."
    }
}
