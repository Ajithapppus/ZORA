package com.example.tracking

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.example.data.model.ConfidenceLevel
import com.example.data.model.DetectionSource
import com.example.domain.SleepCalculator

data class InactivityScanResult(
    val hasUsagePermission: Boolean,
    val lastActivityAtMs: Long?,
    val screenOffAtMs: Long?,
    val estimatedRestStartMs: Long?,
    val morningWakeMs: Long?,
    val detectionSource: DetectionSource,
    val confidenceLevel: ConfidenceLevel,
    val isCurrentlyInactiveAtNight: Boolean
)

data class NightSleepControlEvaluation(
    val isInNightWindowNow: Boolean,
    val isInOrNearNightWindow: Boolean,
    val nightOverlapMs: Long,
    val effectiveNightStartMs: Long?,
    val reachedOffThreshold: Boolean,
    val remainingMsToThreshold: Long
)

class UsageInactivityTracker(private val context: Context) {

    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isDeviceInteractiveNow(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isInteractive
    }

    fun openUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Checks if an epoch timestamp falls inside the user's nighttime window (e.g. 20:00 -> 11:00).
     */
    fun isInNighttimeWindow(
        epochMs: Long,
        nightStartMinutes: Long,
        nightEndMinutes: Long
    ): Boolean {
        val minOfDay = SleepCalculator.minutesFromMidnight(epochMs)
        return if (nightStartMinutes > nightEndMinutes) {
            minOfDay >= nightStartMinutes || minOfDay <= nightEndMinutes
        } else {
            minOfDay in nightStartMinutes..nightEndMinutes
        }
    }

