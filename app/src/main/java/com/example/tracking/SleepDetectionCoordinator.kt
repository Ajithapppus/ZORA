package com.example.tracking

import android.app.KeyguardManager
import android.content.Context
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ConnectedDevice
import com.example.data.model.DetectionSource
import com.example.data.model.DeviceSource
import com.example.data.model.DeviceSyncStatus
import com.example.data.model.SessionStatus
import com.example.data.model.SleepAchievement
import com.example.data.model.SleepSession
import com.example.data.model.UserProfile
import com.example.data.remote.SomnaRepository
import com.example.domain.MotivationEngine
import com.example.domain.RecoveryCalculator
import com.example.domain.SleepCalculator
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectEnrichmentReport
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSleepEnrichmentService
import com.example.health.HealthConnectSleepReadResult
import com.example.health.HealthConnectSleepRepository
import com.example.notifications.SomnaNotificationManager
import com.example.worker.MorningSleepSummaryWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class DetectionSyncOutcome(
    val statusSummary: String,
    val detectedSessionId: String? = null,
    val morningReportGenerated: Boolean = false,
    val enrichmentReport: HealthConnectEnrichmentReport? = null
)

class SleepDetectionCoordinator(
    private val context: Context,
    private val repository: SomnaRepository,
    private val usageTracker: UsageInactivityTracker = UsageInactivityTracker(context),
    private val healthConnectManager: HealthConnectManager = HealthConnectManager(context),
    private val pendingStore: PendingSessionStore = PendingSessionStore(context),
    private val healthConnectSleepRepository: HealthConnectSleepRepository = healthConnectManager.sleepRepository,
    private val enrichmentService: HealthConnectSleepEnrichmentService =
        HealthConnectSleepEnrichmentService(context, healthConnectManager, repository)
) {

    suspend fun refreshHistoricalSleepAndHrvEnrichment(
        userId: String,
        profile: UserProfile?,
        phoneTodaySteps: Long? = null,
        lookbackDays: Long = HealthConnectSleepEnrichmentService.DEFAULT_LOOKBACK_DAYS
    ): HealthConnectEnrichmentReport = withContext(Dispatchers.IO) {
        val existingSessions = repository.getRecentSleepSessionsOnce(userId)
        val existingRecoveries = repository.getRecentRecoveryRecordsOnce(userId)
        enrichmentService.enrichDailySleepHistory(
            userId = userId,
            profile = profile,
            existingSessions = existingSessions,
            existingRecoveries = existingRecoveries,
            phoneTodaySteps = phoneTodaySteps,
            lookbackDays = lookbackDays
        )
    }

    suspend fun syncDeviceStatuses(userId: String) {
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val usageStatus = if (usageTracker.hasUsageAccessPermission()) {
                DeviceSyncStatus.CONNECTED
            } else {
                DeviceSyncStatus.PERMISSION_NEEDED
            }
            repository.upsertConnectedDevice(
                "phone_usage_stats",
                ConnectedDevice(
                    userId = userId,
                    deviceName = "Android Phone Activity Monitor",
                    platformSource = DeviceSource.PHONE_USAGE_STATS.name,
                    syncStatus = usageStatus.name,
                    lastSyncedAtMs = if (usageStatus == DeviceSyncStatus.CONNECTED) nowMs else null
                )
            )

            val hcAvailability = healthConnectManager.getAvailability()
            val hcStatus = when (hcAvailability) {
                HealthConnectAvailability.UNAVAILABLE -> DeviceSyncStatus.UNAVAILABLE
                HealthConnectAvailability.UPDATE_REQUIRED -> DeviceSyncStatus.PERMISSION_NEEDED
                HealthConnectAvailability.AVAILABLE -> {
                    if (healthConnectManager.hasAnySleepOrBiometricPermission()) {
                        DeviceSyncStatus.CONNECTED
                    } else {
                        DeviceSyncStatus.PERMISSION_NEEDED
                    }
                }
            }
            repository.upsertConnectedDevice(
                "android_health_connect",
                ConnectedDevice(
                    userId = userId,
                    deviceName = "Android Health Connect",
                    platformSource = DeviceSource.ANDROID_HEALTH_CONNECT.name,
                    syncStatus = hcStatus.name,
                    lastSyncedAtMs = if (hcStatus == DeviceSyncStatus.CONNECTED) nowMs else null
                )
            )
        }
    }

    suspend fun runAutomaticDetectionScan(
        profile: UserProfile?,
        notifyOnMorningReport: Boolean = false,
        phoneTodaySteps: Long? = null,
        sensorSample: SensorActivitySample? = null
    ): DetectionSyncOutcome = withContext(Dispatchers.IO) {
        val uid = Firebase.auth.currentUser?.uid
            ?: return@withContext DetectionSyncOutcome("Sign in required for cloud sync")

        val nowMs = sensorSample?.sampledAtMs ?: System.currentTimeMillis()
        val nightStart = profile?.nightWindowStartMinutes ?: UsageInactivityTracker.DEFAULT_NIGHT_START_MINUTES
        val nightEnd = profile?.nightWindowEndMinutes ?: UsageInactivityTracker.DEFAULT_NIGHT_END_MINUTES
        val goalMinutes = profile?.sleepGoalMinutes ?: 480L
        val preferredBedtime = profile?.preferredBedtimeMinutes ?: (22L * 60L + 45L)

        val isInteractive = when (sensorSample?.screenState) {
            ScreenStateKind.OFF -> false
            ScreenStateKind.LOCKSCREEN_PASSIVE, ScreenStateKind.UNLOCKED_ACTIVE -> true
            null -> usageTracker.isDeviceInteractiveNow()
        }
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isKeyguardLocked = when (sensorSample?.screenState) {
            ScreenStateKind.LOCKSCREEN_PASSIVE -> true
            ScreenStateKind.UNLOCKED_ACTIVE -> false
            else -> km?.isKeyguardLocked == true
        }
        val isUnlockedAndActive = isInteractive && !isKeyguardLocked
        val nowMinute = SleepCalculator.minutesFromMidnight(nowMs)
        val inOrNearNightWindow = UsageInactivityTracker.isMinuteInOrNearNightWindow(
            minuteOfDay = nowMinute,
            nightStartMinutes = nightStart,
            nightEndMinutes = nightEnd
        )
        val sensorIndicatesMotion = sensorSample?.isSensorStationary == false
        if ((!isInteractive || isKeyguardLocked) && inOrNearNightWindow && !sensorIndicatesMotion) {
            pendingStore.recordScreenOffIfUnset(nowMs)
        }

        val pending = pendingStore.getSnapshot()
        val minOffMinutes = pending.minScreenOffMinutes.coerceIn(30L, 360L)
        val minOffMs = minOffMinutes * 60_000L
        val thresholdLabel = if (minOffMinutes % 60L == 0L) "${minOffMinutes / 60L}h" else SleepCalculator.formatDuration(minOffMinutes)
        var recentSessions = repository.getRecentSleepSessionsOnce(uid)
        val recentRecoveries = repository.getRecentRecoveryRecordsOnce(uid)

        val initialLatestCompletedFromDb = recentSessions
            .filter { it.sessionStatus == SessionStatus.COMPLETED.name }
            .mapNotNull { it.effectiveWakeMs }
            .maxOrNull() ?: 0L
        val initialLatestCompletedEndMs = maxOf(pending.lastCompletedWakeMs, initialLatestCompletedFromDb)

        val hcBiometrics = healthConnectManager.readRecentBiometrics(lookbackHours = 36L)
        val rawLiveHcSleep = hcBiometrics?.sleepSummary
        val liveHcNeedsEnrichment = rawLiveHcSleep != null && recentSessions.any { existing ->
            existing.healthConnectRecordId == null &&
                abs(existing.effectiveStartMs - rawLiveHcSleep.startMs) <= 45L * 60_000L
        }
        val shouldDeferLiveHcWriteToCase2 = rawLiveHcSleep != null &&
            (rawLiveHcSleep.endMs > initialLatestCompletedEndMs + 5L * 60_000L || liveHcNeedsEnrichment)

        val enrichmentReport = enrichmentService.enrichDailySleepHistory(
            userId = uid,
            profile = profile,
            existingSessions = recentSessions,
            existingRecoveries = recentRecoveries,
            phoneTodaySteps = phoneTodaySteps,
            lookbackDays = HealthConnectSleepEnrichmentService.DEFAULT_LOOKBACK_DAYS,
            excludePersistenceRecordId = rawLiveHcSleep?.recordId?.takeIf { shouldDeferLiveHcWriteToCase2 },
            nowMs = nowMs
        )
        val hcHistoryResult = enrichmentReport.sleepReadResult
        if (enrichmentReport.enrichedSessionsCount > 0) {
            recentSessions = repository.getRecentSleepSessionsOnce(uid)
        }

        val latestCompletedFromDb = recentSessions
            .filter { it.sessionStatus == SessionStatus.COMPLETED.name }
            .mapNotNull { it.effectiveWakeMs }
            .maxOrNull() ?: 0L
        val latestCompletedEndMs = maxOf(pending.lastCompletedWakeMs, latestCompletedFromDb)

        val usageScan = usageTracker.scanNighttimeInactivity(
            nowMs = nowMs,
            nightStartMinutes = nightStart,
            nightEndMinutes = nightEnd,
            minStartBoundaryMs = latestCompletedEndMs,
            minOffDurationMs = minOffMs
        )

        val rawObservedOff = pending.observedScreenOffStartMs?.takeIf {
            it >= latestCompletedEndMs - 60_000L && it <= nowMs
        }
        val usageActivityInvalidatesObserved = rawObservedOff != null &&
            usageScan.hasUsagePermission &&
            usageScan.lastActivityAtMs != null &&
            usageScan.lastActivityAtMs > rawObservedOff + 2L * 60_000L &&
            pending.observedWakeAtMs == null
        var validObservedOff = rawObservedOff.takeUnless { usageActivityInvalidatesObserved }

        val sensorProbeDecision = sensorSample?.let { sample ->
            SleepSensorActivityMonitor.evaluateProbeTransition(
                sample = sample,
                inOrNearNightWindow = inOrNearNightWindow,
                monitoringEnabled = pending.monitoringEnabled,
                observedScreenOffStartMs = validObservedOff,
                nightStartMinutes = nightStart,
                nightEndMinutes = nightEnd,
                minOffDurationMs = minOffMs,
                consecutiveStillProbes = pending.consecutiveStillProbes
            )
        }
        if (sensorProbeDecision?.action == SleepProbeAction.PAUSE_OR_RESET_MOTION) {
            pendingStore.clearObservedScreenOffCandidate()
            validObservedOff = null
        }

        val rawHcSleep = rawLiveHcSleep
            ?: (hcHistoryResult as? HealthConnectSleepReadResult.Success)
                ?.sessions
                ?.firstOrNull()
                ?.summary
                ?.takeIf { it.endMs >= nowMs - 36L * 3600_000L }
        val hcNeedsEnrichment = rawHcSleep != null && recentSessions.any { existing ->
            existing.healthConnectRecordId == null &&
                abs(existing.effectiveStartMs - rawHcSleep.startMs) <= 45L * 60_000L
        }
        val isFreshHcSleep = rawHcSleep != null &&
            (rawHcSleep.endMs > latestCompletedEndMs + 5L * 60_000L || hcNeedsEnrichment)
        val hcSleep = rawHcSleep.takeIf { isFreshHcSleep }

        syncDeviceStatuses(uid)

        val effectiveSteps = when {
            hcBiometrics?.stepsCount != null && phoneTodaySteps != null ->
                maxOf(hcBiometrics.stepsCount, phoneTodaySteps)
            hcBiometrics?.stepsCount != null -> hcBiometrics.stepsCount
            phoneTodaySteps != null -> phoneTodaySteps
            else -> null
        }

        val observedOngoingEval = validObservedOff?.let {
            UsageInactivityTracker.evaluateNightControlWindow(
                screenOffStartMs = it,
                checkNowMs = nowMs,
                nightStartMinutes = nightStart,
                nightEndMinutes = nightEnd,
                minOffDurationMs = minOffMs
            )
        }

        // Case 1: Ongoing >= threshold post-10 PM screen-off inactivity while screen is off or only lockscreen-lit
        val ongoingStartMs = when {
            hcSleep != null -> null
            usageScan.isCurrentlyInactiveAtNight && usageScan.estimatedRestStartMs != null ->
                usageScan.estimatedRestStartMs
            !isUnlockedAndActive &&
                observedOngoingEval != null &&
                observedOngoingEval.reachedOffThreshold ->
                observedOngoingEval.effectiveNightStartMs ?: validObservedOff
            else -> null
        }

        if (ongoingStartMs != null) {
            val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(ongoingStartMs, null)
            val collidesWithDistinctSession = recentSessions.any {
                it.sessionDateKey == dateKey && abs(it.effectiveStartMs - ongoingStartMs) > 45L * 60_000L
            }
            val sessionId = if (collidesWithDistinctSession) {
                "session_${dateKey}_${ongoingStartMs / 60_000L}"
            } else {
                "session_$dateKey"
            }
            val elapsedMin = ((nowMs - ongoingStartMs) / 60000L).coerceIn(0L, 1440L)
            val status = if (elapsedMin >= 45L) SessionStatus.REST_ACTIVE else SessionStatus.POSSIBLE_REST
            val existingSameSession = recentSessions.firstOrNull { it.id == sessionId }
            val ongoingConfidence = when {
                sensorSample?.isSensorStationary == true &&
                    (sensorSample.accelerometerAvailable || sensorSample.stepCounterAvailable) &&
                    elapsedMin >= 120L -> ConfidenceLevel.HIGH
                sensorSample?.isSensorStationary == true -> ConfidenceLevel.MEDIUM
                else -> usageScan.confidenceLevel
            }

            pendingStore.savePendingState(
                pending.copy(
                    activeSessionId = sessionId,
                    sessionDateKey = dateKey,
                    lastActivityAtMs = usageScan.lastActivityAtMs ?: ongoingStartMs,
                    screenOffAtMs = usageScan.screenOffAtMs ?: ongoingStartMs,
                    estimatedRestStartMs = ongoingStartMs,
                    estimatedWakeMs = null,
                    observedScreenOffStartMs = validObservedOff ?: usageScan.screenOffAtMs ?: ongoingStartMs,
                    observedWakeAtMs = null,
                    detectionSource = if (usageScan.estimatedRestStartMs != null) {
                        usageScan.detectionSource.name
                    } else {
                        DetectionSource.PHONE_SCREEN_OFF.name
                    },
                    sessionStatus = status.name,
                    nightWindowStartMinutes = nightStart,
                    nightWindowEndMinutes = nightEnd,
                    lastScanTimestampMs = nowMs
                )
            )

            val consistency = SleepCalculator.computeConsistencyScore(ongoingStartMs, preferredBedtime, recentSessions)
            val score = SleepCalculator.computeSleepScore(
                durationMinutes = elapsedMin,
                goalMinutes = goalMinutes,
                consistencyScore = consistency,
                efficiencyPercent = null,
                deepMinutes = null,
                remMinutes = null,
                lightMinutes = null
            )

            val activeSession = SleepSession(
                userId = uid,
                sessionDateKey = dateKey,
                lastActivityAtMs = usageScan.lastActivityAtMs ?: ongoingStartMs,
                screenOffAtMs = usageScan.screenOffAtMs ?: ongoingStartMs,
                estimatedRestStartMs = ongoingStartMs,
                totalRestMinutes = elapsedMin,
                sleepScore = score,
                sleepConsistencyScore = consistency,
                detectionSource = if (usageScan.estimatedRestStartMs != null) {
                    usageScan.detectionSource.name
                } else {
                    DetectionSource.PHONE_SCREEN_OFF.name
                },
                confidenceLevel = ongoingConfidence.name,
                sessionStatus = status.name,
                notes = existingSameSession?.notes ?: sensorProbeDecision?.telemetryNote?.takeIf { it.isNotBlank() }
            )
            repository.saveSleepSession(sessionId, activeSession)
            return@withContext DetectionSyncOutcome(
                statusSummary = "Screen-off & sensor sleep tracking active since ${SleepCalculator.formatTimeOfDay(ongoingStartMs)} (${SleepCalculator.formatDuration(elapsedMin)}).",
                detectedSessionId = sessionId,
                enrichmentReport = enrichmentReport
            )
        }

        // Case 1B: WorkManager early potential sleep start (>= 15 min screen-off + stationary sensors)
        if (hcSleep == null &&
            sensorProbeDecision?.action == SleepProbeAction.LOG_POTENTIAL_SLEEP_START &&
            sensorProbeDecision.potentialStartMs != null
        ) {
            val potentialStartMs = sensorProbeDecision.potentialStartMs
            val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(potentialStartMs, null)
            val overlapsCompleted = recentSessions.any {
                it.sessionStatus == SessionStatus.COMPLETED.name &&
                    abs(it.effectiveStartMs - potentialStartMs) <= 45L * 60_000L
            }
            if (!overlapsCompleted) {
                val collidesWithDistinct = recentSessions.any {
                    it.sessionDateKey == dateKey && abs(it.effectiveStartMs - potentialStartMs) > 45L * 60_000L
                }
                val sessionId = if (collidesWithDistinct) {
                    "session_${dateKey}_${potentialStartMs / 60_000L}"
                } else {
                    "session_$dateKey"
                }
                val elapsedMin = ((nowMs - potentialStartMs) / 60_000L).coerceIn(1L, 1440L)
                val existingSame = recentSessions.firstOrNull { it.id == sessionId }
                val potentialSession = SleepSession(
                    userId = uid,
                    sessionDateKey = dateKey,
                    lastActivityAtMs = usageScan.lastActivityAtMs ?: potentialStartMs,
                    screenOffAtMs = potentialStartMs,
                    estimatedRestStartMs = potentialStartMs,
                    totalRestMinutes = elapsedMin,
                    sleepScore = 0L,
                    sleepConsistencyScore = SleepCalculator.computeConsistencyScore(potentialStartMs, preferredBedtime, recentSessions),
                    detectionSource = DetectionSource.PHONE_SCREEN_OFF.name,
                    confidenceLevel = sensorProbeDecision.confidenceLevel.name,
                    sessionStatus = SessionStatus.POSSIBLE_REST.name,
                    notes = existingSame?.notes ?: sensorProbeDecision.telemetryNote.takeIf { it.isNotBlank() }
                )
                repository.saveSleepSession(sessionId, potentialSession)
                pendingStore.savePendingState(
                    pending.copy(
                        activeSessionId = sessionId,
                        sessionDateKey = dateKey,
                        lastActivityAtMs = usageScan.lastActivityAtMs ?: potentialStartMs,
                        screenOffAtMs = potentialStartMs,
                        estimatedRestStartMs = potentialStartMs,
                        estimatedWakeMs = null,
                        observedScreenOffStartMs = validObservedOff ?: potentialStartMs,
                        observedWakeAtMs = null,
                        detectionSource = DetectionSource.PHONE_SCREEN_OFF.name,
                        sessionStatus = SessionStatus.POSSIBLE_REST.name,
                        nightWindowStartMinutes = nightStart,
                        nightWindowEndMinutes = nightEnd,
                        lastScanTimestampMs = nowMs
                    )
                )
                return@withContext DetectionSyncOutcome(
                    statusSummary = "Potential sleep onset logged at ${SleepCalculator.formatTimeOfDay(potentialStartMs)} (${SleepCalculator.formatDuration(elapsedMin)} stationary).",
                    detectedSessionId = sessionId,
                    enrichmentReport = enrichmentReport
                )
            }
        }

        // Case 2: Mobile unlocked/working again (or sustained morning sensor activity) after >= threshold post-10 PM screen-off -> Close & save report
        val sensorWakeDetected = sensorProbeDecision?.action == SleepProbeAction.LOG_POTENTIAL_SLEEP_END
        val observedWakeAnchorMs = pending.observedWakeAtMs ?: nowMs
        val observedClosedEval = validObservedOff?.takeIf {
            isUnlockedAndActive || pending.observedWakeAtMs != null || sensorWakeDetected
        }?.let { offMs ->
            UsageInactivityTracker.evaluateNightControlWindow(
                screenOffStartMs = offMs,
                checkNowMs = observedWakeAnchorMs,
                nightStartMinutes = nightStart,
                nightEndMinutes = nightEnd,
                minOffDurationMs = minOffMs
            )
        }
        val observedClosedStartMs = if (observedClosedEval?.reachedOffThreshold == true) {
            observedClosedEval.effectiveNightStartMs ?: validObservedOff
        } else {
            null
        }
        val observedClosedWakeMs = observedClosedStartMs?.let {
            observedWakeAnchorMs.coerceIn(it + 60_000L, nowMs)
        }

        val startMs = hcSleep?.startMs
            ?: usageScan.estimatedRestStartMs?.takeIf { usageScan.morningWakeMs != null }
            ?: observedClosedStartMs
        val wakeMs = hcSleep?.endMs
            ?: usageScan.morningWakeMs
            ?: observedClosedWakeMs

        if (startMs != null && wakeMs != null && wakeMs > startMs) {
            val restMinutes = ((wakeMs - startMs) / 60000L).coerceIn(1L, 1440L)
            val qualifies = hcSleep != null || restMinutes >= minOffMinutes
            if (qualifies) {
                val dateKey = SleepCalculator.sessionDateKeyForWakeOrStart(startMs, wakeMs)
                val existingSameWindow = recentSessions.firstOrNull {
                    abs(it.effectiveStartMs - startMs) <= 45L * 60_000L
                } ?: recentSessions.firstOrNull {
                    it.sessionDateKey == dateKey && it.sessionStatus != SessionStatus.COMPLETED.name
                }

                val sessionId = existingSameWindow?.id?.takeIf { it.isNotBlank() }
                    ?: if (recentSessions.none { it.sessionDateKey == dateKey }) {
                        "session_$dateKey"
                    } else {
                        "session_${dateKey}_${startMs / 60_000L}"
                    }

                // Preserve user-confirmed edits ONLY for the matching session window
                val effectiveStart = existingSameWindow?.confirmedRestStartMs ?: startMs
                val effectiveWake = existingSameWindow?.confirmedWakeMs ?: wakeMs
                val finalRestMinutes = ((effectiveWake - effectiveStart) / 60000L).coerceIn(1L, 1440L)

                val detectionSource = when {
                    hcSleep != null -> DetectionSource.HEALTH_CONNECT
                    existingSameWindow?.confirmedWakeMs != null -> DetectionSource.MANUAL_CONFIRMATION
                    usageScan.estimatedRestStartMs != null -> usageScan.detectionSource
                    else -> DetectionSource.PHONE_SCREEN_OFF
                }

                val confidence = when {
                    hcSleep != null -> ConfidenceLevel.HIGH
                    (usageScan.screenOffAtMs != null || observedClosedStartMs != null) && finalRestMinutes >= 240L -> ConfidenceLevel.HIGH
                    else -> ConfidenceLevel.MEDIUM
                }

                val consistency = SleepCalculator.computeConsistencyScore(
                    effectiveStart,
                    preferredBedtime,
                    recentSessions.filterNot { it.id == sessionId }
                )

                val durationForScore = hcSleep?.totalSleepMinutes ?: finalRestMinutes
                val sleepScore = SleepCalculator.computeSleepScore(
                    durationMinutes = durationForScore,
                    goalMinutes = goalMinutes,
                    consistencyScore = consistency,
                    efficiencyPercent = hcSleep?.efficiencyPercent,
                    deepMinutes = hcSleep?.deepMinutes,
                    remMinutes = hcSleep?.remMinutes,
                    lightMinutes = hcSleep?.lightMinutes
                )

                val session = SleepSession(
                    userId = uid,
                    sessionDateKey = dateKey,
                    lastActivityAtMs = usageScan.lastActivityAtMs ?: effectiveStart,
                    screenOffAtMs = usageScan.screenOffAtMs ?: observedClosedStartMs ?: existingSameWindow?.screenOffAtMs,
                    estimatedRestStartMs = startMs,
                    confirmedRestStartMs = existingSameWindow?.confirmedRestStartMs,
                    estimatedWakeMs = wakeMs,
                    confirmedWakeMs = existingSameWindow?.confirmedWakeMs,
                    totalRestMinutes = finalRestMinutes,
                    actualSleepMinutes = hcSleep?.totalSleepMinutes ?: existingSameWindow?.actualSleepMinutes,
                    sleepEfficiencyPercent = hcSleep?.efficiencyPercent ?: existingSameWindow?.sleepEfficiencyPercent,
                    deepMinutes = hcSleep?.deepMinutes ?: existingSameWindow?.deepMinutes,
                    remMinutes = hcSleep?.remMinutes ?: existingSameWindow?.remMinutes,
                    lightMinutes = hcSleep?.lightMinutes ?: existingSameWindow?.lightMinutes,
                    awakeMinutes = hcSleep?.awakeMinutes ?: existingSameWindow?.awakeMinutes,
                    sleepScore = sleepScore,
                    sleepConsistencyScore = consistency,
                    detectionSource = detectionSource.name,
                    confidenceLevel = confidence.name,
                    sessionStatus = SessionStatus.COMPLETED.name,
                    healthConnectRecordId = hcSleep?.recordId ?: existingSameWindow?.healthConnectRecordId,
                    notes = existingSameWindow?.notes ?: sensorProbeDecision?.telemetryNote?.takeIf { it.isNotBlank() }
                )

                repository.saveSleepSession(sessionId, session)

                // Compute and save daily recovery for this completed session (preferring overnight-matched HRV)
                val matchedAnalysis = enrichmentReport.analysisFor(sessionId, dateKey)
                val enrichedHrv = matchedAnalysis?.hrvRmssdMs ?: hcBiometrics?.hrvRmssdMs
                val enrichedRhr = matchedAnalysis?.restingHeartRateBpm ?: hcBiometrics?.restingHeartRateBpm
                val enrichedResp = matchedAnalysis?.respiratoryRateBrpm ?: hcBiometrics?.respiratoryRateBrpm
                val recovery = RecoveryCalculator.computeRecovery(
                    userId = uid,
                    dateKey = dateKey,
                    latestSession = session.copy(id = sessionId),
                    profile = profile?.copy(
                        baselineHrvMs = enrichmentReport.historicalHrvBaselineMs ?: profile.baselineHrvMs,
                        baselineRestingHr = enrichmentReport.historicalRestingHrBaseline ?: profile.baselineRestingHr
                    ),
                    hrvRmssdMs = enrichedHrv,
                    restingHeartRateBpm = enrichedRhr,
                    respiratoryRateBrpm = enrichedResp,
                    stepsCount = effectiveSteps
                )
                repository.saveRecoveryRecord("rec_$dateKey", recovery)

                // Update streak & achievements
                val goalMet = durationForScore >= (goalMinutes - 30L)
                val updatedStreak = computeGoalStreak(
                    recentSessions.filterNot { it.id == sessionId } + session.copy(id = sessionId),
                    goalMinutes
                )
                val currentBest = profile?.personalBestSleepMinutes ?: 0L
                val newBest = maxOf(currentBest, durationForScore)

                val profileUpdates = mutableMapOf<String, Any>(
                    "streakCount" to updatedStreak,
                    "personalBestSleepMinutes" to newBest,
                    "usageAccessEnabled" to usageTracker.hasUsageAccessPermission(),
                    "healthConnectEnabled" to (hcBiometrics != null)
                )
                hcBiometrics?.restingHeartRateBpm?.let { rhr ->
                    val blended = profile?.baselineRestingHr?.let { (it * 0.85) + (rhr * 0.15) } ?: rhr
                    profileUpdates["baselineRestingHr"] = blended.coerceIn(30.0, 180.0)
                }
                hcBiometrics?.hrvRmssdMs?.let { hrv ->
                    val blended = profile?.baselineHrvMs?.let { (it * 0.85) + (hrv * 0.15) } ?: hrv
                    profileUpdates["baselineHrvMs"] = blended.coerceIn(5.0, 300.0)
                }
                repository.updateProfileFields(profileUpdates)

                // Generate personalized motivation once per dateKey
                val recentMotIds = repository.getRecentMotivationIdsOnce(uid)
                val motivation = MotivationEngine.selectMorningMotivation(
                    userId = uid,
                    dateKey = dateKey,
                    session = session.copy(id = sessionId),
                    recovery = recovery,
                    streakCount = updatedStreak,
                    recentMessageIds = recentMotIds
                )
                repository.recordMotivationEntry("mot_$dateKey", motivation)

                unlockEarnedAchievements(
                    userId = uid,
                    dateKey = dateKey,
                    streak = updatedStreak,
                    durationMin = durationForScore,
                    previousBest = currentBest,
                    recoveryScore = recovery.recoveryScore,
                    goalMet = goalMet
                )

                // Atomically reset active session AND advance lastCompletedWakeMs so today's sleep is never shadowed
                pendingStore.markSessionCompletedAndReset(
                    completedWakeMs = effectiveWake,
                    nowMs = nowMs
                )

                if (notifyOnMorningReport && (profile?.morningReportNotifEnabled != false)) {
                    SomnaNotificationManager.showMorningReportNotification(
                        context = context,
                        sleepScore = sleepScore,
                        durationLabel = SleepCalculator.formatDuration(durationForScore),
                        motivationText = motivation.messageText
                    )
                    MorningSleepSummaryWorker.markNotifiedForDate(
                        context = context,
                        dateKey = SleepCalculator.dateKeyForEpoch(nowMs)
                    )
                }

                val recScoreText = recovery.recoveryScore?.let { " • Recovery $it/100" } ?: ""
                return@withContext DetectionSyncOutcome(
                    statusSummary = "Sleep closed (${SleepCalculator.formatTimeOfDay(effectiveStart)} → ${SleepCalculator.formatTimeOfDay(effectiveWake)}): ${SleepCalculator.formatDuration(durationForScore)}$recScoreText",
                    detectedSessionId = sessionId,
                    morningReportGenerated = true,
                    enrichmentReport = enrichmentReport
                )
            }
        }

        // Case 3: Update today's recovery ONLY when fresh biometrics/steps exist with a recent (<= 30h) session
        val todayKey = SleepCalculator.dateKeyForEpoch(nowMs)
        val hasFreshBiometrics = hcBiometrics != null &&
            (hcBiometrics.hrvRmssdMs != null || hcBiometrics.restingHeartRateBpm != null)
        val hasSteps = effectiveSteps != null && effectiveSteps > 0L
        val latestRecentSession = recentSessions.firstOrNull()?.takeIf { session ->
            val anchor = session.effectiveWakeMs ?: session.effectiveStartMs
            (nowMs - anchor) <= 30L * 3600L * 1000L
        }
        if ((hasFreshBiometrics || hasSteps) && (hasFreshBiometrics || latestRecentSession != null)) {
            val recovery = RecoveryCalculator.computeRecovery(
                userId = uid,
                dateKey = todayKey,
                latestSession = latestRecentSession,
                profile = profile,
                hrvRmssdMs = hcBiometrics?.hrvRmssdMs,
                restingHeartRateBpm = hcBiometrics?.restingHeartRateBpm,
                respiratoryRateBrpm = hcBiometrics?.respiratoryRateBrpm,
                stepsCount = effectiveSteps
            )
            repository.saveRecoveryRecord("rec_$todayKey", recovery)
        }

        // Keep pendingStore clean — keep observedScreenOffStartMs while screen is off or only lockscreen-lit
        val keepObservedOff = if (!isUnlockedAndActive && inOrNearNightWindow) {
            validObservedOff ?: nowMs
        } else {
            null
        }
        pendingStore.savePendingState(
            pending.copy(
                activeSessionId = "",
                sessionDateKey = "",
                lastActivityAtMs = usageScan.lastActivityAtMs ?: if (isUnlockedAndActive) nowMs else pending.lastActivityAtMs,
                screenOffAtMs = if (!isUnlockedAndActive && inOrNearNightWindow) (usageScan.screenOffAtMs ?: keepObservedOff) else null,
                estimatedRestStartMs = 0L,
                estimatedWakeMs = null,
                observedScreenOffStartMs = keepObservedOff,
                observedWakeAtMs = null,
                lastCompletedWakeMs = latestCompletedEndMs,
                nightWindowStartMinutes = nightStart,
                nightWindowEndMinutes = nightEnd,
                sessionStatus = SessionStatus.WAITING_ACTIVITY.name,
                lastScanTimestampMs = nowMs
            )
        )

        val nightStartLabel = SleepCalculator.formatMinutesOfDay(nightStart)
        val summary = if (!usageScan.hasUsagePermission) {
            "Night Sleep Scanner ready ($nightStartLabel+ • $thresholdLabel screen-off threshold)."
        } else {
            "Night Sleep Control active ($nightStartLabel+): tracks ${thresholdLabel}+ screen-off until mobile wakes."
        }
        return@withContext DetectionSyncOutcome(
            statusSummary = summary,
            enrichmentReport = enrichmentReport
        )
    }

    private fun computeGoalStreak(sessions: List<SleepSession>, goalMinutes: Long): Long {
        val sorted = sessions.sortedByDescending { it.sessionDateKey }
        var streak = 0L
        for (s in sorted) {
            val dur = s.actualSleepMinutes ?: s.totalRestMinutes
            if (dur >= (goalMinutes - 30L)) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    private suspend fun unlockEarnedAchievements(
        userId: String,
        dateKey: String,
        streak: Long,
        durationMin: Long,
        previousBest: Long,
        recoveryScore: Long?,
        goalMet: Boolean
    ) {
        repository.unlockAchievement(
            "ach_first_night",
            SleepAchievement(
                userId = userId,
                achievementKey = "FIRST_NIGHT",
                title = "First Night Logged",
                description = "Completed your first automatic ZORA rest report.",
                unlockedDateKey = dateKey
            )
        )
        if (goalMet && streak >= 3L) {
            repository.unlockAchievement(
                "ach_streak_3",
                SleepAchievement(
                    userId = userId,
                    achievementKey = "STREAK_3",
                    title = "3-Night Consistency",
                    description = "Met your sleep duration goal for 3 consecutive nights.",
                    unlockedDateKey = dateKey
                )
            )
        }
        if (goalMet && streak >= 5L) {
            repository.unlockAchievement(
                "ach_streak_5",
                SleepAchievement(
                    userId = userId,
                    achievementKey = "STREAK_5",
                    title = "5-Night Sleep Streak",
                    description = "Congratulations! 5 consecutive nights meeting your sleep goal.",
                    unlockedDateKey = dateKey
                )
            )
        }
        if (durationMin > previousBest && previousBest > 0L) {
            repository.unlockAchievement(
                "ach_personal_best_$dateKey",
                SleepAchievement(
                    userId = userId,
                    achievementKey = "PERSONAL_BEST",
                    title = "New Personal Best",
                    description = "Achieved ${SleepCalculator.formatDuration(durationMin)} of rest!",
                    unlockedDateKey = dateKey
                )
            )
        }
        if (recoveryScore != null && recoveryScore >= 85L) {
            repository.unlockAchievement(
                "ach_recovery_85",
                SleepAchievement(
                    userId = userId,
                    achievementKey = "RECOVERY_85",
                    title = "Peak Recovery",
                    description = "Reached an Excellent Recovery Score of $recoveryScore/100.",
                    unlockedDateKey = dateKey
                )
            )
        }
    }
}
