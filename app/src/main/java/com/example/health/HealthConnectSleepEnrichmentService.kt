package com.example.health

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.model.ConfidenceLevel
import com.example.data.model.DetectionSource
import com.example.data.model.RecoveryRecord
import com.example.data.model.RecoveryStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.data.remote.SomnaRepository
import com.example.domain.DailyRecoveryFromHealthConnectInput
import com.example.domain.RecoveryCalculator
import com.example.domain.SleepCalculator
import com.example.domain.SleepScoreCalculator
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Enriched per-night summary combining Health Connect sleep stages (Deep, REM, Light, Awake)
 * with overnight/morning Heart Rate Variability (HRV RMSSD) and recovery baselines.
 */
@Immutable
data class EnrichedDailySleepAnalysis(
    val dateKey: String,
    val sessionId: String,
    val sleepStartMs: Long,
    val sleepEndMs: Long,
    val totalSleepMinutes: Long,
    val deepMinutes: Long?,
    val remMinutes: Long?,
    val lightMinutes: Long?,
    val awakeMinutes: Long?,
    val efficiencyPercent: Long?,
    val stages: List<HealthConnectSleepStage> = emptyList(),
    val hrvRmssdMs: Double?,
    val hrvSampleCount: Int,
    val hrvDeltaFromBaselinePercent: Double?,
    val restingHeartRateBpm: Double?,
    val respiratoryRateBrpm: Double?,
    val sleepScore: Long,
    val recoveryScore: Long?,
    val recoveryPercentage: Int? = recoveryScore?.toInt(),
    val hrvComponentScore: Int? = null,
    val sleepStagesComponentScore: Int? = null,
    val restorativeSleepPercent: Int? = null,
    val recoveryStatus: RecoveryStatus,
    val sourceAppLabel: String,
    val analysisSummary: String
) {
    val hasGranularStages: Boolean
        get() = (deepMinutes ?: 0L) + (remMinutes ?: 0L) + (lightMinutes ?: 0L) > 0L

    val deepPercent: Int?
        get() = deepMinutes?.takeIf { totalSleepMinutes > 0L }?.let {
            ((it.toDouble() / totalSleepMinutes.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }

    val remPercent: Int?
        get() = remMinutes?.takeIf { totalSleepMinutes > 0L }?.let {
            ((it.toDouble() / totalSleepMinutes.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }
}

/**
 * Aggregate report returned after pulling historical Health Connect sleep sessions,
 * sleep stages, and HRV records to enrich Firestore and UI daily analysis.
 */
@Immutable
data class HealthConnectEnrichmentReport(
    val syncedAtMs: Long = 0L,
    val lookbackDays: Long = HealthConnectSleepEnrichmentService.DEFAULT_LOOKBACK_DAYS,
    val sleepReadResult: HealthConnectSleepReadResult =
        HealthConnectSleepReadResult.Unavailable(HealthConnectAvailability.UNAVAILABLE),
    val hasSleepPermission: Boolean = false,
    val hasHrvPermission: Boolean = false,
    val retrievedSleepSessionsCount: Int = 0,
    val retrievedStageSegmentsCount: Int = 0,
    val retrievedHrvSamplesCount: Int = 0,
    val historicalHrvBaselineMs: Double? = null,
    val historicalRestingHrBaseline: Double? = null,
    val enrichedSessionsCount: Int = 0,
    val enrichedRecoveryCount: Int = 0,
    val sourceApps: List<String> = emptyList(),
    val dailyAnalyses: List<EnrichedDailySleepAnalysis> = emptyList()
) {
    fun analysisFor(sessionId: String?, dateKey: String?): EnrichedDailySleepAnalysis? {
        if (!sessionId.isNullOrBlank()) {
            dailyAnalyses.firstOrNull { it.sessionId == sessionId }?.let { return it }
        }
        if (!dateKey.isNullOrBlank()) {
            dailyAnalyses.firstOrNull { it.dateKey == dateKey }?.let { return it }
        }
        return null
    }
}

/**
 * Service that retrieves historical Health Connect sleep stages (`SleepSessionRecord`) and
 * Heart Rate Variability (`HeartRateVariabilityRmssdRecord`) plus resting HR/respiratory rate
 * to enrich daily sleep sessions, recovery scores, and baseline metrics in Firestore.
 */
class HealthConnectSleepEnrichmentService(
    private val context: Context,
    private val healthConnectManager: HealthConnectManager = HealthConnectManager(context),
    private val repository: SomnaRepository
) {

    suspend fun enrichDailySleepHistory(
        userId: String,
        profile: UserProfile?,
        existingSessions: List<SleepSession>,
        existingRecoveries: List<RecoveryRecord>,
        phoneTodaySteps: Long? = null,
        lookbackDays: Long = DEFAULT_LOOKBACK_DAYS,
        excludePersistenceRecordId: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): HealthConnectEnrichmentReport {
        val safeDays = lookbackDays.coerceIn(1L, MAX_LOOKBACK_DAYS)
        val startMs = nowMs - safeDays * 24L * 3600_000L

        val sleepResult = healthConnectManager.sleepRepository.readSleepSessionsBetween(
            startTimeMs = startMs,
            endTimeMs = nowMs
        )
        val biometricsBatch = healthConnectManager.readHistoricalBiometricsBatch(
            startTimeMs = startMs,
            endTimeMs = nowMs,
            includeRhrAndResp = true
        )

        val hcSessions = (sleepResult as? HealthConnectSleepReadResult.Success)?.sessions.orEmpty()
        val hasSleepPerm = sleepResult is HealthConnectSleepReadResult.Success ||
            healthConnectManager.sleepRepository.hasSleepReadPermission()

        val computedHrvBaseline = computeHrvBaselineMs(biometricsBatch.hrvSamples)
        val effectiveHrvBaseline = computedHrvBaseline ?: profile?.baselineHrvMs
        val computedRhrBaseline = computeRestingHrBaseline(biometricsBatch.restingHrSamples)
        val effectiveRhrBaseline = computedRhrBaseline ?: profile?.baselineRestingHr

        val profileWithBaseline = profile?.copy(
            baselineHrvMs = effectiveHrvBaseline,
            baselineRestingHr = effectiveRhrBaseline
        )

        val mutableSessions = existingSessions.toMutableList()
        val recoveriesByDate = existingRecoveries.associateBy { it.measurementDateKey }.toMutableMap()
        val analyses = mutableListOf<EnrichedDailySleepAnalysis>()
        val coveredDateKeys = mutableSetOf<String>()
        val coveredSessionIds = mutableSetOf<String>()

        var enrichedSessionsCount = 0
        var enrichedRecoveryCount = 0

        val goalMinutes = profile?.sleepGoalMinutes ?: 480L
        val preferredBedtime = profile?.preferredBedtimeMinutes ?: (22L * 60L + 45L)
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)

        // 1. Enrich nights where Health Connect has a SleepSessionRecord (with stages if available)
        for (hcSession in hcSessions) {
            val hcSummary = hcSession.summary
            val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(hcSummary.startMs, hcSummary.endMs)
            val matched = mutableSessions.firstOrNull { existing ->
                (hcSummary.recordId.isNotBlank() && existing.healthConnectRecordId == hcSummary.recordId) ||
                    abs(existing.effectiveStartMs - hcSummary.startMs) <= SESSION_MATCH_TOLERANCE_MS
            }
            val sessionId = matched?.id?.takeIf { it.isNotBlank() }
                ?: if (mutableSessions.none { it.sessionDateKey == dateKey }) {
                    "session_$dateKey"
                } else {
                    "session_${dateKey}_${hcSummary.startMs / 60_000L}"
                }

            val skipPersistenceForLiveTurn = excludePersistenceRecordId != null &&
                hcSummary.recordId == excludePersistenceRecordId

            val restMinutes = ((hcSummary.endMs - hcSummary.startMs) / 60_000L).coerceIn(1L, 1440L)
            val consistency = SleepCalculator.computeConsistencyScore(
                hcSummary.startMs,
                preferredBedtime,
                mutableSessions.filterNot { it.id == sessionId }
            )
            val recomputedScore = SleepCalculator.computeSleepScore(
                durationMinutes = hcSummary.totalSleepMinutes,
                goalMinutes = goalMinutes,
                consistencyScore = consistency,
                efficiencyPercent = hcSummary.efficiencyPercent,
                deepMinutes = hcSummary.deepMinutes,
                remMinutes = hcSummary.remMinutes,
                lightMinutes = hcSummary.lightMinutes
            )

            val matchedHrv = matchHrvForSleepWindow(
                windowStartMs = hcSummary.startMs,
                windowEndMs = hcSummary.endMs,
                dateKey = dateKey,
                hrvSamples = biometricsBatch.hrvSamples
            )
            val nightHrvAvg = matchedHrv.takeIf { it.isNotEmpty() }
                ?.map { it.rmssdMillis }
                ?.average()
                ?.let { (it * 10.0).roundToInt() / 10.0 }

            val matchedRhr = matchRestingHrForSleepWindow(
                windowStartMs = hcSummary.startMs,
                windowEndMs = hcSummary.endMs,
                dateKey = dateKey,
                samples = biometricsBatch.restingHrSamples
            )
            val matchedResp = matchRespiratoryRateForSleepWindow(
                windowStartMs = hcSummary.startMs,
                windowEndMs = hcSummary.endMs,
                dateKey = dateKey,
                samples = biometricsBatch.respiratoryRateSamples
            )

            val needsSessionSave = matched == null ||
                matched.healthConnectRecordId != hcSummary.recordId ||
                matched.actualSleepMinutes != hcSummary.totalSleepMinutes ||
                matched.deepMinutes != hcSummary.deepMinutes ||
                matched.remMinutes != hcSummary.remMinutes ||
                matched.lightMinutes != hcSummary.lightMinutes ||
                matched.awakeMinutes != hcSummary.awakeMinutes ||
                matched.sleepEfficiencyPercent != hcSummary.efficiencyPercent ||
                matched.sleepScore != recomputedScore

            val enrichedSession = SleepSession(
                id = sessionId,
                userId = userId,
                sessionDateKey = dateKey,
                lastActivityAtMs = matched?.lastActivityAtMs ?: hcSummary.startMs,
                screenOffAtMs = matched?.screenOffAtMs,
                estimatedRestStartMs = hcSummary.startMs,
                confirmedRestStartMs = matched?.confirmedRestStartMs,
                estimatedWakeMs = hcSummary.endMs,
                confirmedWakeMs = matched?.confirmedWakeMs,
                totalRestMinutes = restMinutes,
                actualSleepMinutes = hcSummary.totalSleepMinutes,
                sleepEfficiencyPercent = hcSummary.efficiencyPercent,
                deepMinutes = hcSummary.deepMinutes,
                remMinutes = hcSummary.remMinutes,
                lightMinutes = hcSummary.lightMinutes,
                awakeMinutes = hcSummary.awakeMinutes,
                sleepScore = recomputedScore,
                sleepConsistencyScore = consistency,
                detectionSource = DetectionSource.HEALTH_CONNECT.name,
                confidenceLevel = ConfidenceLevel.HIGH.name,
                sessionStatus = SessionStatus.COMPLETED.name,
                healthConnectRecordId = hcSummary.recordId,
                notes = matched?.notes
            )

            if (!skipPersistenceForLiveTurn && needsSessionSave && userId.isNotBlank()) {
                if (repository.saveSleepSession(sessionId, enrichedSession).isSuccess) {
                    mutableSessions.removeAll { it.id == sessionId }
                    mutableSessions.add(enrichedSession)
                    enrichedSessionsCount++
                }
            }

            val existingRec = recoveriesByDate[dateKey]
            val effectiveRhr = matchedRhr ?: existingRec?.restingHeartRateBpm
            val effectiveHrv = nightHrvAvg ?: existingRec?.hrvRmssdMs
            val effectiveResp = matchedResp ?: existingRec?.respiratoryRateBrpm
            val effectiveSteps = existingRec?.stepsCount ?: if (dateKey == todayKey) phoneTodaySteps else null

            val computedRecovery = RecoveryCalculator.computeRecovery(
                userId = userId,
                dateKey = dateKey,
                latestSession = enrichedSession,
                profile = profileWithBaseline,
                hrvRmssdMs = effectiveHrv,
                restingHeartRateBpm = effectiveRhr,
                respiratoryRateBrpm = effectiveResp,
                stepsCount = effectiveSteps,
                stages = hcSession.stages,
                hrvSamples = matchedHrv
            )

            val needsRecoverySave = !skipPersistenceForLiveTurn && (
                existingRec == null ||
                    existingRec.sleepSessionId != sessionId ||
                    (nightHrvAvg != null && existingRec.hrvRmssdMs != nightHrvAvg) ||
                    (matchedRhr != null && existingRec.restingHeartRateBpm != matchedRhr) ||
                    (matchedResp != null && existingRec.respiratoryRateBrpm != matchedResp) ||
                    existingRec.recoveryScore != computedRecovery.recoveryScore
                )

            if (needsRecoverySave && userId.isNotBlank()) {
                if (repository.saveRecoveryRecord("rec_$dateKey", computedRecovery).isSuccess) {
                    recoveriesByDate[dateKey] = computedRecovery.copy(id = "rec_$dateKey")
                    enrichedRecoveryCount++
                }
            }

            coveredDateKeys.add(dateKey)
            coveredSessionIds.add(sessionId)

            analyses.add(
                buildEnrichedAnalysis(
                    dateKey = dateKey,
                    sessionId = sessionId,
                    sleepStartMs = enrichedSession.effectiveStartMs,
                    sleepEndMs = enrichedSession.effectiveWakeMs ?: hcSummary.endMs,
                    totalSleepMinutes = hcSummary.totalSleepMinutes,
                    deepMinutes = hcSummary.deepMinutes,
                    remMinutes = hcSummary.remMinutes,
                    lightMinutes = hcSummary.lightMinutes,
                    awakeMinutes = hcSummary.awakeMinutes,
                    efficiencyPercent = hcSummary.efficiencyPercent,
                    stages = hcSession.stages,
                    hrvSamples = matchedHrv,
                    fallbackHrvMs = existingRec?.hrvRmssdMs,
                    historicalHrvBaselineMs = effectiveHrvBaseline,
                    restingHeartRateBpm = effectiveRhr,
                    respiratoryRateBrpm = effectiveResp,
                    sleepScore = recomputedScore,
                    recoveryScore = computedRecovery.recoveryScore,
                    recoveryStatus = RecoveryStatus.fromRaw(computedRecovery.recoveryStatus),
                    sourceAppLabel = hcSession.sourceAppLabel
                )
            )
        }

        // 2. Also enrich phone-detected or manual sessions within lookback window that lack a HC sleep record
        for (existing in existingSessions) {
            if (existing.id in coveredSessionIds || existing.sessionDateKey in coveredDateKeys) continue
            if (existing.effectiveStartMs < startMs) continue
            val endMs = existing.effectiveWakeMs
                ?: (existing.effectiveStartMs + existing.totalRestMinutes.coerceAtLeast(60L) * 60_000L)
            val dateKey = existing.sessionDateKey.ifBlank {
                SleepCalculator.sessionDateKeyForWakeOrStart(existing.effectiveStartMs, existing.effectiveWakeMs)
            }
            val matchedHrv = matchHrvForSleepWindow(
                windowStartMs = existing.effectiveStartMs,
                windowEndMs = endMs,
                dateKey = dateKey,
                hrvSamples = biometricsBatch.hrvSamples
            )
            val matchedRhr = matchRestingHrForSleepWindow(
                windowStartMs = existing.effectiveStartMs,
                windowEndMs = endMs,
                dateKey = dateKey,
                samples = biometricsBatch.restingHrSamples
            )
            val matchedResp = matchRespiratoryRateForSleepWindow(
                windowStartMs = existing.effectiveStartMs,
                windowEndMs = endMs,
                dateKey = dateKey,
                samples = biometricsBatch.respiratoryRateSamples
            )

            val existingRec = recoveriesByDate[dateKey]
            val nightHrvAvg = matchedHrv.takeIf { it.isNotEmpty() }
                ?.map { it.rmssdMillis }
                ?.average()
                ?.let { (it * 10.0).roundToInt() / 10.0 }
            val effectiveHrv = nightHrvAvg ?: existingRec?.hrvRmssdMs
            val effectiveRhr = matchedRhr ?: existingRec?.restingHeartRateBpm
            val effectiveResp = matchedResp ?: existingRec?.respiratoryRateBrpm

            if (matchedHrv.isEmpty() && matchedRhr == null && matchedResp == null && existingRec?.hrvRmssdMs == null) {
                continue
            }

            val effectiveSteps = existingRec?.stepsCount ?: if (dateKey == todayKey) phoneTodaySteps else null
            val computedRecovery = RecoveryCalculator.computeRecovery(
                userId = userId,
                dateKey = dateKey,
                latestSession = existing,
                profile = profileWithBaseline,
                hrvRmssdMs = effectiveHrv,
                restingHeartRateBpm = effectiveRhr,
                respiratoryRateBrpm = effectiveResp,
                stepsCount = effectiveSteps,
                stages = emptyList(),
                hrvSamples = matchedHrv
            )

            val needsRecSave = (nightHrvAvg != null && existingRec?.hrvRmssdMs != nightHrvAvg) ||
                (matchedRhr != null && existingRec?.restingHeartRateBpm != matchedRhr) ||
                (matchedResp != null && existingRec?.respiratoryRateBrpm != matchedResp)

            if (needsRecSave && userId.isNotBlank()) {
                if (repository.saveRecoveryRecord("rec_$dateKey", computedRecovery).isSuccess) {
                    recoveriesByDate[dateKey] = computedRecovery.copy(id = "rec_$dateKey")
                    enrichedRecoveryCount++
                }
            }

            analyses.add(
                buildEnrichedAnalysis(
                    dateKey = dateKey,
                    sessionId = existing.id.ifBlank { "session_$dateKey" },
                    sleepStartMs = existing.effectiveStartMs,
                    sleepEndMs = endMs,
                    totalSleepMinutes = existing.actualSleepMinutes ?: existing.totalRestMinutes,
                    deepMinutes = existing.deepMinutes,
                    remMinutes = existing.remMinutes,
                    lightMinutes = existing.lightMinutes,
                    awakeMinutes = existing.awakeMinutes,
                    efficiencyPercent = existing.sleepEfficiencyPercent,
                    stages = emptyList(),
                    hrvSamples = matchedHrv,
                    fallbackHrvMs = existingRec?.hrvRmssdMs,
                    historicalHrvBaselineMs = effectiveHrvBaseline,
                    restingHeartRateBpm = effectiveRhr,
                    respiratoryRateBrpm = effectiveResp,
                    sleepScore = existing.sleepScore,
                    recoveryScore = computedRecovery.recoveryScore,
                    recoveryStatus = RecoveryStatus.fromRaw(computedRecovery.recoveryStatus),
                    sourceAppLabel = DetectionSource.fromRaw(existing.detectionSource).label
                )
            )
        }

        // 3. Persist updated biometric baselines in UserProfile if measured from Health Connect
        if (userId.isNotBlank() && (computedHrvBaseline != null || computedRhrBaseline != null || hasSleepPerm)) {
            val profileUpdates = mutableMapOf<String, Any>()
            if (hasSleepPerm || biometricsBatch.hasHrvPermission) {
                profileUpdates["healthConnectEnabled"] = true
            }
            computedHrvBaseline?.let { baseline ->
                if (profile?.baselineHrvMs == null || abs(profile.baselineHrvMs - baseline) >= 0.5) {
                    profileUpdates["baselineHrvMs"] = baseline.coerceIn(5.0, 300.0)
                }
            }
            computedRhrBaseline?.let { baselineRhr ->
                if (profile?.baselineRestingHr == null || abs(profile.baselineRestingHr - baselineRhr) >= 0.5) {
                    profileUpdates["baselineRestingHr"] = baselineRhr.coerceIn(30.0, 180.0)
                }
            }
            if (profileUpdates.isNotEmpty()) {
                repository.updateProfileFields(profileUpdates)
            }
        }

        val sortedAnalyses = analyses.sortedByDescending { it.sleepEndMs }
        val totalStageSegments = hcSessions.sumOf { it.stages.size }
        val sourceApps = (hcSessions.map { it.sourceAppLabel } +
            biometricsBatch.hrvSamples.map { HealthConnectSleepRepository.friendlySourceLabel(it.sourcePackageName) })
            .filter { it.isNotBlank() }
            .distinct()

        return HealthConnectEnrichmentReport(
            syncedAtMs = nowMs,
            lookbackDays = safeDays,
            sleepReadResult = sleepResult,
            hasSleepPermission = hasSleepPerm,
            hasHrvPermission = biometricsBatch.hasHrvPermission,
            retrievedSleepSessionsCount = hcSessions.size,
            retrievedStageSegmentsCount = totalStageSegments,
            retrievedHrvSamplesCount = biometricsBatch.hrvSamples.size,
            historicalHrvBaselineMs = effectiveHrvBaseline,
            historicalRestingHrBaseline = effectiveRhrBaseline,
            enrichedSessionsCount = enrichedSessionsCount,
            enrichedRecoveryCount = enrichedRecoveryCount,
            sourceApps = sourceApps,
            dailyAnalyses = sortedAnalyses
        )
    }

    companion object {
        const val DEFAULT_LOOKBACK_DAYS = 14L
        const val MAX_LOOKBACK_DAYS = 30L
        private const val SESSION_MATCH_TOLERANCE_MS = 90L * 60_000L
        private const val HRV_PRE_SLEEP_PAD_MS = 30L * 60_000L
        private const val HRV_POST_WAKE_PAD_MS = 2L * 3600_000L
        private const val RHR_POST_WAKE_PAD_MS = 4L * 3600_000L

        fun computeHrvBaselineMs(samples: List<HrvSample>): Double? {
            val valid = samples.map { it.rmssdMillis }.filter { it in 5.0..300.0 }
            if (valid.isEmpty()) return null
            val avg = valid.average()
            return ((avg * 10.0).roundToInt() / 10.0).coerceIn(5.0, 300.0)
        }

        fun computeRestingHrBaseline(samples: List<RestingHrSample>): Double? {
            val valid = samples.map { it.beatsPerMinute }.filter { it in 30.0..180.0 }
            if (valid.isEmpty()) return null
            val avg = valid.average()
            return ((avg * 10.0).roundToInt() / 10.0).coerceIn(30.0, 180.0)
        }

        /**
         * Matches HRV RMSSD records for a night's sleep window:
         * 1. Prefers samples recorded inside `[windowStartMs - 30m, windowEndMs + 2h]` (overnight + morning reading).
         * 2. Falls back to any samples recorded on the same [dateKey] if no tight overnight timestamps exist.
         */
        fun matchHrvForSleepWindow(
            windowStartMs: Long,
            windowEndMs: Long,
            dateKey: String,
            hrvSamples: List<HrvSample>
        ): List<HrvSample> {
            if (hrvSamples.isEmpty()) return emptyList()
            val rangeStart = windowStartMs - HRV_PRE_SLEEP_PAD_MS
            val rangeEnd = maxOf(windowEndMs, windowStartMs) + HRV_POST_WAKE_PAD_MS
            val inSleepWindow = hrvSamples.filter { it.timestampMs in rangeStart..rangeEnd }
            if (inSleepWindow.isNotEmpty()) return inSleepWindow.sortedBy { it.timestampMs }
            if (dateKey.isBlank()) return emptyList()
            return hrvSamples.filter { SleepCalculator.dateKeyForEpoch(it.timestampMs) == dateKey }
                .sortedBy { it.timestampMs }
        }

        fun matchRestingHrForSleepWindow(
            windowStartMs: Long,
            windowEndMs: Long,
            dateKey: String,
            samples: List<RestingHrSample>
        ): Double? {
            if (samples.isEmpty()) return null
            val rangeStart = windowStartMs - HRV_PRE_SLEEP_PAD_MS
            val rangeEnd = maxOf(windowEndMs, windowStartMs) + RHR_POST_WAKE_PAD_MS
            val inWindow = samples.filter { it.timestampMs in rangeStart..rangeEnd }
            val picked = inWindow.ifEmpty {
                samples.filter { SleepCalculator.dateKeyForEpoch(it.timestampMs) == dateKey }
            }
            if (picked.isEmpty()) return null
            val avg = picked.map { it.beatsPerMinute }.average()
            return ((avg * 10.0).roundToInt() / 10.0).coerceIn(30.0, 180.0)
        }

        fun matchRespiratoryRateForSleepWindow(
            windowStartMs: Long,
            windowEndMs: Long,
            dateKey: String,
            samples: List<RespiratoryRateSample>
        ): Double? {
            if (samples.isEmpty()) return null
            val rangeStart = windowStartMs - HRV_PRE_SLEEP_PAD_MS
            val rangeEnd = maxOf(windowEndMs, windowStartMs) + HRV_POST_WAKE_PAD_MS
            val inWindow = samples.filter { it.timestampMs in rangeStart..rangeEnd }
            val picked = inWindow.ifEmpty {
                samples.filter { SleepCalculator.dateKeyForEpoch(it.timestampMs) == dateKey }
            }
            if (picked.isEmpty()) return null
            val avg = picked.map { it.breathsPerMinute }.average()
            return ((avg * 10.0).roundToInt() / 10.0).coerceIn(5.0, 60.0)
        }

        fun buildEnrichedAnalysis(
            dateKey: String,
            sessionId: String,
            sleepStartMs: Long,
            sleepEndMs: Long,
            totalSleepMinutes: Long,
            deepMinutes: Long?,
            remMinutes: Long?,
            lightMinutes: Long?,
            awakeMinutes: Long?,
            efficiencyPercent: Long?,
            stages: List<HealthConnectSleepStage>,
            hrvSamples: List<HrvSample>,
            fallbackHrvMs: Double? = null,
            historicalHrvBaselineMs: Double? = null,
            restingHeartRateBpm: Double? = null,
            respiratoryRateBrpm: Double? = null,
            sleepScore: Long,
            recoveryScore: Long?,
            recoveryStatus: RecoveryStatus,
            sourceAppLabel: String
        ): EnrichedDailySleepAnalysis {
            val recoveryCalcResult = SleepScoreCalculator.calculateDailyRecoveryPercentage(
                DailyRecoveryFromHealthConnectInput(
                    stages = stages,
                    hrvSamples = hrvSamples,
                    fallbackHrvRmssdMs = fallbackHrvMs,
                    baselineHrvMs = historicalHrvBaselineMs,
                    deepMinutes = deepMinutes,
                    remMinutes = remMinutes,
                    lightMinutes = lightMinutes,
                    awakeMinutes = awakeMinutes,
                    totalSleepMinutes = totalSleepMinutes,
                    efficiencyPercent = efficiencyPercent,
                    restingHeartRateBpm = restingHeartRateBpm
                )
            )
            val measuredHrvMs = recoveryCalcResult.overnightHrvRmssdMs
            val deltaPercent = recoveryCalcResult.hrvDeltaFromBaselinePercent
            val effectiveRecoveryPct = recoveryScore?.toInt()
                ?: if (recoveryCalcResult.hasMeasuredData) recoveryCalcResult.recoveryPercentage else null

            val hasStages = (deepMinutes ?: 0L) + (remMinutes ?: 0L) + (lightMinutes ?: 0L) > 0L
            val summaryParts = mutableListOf<String>()
            if (effectiveRecoveryPct != null) {
                summaryParts.add("Daily recovery ${effectiveRecoveryPct}% (${recoveryCalcResult.recoveryStatus.label}).")
            }
            if (hasStages && totalSleepMinutes > 0L) {
                val deepPct = (((deepMinutes ?: 0L).toDouble() / totalSleepMinutes) * 100.0).roundToInt()
                val remPct = (((remMinutes ?: 0L).toDouble() / totalSleepMinutes) * 100.0).roundToInt()
                summaryParts.add(
                    "Recorded ${SleepCalculator.formatDuration(deepMinutes ?: 0L)} Deep ($deepPct%) and ${SleepCalculator.formatDuration(remMinutes ?: 0L)} REM ($remPct%)."
                )
            }
            if (measuredHrvMs != null) {
                val deltaText = when {
                    deltaPercent == null -> ""
                    deltaPercent >= 5.0 -> " (+${deltaPercent.roundToInt()}% above your baseline — strong parasympathetic recovery)"
                    deltaPercent <= -5.0 -> " (${deltaPercent.roundToInt()}% vs baseline — favor lighter strain today)"
                    else -> " (near your personal baseline)"
                }
                summaryParts.add("Overnight HRV averaged ${measuredHrvMs.roundToInt()} ms RMSSD$deltaText.")
            } else if (!hasStages) {
                summaryParts.add("No Health Connect sleep stages or HRV records found for this night yet.")
            } else {
                summaryParts.add("Sleep stages synced; enable HRV tracking on your wearable to include HRV recovery insights.")
            }

            return EnrichedDailySleepAnalysis(
                dateKey = dateKey,
                sessionId = sessionId,
                sleepStartMs = sleepStartMs,
                sleepEndMs = sleepEndMs,
                totalSleepMinutes = totalSleepMinutes,
                deepMinutes = deepMinutes,
                remMinutes = remMinutes,
                lightMinutes = lightMinutes,
                awakeMinutes = awakeMinutes,
                efficiencyPercent = efficiencyPercent,
                stages = stages,
                hrvRmssdMs = measuredHrvMs,
                hrvSampleCount = hrvSamples.size,
                hrvDeltaFromBaselinePercent = deltaPercent,
                restingHeartRateBpm = restingHeartRateBpm,
                respiratoryRateBrpm = respiratoryRateBrpm,
                sleepScore = sleepScore,
                recoveryScore = effectiveRecoveryPct?.toLong(),
                recoveryPercentage = effectiveRecoveryPct,
                hrvComponentScore = recoveryCalcResult.hrvComponentScore,
                sleepStagesComponentScore = recoveryCalcResult.sleepStagesComponentScore,
                restorativeSleepPercent = recoveryCalcResult.restorativeSleepPercent,
                recoveryStatus = if (recoveryStatus == RecoveryStatus.INSUFFICIENT_DATA && recoveryCalcResult.hasMeasuredData) {
                    recoveryCalcResult.recoveryStatus
                } else {
                    recoveryStatus
                },
                sourceAppLabel = sourceAppLabel,
                analysisSummary = summaryParts.joinToString(" ")
            )
        }
    }
}