    /**
     * Scans Android UsageEvents for screen-off (>= minOffDurationMs, default 1 hour) through mobile wake-up / active usage.
     * Respects [minStartBoundaryMs] so previously completed sessions are never re-detected.
     */
    fun scanNighttimeInactivity(
        nowMs: Long = System.currentTimeMillis(),
        nightStartMinutes: Long = DEFAULT_NIGHT_START_MINUTES,
        nightEndMinutes: Long = DEFAULT_NIGHT_END_MINUTES,
        minStartBoundaryMs: Long = 0L,
        minOffDurationMs: Long = MIN_SCREEN_OFF_SLEEP_MS
    ): InactivityScanResult {
        if (!hasUsageAccessPermission()) {
            return InactivityScanResult(
                hasUsagePermission = false,
                lastActivityAtMs = null,
                screenOffAtMs = null,
                estimatedRestStartMs = null,
                morningWakeMs = null,
                detectionSource = DetectionSource.PHONE_USAGE_EVENTS,
                confidenceLevel = ConfidenceLevel.LOW,
                isCurrentlyInactiveAtNight = false
            )
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return InactivityScanResult(
                hasUsagePermission = false,
                lastActivityAtMs = null,
                screenOffAtMs = null,
                estimatedRestStartMs = null,
                morningWakeMs = null,
                detectionSource = DetectionSource.PHONE_USAGE_EVENTS,
                confidenceLevel = ConfidenceLevel.LOW,
                isCurrentlyInactiveAtNight = false
            )

        val defaultLookback = nowMs - 36L * 3600L * 1000L
        val lookbackStartMs = if (minStartBoundaryMs > 0L) {
            maxOf(defaultLookback, minStartBoundaryMs - 5L * 60L * 1000L)
        } else {
            defaultLookback
        }
        val events = usageStatsManager.queryEvents(lookbackStartMs, nowMs)
        val event = UsageEvents.Event()
        val signals = mutableListOf<Signal>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val t = event.eventType
            @Suppress("DEPRECATION")
            val kind = when {
                t == UsageEvents.Event.SCREEN_NON_INTERACTIVE -> SignalKind.SCREEN_OFF
                t == UsageEvents.Event.SCREEN_INTERACTIVE -> SignalKind.SCREEN_PASSIVE_ON
                t == UsageEvents.Event.ACTIVITY_RESUMED ||
                    t == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    t == UsageEvents.Event.KEYGUARD_HIDDEN -> SignalKind.USER_ACTIVE
                else -> null
            }
            if (kind != null) {
                signals.add(Signal(event.timeStamp, kind))
            }
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isUnlockedAndInteractive = isDeviceInteractiveNow() && km?.isKeyguardLocked != true

        return analyzeSignals(
            signals = signals,
            nowMs = nowMs,
            minStartBoundaryMs = minStartBoundaryMs,
            isDeviceCurrentlyInteractive = isUnlockedAndInteractive,
            nightStartMinutes = nightStartMinutes,
            nightEndMinutes = nightEndMinutes,
            requireNightWindow = true,
            minOffDurationMs = minOffDurationMs
        )
    }

    internal enum class SignalKind {
        SCREEN_OFF,
        SCREEN_PASSIVE_ON,
        USER_ACTIVE
    }

    internal data class Signal(val timeMs: Long, val kind: SignalKind)

    companion object {
        const val DEFAULT_NIGHT_START_MINUTES = 22L * 60L // 10:00 PM
        const val DEFAULT_NIGHT_END_MINUTES = 11L * 60L   // 11:00 AM
        const val MIN_SCREEN_OFF_SLEEP_MINUTES = 60L      // 1 hour
        const val MIN_SCREEN_OFF_SLEEP_MS = MIN_SCREEN_OFF_SLEEP_MINUTES * 60L * 1000L

        fun isMinuteInNightWindow(
            minuteOfDay: Long,
            nightStartMinutes: Long = DEFAULT_NIGHT_START_MINUTES,
            nightEndMinutes: Long = DEFAULT_NIGHT_END_MINUTES
        ): Boolean {
            val norm = ((minuteOfDay % 1440L) + 1440L) % 1440L
            return if (nightStartMinutes > nightEndMinutes) {
                norm >= nightStartMinutes || norm <= nightEndMinutes
            } else {
                norm in nightStartMinutes..nightEndMinutes
            }
        }

        fun isMinuteInOrNearNightWindow(
            minuteOfDay: Long,
            nightStartMinutes: Long = DEFAULT_NIGHT_START_MINUTES,
            nightEndMinutes: Long = DEFAULT_NIGHT_END_MINUTES,
            leadMinutes: Long = 60L
        ): Boolean {
            val adjustedStart = ((nightStartMinutes - leadMinutes) % 1440L + 1440L) % 1440L
            return isMinuteInNightWindow(minuteOfDay, adjustedStart, nightEndMinutes)
        }

        /**
         * Analyzes how much of [screenOffStartMs, checkNowMs] falls inside the post-10 PM
         * nighttime control window and whether >= minOffDurationMs (default 1 hour) elapsed.
         */
        fun evaluateNightControlWindow(
            screenOffStartMs: Long,
            checkNowMs: Long,
            nightStartMinutes: Long = DEFAULT_NIGHT_START_MINUTES,
            nightEndMinutes: Long = DEFAULT_NIGHT_END_MINUTES,
            minOffDurationMs: Long = MIN_SCREEN_OFF_SLEEP_MS
        ): NightSleepControlEvaluation {
            val checkMin = SleepCalculator.minutesFromMidnight(checkNowMs)
            val inNightNow = isMinuteInNightWindow(checkMin, nightStartMinutes, nightEndMinutes)
            val inOrNearNight = isMinuteInOrNearNightWindow(checkMin, nightStartMinutes, nightEndMinutes)

            if (checkNowMs <= screenOffStartMs) {
                return NightSleepControlEvaluation(
                    isInNightWindowNow = inNightNow,
                    isInOrNearNightWindow = inOrNearNight,
                    nightOverlapMs = 0L,
                    effectiveNightStartMs = null,
                    reachedOffThreshold = false,
                    remainingMsToThreshold = minOffDurationMs
                )
            }

            // Cap evaluation scan to at most 24 hours so clock-aligned minute scanning stays O(1)
            val clampedStartMs = maxOf(screenOffStartMs, checkNowMs - 24L * 3600L * 1000L)
            var overlapMs = 0L
            var effectiveStartMs: Long? = null
            var cursor = clampedStartMs
            while (cursor < checkNowMs) {
                val stepEnd = minOf(cursor + 60_000L, checkNowMs)
                val midMin = SleepCalculator.minutesFromMidnight((cursor + stepEnd) / 2L)
                if (isMinuteInNightWindow(midMin, nightStartMinutes, nightEndMinutes)) {
                    if (effectiveStartMs == null) {
                        effectiveStartMs = cursor
                    }
                    overlapMs += (stepEnd - cursor)
                }
                cursor = stepEnd
            }

            return NightSleepControlEvaluation(
                isInNightWindowNow = inNightNow,
                isInOrNearNightWindow = inOrNearNight,
                nightOverlapMs = overlapMs,
                effectiveNightStartMs = effectiveStartMs,
                reachedOffThreshold = overlapMs >= minOffDurationMs,
                remainingMsToThreshold = (minOffDurationMs - overlapMs).coerceAtLeast(0L)
            )
        }

        private fun isWakeOrActiveSignal(kind: SignalKind): Boolean {
            return kind == SignalKind.SCREEN_PASSIVE_ON || kind == SignalKind.USER_ACTIVE
        }

        private fun isExplicitUserWorkingSignal(kind: SignalKind): Boolean {
            return kind == SignalKind.USER_ACTIVE
        }

        internal fun analyzeSignals(
            signals: List<Signal>,
            nowMs: Long,
            minStartBoundaryMs: Long = 0L,
            isDeviceCurrentlyInteractive: Boolean = true,
            nightStartMinutes: Long = DEFAULT_NIGHT_START_MINUTES,
            nightEndMinutes: Long = DEFAULT_NIGHT_END_MINUTES,
            requireNightWindow: Boolean = false,
            minOffDurationMs: Long = MIN_SCREEN_OFF_SLEEP_MS
        ): InactivityScanResult {
            val sortedSignals = signals
                .filter { it.timeMs <= nowMs + 60_000L }
                .sortedBy { it.timeMs }

            if (sortedSignals.isEmpty()) {
                return InactivityScanResult(
                    hasUsagePermission = true,
                    lastActivityAtMs = null,
                    screenOffAtMs = null,
                    estimatedRestStartMs = null,
                    morningWakeMs = null,
                    detectionSource = DetectionSource.PHONE_USAGE_EVENTS,
                    confidenceLevel = ConfidenceLevel.LOW,
                    isCurrentlyInactiveAtNight = false
                )
            }

            // Collapse passive lockscreen screen glows (e.g. notifications without unlock/app resume)
            // when they return to SCREEN_OFF without any explicit USER_ACTIVE event.
            val filteredSignals = mutableListOf<Signal>()
            var i = 0
            while (i < sortedSignals.size) {
                val current = sortedSignals[i]
                if (i > 0) {
                    var burstEndIdx = i
                    while (burstEndIdx + 1 < sortedSignals.size &&
                        sortedSignals[burstEndIdx + 1].timeMs - current.timeMs <= 15L * 60L * 1000L &&
                        !isExplicitUserWorkingSignal(sortedSignals[burstEndIdx + 1].kind) &&
                        sortedSignals[burstEndIdx].kind != SignalKind.SCREEN_OFF
                    ) {
                        burstEndIdx++
                    }
                    val burstSlice = sortedSignals.subList(i, burstEndIdx + 1)
                    val hadExplicitUnlockOrApp = burstSlice.any { isExplicitUserWorkingSignal(it.kind) }
                    val burstDuration = sortedSignals[burstEndIdx].timeMs - current.timeMs
                    val prevWasScreenOff = filteredSignals.lastOrNull()?.kind == SignalKind.SCREEN_OFF
                    val startsWithPassiveOn = current.kind == SignalKind.SCREEN_PASSIVE_ON
                    val endsWithScreenOff = sortedSignals[burstEndIdx].kind == SignalKind.SCREEN_OFF
                    val atEndOfStreamLocked = burstEndIdx == sortedSignals.lastIndex &&
                        !isDeviceCurrentlyInteractive &&
                        (nowMs - current.timeMs) <= 15L * 60L * 1000L
                    if (prevWasScreenOff &&
                        startsWithPassiveOn &&
                        !hadExplicitUnlockOrApp &&
                        (endsWithScreenOff || atEndOfStreamLocked) &&
                        burstDuration <= 15L * 60L * 1000L
                    ) {
                        i = burstEndIdx + 1
                        continue
                    }
                }
                filteredSignals.add(current)
                i++
            }

            val workingSignals = if (filteredSignals.isNotEmpty()) filteredSignals else sortedSignals

            val lastExplicitUserEvent = workingSignals.lastOrNull { isExplicitUserWorkingSignal(it.kind) }
            val lastScreenOffEvent = workingSignals.lastOrNull { it.kind == SignalKind.SCREEN_OFF }

            // Look for the MOST RECENT completed >= minOffDurationMs screen-off / inactivity gap after minStartBoundaryMs.
            var selectedStartIdx = -1
            var selectedStartMs = 0L
            var selectedGapMs = 0L
            var selectedWakeMs: Long? = null

            for (idx in 0 until workingSignals.size - 1) {
                val s1 = workingSignals[idx]
                val s2 = workingSignals[idx + 1]
                // Never re-pick a session that started/ended inside an already completed window
                if (minStartBoundaryMs > 0L && s1.timeMs < minStartBoundaryMs - 60_000L) continue
                if (minStartBoundaryMs > 0L && s2.timeMs <= minStartBoundaryMs + 60_000L) continue

                val gap = s2.timeMs - s1.timeMs
                val startsWithOff = s1.kind == SignalKind.SCREEN_OFF
                val endsWithWorking = isWakeOrActiveSignal(s2.kind)

                if (gap >= minOffDurationMs && (startsWithOff || endsWithWorking)) {
                    if (requireNightWindow) {
                        val eval = evaluateNightControlWindow(
                            screenOffStartMs = s1.timeMs,
                            checkNowMs = s2.timeMs,
                            nightStartMinutes = nightStartMinutes,
                            nightEndMinutes = nightEndMinutes,
                            minOffDurationMs = minOffDurationMs
                        )
                        if (!eval.reachedOffThreshold) continue
                        selectedStartIdx = idx
                        selectedStartMs = eval.effectiveNightStartMs ?: s1.timeMs
                        selectedGapMs = eval.nightOverlapMs
                        selectedWakeMs = s2.timeMs
                    } else {
                        selectedStartIdx = idx
                        selectedStartMs = s1.timeMs
                        selectedGapMs = gap
                        selectedWakeMs = s2.timeMs
                    }
                }
            }

            // Also check ongoing inactivity from the last recorded signal up to nowMs
            val lastSig = workingSignals.last()
            val ongoingGap = nowMs - lastSig.timeMs
            val afterBoundary = minStartBoundaryMs <= 0L || lastSig.timeMs >= minStartBoundaryMs - 60_000L
            if (afterBoundary && ongoingGap >= minOffDurationMs) {
                val ongoingEval = if (requireNightWindow) {
                    evaluateNightControlWindow(
                        screenOffStartMs = lastSig.timeMs,
                        checkNowMs = nowMs,
                        nightStartMinutes = nightStartMinutes,
                        nightEndMinutes = nightEndMinutes,
                        minOffDurationMs = minOffDurationMs
                    )
                } else {
                    null
                }
                if (ongoingEval == null || ongoingEval.reachedOffThreshold) {
                    selectedStartIdx = workingSignals.lastIndex
                    selectedStartMs = ongoingEval?.effectiveNightStartMs ?: lastSig.timeMs
                    selectedGapMs = ongoingEval?.nightOverlapMs ?: ongoingGap
                    selectedWakeMs = if (isDeviceCurrentlyInteractive) nowMs else null
                }
            }

            if (selectedStartIdx == -1) {
                return InactivityScanResult(
                    hasUsagePermission = true,
                    lastActivityAtMs = lastExplicitUserEvent?.timeMs,
                    screenOffAtMs = lastScreenOffEvent?.timeMs,
                    estimatedRestStartMs = null,
                    morningWakeMs = null,
                    detectionSource = DetectionSource.PHONE_USAGE_EVENTS,
                    confidenceLevel = ConfidenceLevel.LOW,
                    isCurrentlyInactiveAtNight = false
                )
            }

            val startSig = workingSignals[selectedStartIdx]
            val effectiveRestStart = if (selectedStartMs > 0L) selectedStartMs else startSig.timeMs
            val isScreenOff = startSig.kind == SignalKind.SCREEN_OFF
            val prevActivity = workingSignals.take(selectedStartIdx + 1).lastOrNull {
                isWakeOrActiveSignal(it.kind)
            } ?: startSig

            val detectionSource = if (isScreenOff) {
                DetectionSource.PHONE_SCREEN_OFF
            } else {
                DetectionSource.PHONE_USAGE_EVENTS
            }

            val startMin = SleepCalculator.minutesFromMidnight(effectiveRestStart)
            val isNightStart = if (nightStartMinutes > nightEndMinutes) {
                startMin >= nightStartMinutes || startMin <= nightEndMinutes
            } else {
                startMin in nightStartMinutes..nightEndMinutes
            }

            val confidence = when {
                isScreenOff && selectedGapMs >= 4L * 3600L * 1000L -> ConfidenceLevel.HIGH
                isScreenOff || (isNightStart && selectedGapMs >= minOffDurationMs) -> ConfidenceLevel.MEDIUM
                else -> ConfidenceLevel.MEDIUM
            }

            return InactivityScanResult(
                hasUsagePermission = true,
                lastActivityAtMs = prevActivity.timeMs,
                screenOffAtMs = if (isScreenOff) effectiveRestStart else null,
                estimatedRestStartMs = effectiveRestStart,
                morningWakeMs = selectedWakeMs,
                detectionSource = detectionSource,
                confidenceLevel = confidence,
                isCurrentlyInactiveAtNight = selectedWakeMs == null
            )
        }
    }
}
