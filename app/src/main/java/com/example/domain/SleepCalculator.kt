package com.example.domain

import com.example.data.model.RecoveryRecord
import com.example.data.model.SleepSession
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object SleepCalculator {

    fun formatDuration(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        val hours = safe / 60L
        val mins = safe % 60L
        return if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    fun formatTimeOfDay(epochMs: Long): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.US)
        return fmt.format(Date(epochMs))
    }

    fun formatMinutesOfDay(minutesFromMidnight: Long): String {
        val normalized = ((minutesFromMidnight % 1440L) + 1440L) % 1440L
        val hour24 = (normalized / 60L).toInt()
        val min = (normalized % 60L).toInt()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, min)
        }
        return SimpleDateFormat("h:mm a", Locale.US).format(cal.time)
    }

    /**
     * Computes circular mean of minutes-from-midnight (0..1439) so cross-midnight
     * bedtimes like 11:30 PM and 12:30 AM average accurately to 12:00 AM.
     */
    fun averageClockMinutes(minutesList: List<Long>): Long? {
        if (minutesList.isEmpty()) return null
        var sinSum = 0.0
        var cosSum = 0.0
        for (rawMin in minutesList) {
            val norm = ((rawMin % 1440L) + 1440L) % 1440L
            val angle = (norm.toDouble() / 1440.0) * (2.0 * Math.PI)
            sinSum += kotlin.math.sin(angle)
            cosSum += kotlin.math.cos(angle)
        }
        val avgAngle = kotlin.math.atan2(sinSum / minutesList.size, cosSum / minutesList.size)
        val normalizedAngle = if (avgAngle < 0.0) avgAngle + 2.0 * Math.PI else avgAngle
        return ((normalizedAngle / (2.0 * Math.PI)) * 1440.0).roundToInt().toLong() % 1440L
    }

    fun formatShortDate(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun dateKeyForEpoch(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(epochMs))
    }

    fun sessionDateKeyForWakeOrStart(startMs: Long, wakeMs: Long?): String {
        val anchor = wakeMs ?: (startMs + 8L * 3600L * 1000L)
        return dateKeyForEpoch(anchor)
    }

    fun minutesFromMidnight(epochMs: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return cal.get(Calendar.HOUR_OF_DAY) * 60L + cal.get(Calendar.MINUTE)
    }

    /**
     * Circular minute distance on a 24-hour clock.
     */
    fun circularMinuteDistance(a: Long, b: Long): Long {
        val diff = abs((a % 1440L) - (b % 1440L))
        return minOf(diff, 1440L - diff)
    }

    /**
     * Computes consistency score (0..100) comparing rest start against preferred bedtime and recent history.
     */
    fun computeConsistencyScore(
        restStartMs: Long,
        preferredBedtimeMinutes: Long,
        recentSessions: List<SleepSession>
    ): Long = SleepScoreCalculator.calculateConsistencyScore(
        restStartMs = restStartMs,
        preferredBedtimeMinutes = preferredBedtimeMinutes,
        recentSessions = recentSessions
    )

    /**
     * Computes Sleep Score (0..100) via [SleepScoreCalculator].
     */
    fun computeSleepScore(
        durationMinutes: Long,
        goalMinutes: Long,
        consistencyScore: Long,
        efficiencyPercent: Long?,
        deepMinutes: Long?,
        remMinutes: Long?,
        lightMinutes: Long?
    ): Long = SleepScoreCalculator.calculateDailySleepScore(
        durationMinutes = durationMinutes,
        goalMinutes = goalMinutes,
        efficiencyPercent = efficiencyPercent,
        consistencyScore = consistencyScore,
        deepMinutes = deepMinutes,
        remMinutes = remMinutes,
        lightMinutes = lightMinutes
    )

    data class WeeklySleepTrendPoint(
        val dateKey: String,
        val dayLabel: String,
        val shortDateLabel: String,
        val sleepScore: Long?,
        val recoveryScore: Long?,
        val totalSleepMinutes: Long,
        val sessionCount: Int
    )

    /**
     * Builds a chronological 7-day series ending at [anchorNowMs] (oldest -> today)
     * for displaying weekly sleep quality & recovery progress on the main screen.
     */
    fun buildWeeklySleepTrend(
        sessions: List<SleepSession>,
        recoveryRecords: List<RecoveryRecord> = emptyList(),
        anchorNowMs: Long = System.currentTimeMillis()
    ): List<WeeklySleepTrendPoint> {
        val sessionsByDate = sessions.groupBy { it.sessionDateKey }
        val recoveryByDate = recoveryRecords.associateBy { it.measurementDateKey }
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val shortFmt = SimpleDateFormat("MMM d", Locale.US)

        val baseCal = Calendar.getInstance().apply {
            timeInMillis = anchorNowMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }

        return (0 until 7).map { offset ->
            val cal = (baseCal.clone() as Calendar).apply {
                if (offset > 0) add(Calendar.DAY_OF_YEAR, offset)
            }
            val epoch = cal.timeInMillis
            val dateKey = dateKeyForEpoch(epoch)
            val daySessions = sessionsByDate[dateKey].orEmpty()
            val avgScore = if (daySessions.isNotEmpty()) {
                daySessions.map { it.sleepScore.coerceIn(0L, 100L) }.average().roundToInt().toLong()
            } else {
                null
            }
            val totalMins = daySessions.sumOf { (it.actualSleepMinutes ?: it.totalRestMinutes).coerceAtLeast(0L) }
                .coerceAtMost(1440L)
            val recScore = recoveryByDate[dateKey]?.recoveryScore?.coerceIn(0L, 100L)

            WeeklySleepTrendPoint(
                dateKey = dateKey,
                dayLabel = dayFmt.format(Date(epoch)),
                shortDateLabel = shortFmt.format(Date(epoch)),
                sleepScore = avgScore,
                recoveryScore = recScore,
                totalSleepMinutes = totalMins,
                sessionCount = daySessions.size
            )
        }
    }

    enum class SleepHeartRateZone(val label: String) {
        DEEP_REST("Deep Rest"),
        RESTFUL("Restful"),
        ELEVATED("Elevated")
    }

    data class SleepHeartRatePoint(
        val timestampMs: Long,
        val beatsPerMinute: Long,
        val timeLabel: String,
        val zone: SleepHeartRateZone,
        val offsetFraction: Float
    )

    data class DailySleepHeartRateSummary(
        val windowStartMs: Long,
        val windowEndMs: Long,
        val points: List<SleepHeartRatePoint>,
        val minBpm: Long?,
        val maxBpm: Long?,
        val avgBpm: Long?,
        val restingBpm: Long?,
        val overnightDipPercent: Long?
    )

    /**
     * Resolves the concrete [startMs, endMs] epoch bounds of a sleep window.
     * Uses the session's recorded start/wake timestamps when available, or falls back to
     * the most recent configured sleep window ending at or before [anchorNowMs].
     */
    fun resolveSleepWindowBounds(
        session: SleepSession?,
        nightWindowStartMinutes: Long,
        nightWindowEndMinutes: Long,
        anchorNowMs: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        if (session != null && session.effectiveStartMs > 0L) {
            val start = session.effectiveStartMs
            val fallbackEnd = start + (session.actualSleepMinutes ?: session.totalRestMinutes)
                .coerceAtLeast(60L) * 60_000L
            val end = session.effectiveWakeMs?.takeIf { it > start } ?: maxOf(fallbackEnd, anchorNowMs)
            return start to end
        }

        val startMin = ((nightWindowStartMinutes % 1440L) + 1440L) % 1440L
        val endMin = ((nightWindowEndMinutes % 1440L) + 1440L) % 1440L

        val endCal = Calendar.getInstance().apply {
            timeInMillis = anchorNowMs
            set(Calendar.HOUR_OF_DAY, (endMin / 60L).toInt())
            set(Calendar.MINUTE, (endMin % 60L).toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentMin = minutesFromMidnight(anchorNowMs)
        val crossesMidnight = startMin >= endMin
        val inNightNow = if (crossesMidnight) {
            currentMin >= startMin || currentMin < endMin
        } else {
            currentMin in startMin until endMin
        }
        if (inNightNow && crossesMidnight && currentMin >= startMin) {
            // Evening portion of active night window -> end is tomorrow morning
            endCal.add(Calendar.DAY_OF_YEAR, 1)
        } else if (!inNightNow && endCal.timeInMillis > anchorNowMs) {
            endCal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val startCal = (endCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, (startMin / 60L).toInt())
            set(Calendar.MINUTE, (startMin % 60L).toInt())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (crossesMidnight) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        val windowStart = startCal.timeInMillis
        val windowEnd = if (inNightNow) maxOf(anchorNowMs, windowStart + 60_000L) else endCal.timeInMillis
        return windowStart to maxOf(windowEnd, windowStart + 60_000L)
    }

    /**
     * Filters and summarizes real heart rate samples strictly inside [windowStartMs, windowEndMs].
     */
    fun buildSleepWindowHeartRateSummary(
        samples: List<com.example.health.HeartRatePoint>,
        windowStartMs: Long,
        windowEndMs: Long,
        restingHeartRateBpm: Double? = null
    ): DailySleepHeartRateSummary {
        val safeEnd = maxOf(windowEndMs, windowStartMs + 60_000L)
        val windowSpan = (safeEnd - windowStartMs).toFloat().coerceAtLeast(1f)
        val filtered = samples
            .asSequence()
            .filter { it.timestampMs in windowStartMs..safeEnd && it.beatsPerMinute in 25L..240L }
            .sortedBy { it.timestampMs }
            .distinctBy { it.timestampMs }
            .toList()

        if (filtered.isEmpty()) {
            return DailySleepHeartRateSummary(
                windowStartMs = windowStartMs,
                windowEndMs = safeEnd,
                points = emptyList(),
                minBpm = null,
                maxBpm = null,
                avgBpm = null,
                restingBpm = restingHeartRateBpm?.roundToInt()?.toLong(),
                overnightDipPercent = null
            )
        }

        val bpms = filtered.map { it.beatsPerMinute }
        val minBpm = bpms.minOrNull()
        val maxBpm = bpms.maxOrNull()
        val avgBpm = bpms.average().roundToInt().toLong()
        val baselineResting = restingHeartRateBpm?.roundToInt()?.toLong()
            ?: bpms.sorted().take(maxOf(1, bpms.size / 10)).average().roundToInt().toLong()

        val dipPct = if (filtered.size >= 4 && minBpm != null) {
            val earlyCount = maxOf(1, filtered.size / 4)
            val earlyAvg = filtered.take(earlyCount).map { it.beatsPerMinute }.average()
            if (earlyAvg > 0.0) {
                (((earlyAvg - minBpm.toDouble()) / earlyAvg) * 100.0)
                    .roundToInt()
                    .toLong()
                    .coerceIn(0L, 60L)
            } else {
                null
            }
        } else {
            null
        }

        val mappedPoints = filtered.map { pt ->
            val zone = when {
                pt.beatsPerMinute <= baselineResting + 3L -> SleepHeartRateZone.DEEP_REST
                pt.beatsPerMinute <= baselineResting + 14L -> SleepHeartRateZone.RESTFUL
                else -> SleepHeartRateZone.ELEVATED
            }
            val fraction = ((pt.timestampMs - windowStartMs).toFloat() / windowSpan).coerceIn(0f, 1f)
            SleepHeartRatePoint(
                timestampMs = pt.timestampMs,
                beatsPerMinute = pt.beatsPerMinute,
                timeLabel = formatTimeOfDay(pt.timestampMs),
                zone = zone,
                offsetFraction = fraction
            )
        }

        return DailySleepHeartRateSummary(
            windowStartMs = windowStartMs,
            windowEndMs = safeEnd,
            points = mappedPoints,
            minBpm = minBpm,
            maxBpm = maxBpm,
            avgBpm = avgBpm,
            restingBpm = baselineResting,
            overnightDipPercent = dipPct
        )
    }
}
